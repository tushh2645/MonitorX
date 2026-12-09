package com.monitorx.backend.controller;

import java.util.List;
import java.util.Map;

import jakarta.validation.constraints.Positive;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.monitorx.backend.entity.ApiSchemaSnapshot;
import com.monitorx.backend.entity.ImpactAnalysis;
import com.monitorx.backend.service.ApiSchemaService;
import com.monitorx.backend.service.ImpactAnalysisService;

@RestController
@RequestMapping("/api/analysis")
public class ApiChangeAnalysisController {

    private final ApiSchemaService schemaService;
    private final ImpactAnalysisService impactService;

    public ApiChangeAnalysisController(
            ApiSchemaService schemaService,
            ImpactAnalysisService impactService) {

        this.schemaService = schemaService;
        this.impactService = impactService;
    }

    @PostMapping("/run/{apiId}")
    public Map<String, Object> runAnalysis(
            @PathVariable @Positive Long apiId) {

        // Step 1: Capture latest API schema
        ApiSchemaSnapshot snapshot =
                schemaService.captureAndCompare(apiId);

        // Step 2: Analyze consumer impact
        List<ImpactAnalysis> impacts =
                impactService.analyzeImpact(apiId);

        // Step 3: Return combined result
        return Map.of(
                "message", "API change analysis completed successfully",
                "snapshot", snapshot,
                "impactAnalysis", impacts
        );
    }
}