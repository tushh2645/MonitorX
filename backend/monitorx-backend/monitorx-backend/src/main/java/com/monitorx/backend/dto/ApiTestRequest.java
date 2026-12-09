package com.monitorx.backend.dto;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ApiTestRequest {

    @NotBlank(message = "API URL is required")
    @Size(max = 2000, message = "URL cannot exceed 2000 characters")
    private String url;

    @NotBlank(message = "HTTP method is required")
    @Pattern(
        regexp = "(?i)GET|POST|PUT|PATCH|DELETE",
        message = "Invalid HTTP method"
    )
    private String method;

    @Size(max = 50, message = "Maximum 50 headers are allowed")
    private Map<String, String> headers;

    @Size(max = 50, message = "Maximum 50 query parameters are allowed")
    private Map<String, String> queryParams;

    private String body;

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public void setHeaders(Map<String, String> headers) {
        this.headers = headers;
    }

    public Map<String, String> getQueryParams() {
        return queryParams;
    }

    public void setQueryParams(Map<String, String> queryParams) {
        this.queryParams = queryParams;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }
}