package com.monitorx.backend.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import com.monitorx.backend.entity.ApiSchemaChange;
import com.monitorx.backend.entity.AppUser;
import com.monitorx.backend.entity.ConsumerApiDependency;
import com.monitorx.backend.entity.ImpactAnalysis;

import com.monitorx.backend.repository.ApiSchemaChangeRepository;
import com.monitorx.backend.repository.AppUserRepository;
import com.monitorx.backend.repository.ConsumerApiDependencyRepository;
import com.monitorx.backend.repository.ImpactAnalysisRepository;
import com.monitorx.backend.repository.MonitoredApiRepository;

@Service
public class ImpactAnalysisService {

    private final ApiSchemaChangeRepository changeRepository;
    private final ConsumerApiDependencyRepository dependencyRepository;
    private final ImpactAnalysisRepository impactRepository;
    private final MonitoredApiRepository apiRepository;
    private final AppUserRepository userRepository;
    private final CurrentUserService currentUserService;
    private final ObjectMapper objectMapper;

    public ImpactAnalysisService(
            ApiSchemaChangeRepository changeRepository,
            ConsumerApiDependencyRepository dependencyRepository,
            ImpactAnalysisRepository impactRepository,
            MonitoredApiRepository apiRepository,
            AppUserRepository userRepository,
            CurrentUserService currentUserService,
            ObjectMapper objectMapper) {

        this.changeRepository = changeRepository;
        this.dependencyRepository = dependencyRepository;
        this.impactRepository = impactRepository;
        this.apiRepository = apiRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
        this.objectMapper = objectMapper;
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

        // Get all schema changes for current user
        List<ApiSchemaChange> allChanges =
                changeRepository.findByMonitoredApiIdAndOwnerIdOrderByDetectedAtDesc(
                        apiId, userId);

        // Get current user's previous impact analysis
        List<ImpactAnalysis> existingRecords =
                impactRepository.findByMonitoredApiIdAndOwnerId(
                        apiId, userId);

        // Clear previous impact analysis
        impactRepository.deleteAll(existingRecords);

        // No schema changes: complete analysis successfully with zero impacts
        if (allChanges.isEmpty()) {

            System.out.println(
                    "Impact Analysis completed for API ID: " + apiId
                    + ". No schema changes found. Impact records: 0");

            return List.of();
        }

        // Identify latest comparison ID
        String latestComparisonId =
                allChanges.get(0).getComparisonId();

        if (latestComparisonId == null
                || latestComparisonId.isBlank()) {

            throw new IllegalStateException(
                    "Latest schema changes do not have a Comparison ID. "
                    + "Please capture the schema again.");
        }

        // Get only changes belonging to latest comparison
        List<ApiSchemaChange> latestChanges =
                allChanges.stream()
                        .filter(change ->
                                latestComparisonId.equals(
                                        change.getComparisonId()))
                        .collect(Collectors.toList());

        if (latestChanges.isEmpty()) {
            throw new IllegalStateException(
                    "No changes found in the latest comparison.");
        }

        // Get only current user's dependencies
        List<ConsumerApiDependency> dependencies =
                dependencyRepository.findByMonitoredApiIdAndOwnerId(
                        apiId, userId);

        // Analyze only latest comparison changes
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
                } else {
                    analysis.setImpactStatus("NOT_IMPACTED");
                }

                impactRepository.save(analysis);
            }
        }

        // Log latest comparison information
        System.out.println(
                "Impact Analysis completed for API ID: " + apiId
                + ", Comparison ID: " + latestComparisonId
                + ", Schema Changes Analyzed: " + latestChanges.size()
        );

        // Return only current user's latest analysis
        return impactRepository.findByMonitoredApiIdAndOwnerId(
                apiId, userId);
    }
}