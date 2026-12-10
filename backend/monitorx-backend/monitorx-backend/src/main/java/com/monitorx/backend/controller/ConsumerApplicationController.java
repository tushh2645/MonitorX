package com.monitorx.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.validation.annotation.Validated;

import com.monitorx.backend.entity.ConsumerApplication;
import com.monitorx.backend.service.ConsumerApplicationService;

import jakarta.validation.constraints.Positive;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/consumers")
@Validated

public class ConsumerApplicationController {

    private final ConsumerApplicationService service;

    public ConsumerApplicationController(ConsumerApplicationService service) {
        this.service = service;
    }

    // Register Consumer Application
    @PostMapping
    public ResponseEntity<ConsumerApplication> addApplication(
            @Valid @RequestBody ConsumerApplication application) {

        application.setId(null);
        application.setOwner(null);
        application.setCreatedAt(null);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.addApplication(application));
    }

    // Get All Applications of Current User
    @GetMapping
    public ResponseEntity<List<ConsumerApplication>> getAllApplications() {

        return ResponseEntity.ok(service.getAllApplications());
    }

    // Get Application By ID
    @GetMapping("/{id}")
    public ResponseEntity<ConsumerApplication> getApplicationById(
            @PathVariable @Positive Long id) {

        try {
            return ResponseEntity.ok(service.getApplicationById(id));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Consumer Application not found or access denied.");
        }
    }

    // Delete Application
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteApplication(
            @PathVariable @Positive Long id) {

        try {
            service.deleteApplication(id);
            return ResponseEntity.ok(
                    "Consumer Application deleted successfully");
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Consumer Application not found or access denied.");
        }
    }
}