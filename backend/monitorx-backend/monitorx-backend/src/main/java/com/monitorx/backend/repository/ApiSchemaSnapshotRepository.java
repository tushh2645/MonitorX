package com.monitorx.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.monitorx.backend.entity.ApiSchemaSnapshot;

public interface ApiSchemaSnapshotRepository
        extends JpaRepository<ApiSchemaSnapshot, Long> {

    // Existing queries
    List<ApiSchemaSnapshot> findByMonitoredApiIdOrderByCapturedAtDesc(
            Long monitoredApiId);

    Optional<ApiSchemaSnapshot> findTopByMonitoredApiIdOrderByCapturedAtDesc(
            Long monitoredApiId);

    // User-wise queries
    List<ApiSchemaSnapshot> findByMonitoredApiIdAndOwnerIdOrderByCapturedAtDesc(
            Long monitoredApiId, Long userId);

    Optional<ApiSchemaSnapshot> findTopByMonitoredApiIdAndOwnerIdOrderByCapturedAtDesc(
            Long monitoredApiId, Long userId);

    List<ApiSchemaSnapshot> findAllByOwnerId(Long userId);
}