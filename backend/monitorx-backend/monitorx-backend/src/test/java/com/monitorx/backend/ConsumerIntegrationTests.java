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

import com.jayway.jsonpath.JsonPath;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ConsumerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    // Register user and get JWT token
    private String createUserAndGetToken() throws Exception {

        String email = "consumer_" + UUID.randomUUID() + "@example.com";

        String request = """
                {
                    "fullName": "Consumer Test User",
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

    // Create consumer application and return ID
    private long createConsumer(String token, String applicationName)
            throws Exception {

        String request = """
                {
                    "applicationName": "%s",
                    "ownerTeam": "Development Team",
                    "contactEmail": "dev@example.com",
                    "description": "Integration testing application"
                }
                """.formatted(applicationName);

        MvcResult result = mockMvc.perform(post("/api/consumers")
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

    // Test 1: Create consumer application
    @Test
    void createConsumerSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        String request = """
                {
                    "applicationName": "Payment Application",
                    "ownerTeam": "Finance Team",
                    "contactEmail": "finance@example.com",
                    "description": "Payment processing application"
                }
                """;

        mockMvc.perform(post("/api/consumers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.applicationName")
                        .value("Payment Application"))
                .andExpect(jsonPath("$.ownerTeam")
                        .value("Finance Team"))
                .andExpect(jsonPath("$.contactEmail")
                        .value("finance@example.com"))
                .andExpect(jsonPath("$.description")
                        .value("Payment processing application"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    // Test 2: Get all applications of current user
    @Test
    void getAllConsumersSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        createConsumer(token, "Application One");
        createConsumer(token, "Application Two");

        mockMvc.perform(get("/api/consumers")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2));
    }

    // Test 3: Get consumer application by ID
    @Test
    void getConsumerByIdSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        long consumerId = createConsumer(
                token,
                "Customer Management System");

        mockMvc.perform(get("/api/consumers/" + consumerId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(consumerId))
                .andExpect(jsonPath("$.applicationName")
                        .value("Customer Management System"));
    }

    // Test 4: Delete consumer application
    @Test
    void deleteConsumerSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        long consumerId = createConsumer(
                token,
                "Temporary Application");

        mockMvc.perform(delete("/api/consumers/" + consumerId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "Consumer Application deleted successfully"));

        // Verify application is deleted
        mockMvc.perform(get("/api/consumers/" + consumerId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    // Test 5: User should see only their own applications
    @Test
    void consumersShouldBeIsolatedBetweenUsers() throws Exception {

        String user1Token = createUserAndGetToken();
        String user2Token = createUserAndGetToken();

        createConsumer(user1Token, "User One Application");
        createConsumer(user2Token, "User Two Application");

        mockMvc.perform(get("/api/consumers")
                .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].applicationName")
                        .value("User One Application"));
    }

    // Test 6: User cannot access another user's application
    @Test
    void userCannotAccessOtherUsersConsumer() throws Exception {

        String user1Token = createUserAndGetToken();
        String user2Token = createUserAndGetToken();

        long consumerId = createConsumer(
                user1Token,
                "Private Application");

        mockMvc.perform(get("/api/consumers/" + consumerId)
                .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isNotFound());
    }

    // Test 7: User cannot delete another user's application
    @Test
    void userCannotDeleteOtherUsersConsumer() throws Exception {

        String user1Token = createUserAndGetToken();
        String user2Token = createUserAndGetToken();

        long consumerId = createConsumer(
                user1Token,
                "Protected Application");

        mockMvc.perform(delete("/api/consumers/" + consumerId)
                .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isNotFound());

        // Original owner should still be able to access it
        mockMvc.perform(get("/api/consumers/" + consumerId)
                .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk());
    }

    // Test 8: Unauthenticated access should return 401
    @Test
    void consumersWithoutAuthenticationShouldReturn401()
            throws Exception {

        mockMvc.perform(get("/api/consumers"))
                .andExpect(status().isUnauthorized());
    }
}