package com.monitorx.backend;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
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
import com.monitorx.backend.entity.ApiSchemaChange;
import com.monitorx.backend.entity.ConsumerApiDependency;

import com.monitorx.backend.repository.AppUserRepository;
import com.monitorx.backend.repository.ApiSchemaChangeRepository;
import com.monitorx.backend.repository.ConsumerApiDependencyRepository;
import com.monitorx.backend.repository.ImpactAnalysisRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ImpactAnalysisIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private ApiSchemaChangeRepository changeRepository;

    @Autowired
    private ConsumerApiDependencyRepository dependencyRepository;

    @Autowired
    private ImpactAnalysisRepository impactRepository;

    private String token;
    private AppUser owner;
    private Long apiId;
    private Long consumerId;

    @BeforeEach
    void setup() throws Exception {

        String email = "impact_" + UUID.randomUUID() + "@example.com";

        String registerJson = """
                {
                    "fullName": "Impact Test User",
                    "email": "%s",
                    "password": "Test@12345"
                }
                """.formatted(email);

        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerJson))
                .andExpect(status().isCreated())
                .andReturn();

        token = JsonPath.read(
                registerResult.getResponse().getContentAsString(),
                "$.token");

        owner = userRepository.findByEmail(email).orElseThrow();

        // Create monitored API

        String apiJson = """
                {
                    "name": "Impact Test API",
                    "url": "https://8.8.8.8/api",
                    "method": "GET"
                }
                """;

        MvcResult apiResult = mockMvc.perform(post("/api/monitored")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(apiJson))
                .andExpect(status().isCreated())
                .andReturn();

        Number apiNumber = JsonPath.read(
                apiResult.getResponse().getContentAsString(),
                "$.id");

        apiId = apiNumber.longValue();

        // Create consumer

        String consumerJson = """
                {
                    "applicationName": "Impact Test Consumer",
                    "ownerTeam": "Testing Team",
                    "contactEmail": "test@example.com",
                    "description": "Impact integration testing"
                }
                """;

        MvcResult consumerResult = mockMvc.perform(post("/api/consumers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(consumerJson))
                .andExpect(status().isCreated())
                .andReturn();

        Number consumerNumber = JsonPath.read(
                consumerResult.getResponse().getContentAsString(),
                "$.id");

        consumerId = consumerNumber.longValue();
    }

    private void createDependency(String consumedFields) {

        ConsumerApiDependency dependency = new ConsumerApiDependency();

        dependency.setConsumerApplicationId(consumerId);
        dependency.setMonitoredApiId(apiId);
        dependency.setCriticality("HIGH");
        dependency.setConsumedFields(consumedFields);
        dependency.setOwner(owner);

        dependencyRepository.save(dependency);
    }

    private void createChange(
            String fieldPath,
            String changeType,
            boolean breakingChange,
            AppUser changeOwner) {

        ApiSchemaChange change = new ApiSchemaChange();

        change.setMonitoredApiId(apiId);
        change.setFieldPath(fieldPath);
        change.setChangeType(changeType);
        change.setBreakingChange(breakingChange);
        change.setOwner(changeOwner);

        changeRepository.save(change);
    }

    @Test
    void shouldAnalyzeBreakingChangeAsImpacted() throws Exception {

        createDependency("[\"id\"]");

        createChange("id", "REMOVED", true, owner);

        mockMvc.perform(post("/api/impact/analyze/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fieldPath").value("id"))
                .andExpect(jsonPath("$[0].impactStatus").value("IMPACTED"))
                .andExpect(jsonPath("$[0].criticality").value("HIGH"));
    }

    @Test
    void shouldAnalyzeNonBreakingChangeAsNotImpacted() throws Exception {

        createDependency("[\"id\"]");

        createChange("id", "ADDED", false, owner);

        mockMvc.perform(post("/api/impact/analyze/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].impactStatus").value("NOT_IMPACTED"));
    }

    @Test
    void shouldAnalyzeUnusedFieldAsNotImpacted() throws Exception {

        createDependency("[\"name\"]");

        createChange("id", "REMOVED", true, owner);

        mockMvc.perform(post("/api/impact/analyze/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].impactStatus").value("NOT_IMPACTED"));
    }

    @Test
    void shouldGenerateAnalysisForMultipleSchemaChanges() throws Exception {

        createDependency("[\"id\", \"name\"]");

        createChange("id", "REMOVED", true, owner);
        createChange("name", "MODIFIED", true, owner);
        createChange("email", "ADDED", false, owner);

        mockMvc.perform(post("/api/impact/analyze/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void shouldReplacePreviousAnalysisRecords() throws Exception {

        createDependency("[\"id\"]");

        createChange("id", "REMOVED", true, owner);

        mockMvc.perform(post("/api/impact/analyze/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(post("/api/impact/analyze/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        org.junit.jupiter.api.Assertions.assertEquals(
                1,
                impactRepository.findByMonitoredApiIdAndOwnerId(
                        apiId, owner.getId()).size());
    }

    @Test
    void shouldReturnImpactAnalysisByApi() throws Exception {

        createDependency("[\"id\"]");

        createChange("id", "REMOVED", true, owner);

        mockMvc.perform(post("/api/impact/analyze/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/impact/api/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].monitoredApiId").value(apiId));
    }

    @Test
    void shouldReturnImpactAnalysisByConsumer() throws Exception {

        createDependency("[\"id\"]");

        createChange("id", "REMOVED", true, owner);

        mockMvc.perform(post("/api/impact/analyze/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/impact/consumer/" + consumerId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].consumerApplicationId")
                        .value(consumerId));
    }

    @Test
    void shouldNotIncludeAnotherUsersSchemaChanges() throws Exception {

        String otherEmail = "other_" + UUID.randomUUID() + "@example.com";

        AppUser otherUser = new AppUser();

        otherUser.setFullName("Other User");
        otherUser.setEmail(otherEmail);
        otherUser.setPassword("Test@12345");

        otherUser = userRepository.save(otherUser);

        createDependency("[\"id\"]");

        createChange("id", "REMOVED", true, otherUser);

        mockMvc.perform(post("/api/impact/analyze/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldReturn404ForAnotherUsersApi() throws Exception {

        String otherToken = createAnotherUserToken();

        mockMvc.perform(post("/api/impact/analyze/" + apiId)
                .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn404ForAnotherUsersImpactApiAccess() throws Exception {

        String otherToken = createAnotherUserToken();

        mockMvc.perform(get("/api/impact/api/" + apiId)
                .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn404ForAnotherUsersConsumerAccess() throws Exception {

        String otherToken = createAnotherUserToken();

        mockMvc.perform(get("/api/impact/consumer/" + consumerId)
                .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectUnauthenticatedImpactAccess() throws Exception {

        mockMvc.perform(get("/api/impact/api/" + apiId))
                .andExpect(status().isUnauthorized());
    }

    private String createAnotherUserToken() throws Exception {

        String email = "other_" + UUID.randomUUID() + "@example.com";

        String request = """
                {
                    "fullName": "Other Impact User",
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
}