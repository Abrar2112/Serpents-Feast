package com.serpentsfeast.backend.controller;

import com.serpentsfeast.backend.dto.ScoreRequest;
import com.serpentsfeast.backend.dto.ScoreResponse;
import com.serpentsfeast.backend.service.ScoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/scores")
@CrossOrigin(origins = "*")
public class ScoreController {

    @Autowired
    private ScoreService scoreService;

    @PostMapping
    public ResponseEntity<?> createScore(@RequestBody ScoreRequest request) {
        try {
            ScoreResponse created = scoreService.createScore(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (RuntimeException e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(err);
        }
    }

    @GetMapping
    public ResponseEntity<List<ScoreResponse>> getAllScores() {
        return ResponseEntity.ok(scoreService.getAllScores());
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<ScoreResponse>> getLeaderboard(
            @RequestParam(defaultValue = "10") Integer limit
    ) {
        return ResponseEntity.ok(scoreService.getLeaderboard(limit));
    }

    @GetMapping("/player/{username}")
    public ResponseEntity<List<ScoreResponse>> getScoresByPlayer(@PathVariable String username) {
        return ResponseEntity.ok(scoreService.getScoresByPlayer(username));
    }

    @GetMapping("/above/{minValue}")
    public ResponseEntity<List<ScoreResponse>> getScoresAboveValue(@PathVariable Integer minValue) {
        return ResponseEntity.ok(scoreService.getScoreAboveValue(minValue));
    }

    @GetMapping("/recent")
    public ResponseEntity<List<ScoreResponse>> getRecentScores() {
        return ResponseEntity.ok(scoreService.getRecentScores());
    }

    @GetMapping("/{scoreId}")
    public ResponseEntity<?> getScoreById(@PathVariable UUID scoreId) {
        Optional<ScoreResponse> score = scoreService.getScoreById(scoreId);
        if (score.isPresent()) {
            return ResponseEntity.ok(score.get());
        }
        Map<String, String> errorResponse = new HashMap<>();
        errorResponse.put("error", "Score tidak ditemukan");
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
    }

    @DeleteMapping("/{scoreId}")
    public ResponseEntity<?> deleteScore(@PathVariable UUID scoreId) {
        try {
            scoreService.deleteScore(scoreId);
            Map<String, String> ok = new HashMap<>();
            ok.put("message", "Score berhasil dihapus");
            return ResponseEntity.ok(ok);
        } catch (RuntimeException e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(err);
        }
    }
}
