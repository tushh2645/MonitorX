package com.monitorx.backend.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.monitorx.backend.service.EmailNotificationService;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
public class EmailTestController {

    @Autowired
    private EmailNotificationService emailService;

    @PostMapping("/api/email/test")
    public Map<String, Object> testEmail(
            @RequestParam String to) {

        Map<String, Object> response = new HashMap<>();

        try {

            emailService.sendEmail(
                to,
                "MonitorX - Email Notification Test",
                "Congratulations!\n\n"
                + "Your MonitorX Email Notification System is working successfully.\n\n"
                + "You will receive important API monitoring alerts through email.\n\n"
                + "Regards,\nMonitorX Team"
            );

            response.put("success", true);
            response.put("message", "Test email sent successfully!");
            response.put("recipient", to);

        } catch (Exception e) {

            response.put("success", false);
            response.put("message", "Email sending failed.");
        }

        return response;
    }
}