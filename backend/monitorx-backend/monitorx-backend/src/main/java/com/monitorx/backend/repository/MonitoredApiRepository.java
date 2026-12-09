package com.monitorx.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.monitorx.backend.entity.MonitoredApi;

public interface MonitoredApiRepository
        extends JpaRepository<MonitoredApi, Long> {

    // Existing method - scheduler and other services
    long countByStatus(String status);

    // Get APIs belonging to a particular user
    List<MonitoredApi> findAllByOwnerId(Long userId);

    // Get a particular API only if it belongs to that user
    Optional<MonitoredApi> findByIdAndOwnerId(Long id, Long userId);

    // Count APIs belonging to a particular user
    long countByOwnerId(Long userId);

    // Count APIs by user and status
    long countByOwnerIdAndStatus(Long userId, String status);

    // Fetch all APIs along with their owners
    @Query("SELECT api FROM MonitoredApi api LEFT JOIN FETCH api.owner")
    List<MonitoredApi> findAllWithOwner();
}