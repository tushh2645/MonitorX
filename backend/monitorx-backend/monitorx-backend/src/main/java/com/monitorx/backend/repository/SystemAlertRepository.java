package com.monitorx.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.monitorx.backend.entity.SystemAlert;

public interface SystemAlertRepository extends JpaRepository<SystemAlert, Long> {

    // Existing queries - internal use
    List<SystemAlert> findAllByOrderByCreatedAtDesc();

    List<SystemAlert> findByStatusOrderByCreatedAtDesc(String status);

    boolean existsByMonitoredApiIdAndAlertTypeAndStatus(
            Long monitoredApiId,
            String alertType,
            String status
    );

    List<SystemAlert> findByMonitoredApiIdAndOwnerIdAndAlertTypeAndStatusIn(
            Long monitoredApiId,
            Long ownerId,
            String alertType,
            List<String> statuses
    );

    List<SystemAlert> findByMonitoredApiIdAndOwnerIdAndAlertTypeInAndStatusIn(
            Long monitoredApiId,
            Long ownerId,
            List<String> alertTypes,
            List<String> statuses
    );

    // User-wise queries
    List<SystemAlert> findAllByOwnerIdOrderByCreatedAtDesc(Long userId);

    List<SystemAlert> findByOwnerIdAndStatusOrderByCreatedAtDesc(
            Long userId,
            String status
    );

    Optional<SystemAlert> findByIdAndOwnerId(Long id, Long userId);

    boolean existsByMonitoredApiIdAndAlertTypeAndStatusAndOwnerId(
            Long monitoredApiId,
            String alertType,
            String status,
            Long userId
    );

    // Prevent duplicate alerts in ACTIVE and ACKNOWLEDGED states
    boolean existsByMonitoredApiIdAndAlertTypeAndStatusInAndOwnerId(
            Long monitoredApiId,
            String alertType,
            List<String> statuses,
            Long userId
    );

    long countByOwnerId(Long userId);

    long countByOwnerIdAndStatus(Long userId, String status);
}