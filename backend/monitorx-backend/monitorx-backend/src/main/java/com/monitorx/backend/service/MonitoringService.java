package com.monitorx.backend.service;

import java.net.URI;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.core5.util.Timeout;

import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import com.monitorx.backend.security.SafeDnsResolver;
import com.monitorx.backend.entity.MonitoredApi;
import com.monitorx.backend.entity.MonitoringResult;
import com.monitorx.backend.repository.MonitoredApiRepository;
import com.monitorx.backend.repository.MonitoringResultRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class MonitoringService {

    private static final Logger logger =
            LoggerFactory.getLogger(MonitoringService.class);

    private static final Set<String> ALLOWED_METHODS = Set.of(
            "GET", "POST", "PUT", "PATCH", "DELETE"
    );

    private final MonitoredApiRepository apiRepository;
    private final MonitoringResultRepository resultRepository;
    private final SystemAlertService alertService;
    private final MonitoredApiService monitoredApiService;
    private final RestClient restClient;

    public MonitoringService(
            MonitoredApiRepository apiRepository,
            MonitoringResultRepository resultRepository,
            SystemAlertService alertService,
            MonitoredApiService monitoredApiService,
            SafeDnsResolver safeDnsResolver) {

        this.apiRepository = apiRepository;
        this.resultRepository = resultRepository;
        this.alertService = alertService;
        this.monitoredApiService = monitoredApiService;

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

    // Monitor API internally
    @Transactional
    public MonitoringResult checkApi(Long apiId) {

        MonitoredApi api = apiRepository.findById(apiId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "API not found or has been deleted."));

        if (api.isDeleted()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "API has been deleted.");
        }

        return performMonitoring(api);
    }

    // Monitor API belonging to current logged-in user
    @Transactional
    public MonitoringResult checkApiForCurrentUser(Long apiId) {

        MonitoredApi api =
                monitoredApiService.getApiByIdForCurrentUser(apiId);

        if (api == null || api.isDeleted()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "API not found.");
        }

        return performMonitoring(api);
    }

    // Perform actual API monitoring
    private MonitoringResult performMonitoring(MonitoredApi api) {

        if (api.isDeleted()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Deleted APIs cannot be monitored.");
        }

        String previousStatus = api.getStatus();

        MonitoringResult result = new MonitoringResult();

        result.setMonitoredApiId(api.getId());

        long startTime = System.currentTimeMillis();

        try {

            if (api.getMethod() == null || api.getMethod().isBlank()) {
                throw new IllegalArgumentException(
                        "HTTP method is required.");
            }

            String methodName =
                    api.getMethod().toUpperCase(Locale.ROOT);

            if (!ALLOWED_METHODS.contains(methodName)) {
                throw new IllegalArgumentException(
                        "Unsupported HTTP method.");
            }

            if (isInternalSchemaDemo(api)) {

                if (!"GET".equals(methodName)) {
                    throw new IllegalArgumentException(
                            "Schema Demo supports GET requests only.");
                }

                result.setResponseCode(200);
                result.setStatus("UP");

                logger.info(
                        "Internal Schema Demo health check successful for API ID {}",
                        api.getId());

            } else {

                monitoredApiService.validateApiUrl(api.getUrl());

                HttpMethod method = HttpMethod.valueOf(methodName);

                Integer statusCode = restClient
                        .method(method)
                        .uri(api.getUrl())
                        .exchange((request, response) ->
                                response.getStatusCode().value());

                result.setResponseCode(statusCode);

                if (statusCode >= 200 && statusCode < 300) {
                    result.setStatus("UP");
                } else if (statusCode == 503) {
                    result.setStatus("DOWN");
                } else {
                    result.setStatus("ERROR");
                }

                logger.info(
                        "API monitoring completed. API ID: {}, HTTP Status: {}, MonitorX Status: {}",
                        api.getId(),
                        statusCode,
                        result.getStatus());
            }

            result.setResponseTime(
                    System.currentTimeMillis() - startTime);

        } catch (ResourceAccessException e) {

            result.setResponseTime(
                    System.currentTimeMillis() - startTime);

            result.setResponseCode(null);

            if (isTimeout(e)) {

                result.setStatus("TIMEOUT");

                logger.warn(
                        "API monitoring timeout for ID {}: {}",
                        api.getId(),
                        e.getMessage());

            } else {

                result.setStatus("ERROR");

                logger.error(
                        "API connection error for ID {}: {}",
                        api.getId(),
                        e.getMessage());
            }

        } catch (Exception e) {

            result.setResponseTime(
                    System.currentTimeMillis() - startTime);

            result.setResponseCode(null);
            result.setStatus("ERROR");

            logger.error(
                    "Monitoring request failed for API ID {}: {}",
                    api.getId(),
                    e.getMessage());
        }

        String currentStatus = result.getStatus();

        api.setStatus(currentStatus);

        apiRepository.save(api);

        generateAutomaticAlerts(
                api,
                previousStatus,
                currentStatus);

        return resultRepository.save(result);
    }

    // Identify internal MonitorX Schema Demo API
    private boolean isInternalSchemaDemo(MonitoredApi api) {

        if (api.getUrl() == null) {
            return false;
        }

        try {

            URI uri = URI.create(api.getUrl());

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
            return false;
        }
    }

    // Get monitoring history for current user's API
    @Transactional(readOnly = true)
    public List<MonitoringResult> getHistoryForCurrentUser(Long apiId) {

        MonitoredApi api =
                monitoredApiService.getApiByIdForCurrentUser(apiId);

        if (api == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "API not found.");
        }

        return resultRepository.findByMonitoredApiId(api.getId());
    }

    // Internal history lookup
    @Transactional(readOnly = true)
    public List<MonitoringResult> getHistory(Long apiId) {

        return resultRepository.findByMonitoredApiId(apiId);
    }

    // Generate automatic alerts on status transitions
    private void generateAutomaticAlerts(
            MonitoredApi api,
            String previousStatus,
            String currentStatus) {

        Long apiId = api.getId();

        if ("DOWN".equals(currentStatus)
                && !"DOWN".equals(previousStatus)) {

            alertService.createAlert(
                    apiId,
                    "API_DOWN",
                    "CRITICAL",
                    "API " + api.getName()
                            + " is DOWN. Please investigate immediately.");

        } else if ("TIMEOUT".equals(currentStatus)
                && !"TIMEOUT".equals(previousStatus)) {

            alertService.createAlert(
                    apiId,
                    "API_TIMEOUT",
                    "HIGH",
                    "API " + api.getName()
                            + " is responding slowly or timed out.");

        } else if ("ERROR".equals(currentStatus)
                && !"ERROR".equals(previousStatus)) {

            alertService.createAlert(
                    apiId,
                    "API_ERROR",
                    "HIGH",
                    "API " + api.getName()
                            + " encountered a connection or monitoring error.");

        } else if ("UP".equals(currentStatus)
                && ("DOWN".equals(previousStatus)
                || "TIMEOUT".equals(previousStatus)
                || "ERROR".equals(previousStatus))) {

            alertService.resolveFailureAlertsForApi(apiId);

            alertService.createAlert(
                    apiId,
                    "API_RECOVERED",
                    "LOW",
                    "API " + api.getName()
                            + " has recovered and is now UP.");
        }
    }

    // Detect timeout exceptions
    private boolean isTimeout(Throwable exception) {

        Throwable cause = exception;

        while (cause != null) {

            if (cause instanceof SocketTimeoutException
                    || cause instanceof HttpTimeoutException) {
                return true;
            }

            String className =
                    cause.getClass().getSimpleName();

            if (className.contains("TimeoutException")
                    || className.contains("Timeout")) {
                return true;
            }

            cause = cause.getCause();
        }

        return false;
    }
}