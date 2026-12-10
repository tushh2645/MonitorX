package com.monitorx.backend.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Service
public class EmailNotificationService {

    private static final String BREVO_API_URL =
            "https://api.brevo.com/v3/smtp/email";

    private final RestClient restClient;

    private final String apiKey;
    private final String senderName;
    private final String senderEmail;

    public EmailNotificationService(
            @Value("${brevo.api.key:}") String apiKey,
            @Value("${brevo.sender.name:MonitorX}") String senderName,
            @Value("${brevo.sender.email:}") String senderEmail) {

        this.restClient = RestClient.create();

        this.apiKey = apiKey;
        this.senderName = senderName;
        this.senderEmail = senderEmail;
    }

    public void sendEmail(String to, String subject, String message) {

        try {

            if (apiKey == null || apiKey.isBlank()) {
                throw new IllegalStateException(
                        "Brevo API key is not configured.");
            }

            if (senderEmail == null || senderEmail.isBlank()) {
                throw new IllegalStateException(
                        "Brevo sender email is not configured.");
            }

            if (to == null || to.isBlank()
                    || subject == null || subject.isBlank()
                    || message == null || message.isBlank()) {

                throw new IllegalArgumentException(
                        "Recipient, subject and message are required.");
            }

            Map<String, Object> sender = Map.of(
                    "name", senderName,
                    "email", senderEmail
            );

            Map<String, Object> recipient = Map.of(
                    "email", to
            );

            Map<String, Object> requestBody = Map.of(
                    "sender", sender,
                    "to", List.of(recipient),
                    "subject", subject,
                    "textContent", message
            );

            ResponseEntity<String> response = restClient.post()
                    .uri(BREVO_API_URL)
                    .header("api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .toEntity(String.class);

            System.out.println(
                    "========== BREVO EMAIL SENT SUCCESSFULLY ==========");

            System.out.println("Recipient: " + to);
            System.out.println("HTTP Status: " + response.getStatusCode());

        } catch (RestClientResponseException e) {

            System.err.println(
                    "========== BREVO EMAIL API FAILED ==========");

            System.err.println("HTTP Status: " + e.getStatusCode());
            System.err.println("Response: " + e.getResponseBodyAsString());

            throw new RuntimeException(
                    "Failed to send email through Brevo.", e);

        } catch (Exception e) {

            System.err.println(
                    "========== EMAIL SENDING FAILED ==========");

            System.err.println(e.getMessage());

            throw new RuntimeException(
                    "Failed to send email notification.", e);
        }
    }
}