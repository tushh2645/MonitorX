package com.monitorx.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.monitorx.backend.entity.ApiSchemaChange;

public interface ApiSchemaChangeRepository
        extends JpaRepository<ApiSchemaChange, Long> {

    // Existing queries
    List<ApiSchemaChange> findByMonitoredApiIdOrderByDetectedAtDesc(
            Long monitoredApiId);

    long countByMonitoredApiId(Long monitoredApiId);

    long countByMonitoredApiIdAndBreakingChangeTrue(
            Long monitoredApiId);

    // User-wise queries
    List<ApiSchemaChange> findByMonitoredApiIdAndOwnerIdOrderByDetectedAtDesc(
            Long monitoredApiId, Long userId);

    long countByMonitoredApiIdAndOwnerId(
            Long monitoredApiId, Long userId);

    long countByMonitoredApiIdAndBreakingChangeTrueAndOwnerId(
            Long monitoredApiId, Long userId);

    List<ApiSchemaChange> findAllByOwnerId(Long userId);

    // Latest comparison changes
    List<ApiSchemaChange>
    findByMonitoredApiIdAndOwnerIdAndComparisonIdOrderByDetectedAtDesc(
            Long monitoredApiId,
            Long userId,
            String comparisonId
    );

    // Duplicate detection
    boolean existsByMonitoredApiIdAndOwnerIdAndFieldPathAndChangeTypeAndOldTypeAndNewType(
            Long apiId,
            Long ownerId,
            String fieldPath,
            String changeType,
            String oldType,
            String newType
    );

    boolean existsByMonitoredApiIdAndOwnerIdAndComparisonIdAndFieldPathAndChangeTypeAndOldTypeAndNewType(
            Long apiId,
            Long ownerId,
            String comparisonId,
            String fieldPath,
            String changeType,
            String oldType,
            String newType
    );
}