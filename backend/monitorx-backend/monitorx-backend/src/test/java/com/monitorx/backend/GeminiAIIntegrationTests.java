package com.monitorx.backend;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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
class GeminiAIIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    // Register user and get JWT token
    private String createUserAndGetToken() throws Exception {

        String email = "gemini_" + UUID.randomUUID() + "@example.com";

        String request = """
                {
                    "fullName": "Gemini Test User",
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
    private long createApi(String token) throws Exception {

        String request = """
                {
                    "name": "Gemini Test API",
                    "url": "https://8.8.8.8/api",
                    "method": "GET"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/monitored")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isCreated())
                .andReturn();

        return ((Number) JsonPath.read(
                result.getResponse().getContentAsString(),
                "$.id")).longValue();
    }

    // 1. Unauthenticated access
    @Test
    void unauthenticatedAccessShouldReturn401() throws Exception {

        mockMvc.perform(post("/api/ai/explain/1"))
                .andExpect(status().isUnauthorized());
    }

    // 2. Invalid API ID
    @Test
    void invalidApiIdShouldReturn404() throws Exception {

        String token = createUserAndGetToken();

        mockMvc.perform(post("/api/ai/explain/99999999")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    // 3. API belonging to another user
    @Test
    void anotherUsersApiShouldReturn404() throws Exception {

        String ownerToken = createUserAndGetToken();

        long apiId = createApi(ownerToken);

        String anotherUserToken = createUserAndGetToken();

        mockMvc.perform(post("/api/ai/explain/" + apiId)
                .header("Authorization", "Bearer " + anotherUserToken))
                .andExpect(status().isNotFound());
    }

    // 4. Missing Gemini API key
    @Test
    void missingGeminiApiKeyShouldReturn500() throws Exception {

        String token = createUserAndGetToken();

        long apiId = createApi(token);

        mockMvc.perform(post("/api/ai/explain/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isInternalServerError());
    }

    // 5. Existing API with no Gemini configuration
    @Test
    void existingApiShouldHandleMissingGeminiConfiguration() throws Exception {

        String token = createUserAndGetToken();

        long apiId = createApi(token);

        MvcResult result = mockMvc.perform(post("/api/ai/explain/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isInternalServerError())
                .andReturn();

        System.out.println(
                "Gemini configuration failure handled. API ID: " + apiId);
    }
}