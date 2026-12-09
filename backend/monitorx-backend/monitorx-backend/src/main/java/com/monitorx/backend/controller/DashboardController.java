package com.monitorx.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.monitorx.backend.dto.DashboardStats;
import com.monitorx.backend.entity.MonitoringResult;
import com.monitorx.backend.service.DashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    // ==========================================
    // OVERALL DASHBOARD
    // ==========================================

    @GetMapping("/stats")
    public DashboardStats getDashboardStats() {
        return dashboardService.getDashboardStats();
    }

    @GetMapping("/recent-failures")
    public List<MonitoringResult> getRecentFailures() {
        return dashboardService.getRecentFailures();
    }

    // ==========================================
    // INDIVIDUAL API DASHBOARD
    // ==========================================

    @GetMapping("/stats/{apiId}")
    public DashboardStats getApiDashboardStats(
            @PathVariable Long apiId) {

        return dashboardService.getApiDashboardStats(apiId);
    }

    @GetMapping("/recent-failures/{apiId}")
    public List<MonitoringResult> getApiRecentFailures(
            @PathVariable Long apiId) {

        return dashboardService.getApiRecentFailures(apiId);
    }
}