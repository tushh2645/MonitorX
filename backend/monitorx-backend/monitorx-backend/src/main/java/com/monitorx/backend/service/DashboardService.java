package com.monitorx.backend.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.monitorx.backend.dto.DashboardStats;
import com.monitorx.backend.entity.MonitoringResult;
import com.monitorx.backend.repository.MonitoredApiRepository;
import com.monitorx.backend.repository.MonitoringResultRepository;

@Service
public class DashboardService {

    private final MonitoredApiRepository apiRepository;
    private final MonitoringResultRepository resultRepository;
    private final CurrentUserService currentUserService;

    public DashboardService(
            MonitoredApiRepository apiRepository,
            MonitoringResultRepository resultRepository,
            CurrentUserService currentUserService) {

        this.apiRepository = apiRepository;
        this.resultRepository = resultRepository;
        this.currentUserService = currentUserService;
    }

    // ==========================================
    // OVERALL DASHBOARD
    // ==========================================

    public DashboardStats getDashboardStats() {

        Long userId = getValidatedUserId();

        long totalApis = apiRepository.countByOwnerId(userId);

        long activeApis =
                apiRepository.countByOwnerIdAndStatus(userId, "UP");

        long downApis =
                apiRepository.countByOwnerIdAndStatus(userId, "DOWN");

        long timeoutCount =
                apiRepository.countByOwnerIdAndStatus(userId, "TIMEOUT");

        long errorCount =
                apiRepository.countByOwnerIdAndStatus(userId, "ERROR");

        long totalChecks = resultRepository.countByUserId(userId);

        Double averageResponseTime =
                resultRepository.findAverageResponseTimeByUserId(userId);

        if (averageResponseTime == null) {
            averageResponseTime = 0.0;
        }

        return new DashboardStats(
                totalApis,
                activeApis,
                downApis,
                timeoutCount,
                errorCount,
                totalChecks,
                averageResponseTime
        );
    }

    // ==========================================
    // OVERALL RECENT CURRENT FAILURES
    // ==========================================

    public List<MonitoringResult> getRecentFailures() {

        Long userId = getValidatedUserId();

        return resultRepository.findCurrentFailuresByUserId(
                userId,
                List.of("DOWN", "TIMEOUT", "ERROR"),
                PageRequest.of(0, 10)
        );
    }

    // ==========================================
    // INDIVIDUAL API DASHBOARD STATS
    // ==========================================

    @Transactional(readOnly = true)
    public DashboardStats getApiDashboardStats(Long apiId) {

        Long userId = getValidatedUserId();

        var api = apiRepository.findByIdAndOwnerId(apiId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "API not found or access denied."
                        )
                );

        List<MonitoringResult> results =
                resultRepository.findByMonitoredApiId(api.getId());

        long activeApis = "UP".equalsIgnoreCase(api.getStatus()) ? 1 : 0;

        long downApis = "DOWN".equalsIgnoreCase(api.getStatus()) ? 1 : 0;

        long timeoutCount =
                "TIMEOUT".equalsIgnoreCase(api.getStatus()) ? 1 : 0;

        long errorCount =
                "ERROR".equalsIgnoreCase(api.getStatus()) ? 1 : 0;

        long totalChecks = results.size();

        Double averageResponseTime = results.stream()
                .filter(result -> result.getResponseTime() != null)
                .mapToLong(MonitoringResult::getResponseTime)
                .average()
                .orElse(0.0);

        return new DashboardStats(
                1,
                activeApis,
                downApis,
                timeoutCount,
                errorCount,
                totalChecks,
                averageResponseTime
        );
    }

    // ==========================================
    // INDIVIDUAL API RECENT FAILURES
    // ==========================================

    @Transactional(readOnly = true)
    public List<MonitoringResult> getApiRecentFailures(Long apiId) {

        Long userId = getValidatedUserId();

        var api = apiRepository.findByIdAndOwnerId(apiId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "API not found or access denied."
                        )
                );

        return resultRepository.findByMonitoredApiId(api.getId())
                .stream()
                .filter(result ->
                        List.of("DOWN", "TIMEOUT", "ERROR")
                                .contains(result.getStatus())
                )
                .sorted(
                        Comparator.comparing(
                                MonitoringResult::getCheckedAt,
                                Comparator.nullsLast(
                                        Comparator.reverseOrder()
                                )
                        )
                )
                .limit(10)
                .toList();
    }

    // ==========================================
    // AUTHENTICATED USER VALIDATION
    // ==========================================

    private Long getValidatedUserId() {

        Long userId = currentUserService.getCurrentUserId();

        if (userId == null || userId <= 0) {
            throw new IllegalStateException(
                    "Authenticated user not found."
            );
        }

        return userId;
    }
}