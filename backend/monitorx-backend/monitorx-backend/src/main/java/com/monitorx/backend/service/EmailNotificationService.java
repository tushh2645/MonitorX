package com.monitorx.backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    @Autowired
    private JavaMailSender mailSender;

    public void sendEmail(String to, String subject, String message) {

        try {

            SimpleMailMessage email = new SimpleMailMessage();

            email.setFrom(System.getenv("MONITORX_EMAIL_USERNAME"));
            email.setTo(to);
            email.setSubject(subject);
            email.setText(message);

            mailSender.send(email);

            System.out.println("========== EMAIL SENT SUCCESSFULLY ==========");
            System.out.println("Recipient: " + to);

        } catch (Exception e) {

            System.err.println("========== EMAIL SENDING FAILED ==========");
            System.err.println(e.getMessage());

            throw new RuntimeException("Failed to send email notification.", e);
        }
    }
}