package com.monitorx.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.monitorx.backend.entity.ConsumerApplication;

public interface ConsumerApplicationRepository
        extends JpaRepository<ConsumerApplication, Long> {

    // Get all consumers belonging to a particular user
    List<ConsumerApplication> findAllByOwnerId(Long userId);

    // Get a specific consumer belonging to a particular user
    Optional<ConsumerApplication> findByIdAndOwnerId(Long id, Long userId);

    // Count consumers belonging to a particular user
    long countByOwnerId(Long userId);
}