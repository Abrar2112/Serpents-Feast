package com.serpentsfeast.frontend.network;

public class UserSession {
    private final String accountId;
    private final String username;
    private final String token;
    private final String message;

    public UserSession(String accountId, String username, String token, String message) {
        this.accountId = accountId;
        this.username = username;
        this.token = token;
        this.message = message;
    }

    public String getAccountId() {
        return accountId;
    }

    public String getUsername() {
        return username;
    }

    public String getToken() {
        return token;
    }

    public String getMessage() {
        return message;
    }
}
