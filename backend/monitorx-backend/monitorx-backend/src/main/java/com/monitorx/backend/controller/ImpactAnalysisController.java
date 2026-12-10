package com.monitorx.backend.controller;

import jakarta.validation.constraints.Positive;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;

import com.monitorx.backend.repository.ImpactAnalysisRepository;
import com.monitorx.backend.repository.MonitoredApiRepository;
import com.monitorx.backend.repository.ConsumerApplicationRepository;

import com.monitorx.backend.service.CurrentUserService;
import com.monitorx.backend.service.ImpactAnalysisService;

@RestController
@RequestMapping("/api/impact")
@Validated
public class ImpactAnalysisController {

    private final ImpactAnalysisService impactService;
    private final ImpactAnalysisRepository impactRepository;
    private final MonitoredApiRepository apiRepository;
    private final ConsumerApplicationRepository consumerRepository;
    private final CurrentUserService currentUserService;

    public ImpactAnalysisController(
            ImpactAnalysisService impactService,
            ImpactAnalysisRepository impactRepository,
            MonitoredApiRepository apiRepository,
            ConsumerApplicationRepository consumerRepository,
            CurrentUserService currentUserService) {

        this.impactService = impactService;
        this.impactRepository = impactRepository;
        this.apiRepository = apiRepository;
        this.consumerRepository = consumerRepository;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/analyze/{apiId}")
    public ResponseEntity<?> analyzeImpact(
            @PathVariable @Positive Long apiId) {

        return ResponseEntity.ok(
                impactService.analyzeImpact(apiId));
    }

    @GetMapping("/api/{apiId}")
    public ResponseEntity<?> getImpactByApi(
            @PathVariable @Positive Long apiId) {

        Long userId = currentUserService.getCurrentUserId();

        boolean apiExists = apiRepository
                .findByIdAndOwnerId(apiId, userId)
                .isPresent();

        if (!apiExists) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(
                impactRepository.findByMonitoredApiIdAndOwnerId(
                        apiId, userId));
    }

    @GetMapping("/consumer/{consumerId}")
    public ResponseEntity<?> getImpactByConsumer(
            @PathVariable @Positive Long consumerId) {

        Long userId = currentUserService.getCurrentUserId();

        boolean consumerExists = consumerRepository
                .findByIdAndOwnerId(consumerId, userId)
                .isPresent();

        if (!consumerExists) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(
                impactRepository.findByConsumerApplicationIdAndOwnerId(
                        consumerId, userId));
    }
}