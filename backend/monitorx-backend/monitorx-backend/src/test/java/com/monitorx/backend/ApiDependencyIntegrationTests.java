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
class ApiDependencyIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    // Register user and get JWT token
    private String createUserAndGetToken() throws Exception {

        String email = "dependency_" + UUID.randomUUID() + "@example.com";

        String request = """
                {
                    "fullName": "Dependency Test User",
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

    // Create consumer application and return ID
    private long createConsumer(String token, String name)
            throws Exception {

        String request = """
                {
                    "applicationName": "%s",
                    "ownerTeam": "Development Team",
                    "contactEmail": "dev@example.com",
                    "description": "Dependency integration testing"
                }
                """.formatted(name);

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

    // Create dependency and return ID
    private long createDependency(
            String token,
            long consumerId,
            long apiId) throws Exception {

        String request = """
                {
                    "consumerApplicationId": %d,
                    "monitoredApiId": %d,
                    "criticality": "HIGH",
                    "consumedFields": "id, name, email"
                }
                """.formatted(consumerId, apiId);

        MvcResult result = mockMvc.perform(post("/api/dependencies")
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

    // Test 1: Create dependency successfully
    @Test
    void createDependencySuccessfully() throws Exception {

        String token = createUserAndGetToken();

        long apiId = createApi(token, "Payment API");
        long consumerId = createConsumer(token, "Payment Application");

        String request = """
                {
                    "consumerApplicationId": %d,
                    "monitoredApiId": %d,
                    "criticality": "HIGH",
                    "consumedFields": "id, amount, status"
                }
                """.formatted(consumerId, apiId);

        mockMvc.perform(post("/api/dependencies")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.consumerApplicationId")
                        .value(consumerId))
                .andExpect(jsonPath("$.monitoredApiId")
                        .value(apiId))
                .andExpect(jsonPath("$.criticality").value("HIGH"))
                .andExpect(jsonPath("$.consumedFields")
                        .value("id, amount, status"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    // Test 2: Get all dependencies of current user
    @Test
    void getAllDependenciesSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        long api1 = createApi(token, "API One");
        long api2 = createApi(token, "API Two");

        long consumer = createConsumer(token, "Consumer Application");

        createDependency(token, consumer, api1);
        createDependency(token, consumer, api2);

        mockMvc.perform(get("/api/dependencies")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2));
    }

    // Test 3: Get dependencies by monitored API ID
    @Test
    void getDependenciesByApiSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        long api1 = createApi(token, "Payment API");
        long api2 = createApi(token, "User API");

        long consumer = createConsumer(token, "Mobile Application");

        createDependency(token, consumer, api1);
        createDependency(token, consumer, api2);

        mockMvc.perform(get("/api/dependencies/api/" + api1)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].monitoredApiId").value(api1));
    }

    // Test 4: Get dependencies by consumer ID
    @Test
    void getDependenciesByConsumerSuccessfully() throws Exception {

        String token = createUserAndGetToken();

        long api = createApi(token, "Customer API");

        long consumer1 = createConsumer(token, "Web Application");
        long consumer2 = createConsumer(token, "Mobile Application");

        createDependency(token, consumer1, api);
        createDependency(token, consumer2, api);

        mockMvc.perform(get(
                "/api/dependencies/consumer/" + consumer1)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].consumerApplicationId")
                        .value(consumer1));
    }

    // Test 5: User can see only their own dependencies
    @Test
    void dependenciesShouldBeIsolatedBetweenUsers() throws Exception {

        String user1Token = createUserAndGetToken();
        String user2Token = createUserAndGetToken();

        long api1 = createApi(user1Token, "User One API");
        long consumer1 = createConsumer(user1Token, "User One App");

        long api2 = createApi(user2Token, "User Two API");
        long consumer2 = createConsumer(user2Token, "User Two App");

        createDependency(user1Token, consumer1, api1);
        createDependency(user2Token, consumer2, api2);

        mockMvc.perform(get("/api/dependencies")
                .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].monitoredApiId").value(api1));
    }

    // Test 6: User cannot access another user's API dependencies
    @Test
    void userCannotAccessOtherUsersApiDependencies() throws Exception {

        String user1Token = createUserAndGetToken();
        String user2Token = createUserAndGetToken();

        long apiId = createApi(user1Token, "Private API");

        mockMvc.perform(get("/api/dependencies/api/" + apiId)
                .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isNotFound());
    }

    // Test 7: User cannot access another user's consumer dependencies
    @Test
    void userCannotAccessOtherUsersConsumerDependencies()
            throws Exception {

        String user1Token = createUserAndGetToken();
        String user2Token = createUserAndGetToken();

        long consumerId = createConsumer(
                user1Token,
                "Private Consumer");

        mockMvc.perform(get(
                "/api/dependencies/consumer/" + consumerId)
                .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isNotFound());
    }

    // Test 8: Delete dependency successfully
    @Test
    void deleteDependencySuccessfully() throws Exception {

        String token = createUserAndGetToken();

        long apiId = createApi(token, "Delete Test API");
        long consumerId = createConsumer(token, "Delete Test App");

        long dependencyId = createDependency(
                token, consumerId, apiId);

        mockMvc.perform(delete("/api/dependencies/" + dependencyId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "Dependency deleted successfully"));

        mockMvc.perform(get("/api/dependencies")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // Test 9: Unauthenticated access should return 401
    @Test
    void dependenciesWithoutAuthenticationShouldReturn401()
            throws Exception {

        mockMvc.perform(get("/api/dependencies"))
                .andExpect(status().isUnauthorized());
    }
}