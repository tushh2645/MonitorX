package com.monitorx.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.monitorx.backend.entity.MonitoredApi;

public interface MonitoredApiRepository
        extends JpaRepository<MonitoredApi, Long> {

    // Count active APIs by status
    long countByStatus(String status);

    // Get active APIs belonging to a particular user
    List<MonitoredApi> findAllByOwnerId(Long userId);

    // Get active API by ID and owner
    Optional<MonitoredApi> findByIdAndOwnerId(Long id, Long userId);

    // Count active APIs belonging to a user
    long countByOwnerId(Long userId);

    // Count active APIs by user and status
    long countByOwnerIdAndStatus(Long userId, String status);

    // Fetch active APIs along with their owners
    @Query("SELECT api FROM MonitoredApi api LEFT JOIN FETCH api.owner")
    List<MonitoredApi> findAllWithOwner();

}