package com.monitorx.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.monitorx.backend.entity.ApiSchemaChange;
import com.monitorx.backend.entity.ApiSchemaSnapshot;
import com.monitorx.backend.repository.ApiSchemaChangeRepository;
import com.monitorx.backend.repository.ApiSchemaSnapshotRepository;
import com.monitorx.backend.repository.MonitoredApiRepository;
import com.monitorx.backend.service.ApiSchemaService;
import com.monitorx.backend.service.CurrentUserService;

import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/schema")
public class ApiSchemaController {

    private final ApiSchemaService schemaService;
    private final ApiSchemaSnapshotRepository snapshotRepository;
    private final ApiSchemaChangeRepository changeRepository;
    private final MonitoredApiRepository apiRepository;
    private final CurrentUserService currentUserService;

    public ApiSchemaController(
            ApiSchemaService schemaService,
            ApiSchemaSnapshotRepository snapshotRepository,
            ApiSchemaChangeRepository changeRepository,
            MonitoredApiRepository apiRepository,
            CurrentUserService currentUserService) {

        this.schemaService = schemaService;
        this.snapshotRepository = snapshotRepository;
        this.changeRepository = changeRepository;
        this.apiRepository = apiRepository;
        this.currentUserService = currentUserService;
    }

    // Verify API ownership
    private boolean hasAccess(Long apiId) {

        Long userId = currentUserService.getCurrentUserId();

        return apiRepository
                .findByIdAndOwnerId(apiId, userId)
                .isPresent();
    }

    // Capture schema and detect changes
    @PostMapping("/capture/{apiId}")
    public ResponseEntity<?> captureSchema(
            @PathVariable @Positive Long apiId) {

        if (!hasAccess(apiId)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(
                schemaService.captureAndCompare(apiId));
    }

    // Get user-wise schema snapshot history
    @GetMapping("/snapshots/{apiId}")
    public ResponseEntity<?> getSnapshots(
            @PathVariable @Positive Long apiId) {

        if (!hasAccess(apiId)) {
            return ResponseEntity.notFound().build();
        }

        Long userId = currentUserService.getCurrentUserId();

        List<ApiSchemaSnapshot> snapshots =
                snapshotRepository
                        .findByMonitoredApiIdAndOwnerIdOrderByCapturedAtDesc(
                                apiId, userId);

        return ResponseEntity.ok(snapshots);
    }

    // Get all historical schema changes
    @GetMapping("/changes/{apiId}")
    public ResponseEntity<?> getChanges(
            @PathVariable @Positive Long apiId) {

        if (!hasAccess(apiId)) {
            return ResponseEntity.notFound().build();
        }

        Long userId = currentUserService.getCurrentUserId();

        List<ApiSchemaChange> changes =
                changeRepository
                        .findByMonitoredApiIdAndOwnerIdOrderByDetectedAtDesc(
                                apiId, userId);

        return ResponseEntity.ok(changes);
    }

    // Get only latest comparison schema changes
    @GetMapping("/latest-changes/{apiId}")
    public ResponseEntity<?> getLatestChanges(
            @PathVariable @Positive Long apiId) {

        if (!hasAccess(apiId)) {
            return ResponseEntity.notFound().build();
        }

        Long userId = currentUserService.getCurrentUserId();

        // Find latest snapshot
        ApiSchemaSnapshot latestSnapshot =
                snapshotRepository
                        .findTopByMonitoredApiIdAndOwnerIdOrderByCapturedAtDesc(
                                apiId, userId)
                        .orElse(null);

        // No snapshot or no comparison available
        if (latestSnapshot == null
                || latestSnapshot.getComparisonId() == null
                || latestSnapshot.getComparisonId().isBlank()) {

            return ResponseEntity.ok(List.of());
        }

        // Fetch changes belonging only to latest comparison
        List<ApiSchemaChange> latestChanges =
                changeRepository
                        .findByMonitoredApiIdAndOwnerIdAndComparisonIdOrderByDetectedAtDesc(
                                apiId,
                                userId,
                                latestSnapshot.getComparisonId()
                        );

        return ResponseEntity.ok(latestChanges);
    }
}