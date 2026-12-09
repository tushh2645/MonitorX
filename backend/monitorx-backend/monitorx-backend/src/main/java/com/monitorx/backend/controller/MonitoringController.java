package com.monitorx.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.monitorx.backend.entity.MonitoringResult;
import com.monitorx.backend.service.MonitoringService;

import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/monitoring")
public class MonitoringController {

    private final MonitoringService monitoringService;

    public MonitoringController(MonitoringService monitoringService) {
        this.monitoringService = monitoringService;
    }

    @PostMapping("/check/{apiId}")
    public MonitoringResult checkApi(
            @PathVariable @Positive Long apiId) {

        return monitoringService.checkApiForCurrentUser(apiId);
    }

    @GetMapping("/history/{apiId}")
    public List<MonitoringResult> getHistory(
            @PathVariable @Positive Long apiId) {

        return monitoringService.getHistoryForCurrentUser(apiId);
    }
}