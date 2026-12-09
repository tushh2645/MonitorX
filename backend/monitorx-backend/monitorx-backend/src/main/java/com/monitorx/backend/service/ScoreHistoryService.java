package com.monitorx.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.monitorx.backend.entity.AppUser;
import com.monitorx.backend.entity.MonitoredApi;
import com.monitorx.backend.entity.ScoreHistory;
import com.monitorx.backend.repository.AppUserRepository;
import com.monitorx.backend.repository.MonitoredApiRepository;
import com.monitorx.backend.repository.ScoreHistoryRepository;

@Service
public class ScoreHistoryService {

    private final ScoreHistoryRepository scoreHistoryRepository;
    private final AppUserRepository appUserRepository;
    private final MonitoredApiRepository apiRepository;
    private final CurrentUserService currentUserService;

    public ScoreHistoryService(
            ScoreHistoryRepository scoreHistoryRepository,
            AppUserRepository appUserRepository,
            MonitoredApiRepository apiRepository,
            CurrentUserService currentUserService) {

        this.scoreHistoryRepository = scoreHistoryRepository;
        this.appUserRepository = appUserRepository;
        this.apiRepository = apiRepository;
        this.currentUserService = currentUserService;
    }

    // ==========================================
    // SAVE OVERALL SCORE
    // ==========================================

    @Transactional
    public ScoreHistory saveScore(Integer healthScore, Integer riskScore) {

        validateScores(healthScore, riskScore);

        Long userId = getValidatedUserId();

        AppUser owner = getOwner(userId);

        ScoreHistory history = new ScoreHistory();

        history.setHealthScore(healthScore);
        history.setRiskScore(riskScore);
        history.setOwner(owner);
        history.setMonitoredApi(null);

        return scoreHistoryRepository.save(history);
    }

    // ==========================================
    // SAVE INDIVIDUAL API SCORE
    // ==========================================

    @Transactional
    public ScoreHistory saveApiScore(
            Long apiId,
            Integer healthScore,
            Integer riskScore) {

        validateScores(healthScore, riskScore);

        Long userId = getValidatedUserId();

        AppUser owner = getOwner(userId);

        MonitoredApi api = apiRepository.findByIdAndOwnerId(apiId, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "API not found or access denied."));

        ScoreHistory history = new ScoreHistory();

        history.setHealthScore(healthScore);
        history.setRiskScore(riskScore);
        history.setOwner(owner);
        history.setMonitoredApi(api);

        return scoreHistoryRepository.save(history);
    }

    // ==========================================
    // GET OVERALL SCORE HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<ScoreHistory> getScoreHistory() {

        Long userId = getValidatedUserId();

        return scoreHistoryRepository
                .findTop20ByOwnerIdAndMonitoredApiIsNullOrderByCapturedAtDesc(
                        userId);
    }

    // ==========================================
    // GET INDIVIDUAL API SCORE HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<ScoreHistory> getApiScoreHistory(Long apiId) {

        Long userId = getValidatedUserId();

        apiRepository.findByIdAndOwnerId(apiId, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "API not found or access denied."));

        return scoreHistoryRepository
                .findTop20ByOwnerIdAndMonitoredApiIdOrderByCapturedAtDesc(
                        userId, apiId);
    }

    // ==========================================
    // VALIDATION
    // ==========================================

    private void validateScores(Integer healthScore, Integer riskScore) {

        if (healthScore == null || riskScore == null
                || healthScore < 0 || healthScore > 100
                || riskScore < 0 || riskScore > 100) {

            throw new IllegalArgumentException(
                    "Health and risk scores must be between 0 and 100.");
        }
    }

    private Long getValidatedUserId() {

        Long userId = currentUserService.getCurrentUserId();

        if (userId == null || userId <= 0) {
            throw new IllegalStateException(
                    "Authenticated user not found.");
        }

        return userId;
    }

    private AppUser getOwner(Long userId) {

        return appUserRepository.findById(userId)
                .orElseThrow(() -> new IllegalStateException(
                        "User not found."));
    }
}