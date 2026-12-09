package com.monitorx.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.monitorx.backend.entity.ImpactAnalysis;

public interface ImpactAnalysisRepository
        extends JpaRepository<ImpactAnalysis, Long> {

    // Existing queries - internal analysis
    List<ImpactAnalysis> findByMonitoredApiId(Long monitoredApiId);

    List<ImpactAnalysis> findByConsumerApplicationId(Long consumerApplicationId);

    List<ImpactAnalysis> findByMonitoredApiIdAndConsumerApplicationId(
            Long monitoredApiId, Long consumerApplicationId);

    // User-wise queries
    List<ImpactAnalysis> findAllByOwnerId(Long userId);

    List<ImpactAnalysis> findByMonitoredApiIdAndOwnerId(
            Long monitoredApiId, Long userId);

    List<ImpactAnalysis> findByConsumerApplicationIdAndOwnerId(
            Long consumerApplicationId, Long userId);

    Optional<ImpactAnalysis> findByIdAndOwnerId(Long id, Long userId);

    long countByOwnerId(Long userId);
}