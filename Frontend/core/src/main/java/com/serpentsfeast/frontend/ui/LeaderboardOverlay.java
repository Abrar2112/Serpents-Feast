package com.serpentsfeast.frontend.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.serpentsfeast.frontend.network.ScoreEntry;

import java.util.ArrayList;
import java.util.List;

/**
 * Panel overlay Leaderboard (Nama & Skor dari database Neon PostgreSQL).
 * Menggunakan tombol klik kursor untuk Main Lagi, Refresh, Menu, dan Exit.
 */
public class LeaderboardOverlay {

    public enum Action {
        NONE,
        PLAY_AGAIN,
        REFRESH,
        MENU,
        EXIT
    }

    private final ShapeRenderer shapeRenderer = new ShapeRenderer();
    private final List<ScoreEntry> entries = new ArrayList<>();
    private String statusText = "";
    private boolean loading = false;

    // Tombol mode Game Over
    private final Rectangle goPlayAgainRect = new Rectangle(86, 48, 114, 34);
    private final Rectangle goRefreshRect = new Rectangle(208, 48, 108, 34);
    private final Rectangle goMenuRect = new Rectangle(324, 48, 108, 34);
    private final Rectangle goExitRect = new Rectangle(440, 48, 114, 34);

    // Tombol mode Standalone Leaderboard (dari Main Menu)
    private final Rectangle lbMenuRect = new Rectangle(112, 48, 224, 34);
    private final Rectangle lbRefreshRect = new Rectangle(352, 48, 176, 34);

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

    public Action handleClick(float worldX, float worldY, boolean isGameOverMode) {
        if (isGameOverMode) {
            if (goPlayAgainRect.contains(worldX, worldY)) return Action.PLAY_AGAIN;
            if (goRefreshRect.contains(worldX, worldY)) return Action.REFRESH;
            if (goMenuRect.contains(worldX, worldY)) return Action.MENU;
            if (goExitRect.contains(worldX, worldY)) return Action.EXIT;
        } else {
            if (lbMenuRect.contains(worldX, worldY)) return Action.MENU;
            if (lbRefreshRect.contains(worldX, worldY)) return Action.REFRESH;
        }
        return Action.NONE;
    }

    public boolean isHoveringButton(float worldX, float worldY, boolean isGameOverMode) {
        return handleClick(worldX, worldY, isGameOverMode) != Action.NONE;
    }

    public void render(
            OrthographicCamera camera,
            SpriteBatch batch,
            BitmapFont font,
            boolean isGameOverMode,
            String currentUsername,
            int lastScore,
            int personalBest,
            float hoverX,
            float hoverY) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        // Backdrop semi-transparan
        shapeRenderer.setColor(0f, 0f, 0f, 0.72f);
        shapeRenderer.rect(0, 0, 640, 512);

        // Panel utama leaderboard (bingkai cokelat, isi warna pasir)
        shapeRenderer.setColor(0.23f, 0.15f, 0.09f, 1f);
        shapeRenderer.rect(66, 30, 508, 440);
        shapeRenderer.setColor(0.91f, 0.83f, 0.63f, 1f);
        shapeRenderer.rect(70, 34, 500, 432);

        // Header tabel
        shapeRenderer.setColor(0.25f, 0.42f, 0.12f, 1f);
        shapeRenderer.rect(90, 344, 460, 26);

        // Highlight baris milik pemain aktif (maksimal 10 baris)
        int maxRows = Math.min(entries.size(), 10);
        for (int i = 0; i < maxRows; i++) {
            float rowY = 326 - i * 22;
            ScoreEntry entry = entries.get(i);
            boolean isCurrentUser = currentUsername != null
                    && entry.getPlayerName() != null
                    && currentUsername.equalsIgnoreCase(entry.getPlayerName());
            if (isCurrentUser) {
                shapeRenderer.setColor(0.72f, 0.80f, 0.46f, 1f);
                shapeRenderer.rect(90, rowY - 16, 460, 20);
            } else if (i % 2 == 1) {
                shapeRenderer.setColor(0.85f, 0.75f, 0.53f, 1f);
                shapeRenderer.rect(90, rowY - 16, 460, 20);
            }
        }

        // Gambar tombol klik kursor di bagian bawah panel
        if (isGameOverMode) {
            drawButtonBox(goPlayAgainRect, 0.25f, 0.46f, 0.15f, goPlayAgainRect.contains(hoverX, hoverY));
            drawButtonBox(goRefreshRect, 0.58f, 0.46f, 0.26f, goRefreshRect.contains(hoverX, hoverY));
            drawButtonBox(goMenuRect, 0.44f, 0.34f, 0.22f, goMenuRect.contains(hoverX, hoverY));
            drawButtonBox(goExitRect, 0.76f, 0.23f, 0.16f, goExitRect.contains(hoverX, hoverY));
        } else {
            drawButtonBox(lbMenuRect, 0.44f, 0.34f, 0.22f, lbMenuRect.contains(hoverX, hoverY));
            drawButtonBox(lbRefreshRect, 0.25f, 0.46f, 0.15f, lbRefreshRect.contains(hoverX, hoverY));
        }
        shapeRenderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        if (isGameOverMode) {
            font.getData().setScale(0.5f);
            font.setColor(0.76f, 0.23f, 0.16f, 1f);
            font.draw(batch, "GAME OVER", 70, 456, 500, Align.center, false);
            font.getData().setScale(0.25f);

            font.setColor(0.23f, 0.15f, 0.09f, 1f);
            String summary = "Pemain: " + (currentUsername != null ? currentUsername : "-")
                    + "   |   Skor: " + lastScore
                    + "   |   Best: " + personalBest;
            font.draw(batch, summary, 70, 422, 500, Align.center, false);
        } else {
            font.getData().setScale(0.5f);
            font.setColor(0.25f, 0.42f, 0.12f, 1f);
            font.draw(batch, "TOP 10 SKOR", 70, 456, 500, Align.center, false);
            font.getData().setScale(0.25f);

            font.setColor(0.23f, 0.15f, 0.09f, 1f);
            font.draw(batch, "Pemain Aktif: " + (currentUsername != null ? currentUsername : "-"), 70, 422, 500, Align.center, false);
        }

        // Status database
        font.setColor(loading ? new Color(0.60f, 0.35f, 0.05f, 1f) : new Color(0.25f, 0.42f, 0.12f, 1f));
        font.draw(batch, statusText, 90, 398, 460, Align.center, false);

        // Kolom header
        font.setColor(Color.WHITE);
        font.draw(batch, "RANK", 100, 362);
        font.draw(batch, "USERNAME PEMAIN", 170, 362);
        font.draw(batch, "SKOR", 450, 362, 90, Align.right, false);

        // Isi tabel leaderboard
        if (entries.isEmpty()) {
            font.setColor(0.23f, 0.15f, 0.09f, 1f);
            String emptyMsg = loading ? "Mengambil data dari database..." : "Belum ada data skor di leaderboard.";
            font.draw(batch, emptyMsg, 90, 240, 460, Align.center, false);
        } else {
            for (int i = 0; i < maxRows; i++) {
                ScoreEntry entry = entries.get(i);
                float rowY = 326 - i * 22;

                if (i == 0) font.setColor(0.60f, 0.40f, 0.00f, 1f);
                else if (i == 1) font.setColor(0.30f, 0.35f, 0.40f, 1f);
                else if (i == 2) font.setColor(0.55f, 0.25f, 0.08f, 1f);
                else font.setColor(0.23f, 0.15f, 0.09f, 1f);

                font.draw(batch, "#" + (i + 1), 104, rowY);
                font.draw(batch, entry.getPlayerName(), 170, rowY);
                font.draw(batch, String.valueOf(entry.getPoint()), 450, rowY, 90, Align.right, false);
            }
        }

        // Label tombol bawah
        font.setColor(Color.WHITE);
        if (isGameOverMode) {
            font.draw(batch, "MAIN LAGI", goPlayAgainRect.x, goPlayAgainRect.y + 23, goPlayAgainRect.width, Align.center, false);
            font.draw(batch, "REFRESH", goRefreshRect.x, goRefreshRect.y + 23, goRefreshRect.width, Align.center, false);
            font.draw(batch, "MENU", goMenuRect.x, goMenuRect.y + 23, goMenuRect.width, Align.center, false);
            font.draw(batch, "EXIT", goExitRect.x, goExitRect.y + 23, goExitRect.width, Align.center, false);
        } else {
            font.draw(batch, "KEMBALI KE MENU", lbMenuRect.x, lbMenuRect.y + 23, lbMenuRect.width, Align.center, false);
            font.draw(batch, "REFRESH", lbRefreshRect.x, lbRefreshRect.y + 23, lbRefreshRect.width, Align.center, false);
        }

        font.setColor(Color.WHITE);
        batch.end();
    }

    private void drawButtonBox(Rectangle rect, float r, float g, float b, boolean hovered) {
        shapeRenderer.setColor(0.23f, 0.15f, 0.09f, 1f);
        shapeRenderer.rect(rect.x - 2, rect.y - 2, rect.width + 4, rect.height + 4);
        float boost = hovered ? 0.10f : 0f;
        shapeRenderer.setColor(Math.min(1f, r + boost), Math.min(1f, g + boost), Math.min(1f, b + boost), 1f);
        shapeRenderer.rect(rect.x, rect.y, rect.width, rect.height);
    }

    public void dispose() {
        shapeRenderer.dispose();
    }
}
