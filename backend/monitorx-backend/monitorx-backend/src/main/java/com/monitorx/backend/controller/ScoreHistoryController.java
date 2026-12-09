package com.monitorx.backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.monitorx.backend.entity.ScoreHistory;
import com.monitorx.backend.service.ScoreHistoryService;

@RestController
@RequestMapping("/api/scores")
public class ScoreHistoryController {

    private final ScoreHistoryService scoreHistoryService;

    public ScoreHistoryController(ScoreHistoryService scoreHistoryService) {
        this.scoreHistoryService = scoreHistoryService;
    }

    // ==========================================
    // SAVE OVERALL SCORE
    // ==========================================

    @PostMapping("/save")
    public ResponseEntity<ScoreHistory> saveScore(
            @RequestBody Map<String, Integer> request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Score request is required.");
        }

        Integer healthScore = request.get("healthScore");
        Integer riskScore = request.get("riskScore");

        ScoreHistory savedHistory = scoreHistoryService.saveScore(
                healthScore,
                riskScore
        );

        return ResponseEntity.ok(savedHistory);
    }

    // ==========================================
    // SAVE INDIVIDUAL API SCORE
    // ==========================================

    @PostMapping("/save/{apiId}")
    public ResponseEntity<ScoreHistory> saveApiScore(
            @PathVariable Long apiId,
            @RequestBody Map<String, Integer> request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Score request is required.");
        }

        Integer healthScore = request.get("healthScore");
        Integer riskScore = request.get("riskScore");

        ScoreHistory savedHistory = scoreHistoryService.saveApiScore(
                apiId,
                healthScore,
                riskScore
        );

        return ResponseEntity.ok(savedHistory);
    }

    // ==========================================
    // GET OVERALL SCORE HISTORY
    // ==========================================

    @GetMapping("/history")
    public ResponseEntity<List<ScoreHistory>> getScoreHistory() {

        return ResponseEntity.ok(
                scoreHistoryService.getScoreHistory()
        );
    }

    // ==========================================
    // GET INDIVIDUAL API SCORE HISTORY
    // ==========================================

    @GetMapping("/history/{apiId}")
    public ResponseEntity<List<ScoreHistory>> getApiScoreHistory(
            @PathVariable Long apiId) {

        return ResponseEntity.ok(
                scoreHistoryService.getApiScoreHistory(apiId)
        );
    }
}