package com.monitorx.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.monitorx.backend.entity.AppUser;
import com.monitorx.backend.entity.ConsumerApplication;
import com.monitorx.backend.repository.AppUserRepository;
import com.monitorx.backend.repository.ConsumerApplicationRepository;

@Service
public class ConsumerApplicationService {

    private final ConsumerApplicationRepository repository;
    private final AppUserRepository userRepository;
    private final CurrentUserService currentUserService;

    public ConsumerApplicationService(
            ConsumerApplicationRepository repository,
            AppUserRepository userRepository,
            CurrentUserService currentUserService) {

        this.repository = repository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    // Register new consumer application for logged-in user
    public ConsumerApplication addApplication(
            ConsumerApplication application) {

        if (application == null) {
            throw new IllegalArgumentException(
                    "Consumer application cannot be null.");
        }

        Long userId = currentUserService.getCurrentUserId();

        AppUser owner = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found."));

        application.setId(null);
        application.setOwner(owner);
        application.setCreatedAt(null);

        return repository.save(application);
    }

    // Get all consumer applications of logged-in user
    public List<ConsumerApplication> getAllApplications() {

        Long userId = currentUserService.getCurrentUserId();

        return repository.findAllByOwnerId(userId);
    }

    // Get consumer application by ID for logged-in user
    public ConsumerApplication getApplicationById(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid Consumer Application ID.");
        }

        Long userId = currentUserService.getCurrentUserId();

        return repository.findByIdAndOwnerId(id, userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Consumer Application not found or access denied."));
    }

    // Delete consumer application belonging to logged-in user
    @Transactional
    public void deleteApplication(Long id) {

        ConsumerApplication application = getApplicationById(id);

        repository.delete(application);
    }
}