package com.monitorx.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class MonitoredApiRequest {

    @NotBlank(message = "API name is required")
    @Size(max = 255, message = "API name cannot exceed 255 characters")
    private String name;

    @NotBlank(message = "API URL is required")
    @Size(max = 1000, message = "API URL cannot exceed 1000 characters")
    private String url;

    @NotBlank(message = "HTTP method is required")
    @Pattern(
        regexp = "(?i)GET|POST|PUT|PATCH|DELETE",
        message = "Invalid HTTP method"
    )
    private String method;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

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
}