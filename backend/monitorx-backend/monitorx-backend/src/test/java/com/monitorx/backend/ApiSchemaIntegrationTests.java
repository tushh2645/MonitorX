package com.monitorx.backend;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import com.monitorx.backend.entity.AppUser;
import com.monitorx.backend.entity.ApiSchemaSnapshot;
import com.monitorx.backend.entity.ApiSchemaChange;

import com.monitorx.backend.repository.AppUserRepository;
import com.monitorx.backend.repository.ApiSchemaSnapshotRepository;
import com.monitorx.backend.repository.ApiSchemaChangeRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiSchemaIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private ApiSchemaSnapshotRepository snapshotRepository;

    @Autowired
    private ApiSchemaChangeRepository changeRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private String token;
    private String email;
    private Long apiId;
    private AppUser owner;

    @BeforeEach
    void setup() throws Exception {

        email = "schema_" + UUID.randomUUID() + "@test.com";

        String registerJson = """
                {
                    "fullName": "Schema Tester",
                    "email": "%s",
                    "password": "Password@123"
                }
                """.formatted(email);

        String response = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerJson))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode json = objectMapper.readTree(response);
        token = json.get("token").stringValue();

        owner = userRepository.findByEmail(email).orElseThrow();

        String apiJson = """
                {
                    "name": "Schema Test API",
                    "url": "https://8.8.8.8/api",
                    "method": "GET"
                }
                """;

        String apiResponse = mockMvc.perform(post("/api/monitored")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(apiJson))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        apiId = objectMapper.readTree(apiResponse)
                .get("id").asLong();
    }

    private ApiSchemaSnapshot createSnapshot(String schemaJson) {

        ApiSchemaSnapshot snapshot = new ApiSchemaSnapshot();

        snapshot.setMonitoredApiId(apiId);
        snapshot.setSchemaJson(schemaJson);
        snapshot.setOwner(owner);

        return snapshotRepository.save(snapshot);
    }

    private ApiSchemaChange createChange(
            String changeType,
            String fieldPath,
            String oldType,
            String newType,
            boolean breaking) {

        ApiSchemaChange change = new ApiSchemaChange();

        change.setMonitoredApiId(apiId);
        change.setChangeType(changeType);
        change.setFieldPath(fieldPath);
        change.setOldType(oldType);
        change.setNewType(newType);
        change.setBreakingChange(breaking);
        change.setOwner(owner);

        return changeRepository.save(change);
    }

    @Test
    void shouldGetSchemaSnapshots() throws Exception {

        createSnapshot("""
                {"id":"NUMBER","name":"STRING"}
                """);

        mockMvc.perform(get("/api/schema/snapshots/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].monitoredApiId").value(apiId))
                .andExpect(jsonPath("$[0].schemaJson").exists());
    }

    @Test
    void shouldGetSchemaChanges() throws Exception {

        createChange("ADDED", "email", null, "STRING", false);
        createChange("REMOVED", "phone", "STRING", null, true);
        createChange("MODIFIED", "id", "NUMBER", "STRING", true);

        mockMvc.perform(get("/api/schema/changes/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void shouldReturnOnlyCurrentUsersSnapshots() throws Exception {

        createSnapshot("""
                {"id":"NUMBER"}
                """);

        mockMvc.perform(get("/api/schema/snapshots/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void shouldReturnOnlyCurrentUsersChanges() throws Exception {

        createChange("ADDED", "email", null, "STRING", false);

        mockMvc.perform(get("/api/schema/changes/" + apiId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void shouldReturn404ForAnotherUsersSnapshotAccess() throws Exception {

        mockMvc.perform(get("/api/schema/snapshots/999999")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn404ForAnotherUsersChangeAccess() throws Exception {

        mockMvc.perform(get("/api/schema/changes/999999")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectUnauthenticatedSnapshotAccess() throws Exception {

        mockMvc.perform(get("/api/schema/snapshots/" + apiId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectUnauthenticatedChangeAccess() throws Exception {

        mockMvc.perform(get("/api/schema/changes/" + apiId))
                .andExpect(status().isUnauthorized());
    }
}