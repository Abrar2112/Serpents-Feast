package com.serpentsfeast.backend.service;

import com.serpentsfeast.backend.dto.ScoreRequest;
import com.serpentsfeast.backend.dto.ScoreResponse;
import com.serpentsfeast.backend.model.PlayerAccount;
import com.serpentsfeast.backend.model.Score;
import com.serpentsfeast.backend.repository.PlayerAccountRepository;
import com.serpentsfeast.backend.repository.ScoreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ScoreService {

    @Autowired
    private ScoreRepository scoreRepository;

    @Autowired
    private PlayerAccountRepository accountRepository;

    @Transactional
    public ScoreResponse createScore(ScoreRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Data skor tidak boleh kosong.");
        }
        if (request.getPoint() == null || request.getPoint() < 0) {
            throw new IllegalArgumentException("Skor tidak valid (minimal 0).");
        }

        PlayerAccount account = null;
        if (request.getAccountId() != null) {
            account = accountRepository.findById(request.getAccountId()).orElse(null);
        }

        String playerName = request.getPlayerName() != null ? request.getPlayerName().trim() : "";
        if (account != null) {
            playerName = account.getUsername();
        } else if (!playerName.isEmpty()) {
            account = accountRepository.findByUsernameIgnoreCase(playerName).orElse(null);
            if (account != null) {
                playerName = account.getUsername();
            }
        }

        if (playerName.isEmpty()) {
            throw new IllegalArgumentException("Nama pemain wajib diisi.");
        }

        Score saved = scoreRepository.save(new Score(account, playerName, request.getPoint()));
        return ScoreResponse.fromEntity(saved);
    }

    public Optional<ScoreResponse> getScoreById(UUID scoreId) {
        return scoreRepository.findById(scoreId).map(ScoreResponse::fromEntity);
    }

    public List<ScoreResponse> getAllScores() {
        return scoreRepository.findAll().stream()
                .map(ScoreResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<ScoreResponse> getRecentScores() {
        return scoreRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(ScoreResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<ScoreResponse> getScoreAboveValue(Integer minValue) {
        return scoreRepository.findByPointGreaterThan(minValue).stream()
                .map(ScoreResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<ScoreResponse> getScoresByPlayer(String username) {
        return scoreRepository.findByPlayerNameIgnoreCaseOrderByPointDesc(username).stream()
                .map(ScoreResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<ScoreResponse> getLeaderboard(Integer limit) {
        int safeLimit = (limit == null || limit < 1) ? 10 : Math.min(limit, 100);
        List<Score> allOrdered = scoreRepository.findAllWithAccountOrderByPointDescCreatedAtAsc();
        List<ScoreResponse> leaderboard = new ArrayList<>();
        Set<String> seenAccounts = new HashSet<>();

        // Tampilkan setiap akun maksimal 1 kali dengan skor tertingginya
        for (Score score : allOrdered) {
            String uniqueKey = (score.getAccount() != null && score.getAccount().getAccountId() != null)
                    ? "acc:" + score.getAccount().getAccountId()
                    : "name:" + (score.getPlayerName() != null ? score.getPlayerName().trim().toLowerCase(Locale.ROOT) : "");
            if (seenAccounts.add(uniqueKey)) {
                leaderboard.add(ScoreResponse.fromEntity(score));
                if (leaderboard.size() >= safeLimit) {
                    break;
                }
            }
        }
        return leaderboard;
    }

    @Transactional
    public void deleteScore(UUID scoreId) {
        Score score = scoreRepository.findById(scoreId)
                .orElseThrow(() -> new RuntimeException("Score dengan ID " + scoreId + " tidak ditemukan"));
        scoreRepository.delete(score);
    }
}
