package com.monitorx.backend.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.jdbc.core.JdbcTemplate;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
public class HomeController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/")
    public String home() {
        return "Welcome to MonitorX API Monitoring Platform!";
    }

    @GetMapping("/api/status")
    public Map<String, Object> status() {

        Map<String, Object> response = new HashMap<>();

        response.put("backend", "UP");

        try {
            jdbcTemplate.execute("SELECT 1");
            response.put("database", "UP");
        } catch (Exception e) {
            response.put("database", "DOWN");
        }

        response.put("application", "MonitorX");
        response.put("message", "Backend is running successfully");

        return response;
    }
}