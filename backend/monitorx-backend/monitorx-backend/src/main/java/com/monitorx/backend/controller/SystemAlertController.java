package com.monitorx.backend.controller;

import java.util.List;

import jakarta.validation.constraints.Positive;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.monitorx.backend.entity.SystemAlert;
import com.monitorx.backend.service.SystemAlertService;

import org.springframework.validation.annotation.Validated;

@RestController
@RequestMapping("/api/alerts")
@Validated
public class SystemAlertController {

    private final SystemAlertService alertService;

    public SystemAlertController(SystemAlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public ResponseEntity<List<SystemAlert>> getAllAlerts() {

        return ResponseEntity.ok(
                alertService.getAllAlerts());
    }

    @GetMapping("/active")
    public ResponseEntity<List<SystemAlert>> getActiveAlerts() {

        return ResponseEntity.ok(
                alertService.getActiveAlerts());
    }

    @PatchMapping("/{id}/acknowledge")
    public ResponseEntity<SystemAlert> acknowledgeAlert(
            @PathVariable @Positive Long id) {

        try {

            return ResponseEntity.ok(
                    alertService.acknowledgeAlert(id));

        } catch (RuntimeException e) {

            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping("/{id}/resolve")
    public ResponseEntity<SystemAlert> resolveAlert(
            @PathVariable @Positive Long id) {

        try {

            return ResponseEntity.ok(
                    alertService.resolveAlert(id));

        } catch (RuntimeException e) {

            return ResponseEntity.notFound().build();
        }
    }

    // Delete an alert belonging to current user
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAlert(
            @PathVariable @Positive Long id) {

        try {

            alertService.deleteAlert(id);

            return ResponseEntity.noContent().build();

        } catch (RuntimeException e) {

            return ResponseEntity.notFound().build();
        }
    }
}