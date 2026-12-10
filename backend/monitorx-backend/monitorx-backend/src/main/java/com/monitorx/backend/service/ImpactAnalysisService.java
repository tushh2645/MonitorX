package com.monitorx.backend.service;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import com.monitorx.backend.entity.ApiSchemaChange;
import com.monitorx.backend.entity.ApiSchemaSnapshot;
import com.monitorx.backend.entity.AppUser;
import com.monitorx.backend.entity.ConsumerApiDependency;
import com.monitorx.backend.entity.ImpactAnalysis;

import com.monitorx.backend.repository.ApiSchemaChangeRepository;
import com.monitorx.backend.repository.ApiSchemaSnapshotRepository;
import com.monitorx.backend.repository.AppUserRepository;
import com.monitorx.backend.repository.ConsumerApiDependencyRepository;
import com.monitorx.backend.repository.ImpactAnalysisRepository;
import com.monitorx.backend.repository.MonitoredApiRepository;

import org.springframework.transaction.annotation.Transactional;

@Service
public class ImpactAnalysisService {

    private final ApiSchemaChangeRepository changeRepository;
    private final ApiSchemaSnapshotRepository snapshotRepository;
    private final ConsumerApiDependencyRepository dependencyRepository;
    private final ImpactAnalysisRepository impactRepository;
    private final MonitoredApiRepository apiRepository;
    private final AppUserRepository userRepository;
    private final CurrentUserService currentUserService;
    private final ObjectMapper objectMapper;
    private final SystemAlertService alertService;

    public ImpactAnalysisService(
            ApiSchemaChangeRepository changeRepository,
            ApiSchemaSnapshotRepository snapshotRepository,
            ConsumerApiDependencyRepository dependencyRepository,
            ImpactAnalysisRepository impactRepository,
            MonitoredApiRepository apiRepository,
            AppUserRepository userRepository,
            CurrentUserService currentUserService,
            ObjectMapper objectMapper,
            SystemAlertService alertService) {

        this.changeRepository = changeRepository;
        this.snapshotRepository = snapshotRepository;
        this.dependencyRepository = dependencyRepository;
        this.impactRepository = impactRepository;
        this.apiRepository = apiRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
        this.objectMapper = objectMapper;
        this.alertService = alertService;
    }

    @Transactional
    public List<ImpactAnalysis> analyzeImpact(Long apiId) {

        if (apiId == null || apiId <= 0) {
            throw new IllegalArgumentException("Invalid API ID.");
        }

        Long userId = currentUserService.getCurrentUserId();

        if (userId == null || userId <= 0) {
            throw new IllegalStateException(
                    "Authenticated user not found.");
        }

        // Verify API ownership
        apiRepository.findByIdAndOwnerId(apiId, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Monitored API not found or access denied."));

        // Get current user
        AppUser owner = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found."));

        // Get existing impact analysis records
        List<ImpactAnalysis> existingRecords =
                impactRepository.findByMonitoredApiIdAndOwnerId(
                        apiId, userId);

        // Clear previous impact analysis
        impactRepository.deleteAll(existingRecords);

        // Get latest schema snapshot
        ApiSchemaSnapshot latestSnapshot =
                snapshotRepository
                        .findTopByMonitoredApiIdAndOwnerIdOrderByCapturedAtDesc(
                                apiId, userId)
                        .orElse(null);

        // No snapshot available
        if (latestSnapshot == null) {

            alertService.resolveConsumerImpactAlerts(
                    apiId, userId);

            System.out.println(
                    "Impact Analysis completed. No schema snapshot found.");

            return List.of();
        }

        // Get latest comparison ID
        String latestComparisonId =
                latestSnapshot.getComparisonId();

        // First snapshot or no comparison available
        if (latestComparisonId == null
                || latestComparisonId.isBlank()) {

            alertService.resolveConsumerImpactAlerts(
                    apiId, userId);

            System.out.println(
                    "Impact Analysis completed. No schema changes found.");

            return List.of();
        }

        // Get only changes belonging to latest comparison
        List<ApiSchemaChange> latestChanges =
                changeRepository
                        .findByMonitoredApiIdAndOwnerIdAndComparisonIdOrderByDetectedAtDesc(
                                apiId,
                                userId,
                                latestComparisonId
                        );

        // Latest comparison contains no changes
        if (latestChanges.isEmpty()) {

            alertService.resolveConsumerImpactAlerts(
                    apiId, userId);

            System.out.println(
                    "Impact Analysis completed. Latest comparison has no changes.");

            return List.of();
        }

        // Get only current user's dependencies
        List<ConsumerApiDependency> dependencies =
                dependencyRepository.findByMonitoredApiIdAndOwnerId(
                        apiId, userId);

        Set<Long> impactedConsumerIds = new HashSet<>();

        String highestSeverity = null;

        int impactedChangeCount = 0;

        // Analyze latest comparison changes
        for (ConsumerApiDependency dependency : dependencies) {

            List<String> consumedFields;

            try {

                consumedFields = objectMapper.readValue(
                        dependency.getConsumedFields(),
                        new TypeReference<List<String>>() {}
                );

            } catch (Exception e) {

                throw new IllegalArgumentException(
                        "Invalid consumed fields configuration for dependency ID: "
                                + dependency.getId());
            }

            if (consumedFields == null
                    || consumedFields.stream().anyMatch(
                            field -> field == null || field.isBlank())) {

                throw new IllegalArgumentException(
                        "Invalid consumed fields configuration for dependency ID: "
                                + dependency.getId());
            }

            for (ApiSchemaChange change : latestChanges) {

                boolean fieldUsed =
                        consumedFields.contains(change.getFieldPath());

                boolean breakingChange =
                        change.isBreakingChange();

                ImpactAnalysis analysis = new ImpactAnalysis();

                analysis.setMonitoredApiId(apiId);

                analysis.setConsumerApplicationId(
                        dependency.getConsumerApplicationId());

                analysis.setSchemaChangeId(change.getId());

                analysis.setFieldPath(change.getFieldPath());

                analysis.setChangeType(change.getChangeType());

                analysis.setCriticality(dependency.getCriticality());

                analysis.setOwner(owner);

                if (fieldUsed && breakingChange) {

                    analysis.setImpactStatus("IMPACTED");

                    impactedConsumerIds.add(
                            dependency.getConsumerApplicationId());

                    impactedChangeCount++;

                    String severity =
                            getSeverityFromCriticality(
                                    dependency.getCriticality());

                    if (highestSeverity == null
                            || getSeverityPriority(severity)
                            > getSeverityPriority(highestSeverity)) {

                        highestSeverity = severity;
                    }

                } else {

                    analysis.setImpactStatus("NOT_IMPACTED");
                }

                impactRepository.save(analysis);
            }
        }

        // Generate one aggregate consumer impact alert
        if (!impactedConsumerIds.isEmpty()) {

            String message =
                    "High-risk consumer impact detected in API ID "
                    + apiId
                    + ". Impacted Consumer Applications: "
                    + impactedConsumerIds.size()
                    + ". Impacted Schema Changes: "
                    + impactedChangeCount
                    + ". Highest Risk Severity: "
                    + highestSeverity
                    + ". Comparison ID: "
                    + latestComparisonId
                    + ". Please review the affected consumers.";

            alertService.createAlert(
                    apiId,
                    "API_CONSUMER_IMPACT",
                    highestSeverity,
                    message
            );

            System.out.println(
                    "Consumer impact alert processed. API ID: "
                    + apiId
                    + ", Impacted Consumers: "
                    + impactedConsumerIds.size()
                    + ", Severity: "
                    + highestSeverity);

        } else {

            // Resolve previous alerts if no consumers are impacted
            alertService.resolveConsumerImpactAlerts(
                    apiId, userId);

            System.out.println(
                    "No impacted consumers found. "
                    + "Previous consumer impact alerts resolved.");
        }

        System.out.println(
                "Impact Analysis completed for API ID: " + apiId
                + ", Comparison ID: " + latestComparisonId
                + ", Schema Changes Analyzed: " + latestChanges.size()
        );

        return impactRepository.findByMonitoredApiIdAndOwnerId(
                apiId, userId);
    }

    // Convert consumer criticality into alert severity
    private String getSeverityFromCriticality(String criticality) {

        if (criticality == null) {
            return "LOW";
        }

        return switch (criticality.trim().toUpperCase(Locale.ROOT)) {

            case "HIGH" -> "CRITICAL";

            case "MEDIUM" -> "MEDIUM";

            case "LOW" -> "LOW";

            default -> "LOW";
        };
    }

    // Severity priority
    private int getSeverityPriority(String severity) {

        return switch (severity) {

            case "CRITICAL" -> 4;

            case "HIGH" -> 3;

            case "MEDIUM" -> 2;

            case "LOW" -> 1;

            default -> 0;
        };
    }
}