package com.monitorx.backend.entity;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "consumer_api_dependencies")
public class ConsumerApiDependency {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Consumer Application ID is required")
    @Positive(message = "Consumer Application ID must be positive")
    private Long consumerApplicationId;

    @NotNull(message = "Monitored API ID is required")
    @Positive(message = "Monitored API ID must be positive")
    private Long monitoredApiId;

    @NotBlank(message = "Criticality is required")
    @Size(max = 50, message = "Criticality cannot exceed 50 characters")
    private String criticality;

    @Size(max = 5000, message = "Consumed fields cannot exceed 5000 characters")
    private String consumedFields;

    private LocalDateTime createdAt;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = true)
    private AppUser owner;

    @PrePersist
    public void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getConsumerApplicationId() {
        return consumerApplicationId;
    }

    public void setConsumerApplicationId(Long consumerApplicationId) {
        this.consumerApplicationId = consumerApplicationId;
    }

    public Long getMonitoredApiId() {
        return monitoredApiId;
    }

    public void setMonitoredApiId(Long monitoredApiId) {
        this.monitoredApiId = monitoredApiId;
    }

    public String getCriticality() {
        return criticality;
    }

    public void setCriticality(String criticality) {
        this.criticality = criticality;
    }

    public String getConsumedFields() {
        return consumedFields;
    }

    public void setConsumedFields(String consumedFields) {
        this.consumedFields = consumedFields;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public AppUser getOwner() {
        return owner;
    }

    public void setOwner(AppUser owner) {
        this.owner = owner;
    }
}