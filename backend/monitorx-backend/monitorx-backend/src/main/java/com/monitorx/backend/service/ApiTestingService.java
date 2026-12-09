package com.monitorx.backend.service;

import java.io.InputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.monitorx.backend.dto.ApiTestRequest;
import com.monitorx.backend.dto.ApiTestResponse;
import com.monitorx.backend.security.SafeDnsResolver;

import org.apache.hc.client5.http.ConnectTimeoutException;
import org.apache.hc.client5.http.classic.methods.HttpUriRequestBase;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;

import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.core5.util.Timeout;

@Service
public class ApiTestingService {

    private static final int MAX_RESPONSE_SIZE = 1024 * 1024;
    private static final int MAX_REQUEST_BODY_SIZE = 1024 * 1024;

    private static final Set<String> ALLOWED_METHODS = Set.of(
            "GET", "POST", "PUT", "PATCH", "DELETE"
    );

    private static final Set<String> BLOCKED_HEADERS = Set.of(
            "host",
            "content-length",
            "connection",
            "transfer-encoding",
            "upgrade",
            "expect",
            "proxy-authorization",
            "proxy-connection"
    );

    private static final Pattern HEADER_NAME_PATTERN =
            Pattern.compile("^[!#$%&'*+.^_`|~0-9a-zA-Z-]+$");

    private final MonitoredApiService monitoredApiService;
    private final CloseableHttpClient httpClient;
    private final RequestConfig requestConfig;

    public ApiTestingService(
            MonitoredApiService monitoredApiService,
            SafeDnsResolver safeDnsResolver) {

        this.monitoredApiService = monitoredApiService;

        ConnectionConfig connectionConfig =
                ConnectionConfig.custom()
                        .setConnectTimeout(Timeout.ofSeconds(5))
                        .build();

        PoolingHttpClientConnectionManager connectionManager =
                PoolingHttpClientConnectionManagerBuilder.create()
                        .setDnsResolver(safeDnsResolver)
                        .setDefaultConnectionConfig(connectionConfig)
                        .build();

        this.requestConfig = RequestConfig.custom()
                .setResponseTimeout(Timeout.ofSeconds(15))
                .build();

        this.httpClient = HttpClients.custom()
                .setConnectionManager(connectionManager)
                .setDefaultRequestConfig(requestConfig)
                .disableRedirectHandling()
                .build();
    }

    public ApiTestResponse executeRequest(ApiTestRequest request)
            throws Exception {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Request cannot be null.");
        }

        monitoredApiService.validateApiUrl(request.getUrl());

        URI uri = buildUri(
                request.getUrl(),
                request.getQueryParams()
        );

        String method = request.getMethod();

        if (method == null || method.isBlank()) {
            throw new IllegalArgumentException(
                    "HTTP method is required.");
        }

        method = method.toUpperCase(Locale.ROOT);

        if (!ALLOWED_METHODS.contains(method)) {
            throw new IllegalArgumentException(
                    "Unsupported HTTP method.");
        }

        String body = request.getBody();

        if (body != null &&
                body.getBytes(StandardCharsets.UTF_8).length
                        > MAX_REQUEST_BODY_SIZE) {

            throw new IllegalArgumentException(
                    "Request body cannot exceed 1 MB.");
        }

        HttpUriRequestBase httpRequest =
                new HttpUriRequestBase(method, uri);

        httpRequest.setConfig(requestConfig);

        // Validate request headers
        if (request.getHeaders() != null) {

            for (Map.Entry<String, String> header :
                    request.getHeaders().entrySet()) {

                String name = header.getKey();
                String value = header.getValue();

                if (name == null || value == null
                        || name.isBlank()
                        || name.length() > 200
                        || value.length() > 8000
                        || !HEADER_NAME_PATTERN.matcher(name).matches()
                        || value.contains("\r")
                        || value.contains("\n")) {

                    throw new IllegalArgumentException(
                            "Invalid request header.");
                }

                if (BLOCKED_HEADERS.contains(
                        name.toLowerCase(Locale.ROOT))) {

                    throw new IllegalArgumentException(
                            "This HTTP header is not allowed: " + name);
                }

                httpRequest.addHeader(name, value);
            }
        }

        // Configure request body
        if (body != null && !body.isEmpty()) {

            httpRequest.setEntity(
                    new StringEntity(
                            body,
                            StandardCharsets.UTF_8
                    )
            );
        }

        long startTime = System.nanoTime();

        try {

            return httpClient.execute(
                    httpRequest,
                    response -> {

                        long responseTime =
                                getElapsedTime(startTime);

                        // Collect response headers
                        Map<String, List<String>> responseHeaders =
                                new LinkedHashMap<>();

                        for (Header header : response.getHeaders()) {

                            responseHeaders
                                    .computeIfAbsent(
                                            header.getName(),
                                            key -> new ArrayList<>()
                                    )
                                    .add(header.getValue());
                        }

                        // Read response safely with 1 MB limit
                        String responseBody = "";

                        HttpEntity entity = response.getEntity();

                        if (entity != null) {

                            try (InputStream inputStream =
                                         entity.getContent()) {

                                byte[] responseBytes =
                                        inputStream.readNBytes(
                                                MAX_RESPONSE_SIZE + 1
                                        );

                                if (responseBytes.length
                                        > MAX_RESPONSE_SIZE) {

                                    responseBody = new String(
                                            responseBytes,
                                            0,
                                            MAX_RESPONSE_SIZE,
                                            StandardCharsets.UTF_8
                                    ) + "\n[Response truncated: 1 MB limit]";

                                } else {

                                    responseBody = new String(
                                            responseBytes,
                                            StandardCharsets.UTF_8
                                    );
                                }
                            }
                        }

                        return new ApiTestResponse(
                                response.getCode(),
                                "HTTP " + response.getCode(),
                                responseTime,
                                responseHeaders,
                                responseBody
                        );
                    }
            );

        } catch (IOException exception) {

            if (isTimeout(exception)) {

                return new ApiTestResponse(
                        0,
                        "TIMEOUT",
                        getElapsedTime(startTime),
                        Map.of(),
                        "API request timed out. "
                                + "Please check the API URL or network connectivity."
                );
            }

            throw exception;
        }
    }

    private boolean isTimeout(Throwable exception) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof SocketTimeoutException
                    || current instanceof ConnectTimeoutException) {

                return true;
            }

            current = current.getCause();
        }

        return false;
    }

    private long getElapsedTime(long startTime) {

        return Duration.ofNanos(
                System.nanoTime() - startTime
        ).toMillis();
    }

    private URI buildUri(
            String url,
            Map<String, String> queryParams) {

        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException(
                    "URL is required.");
        }

        if (queryParams == null || queryParams.isEmpty()) {
            return URI.create(url);
        }

        StringBuilder result = new StringBuilder(url);

        String separator = url.contains("?") ? "&" : "?";

        for (Map.Entry<String, String> entry :
                queryParams.entrySet()) {

            if (entry.getKey() == null || entry.getValue() == null) {

                throw new IllegalArgumentException(
                        "Query parameter key and value cannot be null.");
            }

            result.append(separator);

            result.append(URLEncoder.encode(
                    entry.getKey(),
                    StandardCharsets.UTF_8
            ));

            result.append("=");

            result.append(URLEncoder.encode(
                    entry.getValue(),
                    StandardCharsets.UTF_8
            ));

            separator = "&";
        }

        return URI.create(result.toString());
    }
}