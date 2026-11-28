package com.serpentsfeast.backend.dto;

import java.util.UUID;

public class ScoreRequest {
    private UUID accountId;
    private String playerName;
    private Integer point;

    public ScoreRequest() {}

    public ScoreRequest(UUID accountId, String playerName, Integer point) {
        this.accountId = accountId;
        this.playerName = playerName;
        this.point = point;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public void setAccountId(UUID accountId) {
        this.accountId = accountId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public Integer getPoint() {
        return point;
    }

    public void setPoint(Integer point) {
        this.point = point;
    }
}
