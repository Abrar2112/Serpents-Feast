package com.serpentsfeast.backend.dto;

import com.serpentsfeast.backend.model.Score;

import java.time.LocalDateTime;
import java.util.UUID;

public class ScoreResponse {
    private UUID scoreId;
    private UUID accountId;
    private String playerName;
    private Integer point;
    private LocalDateTime createdAt;

    public ScoreResponse() {}

    public ScoreResponse(UUID scoreId, UUID accountId, String playerName, Integer point, LocalDateTime createdAt) {
        this.scoreId = scoreId;
        this.accountId = accountId;
        this.playerName = playerName;
        this.point = point;
        this.createdAt = createdAt;
    }

    public static ScoreResponse fromEntity(Score score) {
        UUID accId = score.getAccount() != null ? score.getAccount().getAccountId() : null;
        return new ScoreResponse(
                score.getScoreId(),
                accId,
                score.getPlayerName(),
                score.getPoint(),
                score.getCreatedAt()
        );
    }

    public UUID getScoreId() {
        return scoreId;
    }

    public void setScoreId(UUID scoreId) {
        this.scoreId = scoreId;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
