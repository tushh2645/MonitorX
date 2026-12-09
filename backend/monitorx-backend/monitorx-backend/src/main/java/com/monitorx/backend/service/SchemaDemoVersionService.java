package com.monitorx.backend.service;

import java.util.Map;

import org.springframework.stereotype.Service;

@Service
public class SchemaDemoVersionService {

    private volatile int currentVersion = 2;

    public int getCurrentVersion() {
        return currentVersion;
    }

    public void setCurrentVersion(int version) {

        if (version != 1 && version != 2) {
            throw new IllegalArgumentException(
                    "Only schema versions 1 and 2 are supported.");
        }

        this.currentVersion = version;
    }

    public Map<String, Object> getCurrentSchema() {

        if (currentVersion == 1) {
            return Map.of(
                    "id", 1,
                    "title", "MonitorX",
                    "body", "API Monitoring",
                    "userId", 10
            );
        }

        return Map.of(
                "id", "1",
                "title", "MonitorX",
                "description", "API Monitoring Platform",
                "userId", 10,
                "active", true
        );
    }
}