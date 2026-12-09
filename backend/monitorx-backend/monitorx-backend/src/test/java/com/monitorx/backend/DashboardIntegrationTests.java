package com.monitorx.backend;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.monitorx.backend.entity.MonitoringResult;
import com.monitorx.backend.repository.MonitoredApiRepository;
import com.monitorx.backend.repository.MonitoringResultRepository;

import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DashboardIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MonitoredApiRepository apiRepository;

    @Autowired
    private MonitoringResultRepository resultRepository;

    // Register user and return JWT token
    private String createUserAndGetToken() throws Exception {

        String email = "dashboard_" + UUID.randomUUID() + "@example.com";

        String request = """
                {
                    "fullName": "Dashboard Test User",
                    "email": "%s",
                    "password": "Test@12345"
                }
                """.formatted(email);

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isCreated())
                .andReturn();

        return JsonPath.read(
                result.getResponse().getContentAsString(),
                "$.token");
    }

    // Create monitored API and return ID
    private long createApi(String token, String name) throws Exception {

        String request = """
                {
                    "name": "%s",
                    "url": "https://8.8.8.8/api",
                    "method": "GET"
                }
                """.formatted(name);

        MvcResult result = mockMvc.perform(post("/api/monitored")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isCreated())
                .andReturn();

        Object id = JsonPath.read(
                result.getResponse().getContentAsString(),
                "$.id");

        return ((Number) id).longValue();
    }

    // Update API status
    private void updateApiStatus(long apiId, String token, String status) {

        var api = apiRepository.findById(apiId)
                .orElseThrow(() -> new AssertionError(
                        "Test API not found: " + apiId));

        api.setStatus(status);
        apiRepository.save(api);
    }

    // Save monitoring result
    private void saveResult(long apiId, String status,
                            int responseCode, long responseTime) {

        MonitoringResult result = new MonitoringResult();

        result.setMonitoredApiId(apiId);
        result.setStatus(status);
        result.setResponseCode(responseCode);
        result.setResponseTime(responseTime);

        resultRepository.save(result);
    }

    // 1. Dashboard statistics successfully
    @Test
    void getDashboardStatsSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        long api1 = createApi(token, "API One");
        long api2 = createApi(token, "API Two");
        long api3 = createApi(token, "API Three");

        updateApiStatus(api1, token, "UP");
        updateApiStatus(api2, token, "DOWN");
        updateApiStatus(api3, token, "TIMEOUT");

        saveResult(api1, "UP", 200, 100);
        saveResult(api2, "DOWN", 500, 300);
        saveResult(api3, "TIMEOUT", 0, 200);

        mockMvc.perform(get("/api/dashboard/stats")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApis").value(3))
                .andExpect(jsonPath("$.activeApis").value(1))
                .andExpect(jsonPath("$.downApis").value(1))
                .andExpect(jsonPath("$.timeoutCount").value(1))
                .andExpect(jsonPath("$.errorCount").value(0))
                .andExpect(jsonPath("$.totalChecks").value(3))
                .andExpect(jsonPath("$.averageResponseTime").value(200.0));
    }

    // 2. Recent failures successfully
    @Test
    void getRecentFailuresSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        long api1 = createApi(token, "Failure API One");
        long api2 = createApi(token, "Failure API Two");
        long api3 = createApi(token, "Success API");

        saveResult(api1, "DOWN", 500, 100);
        saveResult(api2, "TIMEOUT", 0, 200);
        saveResult(api3, "UP", 200, 150);

        mockMvc.perform(get("/api/dashboard/recent-failures")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isNotEmpty())
                .andExpect(jsonPath("$[0].status").value("TIMEOUT"))
                .andExpect(jsonPath("$[1].status").value("DOWN"));
    }

    // 3. Unauthorized dashboard stats
    @Test
    void dashboardStatsWithoutAuthenticationShouldReturn401()
            throws Exception {

        mockMvc.perform(get("/api/dashboard/stats"))
                .andExpect(status().isUnauthorized());
    }

    // 4. Unauthorized recent failures
    @Test
    void recentFailuresWithoutAuthenticationShouldReturn401()
            throws Exception {

        mockMvc.perform(get("/api/dashboard/recent-failures"))
                .andExpect(status().isUnauthorized());
    }

    // 5. User-wise dashboard data isolation
    @Test
    void dashboardShouldShowOnlyCurrentUserData() throws Exception {

        String user1Token = createUserAndGetToken();
        String user2Token = createUserAndGetToken();

        long user1Api = createApi(user1Token, "User One API");
        long user2Api = createApi(user2Token, "User Two API");

        saveResult(user1Api, "UP", 200, 100);
        saveResult(user2Api, "DOWN", 500, 500);

        mockMvc.perform(get("/api/dashboard/stats")
                .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApis").value(1))
                .andExpect(jsonPath("$.activeApis").value(0))
                .andExpect(jsonPath("$.totalChecks").value(1))
                .andExpect(jsonPath("$.averageResponseTime").value(100.0));
    }
}