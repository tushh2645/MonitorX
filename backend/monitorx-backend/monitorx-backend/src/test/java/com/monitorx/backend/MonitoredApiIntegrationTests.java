package com.monitorx.backend;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.hasSize;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MonitoredApiIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    // Register a user and return JWT token
    private String createUserAndGetToken() throws Exception {

        String email = "monitoring_" + UUID.randomUUID() + "@example.com";

        String request = """
                {
                    "fullName": "Monitoring Test User",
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

    // API request JSON
    private String apiRequest(String name, String url, String method) {

        return """
                {
                    "name": "%s",
                    "url": "%s",
                    "method": "%s"
                }
                """.formatted(name, url, method);
    }

    // Create an API and return its ID
    private long createApi(String token) throws Exception {

        MvcResult result = mockMvc.perform(post("/api/monitored")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(apiRequest(
                        "Test API",
                        "https://8.8.8.8/api",
                        "GET")))
                .andExpect(status().isCreated())
                .andReturn();

        Object id = JsonPath.read(
                result.getResponse().getContentAsString(),
                "$.id");

        return ((Number) id).longValue();
    }

    // 1. Add API successfully
    @Test
    void addApiSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        mockMvc.perform(post("/api/monitored")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(apiRequest(
                        "JSONPlaceholder",
                        "https://8.8.8.8/posts",
                        "GET")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("JSONPlaceholder"))
                .andExpect(jsonPath("$.url").value("https://8.8.8.8/posts"))
                .andExpect(jsonPath("$.method").value("GET"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    // 2. Unauthorized request
    @Test
    void addApiWithoutAuthenticationShouldReturn401() throws Exception {

        mockMvc.perform(post("/api/monitored")
                .contentType(MediaType.APPLICATION_JSON)
                .content(apiRequest(
                        "Unauthorized API",
                        "https://8.8.8.8/api",
                        "GET")))
                .andExpect(status().isUnauthorized());
    }

    // 3. Invalid URL
    @Test
    void addApiWithLocalhostUrlShouldReturn400() throws Exception {

        String token = createUserAndGetToken();

        mockMvc.perform(post("/api/monitored")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(apiRequest(
                        "Local API",
                        "http://localhost:8080/api",
                        "GET")))
                .andExpect(status().isBadRequest());
    }

    // 4. Invalid HTTP method
    @Test
    void addApiWithInvalidMethodShouldReturn400() throws Exception {

        String token = createUserAndGetToken();

        mockMvc.perform(post("/api/monitored")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(apiRequest(
                        "Invalid Method API",
                        "https://8.8.8.8/api",
                        "TRACE")))
                .andExpect(status().isBadRequest());
    }

    // 5. Get all APIs
    @Test
    void getAllApisSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        createApi(token);
        createApi(token);

        mockMvc.perform(get("/api/monitored")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    // 6. Get API by ID
    @Test
    void getApiByIdSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        long apiId = createApi(token);

        mockMvc.perform(get("/api/monitored/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(apiId))
                .andExpect(jsonPath("$.name").value("Test API"));
    }

    // 7. Update API
    @Test
    void updateApiSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        long apiId = createApi(token);

        mockMvc.perform(put("/api/monitored/" + apiId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(apiRequest(
                        "Updated API",
                        "https://8.8.8.8/updated",
                        "POST")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(apiId))
                .andExpect(jsonPath("$.name").value("Updated API"))
                .andExpect(jsonPath("$.method").value("POST"));
    }

    // 8. Delete API
    @Test
    void deleteApiSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        long apiId = createApi(token);

        mockMvc.perform(delete("/api/monitored/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string("API deleted successfully!"));

        mockMvc.perform(get("/api/monitored/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    // 9. Non-existing API
    @Test
    void getNonExistingApiShouldReturn404() throws Exception {

        String token = createUserAndGetToken();

        mockMvc.perform(get("/api/monitored/99999999")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }
}