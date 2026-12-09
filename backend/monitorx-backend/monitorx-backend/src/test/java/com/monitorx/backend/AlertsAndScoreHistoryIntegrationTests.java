package com.monitorx.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

import com.monitorx.backend.entity.AppUser;
import com.monitorx.backend.entity.SystemAlert;
import com.monitorx.backend.repository.AppUserRepository;
import com.monitorx.backend.repository.SystemAlertRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AlertsAndScoreHistoryIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private SystemAlertRepository alertRepository;

    // =========================
    // USER HELPER
    // =========================

    private static class TestUser {
        String email;
        String token;

        TestUser(String email, String token) {
            this.email = email;
            this.token = token;
        }
    }

    private TestUser createUser() throws Exception {

        String email = "alert_test_" + UUID.randomUUID() + "@example.com";

        String request = """
                {
                    "fullName": "Alert Test User",
                    "email": "%s",
                    "password": "Test@12345"
                }
                """.formatted(email);

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isCreated())
                .andReturn();

        String token = JsonPath.read(
                result.getResponse().getContentAsString(),
                "$.token"
        );

        return new TestUser(email, token);
    }

    // =========================
    // ALERT HELPER
    // =========================

    private SystemAlert createAlert(String email, String alertStatus) {

        AppUser owner = appUserRepository.findByEmail(email)
                .orElseThrow();

        SystemAlert alert = new SystemAlert();

        alert.setMonitoredApiId(999L);
        alert.setAlertType("API_DOWN");
        alert.setSeverity("CRITICAL");
        alert.setMessage("Test API is down");
        alert.setStatus(alertStatus);
        alert.setOwner(owner);

        return alertRepository.save(alert);
    }

    // =========================
    // ALERT TESTS
    // =========================

    @Test
    void getAllAlertsTest() throws Exception {

        TestUser user = createUser();

        createAlert(user.email, "ACTIVE");

        mockMvc.perform(get("/api/alerts")
                .header("Authorization", "Bearer " + user.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].alertType").value("API_DOWN"))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));
    }

    @Test
    void getActiveAlertsTest() throws Exception {

        TestUser user = createUser();

        createAlert(user.email, "ACTIVE");
        createAlert(user.email, "RESOLVED");

        mockMvc.perform(get("/api/alerts/active")
                .header("Authorization", "Bearer " + user.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$[1]").doesNotExist());
    }

    @Test
    void acknowledgeAlertTest() throws Exception {

        TestUser user = createUser();

        SystemAlert alert = createAlert(user.email, "ACTIVE");

        mockMvc.perform(patch("/api/alerts/" + alert.getId() + "/acknowledge")
                .header("Authorization", "Bearer " + user.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACKNOWLEDGED"));
    }

    @Test
    void resolveAlertTest() throws Exception {

        TestUser user = createUser();

        SystemAlert alert = createAlert(user.email, "ACTIVE");

        mockMvc.perform(patch("/api/alerts/" + alert.getId() + "/resolve")
                .header("Authorization", "Bearer " + user.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
    }

    @Test
    void otherUserCannotAccessAlertTest() throws Exception {

        TestUser user1 = createUser();

        SystemAlert alert = createAlert(user1.email, "ACTIVE");

        TestUser user2 = createUser();

        mockMvc.perform(patch("/api/alerts/" + alert.getId() + "/resolve")
                .header("Authorization", "Bearer " + user2.token))
                .andExpect(status().isNotFound());
    }

    // =========================
    // SCORE HISTORY TESTS
    // =========================

    @Test
    void saveValidScoreTest() throws Exception {

        TestUser user = createUser();

        String request = """
                {
                    "healthScore": 85,
                    "riskScore": 15
                }
                """;

        mockMvc.perform(post("/api/scores/save")
                .header("Authorization", "Bearer " + user.token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.healthScore").value(85))
                .andExpect(jsonPath("$.riskScore").value(15))
                .andExpect(jsonPath("$.id").exists());
    }

    @Test
    void rejectInvalidScoreTest() throws Exception {

        TestUser user = createUser();

        String request = """
                {
                    "healthScore": 150,
                    "riskScore": 15
                }
                """;

        mockMvc.perform(post("/api/scores/save")
                .header("Authorization", "Bearer " + user.token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getScoreHistoryTest() throws Exception {

        TestUser user = createUser();

        String request = """
                {
                    "healthScore": 90,
                    "riskScore": 10
                }
                """;

        mockMvc.perform(post("/api/scores/save")
                .header("Authorization", "Bearer " + user.token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/scores/history")
                .header("Authorization", "Bearer " + user.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].healthScore").value(90))
                .andExpect(jsonPath("$[0].riskScore").value(10));
    }

    @Test
    void scoreHistoryUserIsolationTest() throws Exception {

        TestUser user1 = createUser();

        String request1 = """
                {
                    "healthScore": 95,
                    "riskScore": 5
                }
                """;

        mockMvc.perform(post("/api/scores/save")
                .header("Authorization", "Bearer " + user1.token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request1))
                .andExpect(status().isOk());

        TestUser user2 = createUser();

        String request2 = """
                {
                    "healthScore": 40,
                    "riskScore": 60
                }
                """;

        mockMvc.perform(post("/api/scores/save")
                .header("Authorization", "Bearer " + user2.token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request2))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/scores/history")
                .header("Authorization", "Bearer " + user1.token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].healthScore").value(95))
                .andExpect(jsonPath("$[0].riskScore").value(5))
                .andExpect(jsonPath("$[1]").doesNotExist());
    }

    @Test
    void unauthenticatedAccessTest() throws Exception {

        mockMvc.perform(get("/api/alerts"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/scores/history"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/scores/save")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "healthScore": 80,
                            "riskScore": 20
                        }
                        """))
                .andExpect(status().isUnauthorized());
    }
}