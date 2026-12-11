package com.monitorx.backend.service;

import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.core5.util.Timeout;

import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;

import com.monitorx.backend.security.SafeDnsResolver;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import com.monitorx.backend.entity.ApiSchemaChange;
import com.monitorx.backend.entity.ApiSchemaSnapshot;
import com.monitorx.backend.entity.AppUser;
import com.monitorx.backend.entity.MonitoredApi;

import com.monitorx.backend.repository.ApiSchemaChangeRepository;
import com.monitorx.backend.repository.ApiSchemaSnapshotRepository;
import com.monitorx.backend.repository.MonitoredApiRepository;

@Service
public class ApiSchemaService {

    private static final Logger logger =
            LoggerFactory.getLogger(ApiSchemaService.class);

    private static final int MAX_RESPONSE_SIZE = 1024 * 1024;
    private static final int MAX_JSON_DEPTH = 100;
    private static final int MAX_SCHEMA_FIELDS = 10000;
    private static final int MAX_JSON_NODES = 50000;

    private final MonitoredApiRepository apiRepository;
    private final ApiSchemaSnapshotRepository snapshotRepository;
    private final ApiSchemaChangeRepository changeRepository;
    private final ObjectMapper objectMapper;
    private final SystemAlertService alertService;
    private final MonitoredApiService monitoredApiService;
    private final CurrentUserService currentUserService;
    private final SchemaDemoVersionService schemaDemoVersionService;
    private final RestClient restClient;

    public ApiSchemaService(
            MonitoredApiRepository apiRepository,
            ApiSchemaSnapshotRepository snapshotRepository,
            ApiSchemaChangeRepository changeRepository,
            ObjectMapper objectMapper,
            SystemAlertService alertService,
            MonitoredApiService monitoredApiService,
            CurrentUserService currentUserService,
            SchemaDemoVersionService schemaDemoVersionService,
            SafeDnsResolver safeDnsResolver) {

        this.apiRepository = apiRepository;
        this.snapshotRepository = snapshotRepository;
        this.changeRepository = changeRepository;
        this.objectMapper = objectMapper;
        this.alertService = alertService;
        this.monitoredApiService = monitoredApiService;
        this.currentUserService = currentUserService;
        this.schemaDemoVersionService = schemaDemoVersionService;

        ConnectionConfig connectionConfig = ConnectionConfig.custom()
                .setConnectTimeout(Timeout.ofSeconds(15))
                .build();

        PoolingHttpClientConnectionManager connectionManager =
                PoolingHttpClientConnectionManagerBuilder.create()
                        .setDnsResolver(safeDnsResolver)
                        .setDefaultConnectionConfig(connectionConfig)
                        .build();

        RequestConfig requestConfig = RequestConfig.custom()
                .setResponseTimeout(Timeout.ofSeconds(30))
                .build();

        CloseableHttpClient httpClient = HttpClients.custom()
                .setConnectionManager(connectionManager)
                .setDefaultRequestConfig(requestConfig)
                .disableRedirectHandling()
                .build();

        HttpComponentsClientHttpRequestFactory factory =
                new HttpComponentsClientHttpRequestFactory(httpClient);

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    @Transactional
    public ApiSchemaSnapshot captureAndCompare(Long apiId) {

        Long userId = currentUserService.getCurrentUserId();

        MonitoredApi api = apiRepository
                .findByIdAndOwnerId(apiId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "API not found or access denied."
                        )
                );

        AppUser owner = api.getOwner();

        if (owner == null) {
            throw new IllegalStateException(
                    "API does not have an assigned owner."
            );
        }

        JsonNode response;

        // Internal Schema Demo - Localhost and Render support
        if (isSchemaDemoApi(api)) {

            response = objectMapper.valueToTree(
                    schemaDemoVersionService.getCurrentSchema()
            );

            logger.info(
                    "Schema Demo: Capturing V{} for API ID {}",
                    schemaDemoVersionService.getCurrentVersion(),
                    apiId
            );

        } else {

            monitoredApiService.validateApiUrl(api.getUrl());

            byte[] responseBytes;

            try {

                responseBytes = restClient
                        .method(HttpMethod.GET)
                        .uri(api.getUrl())
                        .exchange((request, httpResponse) -> {

                            if (!httpResponse.getStatusCode()
                                    .is2xxSuccessful()) {

                                throw new IllegalStateException(
                                        "API returned HTTP "
                                        + httpResponse.getStatusCode().value()
                                );
                            }

                            return httpResponse.getBody()
                                    .readNBytes(MAX_RESPONSE_SIZE + 1);
                        });

            } catch (Exception e) {

                throw new RuntimeException(
                        "Failed to capture API response.", e
                );
            }

            if (responseBytes == null || responseBytes.length == 0) {
                throw new RuntimeException(
                        "API returned an empty response."
                );
            }

            if (responseBytes.length > MAX_RESPONSE_SIZE) {
                throw new IllegalArgumentException(
                        "API response exceeds the 1 MB size limit."
                );
            }

            try {

                response = objectMapper.readTree(responseBytes);

            } catch (Exception e) {

                throw new RuntimeException(
                        "API returned invalid JSON.", e
                );
            }
        }

        if (response == null) {
            throw new RuntimeException(
                    "API returned an empty JSON response."
            );
        }

        Map<String, String> newSchema = new TreeMap<>();

        int[] nodeCount = {0};

        extractSchema(
                response,
                "$",
                newSchema,
                0,
                nodeCount
        );

        try {

            String schemaJson =
                    objectMapper.writeValueAsString(newSchema);

            ApiSchemaSnapshot previousSnapshot =
                    snapshotRepository
                            .findTopByMonitoredApiIdAndOwnerIdOrderByCapturedAtDesc(
                                    apiId,
                                    owner.getId()
                            )
                            .orElse(null);

            /*
             * Generate comparison ID for every comparison.
             * First snapshot does not have a comparison ID.
             */
            String comparisonId = null;

            if (previousSnapshot != null) {

                comparisonId = UUID.randomUUID().toString();

                logger.info(
                        "Starting schema comparison: API ID={}, Comparison ID={}",
                        apiId,
                        comparisonId
                );
            }

            // Create new snapshot
            ApiSchemaSnapshot snapshot = new ApiSchemaSnapshot();

            snapshot.setMonitoredApiId(apiId);
            snapshot.setSchemaJson(schemaJson);
            snapshot.setOwner(owner);

            // Save comparison ID with snapshot
            snapshot.setComparisonId(comparisonId);

            snapshotRepository.save(snapshot);

            /*
             * Compare previous and current schema.
             * Comparison ID remains saved even if zero changes are found.
             */
            if (previousSnapshot != null) {

                Map<String, String> oldSchema =
                        objectMapper.readValue(
                                previousSnapshot.getSchemaJson(),
                                new TypeReference<Map<String, String>>() {}
                        );

                compareSchemas(
                        apiId,
                        owner,
                        comparisonId,
                        oldSchema,
                        newSchema
                );
            }

            logger.info(
                    "Schema snapshot captured successfully. API ID={}, Comparison ID={}",
                    apiId,
                    comparisonId
            );

            return snapshot;

        } catch (Exception e) {

            throw new RuntimeException(
                    "Schema processing failed: " + e.getMessage(), e
            );
        }
    }

    /*
     * Identify internal Schema Demo API.
     * Supports Localhost and MonitorX Render deployment.
     */
    private boolean isSchemaDemoApi(MonitoredApi api) {

        if (api.getUrl() == null) {
            return false;
        }

        try {

            java.net.URI uri =
                    java.net.URI.create(api.getUrl());

            String host = uri.getHost();
            String path = uri.getPath();
            String scheme = uri.getScheme();

            boolean localHost =
                    "http".equalsIgnoreCase(scheme)
                    && ("localhost".equalsIgnoreCase(host)
                    || "127.0.0.1".equals(host));

            boolean productionHost =
                    "https".equalsIgnoreCase(scheme)
                    && "monitorx-backend.onrender.com"
                            .equalsIgnoreCase(host);

            boolean schemaPath =
                    "/api/demo/schema/v1".equals(path)
                    || "/api/demo/schema/v2".equals(path)
                    || "/api/demo/schema/current".equals(path);

            return (localHost || productionHost) && schemaPath;

        } catch (Exception e) {

            logger.warn(
                    "Unable to identify Schema Demo URL: {}",
                    api.getUrl()
            );

            return false;
        }
    }

    private void extractSchema(
            JsonNode node,
            String path,
            Map<String, String> schema,
            int depth,
            int[] nodeCount) {

        if (depth > MAX_JSON_DEPTH) {
            throw new IllegalArgumentException(
                    "JSON nesting exceeds maximum allowed depth."
            );
        }

        nodeCount[0]++;

        if (nodeCount[0] > MAX_JSON_NODES) {
            throw new IllegalArgumentException(
                    "JSON contains too many nodes."
            );
        }

        if (node.isObject()) {

            node.properties().forEach(entry ->
                    extractSchema(
                            entry.getValue(),
                            path + "." + entry.getKey(),
                            schema,
                            depth + 1,
                            nodeCount
                    )
            );

        } else if (node.isArray()) {

            if (node.isEmpty()) {

                addSchemaField(path + "[]", "unknown", schema);

            } else {

                node.forEach(item ->
                        extractSchema(
                                item,
                                path + "[]",
                                schema,
                                depth + 1,
                                nodeCount
                        )
                );
            }

        } else {

            addSchemaField(
                    path,
                    getDataType(node),
                    schema
            );
        }
    }

    private void addSchemaField(
            String path,
            String type,
            Map<String, String> schema) {

        if (!schema.containsKey(path)
                && schema.size() >= MAX_SCHEMA_FIELDS) {

            throw new IllegalArgumentException(
                    "Schema contains too many fields."
            );
        }

        schema.put(path, type);
    }

    private String getDataType(JsonNode node) {

        if (node.isString()) return "string";
        if (node.isNumber()) return "number";
        if (node.isBoolean()) return "boolean";
        if (node.isNull()) return "null";
        if (node.isObject()) return "object";
        if (node.isArray()) return "array";

        return "unknown";
    }

    private void compareSchemas(
            Long apiId,
            AppUser owner,
            String comparisonId,
            Map<String, String> oldSchema,
            Map<String, String> newSchema) {

        // Detect removed and modified fields
        for (Map.Entry<String, String> oldField :
                oldSchema.entrySet()) {

            String fieldPath = oldField.getKey();
            String oldType = oldField.getValue();

            String newType = newSchema.get(fieldPath);

            if (newType == null) {

                saveChange(
                        apiId,
                        owner,
                        comparisonId,
                        "REMOVED",
                        fieldPath,
                        oldType,
                        null,
                        true
                );

            } else if (!oldType.equals(newType)) {

                saveChange(
                        apiId,
                        owner,
                        comparisonId,
                        "MODIFIED",
                        fieldPath,
                        oldType,
                        newType,
                        true
                );
            }
        }

        // Detect added fields
        for (Map.Entry<String, String> newField :
                newSchema.entrySet()) {

            String fieldPath = newField.getKey();

            if (!oldSchema.containsKey(fieldPath)) {

                saveChange(
                        apiId,
                        owner,
                        comparisonId,
                        "ADDED",
                        fieldPath,
                        null,
                        newField.getValue(),
                        false
                );
            }
        }
    }

    private void saveChange(
            Long apiId,
            AppUser owner,
            String comparisonId,
            String changeType,
            String fieldPath,
            String oldType,
            String newType,
            boolean breakingChange) {

        boolean alreadyExists =
                changeRepository
                        .existsByMonitoredApiIdAndOwnerIdAndComparisonIdAndFieldPathAndChangeTypeAndOldTypeAndNewType(
                                apiId,
                                owner.getId(),
                                comparisonId,
                                fieldPath,
                                changeType,
                                oldType,
                                newType
                        );

        if (alreadyExists) {

            logger.info(
                    "Duplicate schema change skipped: API ID={}, Comparison ID={}, Field={}",
                    apiId,
                    comparisonId,
                    fieldPath
            );

            return;
        }

        ApiSchemaChange change = new ApiSchemaChange();

        change.setMonitoredApiId(apiId);
        change.setComparisonId(comparisonId);
        change.setChangeType(changeType);
        change.setFieldPath(fieldPath);
        change.setOldType(oldType);
        change.setNewType(newType);
        change.setBreakingChange(breakingChange);
        change.setOwner(owner);

        ApiSchemaChange savedChange =
                changeRepository.save(change);

        logger.info(
                "Schema change detected: API ID={}, Owner ID={}, Comparison ID={}, Field={}, Type={}, Breaking={}",
                apiId,
                owner.getId(),
                comparisonId,
                fieldPath,
                changeType,
                breakingChange
        );

        String alertType;
        String severity;

        if (breakingChange) {

            alertType = "API_SCHEMA_BREAKING_CHANGE";
            severity = "HIGH";

        } else {

            alertType = "API_SCHEMA_CHANGE";
            severity = "LOW";
        }

        String message =
                "Schema change detected in API ID " + apiId
                + ". Field: " + fieldPath
                + ". Change Type: " + changeType
                + ". Old Type: " + oldType
                + ". New Type: " + newType
                + ". Breaking Change: " + breakingChange
                + ". Schema Change ID: " + savedChange.getId()
                + ". Comparison ID: " + comparisonId;

        alertService.createAlert(
                apiId,
                alertType,
                severity,
                message
        );

        logger.info(
                "Schema change alert processed for API ID {}",
                apiId
        );
    }
}