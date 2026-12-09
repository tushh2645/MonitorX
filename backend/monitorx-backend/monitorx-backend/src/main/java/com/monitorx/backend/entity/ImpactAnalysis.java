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
import jakarta.persistence.Column;

@Entity
@Table(name = "impact_analyses")
public class ImpactAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long monitoredApiId;

    @Column(nullable = false)
    private Long consumerApplicationId;

    @Column(nullable = false)
    private Long schemaChangeId;

    @Column(length = 1000)
    private String fieldPath;

    @Column(length = 100)
    private String changeType;

    @Column(length = 50)
    private String criticality;

    @Column(length = 50)
    private String impactStatus;

    private LocalDateTime analyzedAt;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = true)
    private AppUser owner;

    @PrePersist
    public void onCreate() {
        this.analyzedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getMonitoredApiId() {
        return monitoredApiId;
    }

    public void setMonitoredApiId(Long monitoredApiId) {
        this.monitoredApiId = monitoredApiId;
    }

    public Long getConsumerApplicationId() {
        return consumerApplicationId;
    }

    public void setConsumerApplicationId(Long consumerApplicationId) {
        this.consumerApplicationId = consumerApplicationId;
    }

    public Long getSchemaChangeId() {
        return schemaChangeId;
    }

    public void setSchemaChangeId(Long schemaChangeId) {
        this.schemaChangeId = schemaChangeId;
    }

    public String getFieldPath() {
        return fieldPath;
    }

    public void setFieldPath(String fieldPath) {
        this.fieldPath = fieldPath;
    }

    public String getChangeType() {
        return changeType;
    }

    public void setChangeType(String changeType) {
        this.changeType = changeType;
    }

    public String getCriticality() {
        return criticality;
    }

    public void setCriticality(String criticality) {
        this.criticality = criticality;
    }

    public String getImpactStatus() {
        return impactStatus;
    }

    public void setImpactStatus(String impactStatus) {
        this.impactStatus = impactStatus;
    }

    public LocalDateTime getAnalyzedAt() {
        return analyzedAt;
    }

    public void setAnalyzedAt(LocalDateTime analyzedAt) {
        this.analyzedAt = analyzedAt;
    }

    public AppUser getOwner() {
        return owner;
    }

    public void setOwner(AppUser owner) {
        this.owner = owner;
    }
}