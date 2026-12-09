package com.monitorx.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.monitorx.backend.entity.ConsumerApiDependency;

public interface ConsumerApiDependencyRepository
        extends JpaRepository<ConsumerApiDependency, Long> {

    // Existing queries - internal impact analysis
    List<ConsumerApiDependency> findByMonitoredApiId(Long monitoredApiId);

    List<ConsumerApiDependency> findByConsumerApplicationId(
            Long consumerApplicationId);

    // User-wise dependency queries
    List<ConsumerApiDependency> findAllByOwnerId(Long userId);

    Optional<ConsumerApiDependency> findByIdAndOwnerId(
            Long id, Long userId);

    List<ConsumerApiDependency> findByMonitoredApiIdAndOwnerId(
            Long monitoredApiId, Long userId);

    List<ConsumerApiDependency> findByConsumerApplicationIdAndOwnerId(
            Long consumerApplicationId, Long userId);

    long countByOwnerId(Long userId);
}