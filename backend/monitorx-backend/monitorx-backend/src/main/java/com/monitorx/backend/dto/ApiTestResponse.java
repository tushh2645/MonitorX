package com.monitorx.backend.dto;

import java.util.List;
import java.util.Map;

public class ApiTestResponse {

    private int statusCode;
    private String statusText;
    private long responseTimeMs;
    private Map<String, List<String>> headers;
    private String body;

    public ApiTestResponse() {
    }

    public ApiTestResponse(
            int statusCode,
            String statusText,
            long responseTimeMs,
            Map<String, List<String>> headers,
            String body) {

        this.statusCode = statusCode;
        this.statusText = statusText;
        this.responseTimeMs = responseTimeMs;
        this.headers = headers;
        this.body = body;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    public String getStatusText() {
        return statusText;
    }

    public void setStatusText(String statusText) {
        this.statusText = statusText;
    }

    public long getResponseTimeMs() {
        return responseTimeMs;
    }

    public void setResponseTimeMs(long responseTimeMs) {
        this.responseTimeMs = responseTimeMs;
    }

    public Map<String, List<String>> getHeaders() {
        return headers;
    }

    public void setHeaders(Map<String, List<String>> headers) {
        this.headers = headers;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }
}