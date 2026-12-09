package com.monitorx.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.monitorx.backend.entity.ScoreHistory;

public interface ScoreHistoryRepository extends JpaRepository<ScoreHistory, Long> {

    // Existing global queries
    List<ScoreHistory> findTop20ByOrderByCapturedAtDesc();

    List<ScoreHistory> findTop20ByOwnerIdOrderByCapturedAtDesc(Long userId);

    List<ScoreHistory> findAllByOwnerId(Long userId);

    // Overall dashboard history (no API association)
    List<ScoreHistory> findTop20ByOwnerIdAndMonitoredApiIsNullOrderByCapturedAtDesc(
            Long userId
    );

    // Individual API history
    List<ScoreHistory> findTop20ByOwnerIdAndMonitoredApiIdOrderByCapturedAtDesc(
            Long userId,
            Long apiId
    );
}