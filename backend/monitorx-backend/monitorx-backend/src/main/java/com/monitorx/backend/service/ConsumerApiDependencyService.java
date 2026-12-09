package com.monitorx.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.monitorx.backend.entity.AppUser;
import com.monitorx.backend.entity.ConsumerApplication;
import com.monitorx.backend.entity.ConsumerApiDependency;
import com.monitorx.backend.entity.MonitoredApi;

import com.monitorx.backend.repository.AppUserRepository;
import com.monitorx.backend.repository.ConsumerApiDependencyRepository;
import com.monitorx.backend.repository.ConsumerApplicationRepository;
import com.monitorx.backend.repository.MonitoredApiRepository;

@Service
public class ConsumerApiDependencyService {

    private final ConsumerApiDependencyRepository dependencyRepository;
    private final ConsumerApplicationRepository consumerRepository;
    private final MonitoredApiRepository apiRepository;
    private final AppUserRepository userRepository;
    private final CurrentUserService currentUserService;

    public ConsumerApiDependencyService(
            ConsumerApiDependencyRepository dependencyRepository,
            ConsumerApplicationRepository consumerRepository,
            MonitoredApiRepository apiRepository,
            AppUserRepository userRepository,
            CurrentUserService currentUserService) {

        this.dependencyRepository = dependencyRepository;
        this.consumerRepository = consumerRepository;
        this.apiRepository = apiRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    // Register API dependency for current user
    public ConsumerApiDependency addDependency(
            ConsumerApiDependency dependency) {

        if (dependency == null) {
            throw new IllegalArgumentException(
                    "Dependency cannot be null.");
        }

        Long consumerId = dependency.getConsumerApplicationId();
        Long apiId = dependency.getMonitoredApiId();

        validateId(consumerId);
        validateId(apiId);

        Long userId = currentUserService.getCurrentUserId();

        // Verify consumer belongs to current user
        consumerRepository.findByIdAndOwnerId(consumerId, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Consumer Application not found or access denied."));

        // Verify monitored API belongs to current user
        apiRepository.findByIdAndOwnerId(apiId, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Monitored API not found or access denied."));

        AppUser owner = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found."));

        dependency.setId(null);
        dependency.setOwner(owner);
        dependency.setCreatedAt(null);

        return dependencyRepository.save(dependency);
    }

    // Get all dependencies of current user
    public List<ConsumerApiDependency> getAllDependencies() {

        Long userId = currentUserService.getCurrentUserId();

        return dependencyRepository.findAllByOwnerId(userId);
    }

    // Get dependencies by API for current user
    public List<ConsumerApiDependency> getDependenciesByApi(Long apiId) {

        validateId(apiId);

        Long userId = currentUserService.getCurrentUserId();

        // Verify API ownership
        apiRepository.findByIdAndOwnerId(apiId, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Monitored API not found or access denied."));

        return dependencyRepository
                .findByMonitoredApiIdAndOwnerId(apiId, userId);
    }

    // Get dependencies by consumer for current user
    public List<ConsumerApiDependency> getDependenciesByConsumer(
            Long consumerId) {

        validateId(consumerId);

        Long userId = currentUserService.getCurrentUserId();

        // Verify consumer ownership
        consumerRepository.findByIdAndOwnerId(consumerId, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Consumer Application not found or access denied."));

        return dependencyRepository
                .findByConsumerApplicationIdAndOwnerId(consumerId, userId);
    }

    // Delete dependency belonging to current user
    @Transactional
    public void deleteDependency(Long id) {

        validateId(id);

        Long userId = currentUserService.getCurrentUserId();

        ConsumerApiDependency dependency = dependencyRepository
                .findByIdAndOwnerId(id, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Dependency not found or access denied."));

        dependencyRepository.delete(dependency);
    }

    // Validate ID
    private void validateId(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid ID. ID must be greater than zero.");
        }
    }
}