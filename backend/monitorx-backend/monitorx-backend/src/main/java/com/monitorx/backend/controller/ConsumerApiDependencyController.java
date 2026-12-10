package com.monitorx.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.validation.annotation.Validated;

import com.monitorx.backend.entity.ConsumerApiDependency;
import com.monitorx.backend.service.ConsumerApiDependencyService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/dependencies")
@Validated
public class ConsumerApiDependencyController {

    private final ConsumerApiDependencyService service;

    public ConsumerApiDependencyController(
            ConsumerApiDependencyService service) {
        this.service = service;
    }

    // Register API dependency
    @PostMapping
    public ResponseEntity<ConsumerApiDependency> addDependency(
            @Valid @RequestBody ConsumerApiDependency dependency) {

        if (dependency == null) {
            throw new IllegalArgumentException(
                    "Dependency cannot be null.");
        }

        dependency.setId(null);
        dependency.setOwner(null);
        dependency.setCreatedAt(null);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.addDependency(dependency));
    }

    // Get all dependencies of current user
    @GetMapping
    public ResponseEntity<List<ConsumerApiDependency>> getAllDependencies() {

        return ResponseEntity.ok(service.getAllDependencies());
    }

    // Get dependencies by API ID
    @GetMapping("/api/{apiId}")
    public ResponseEntity<List<ConsumerApiDependency>> getDependenciesByApi(
            @PathVariable @Positive Long apiId) {

        try {
            return ResponseEntity.ok(
                    service.getDependenciesByApi(apiId));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Monitored API not found or access denied.");
        }
    }

    // Get dependencies by Consumer ID
    @GetMapping("/consumer/{consumerId}")
    public ResponseEntity<List<ConsumerApiDependency>> getDependenciesByConsumer(
            @PathVariable @Positive Long consumerId) {

        try {
            return ResponseEntity.ok(
                    service.getDependenciesByConsumer(consumerId));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Consumer Application not found or access denied.");
        }
    }

    // Delete dependency
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteDependency(
            @PathVariable @Positive Long id) {

        try {
            service.deleteDependency(id);

            return ResponseEntity.ok(
                    "Dependency deleted successfully");

        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Dependency not found or access denied.");
        }
    }
}