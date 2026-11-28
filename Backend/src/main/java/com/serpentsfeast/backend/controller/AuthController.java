package com.serpentsfeast.backend.controller;

import com.serpentsfeast.backend.dto.AuthRequest;
import com.serpentsfeast.backend.dto.AuthResponse;
import com.serpentsfeast.backend.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody AuthRequest request) {
        try {
            AuthResponse response = authService.register(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException e) {
            return buildError(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (RuntimeException e) {
            return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal membuat akun: " + e.getMessage());
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        try {
            AuthResponse response = authService.login(request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return buildError(HttpStatus.UNAUTHORIZED, e.getMessage());
        } catch (RuntimeException e) {
            return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal login: " + e.getMessage());
        }
    }

    @GetMapping("/password-rules")
    public ResponseEntity<Map<String, Object>> getPasswordRules() {
        Map<String, Object> body = new HashMap<>();
        body.put("rules", authService.getPasswordRules());
        return ResponseEntity.ok(body);
    }

    private ResponseEntity<Map<String, String>> buildError(HttpStatus status, String message) {
        Map<String, String> err = new HashMap<>();
        err.put("error", message);
        return ResponseEntity.status(status).body(err);
    }
}
