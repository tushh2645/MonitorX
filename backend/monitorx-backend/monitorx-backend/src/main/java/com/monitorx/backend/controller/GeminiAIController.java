package com.monitorx.backend.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.monitorx.backend.service.GeminiAIService;

import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/ai")
public class GeminiAIController {

    private final GeminiAIService geminiAIService;

    public GeminiAIController(GeminiAIService geminiAIService) {
        this.geminiAIService = geminiAIService;
    }

    @PostMapping("/explain/{apiId}")
    public ResponseEntity<Map<String, Object>> explainImpact(
            @PathVariable @Positive Long apiId) {

        String explanation =
                geminiAIService.generateImpactExplanation(apiId);

        return ResponseEntity.ok(
                Map.of(
                        "apiId", apiId,
                        "aiExplanation", explanation
                )
        );
    }
}