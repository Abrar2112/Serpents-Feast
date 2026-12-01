package com.serpentsfeast.frontend.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.serpentsfeast.frontend.network.ScoreEntry;

import java.util.ArrayList;
import java.util.List;

/**
 * Panel overlay Leaderboard (Nama & Skor dari database Spring Boot).
 * Ditampilkan otomatis setelah Game Over maupun ketika diakses dari Main Menu.
 */
public class LeaderboardOverlay {

    private final ShapeRenderer shapeRenderer = new ShapeRenderer();
    private final List<ScoreEntry> entries = new ArrayList<>();
    private String statusText = "";
    private boolean loading = false;

    public void setLoading(String status) {
        this.loading = true;
        this.statusText = status;
    }

    public void setStatus(String status) {
        this.loading = false;
        this.statusText = status;
    }

    public void setEntries(List<ScoreEntry> newEntries, String status) {
        this.entries.clear();
        if (newEntries != null) {
            this.entries.addAll(newEntries);
        }
        this.loading = false;
        this.statusText = status;
    }

    public void clear() {
        this.entries.clear();
        this.loading = false;
        this.statusText = "";
    }

    public void render(
            OrthographicCamera camera,
            SpriteBatch batch,
            BitmapFont font,
            boolean isGameOverMode,
            String currentUsername,
            int lastScore,
            int personalBest) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        // Backdrop semi-transparan
        shapeRenderer.setColor(0f, 0f, 0f, 0.72f);
        shapeRenderer.rect(0, 0, 640, 512);

        // Panel utama leaderboard (bingkai cokelat, isi warna pasir)
        shapeRenderer.setColor(0.23f, 0.15f, 0.09f, 1f);
        shapeRenderer.rect(66, 34, 508, 432);
        shapeRenderer.setColor(0.91f, 0.83f, 0.63f, 1f);
        shapeRenderer.rect(70, 38, 500, 424);

        // Header tabel
        shapeRenderer.setColor(0.25f, 0.42f, 0.12f, 1f);
        shapeRenderer.rect(90, 344, 460, 26);

        // Highlight baris milik pemain aktif
        int maxRows = Math.min(entries.size(), 10);
        for (int i = 0; i < maxRows; i++) {
            float rowY = 318 - i * 24;
            ScoreEntry entry = entries.get(i);
            boolean isCurrentUser = currentUsername != null
                    && entry.getPlayerName() != null
                    && currentUsername.equalsIgnoreCase(entry.getPlayerName());
            if (isCurrentUser) {
                shapeRenderer.setColor(0.72f, 0.80f, 0.46f, 1f);
                shapeRenderer.rect(90, rowY - 17, 460, 22);
            } else if (i % 2 == 1) {
                shapeRenderer.setColor(0.85f, 0.75f, 0.53f, 1f);
                shapeRenderer.rect(90, rowY - 17, 460, 22);
            }
        }
        shapeRenderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        if (isGameOverMode) {
            font.getData().setScale(0.5f);
            font.setColor(0.76f, 0.23f, 0.16f, 1f);
            font.draw(batch, "GAME OVER", 70, 452, 500, Align.center, false);
            font.getData().setScale(0.25f);

            font.setColor(0.23f, 0.15f, 0.09f, 1f);
            String summary = "Pemain: " + (currentUsername != null ? currentUsername : "-")
                    + "   |   Skor: " + lastScore
                    + "   |   Best: " + personalBest;
            font.draw(batch, summary, 70, 418, 500, Align.center, false);
        } else {
            font.getData().setScale(0.5f);
            font.setColor(0.25f, 0.42f, 0.12f, 1f);
            font.draw(batch, "TOP 10 SKOR", 70, 452, 500, Align.center, false);
            font.getData().setScale(0.25f);

            font.setColor(0.23f, 0.15f, 0.09f, 1f);
            font.draw(batch, "Pemain Aktif: " + (currentUsername != null ? currentUsername : "-"), 70, 418, 500, Align.center, false);
        }

        // Status database
        font.setColor(loading ? new Color(0.60f, 0.35f, 0.05f, 1f) : new Color(0.25f, 0.42f, 0.12f, 1f));
        font.draw(batch, statusText, 90, 396, 460, Align.center, false);

        // Kolom header
        font.setColor(Color.WHITE);
        font.draw(batch, "RANK", 100, 362);
        font.draw(batch, "USERNAME PEMAIN", 170, 362);
        font.draw(batch, "SKOR", 450, 362, 90, Align.right, false);

        // Isi tabel leaderboard
        if (entries.isEmpty()) {
            font.setColor(0.23f, 0.15f, 0.09f, 1f);
            String emptyMsg = loading ? "Mengambil data dari database..." : "Belum ada data skor di leaderboard.";
            font.draw(batch, emptyMsg, 90, 260, 460, Align.center, false);
        } else {
            for (int i = 0; i < maxRows; i++) {
                ScoreEntry entry = entries.get(i);
                float rowY = 318 - i * 24;

                if (i == 0) font.setColor(0.60f, 0.40f, 0.00f, 1f);
                else if (i == 1) font.setColor(0.30f, 0.35f, 0.40f, 1f);
                else if (i == 2) font.setColor(0.55f, 0.25f, 0.08f, 1f);
                else font.setColor(0.23f, 0.15f, 0.09f, 1f);

                font.draw(batch, "#" + (i + 1), 104, rowY);
                font.draw(batch, entry.getPlayerName(), 170, rowY);
                font.draw(batch, String.valueOf(entry.getPoint()), 450, rowY, 90, Align.right, false);
            }
        }

        // Petunjuk tombol bawah
        font.setColor(0.23f, 0.15f, 0.09f, 1f);
        String controls = isGameOverMode
                ? "[R] Main Lagi   |   [L] Refresh   |   [Esc] Menu   |   [O] Logout"
                : "[Esc] Kembali ke Menu   |   [L] Refresh Leaderboard";
        font.draw(batch, controls, 70, 68, 500, Align.center, false);

        font.setColor(Color.WHITE);
        batch.end();
    }

    public void dispose() {
        shapeRenderer.dispose();
    }
}
