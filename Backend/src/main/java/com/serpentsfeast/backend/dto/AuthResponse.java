package com.serpentsfeast.backend.dto;

import java.util.UUID;

public class AuthResponse {
    private UUID accountId;
    private String username;
    private String token;
    private String message;

    public AuthResponse() {}

    public AuthResponse(UUID accountId, String username, String token, String message) {
        this.accountId = accountId;
        this.username = username;
        this.token = token;
        this.message = message;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public void setAccountId(UUID accountId) {
        this.accountId = accountId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
