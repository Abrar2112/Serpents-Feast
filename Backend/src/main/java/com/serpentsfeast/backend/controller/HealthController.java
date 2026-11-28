package com.serpentsfeast.backend.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class HealthController {

    @GetMapping("/health")
    public Map<String, Object> healthCheck() {
        Map<String, Object> map = new HashMap<>();
        map.put("status", "UP");
        map.put("message", "Serpent's Feast Backend is running");
        map.put("timestamp", System.currentTimeMillis());
        return map;
    }

    @GetMapping("/info")
    public Map<String, Object> appInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("appName", "Serpent's Feast Backend");
        info.put("version", "1.0.0");
        info.put("description", "Spring Boot Backend untuk Autentikasi Akun & Leaderboard Serpent's Feast");

        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("health", "/api/health");
        endpoints.put("register", "POST /api/auth/register");
        endpoints.put("login", "POST /api/auth/login");
        endpoints.put("passwordRules", "GET /api/auth/password-rules");
        endpoints.put("scores", "GET/POST /api/scores");
        endpoints.put("leaderboard", "GET /api/scores/leaderboard?limit=10");

        info.put("endpoints", endpoints);
        return info;
    }
}
