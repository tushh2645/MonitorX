package com.monitorx.backend.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.monitorx.backend.service.SchemaDemoVersionService;

@RestController
@RequestMapping("/api/demo/schema")
public class SchemaDemoController {

    private final SchemaDemoVersionService versionService;

    public SchemaDemoController(
            SchemaDemoVersionService versionService) {
        this.versionService = versionService;
    }

    @GetMapping("/v1")
    public Map<String, Object> getVersionOne() {
        return Map.of(
                "id", 1,
                "title", "MonitorX",
                "body", "API Monitoring",
                "userId", 10
        );
    }

    @GetMapping("/v2")
    public Map<String, Object> getVersionTwo() {
        return Map.of(
                "id", "1",
                "title", "MonitorX",
                "description", "API Monitoring Platform",
                "userId", 10,
                "active", true
        );
    }

    @GetMapping("/current")
    public Map<String, Object> getCurrentSchema() {
        return versionService.getCurrentSchema();
    }

    @PostMapping("/switch/{version}")
    public Map<String, Object> switchVersion(
            @PathVariable int version) {

        versionService.setCurrentVersion(version);

        return Map.of(
                "message", "Schema version switched successfully.",
                "currentVersion", version
        );
    }
}