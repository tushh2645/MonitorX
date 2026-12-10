package com.monitorx.backend.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.monitorx.backend.entity.MonitoringResult;

public interface MonitoringResultRepository
        extends JpaRepository<MonitoringResult, Long> {

    // Existing queries - internal use
    List<MonitoringResult> findByMonitoredApiId(Long monitoredApiId);

    long countByStatus(String status);

    @Query("SELECT AVG(m.responseTime) FROM MonitoringResult m")
    Double findAverageResponseTime();

    List<MonitoringResult> findTop10ByStatusInOrderByCheckedAtDesc(
            List<String> statuses
    );

    // User-wise total monitoring checks
    @Query("""
            SELECT COUNT(m)
            FROM MonitoringResult m
            WHERE m.monitoredApiId IN (
                SELECT a.id
                FROM MonitoredApi a
                WHERE a.owner.id = :userId
            )
            """)
    long countByUserId(@Param("userId") Long userId);

    // User-wise average response time
    @Query("""
            SELECT AVG(m.responseTime)
            FROM MonitoringResult m
            WHERE m.monitoredApiId IN (
                SELECT a.id
                FROM MonitoredApi a
                WHERE a.owner.id = :userId
            )
            """)
    Double findAverageResponseTimeByUserId(
            @Param("userId") Long userId
    );

    // User-wise historical failures
    @Query("""
            SELECT m
            FROM MonitoringResult m
            WHERE m.monitoredApiId IN (
                SELECT a.id
                FROM MonitoredApi a
                WHERE a.owner.id = :userId
            )
            AND m.status IN :statuses
            ORDER BY m.checkedAt DESC
            """)
    List<MonitoringResult> findRecentFailuresByUserId(
            @Param("userId") Long userId,
            @Param("statuses") List<String> statuses,
            Pageable pageable
    );

    // User-wise current API failures only
    @Query("""
            SELECT m
            FROM MonitoringResult m
            WHERE m.monitoredApiId IN (
                SELECT a.id
                FROM MonitoredApi a
                WHERE a.owner.id = :userId
                AND a.status IN :statuses
            )
            AND m.status IN :statuses
            ORDER BY m.checkedAt DESC
            """)
    List<MonitoringResult> findCurrentFailuresByUserId(
            @Param("userId") Long userId,
            @Param("statuses") List<String> statuses,
            Pageable pageable
    );
}