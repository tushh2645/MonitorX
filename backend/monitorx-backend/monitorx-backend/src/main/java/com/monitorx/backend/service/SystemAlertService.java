package com.monitorx.backend.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.monitorx.backend.entity.AppUser;
import com.monitorx.backend.entity.MonitoredApi;
import com.monitorx.backend.entity.SystemAlert;
import com.monitorx.backend.repository.MonitoredApiRepository;
import com.monitorx.backend.repository.SystemAlertRepository;

@Service
public class SystemAlertService {

    private final SystemAlertRepository alertRepository;
    private final MonitoredApiRepository apiRepository;
    private final CurrentUserService currentUserService;
    private final EmailNotificationService emailService;

    @Value("${monitorx.alert.email:}")
    private String configuredAlertEmail;

    public SystemAlertService(
            SystemAlertRepository alertRepository,
            MonitoredApiRepository apiRepository,
            CurrentUserService currentUserService,
            EmailNotificationService emailService) {

        this.alertRepository = alertRepository;
        this.apiRepository = apiRepository;
        this.currentUserService = currentUserService;
        this.emailService = emailService;
    }

    // Create a new alert
    @Transactional
    public SystemAlert createAlert(
            Long apiId,
            String alertType,
            String severity,
            String message) {

        System.out.println("ALERT GENERATION STARTED");
        System.out.println(
                "API ID: " + apiId
                + " | Type: " + alertType
                + " | Severity: " + severity);

        MonitoredApi api = apiRepository.findById(apiId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "API not found: " + apiId));

        AppUser owner = api.getOwner();

        if (owner == null) {
            throw new IllegalStateException(
                    "Cannot create alert: API has no assigned owner.");
        }

        Long ownerId = owner.getId();

        if (isFailureAlert(alertType)) {
            resolvePreviousRecoveryAlerts(apiId, ownerId);
        }

        // Prevent duplicate ACTIVE or ACKNOWLEDGED alerts
        if (!"API_RECOVERED".equals(alertType)) {

            boolean alreadyExists =
                    alertRepository
                            .existsByMonitoredApiIdAndAlertTypeAndStatusInAndOwnerId(
                                    apiId,
                                    alertType,
                                    List.of("ACTIVE", "ACKNOWLEDGED"),
                                    ownerId);

            if (alreadyExists) {
                System.out.println(
                        "Duplicate active/acknowledged alert skipped.");
                return null;
            }
        }

        SystemAlert alert = new SystemAlert();

        alert.setMonitoredApiId(apiId);
        alert.setAlertType(alertType);
        alert.setSeverity(severity);
        alert.setMessage(message);
        alert.setStatus("ACTIVE");
        alert.setOwner(owner);

        SystemAlert savedAlert = alertRepository.save(alert);

        System.out.println("ALERT SAVED SUCCESSFULLY");
        System.out.println("Owner ID: " + ownerId);

        sendAlertEmail(savedAlert);

        return savedAlert;
    }

    private boolean isFailureAlert(String alertType) {

        return "API_DOWN".equals(alertType)
                || "API_TIMEOUT".equals(alertType)
                || "API_ERROR".equals(alertType);
    }

    private void resolvePreviousRecoveryAlerts(
            Long apiId,
            Long ownerId) {

        List<SystemAlert> alerts =
                alertRepository
                        .findByMonitoredApiIdAndOwnerIdAndAlertTypeAndStatusIn(
                                apiId,
                                ownerId,
                                "API_RECOVERED",
                                List.of("ACTIVE", "ACKNOWLEDGED"));

        for (SystemAlert alert : alerts) {
            alert.setStatus("RESOLVED");
            alertRepository.save(alert);
        }
    }

    // Resolve consumer impact alerts when no impact remains
    @Transactional
    public void resolveConsumerImpactAlerts(
            Long apiId,
            Long ownerId) {

        List<SystemAlert> alerts =
                alertRepository
                        .findByMonitoredApiIdAndOwnerIdAndAlertTypeAndStatusIn(
                                apiId,
                                ownerId,
                                "API_CONSUMER_IMPACT",
                                List.of("ACTIVE", "ACKNOWLEDGED"));

        for (SystemAlert alert : alerts) {
            alert.setStatus("RESOLVED");
            alertRepository.save(alert);
        }

        if (!alerts.isEmpty()) {
            System.out.println(
                    "Previous consumer impact alerts resolved for API ID "
                    + apiId);
        }
    }

    // Send alert email
    private void sendAlertEmail(SystemAlert alert) {

        AppUser owner = alert.getOwner();

        if (owner == null) {
            System.out.println(
                    "Alert email skipped: Owner not available.");
            return;
        }

        String recipientEmail;

        if (configuredAlertEmail != null
                && !configuredAlertEmail.isBlank()) {

            recipientEmail = configuredAlertEmail.trim();

        } else {
            recipientEmail = owner.getEmail();
        }

        if (recipientEmail == null || recipientEmail.isBlank()) {
            System.out.println(
                    "Alert email skipped: Recipient email unavailable.");
            return;
        }

        try {

            String subject = "MonitorX Alert: "
                    + alert.getAlertType()
                    + " - "
                    + alert.getSeverity();

            String ownerName = owner.getFullName() != null
                    ? owner.getFullName()
                    : "MonitorX User";

            String emailMessage =
                    "Hello " + ownerName + ",\n\n"
                    + "A new API monitoring alert has been detected.\n\n"
                    + "Alert ID: " + alert.getId() + "\n"
                    + "API ID: " + alert.getMonitoredApiId() + "\n"
                    + "Alert Type: " + alert.getAlertType() + "\n"
                    + "Severity: " + alert.getSeverity() + "\n"
                    + "Status: " + alert.getStatus() + "\n"
                    + "Message: " + alert.getMessage() + "\n"
                    + "Created At: " + alert.getCreatedAt() + "\n\n"
                    + "Please check your MonitorX Dashboard.\n\n"
                    + "Regards,\n"
                    + "MonitorX Team";

            emailService.sendEmail(
                    recipientEmail,
                    subject,
                    emailMessage);

            System.out.println(
                    "ALERT EMAIL SENT SUCCESSFULLY");

        } catch (Exception e) {

            System.err.println(
                    "ALERT EMAIL FAILED: " + e.getMessage());
        }
    }

    // Get all alerts for current user
    public List<SystemAlert> getAllAlerts() {

        Long userId = currentUserService.getCurrentUserId();

        return alertRepository
                .findAllByOwnerIdOrderByCreatedAtDesc(userId);
    }

    // Get active alerts for current user
    public List<SystemAlert> getActiveAlerts() {

        Long userId = currentUserService.getCurrentUserId();

        return alertRepository
                .findByOwnerIdAndStatusOrderByCreatedAtDesc(
                        userId,
                        "ACTIVE");
    }

    // Acknowledge an alert belonging to current user
    @Transactional
    public SystemAlert acknowledgeAlert(Long id) {

        Long userId = currentUserService.getCurrentUserId();

        SystemAlert alert = alertRepository
                .findByIdAndOwnerId(id, userId)
                .orElseThrow(() ->
                        new RuntimeException("Alert not found"));

        if (!"RESOLVED".equals(alert.getStatus())) {
            alert.setStatus("ACKNOWLEDGED");
        }

        return alertRepository.save(alert);
    }

    // Resolve an alert belonging to current user
    @Transactional
    public SystemAlert resolveAlert(Long id) {

        Long userId = currentUserService.getCurrentUserId();

        SystemAlert alert = alertRepository
                .findByIdAndOwnerId(id, userId)
                .orElseThrow(() ->
                        new RuntimeException("Alert not found"));

        alert.setStatus("RESOLVED");

        return alertRepository.save(alert);
    }

    // Delete an alert belonging to current user
    @Transactional
    public void deleteAlert(Long id) {

        Long userId = currentUserService.getCurrentUserId();

        SystemAlert alert = alertRepository
                .findByIdAndOwnerId(id, userId)
                .orElseThrow(() ->
                        new RuntimeException("Alert not found"));

        alertRepository.delete(alert);

        System.out.println(
                "Alert deleted successfully. Alert ID: " + id);
    }

    // Automatically resolve failure alerts after API recovery
    @Transactional
    public void resolveFailureAlertsForApi(Long apiId) {

        MonitoredApi api = apiRepository.findById(apiId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "API not found: " + apiId));

        AppUser owner = api.getOwner();

        if (owner == null) {
            return;
        }

        List<SystemAlert> alerts =
                alertRepository
                        .findByMonitoredApiIdAndOwnerIdAndAlertTypeInAndStatusIn(
                                apiId,
                                owner.getId(),
                                List.of(
                                        "API_DOWN",
                                        "API_TIMEOUT",
                                        "API_ERROR"),
                                List.of(
                                        "ACTIVE",
                                        "ACKNOWLEDGED"));

        for (SystemAlert alert : alerts) {
            alert.setStatus("RESOLVED");
            alertRepository.save(alert);
        }
    }
}