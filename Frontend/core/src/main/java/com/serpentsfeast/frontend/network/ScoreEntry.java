package com.serpentsfeast.frontend.network;

public class ScoreEntry {
    private final String scoreId;
    private final String accountId;
    private final String playerName;
    private final int point;
    private final String createdAt;

    public ScoreEntry(String scoreId, String accountId, String playerName, int point, String createdAt) {
        this.scoreId = scoreId;
        this.accountId = accountId;
        this.playerName = playerName;
        this.point = point;
        this.createdAt = createdAt;
    }

    public String getScoreId() {
        return scoreId;
    }

    public String getAccountId() {
        return accountId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public int getPoint() {
        return point;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
