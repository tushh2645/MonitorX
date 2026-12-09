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
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiTestingIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    // =========================
    // USER REGISTRATION HELPER
    // =========================

    private String createUserAndGetToken() throws Exception {

        String email = "tester_" + UUID.randomUUID() + "@example.com";

        String request = """
                {
                    "fullName": "API Tester",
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
                "$.token"
        );
    }

    // =========================
    // 1. VALID GET REQUEST
    // =========================

    @Test
    void validGetRequestTest() throws Exception {

        String token = createUserAndGetToken();

        String request = """
                {
                    "url": "https://jsonplaceholder.typicode.com/posts/1",
                    "method": "GET"
                }
                """;

        mockMvc.perform(post("/api/tester/send")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.body").isNotEmpty())
                .andExpect(jsonPath("$.responseTimeMs").exists());
    }

    // =========================
    // 2. VALID POST REQUEST
    // =========================

    @Test
    void validPostRequestWithBodyTest() throws Exception {

        String token = createUserAndGetToken();

        String request = """
                {
                    "url": "https://jsonplaceholder.typicode.com/posts",
                    "method": "POST",
                    "headers": {
                        "Content-Type": "application/json"
                    },
                    "body": "{\\"title\\":\\"MonitorX Test\\",\\"body\\":\\"Integration Testing\\",\\"userId\\":1}"
                }
                """;

        mockMvc.perform(post("/api/tester/send")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(201))
                .andExpect(jsonPath("$.body").isNotEmpty());
    }

    // =========================
    // 3. QUERY PARAMETERS
    // =========================

    @Test
    void queryParametersTest() throws Exception {

        String token = createUserAndGetToken();

        String request = """
                {
                    "url": "https://jsonplaceholder.typicode.com/posts",
                    "method": "GET",
                    "queryParams": {
                        "userId": "1"
                    }
                }
                """;

        mockMvc.perform(post("/api/tester/send")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.body").isNotEmpty());
    }

    // =========================
    // 4. CUSTOM HEADERS
    // =========================

    @Test
    void customHeadersTest() throws Exception {

        String token = createUserAndGetToken();

        String request = """
                {
                    "url": "https://jsonplaceholder.typicode.com/posts/1",
                    "method": "GET",
                    "headers": {
                        "Accept": "application/json",
                        "X-MonitorX-Test": "IntegrationTest"
                    }
                }
                """;

        mockMvc.perform(post("/api/tester/send")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200));
    }

    // =========================
    // 5. INVALID URL
    // =========================

    @Test
    void invalidUrlTest() throws Exception {

        String token = createUserAndGetToken();

        String request = """
                {
                    "url": "ftp://example.com/resource",
                    "method": "GET"
                }
                """;

        mockMvc.perform(post("/api/tester/send")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());
    }

    // =========================
    // 6. LOCALHOST BLOCKING
    // =========================

    @Test
    void localhostUrlBlockingTest() throws Exception {

        String token = createUserAndGetToken();

        String request = """
                {
                    "url": "http://localhost:8080/api/test",
                    "method": "GET"
                }
                """;

        mockMvc.perform(post("/api/tester/send")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());
    }

    // =========================
    // 7. UNSUPPORTED HTTP METHOD
    // =========================

    @Test
    void unsupportedMethodTest() throws Exception {

        String token = createUserAndGetToken();

        String request = """
                {
                    "url": "https://jsonplaceholder.typicode.com/posts/1",
                    "method": "OPTIONS"
                }
                """;

        mockMvc.perform(post("/api/tester/send")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());
    }

    // =========================
    // 8. BLOCKED HEADER
    // =========================

    @Test
    void blockedHeaderTest() throws Exception {

        String token = createUserAndGetToken();

        String request = """
                {
                    "url": "https://jsonplaceholder.typicode.com/posts/1",
                    "method": "GET",
                    "headers": {
                        "Host": "malicious.example.com"
                    }
                }
                """;

        mockMvc.perform(post("/api/tester/send")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());
    }

    // =========================
    // 9. HEADER INJECTION PROTECTION
    // =========================

    @Test
    void headerInjectionProtectionTest() throws Exception {

        String token = createUserAndGetToken();

        String request = """
                {
                    "url": "https://jsonplaceholder.typicode.com/posts/1",
                    "method": "GET",
                    "headers": {
                        "X-Test": "valid\\r\\nInjected: malicious"
                    }
                }
                """;

        mockMvc.perform(post("/api/tester/send")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest());
    }

    // =========================
    // 10. UNAUTHENTICATED ACCESS
    // =========================

    @Test
    void unauthenticatedAccessTest() throws Exception {

        String request = """
                {
                    "url": "https://jsonplaceholder.typicode.com/posts/1",
                    "method": "GET"
                }
                """;

        mockMvc.perform(post("/api/tester/send")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isUnauthorized());
    }
    
 // =========================
 // 11. REQUEST TIMEOUT
 // =========================

 @Test
 void requestTimeoutTest() throws Exception {

     String token = createUserAndGetToken();

     String request = """
             {
                 "url": "https://httpbin.org/delay/20",
                 "method": "GET"
             }
             """;

     mockMvc.perform(post("/api/tester/send")
             .header("Authorization", "Bearer " + token)
             .contentType(MediaType.APPLICATION_JSON)
             .content(request))
             .andDo(print())
             .andExpect(status().isOk())
             .andExpect(jsonPath("$.statusCode").value(0))
             .andExpect(jsonPath("$.status").value("TIMEOUT"));
 }
}