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
 * Dilengkapi desain kartu perkamen modern, lencana medali Top 3, highlight pemain aktif,
 * dan tombol 3D klik kursor untuk Main Lagi, Refresh, Menu, dan Keluar.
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
    private final Rectangle goPlayAgainRect = new Rectangle(80, 40, 118, 36);
    private final Rectangle goRefreshRect = new Rectangle(206, 40, 110, 36);
    private final Rectangle goMenuRect = new Rectangle(324, 40, 110, 36);
    private final Rectangle goExitRect = new Rectangle(442, 40, 118, 36);

    // Tombol mode Standalone Leaderboard (dari Main Menu)
    private final Rectangle lbMenuRect = new Rectangle(104, 40, 232, 36);
    private final Rectangle lbRefreshRect = new Rectangle(352, 40, 184, 36);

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

        // Backdrop gelap semi-transparan
        shapeRenderer.setColor(0.03f, 0.08f, 0.05f, isGameOverMode ? 0.76f : 0.40f);
        shapeRenderer.rect(0, 0, 640, 512);

        // Kartu utama leaderboard
        UiStyle.drawCard(shapeRenderer, 54f, 20f, 532f, 472f, 14f);

        // Pill ringkasan pemain & skor
        UiStyle.drawInsetPanel(shapeRenderer, 80f, 408f, 480f, 28f, 8f);

        // Wadah tabel leaderboard
        UiStyle.drawInsetPanel(shapeRenderer, 80f, 94f, 480f, 282f, 10f);

        // Header tabel hijau zamrud membulat
        shapeRenderer.setColor(0.18f, 0.44f, 0.20f, 1f);
        UiStyle.drawRoundedRect(shapeRenderer, 84f, 344f, 472f, 28f, 7f);

        // Baris tabel (zebra + highlight pemain aktif + medali Top 3)
        int maxRows = Math.min(entries.size(), 10);
        for (int i = 0; i < maxRows; i++) {
            float rowTop = 338f - i * 24f;
            float rowBoxY = rowTop - 20f;
            ScoreEntry entry = entries.get(i);
            boolean isCurrentUser = currentUsername != null
                    && entry.getPlayerName() != null
                    && currentUsername.equalsIgnoreCase(entry.getPlayerName());

            if (isCurrentUser) {
                shapeRenderer.setColor(0.68f, 0.84f, 0.46f, 0.95f);
                UiStyle.drawRoundedRect(shapeRenderer, 86f, rowBoxY, 468f, 22f, 5f);
            } else if (i % 2 == 0) {
                shapeRenderer.setColor(0.95f, 0.89f, 0.73f, 0.85f);
                UiStyle.drawRoundedRect(shapeRenderer, 86f, rowBoxY, 468f, 22f, 5f);
            }

            // Lencana medali bulat untuk peringkat 1, 2, 3
            if (i < 3) {
                float badgeX = 104f;
                float badgeY = rowBoxY + 11f;
                shapeRenderer.setColor(0.20f, 0.12f, 0.06f, 0.90f);
                shapeRenderer.circle(badgeX, badgeY, 8.5f, 14);
                if (i == 0) {
                    shapeRenderer.setColor(0.96f, 0.77f, 0.16f, 1f); // Emas
                } else if (i == 1) {
                    shapeRenderer.setColor(0.76f, 0.80f, 0.85f, 1f); // Perak
                } else {
                    shapeRenderer.setColor(0.82f, 0.50f, 0.24f, 1f); // Perunggu
                }
                shapeRenderer.circle(badgeX, badgeY, 7.0f, 14);
            }
        }

        // Tombol 3D di bagian bawah panel
        boolean hoverPlayAgain = isGameOverMode && goPlayAgainRect.contains(hoverX, hoverY);
        boolean hoverGoRefresh = isGameOverMode && goRefreshRect.contains(hoverX, hoverY);
        boolean hoverGoMenu = isGameOverMode && goMenuRect.contains(hoverX, hoverY);
        boolean hoverGoExit = isGameOverMode && goExitRect.contains(hoverX, hoverY);
        boolean hoverLbMenu = !isGameOverMode && lbMenuRect.contains(hoverX, hoverY);
        boolean hoverLbRefresh = !isGameOverMode && lbRefreshRect.contains(hoverX, hoverY);

        if (isGameOverMode) {
            UiStyle.drawButton(shapeRenderer, goPlayAgainRect, 0.18f, 0.52f, 0.22f, hoverPlayAgain, true);
            UiStyle.drawButton(shapeRenderer, goRefreshRect, 0.66f, 0.50f, 0.22f, hoverGoRefresh, true);
            UiStyle.drawButton(shapeRenderer, goMenuRect, 0.46f, 0.35f, 0.22f, hoverGoMenu, true);
            UiStyle.drawButton(shapeRenderer, goExitRect, 0.74f, 0.22f, 0.16f, hoverGoExit, true);
        } else {
            UiStyle.drawButton(shapeRenderer, lbMenuRect, 0.46f, 0.35f, 0.22f, hoverLbMenu, true);
            UiStyle.drawButton(shapeRenderer, lbRefreshRect, 0.18f, 0.52f, 0.22f, hoverLbRefresh, true);
        }

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // Render teks & tipografi
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        if (isGameOverMode) {
            UiStyle.drawTitle(batch, font, "GAME OVER", 70f, 476f, 500f, 0.48f, UiStyle.TEXT_TITLE_CRIMSON);

            font.getData().setScale(0.22f);
            font.setColor(UiStyle.TEXT_DARK);
            String summary = "Pemain: " + (currentUsername != null ? currentUsername : "-")
                    + "   |   Skor: " + lastScore
                    + "   |   Best: " + personalBest;
            font.draw(batch, summary, 84f, 428f, 472f, Align.center, false);
        } else {
            UiStyle.drawTitle(batch, font, "TOP 10 LEADERBOARD", 70f, 476f, 500f, 0.44f, UiStyle.TEXT_TITLE_GREEN);

            font.getData().setScale(0.22f);
            font.setColor(UiStyle.TEXT_DARK);
            String summary = "Pemain Aktif: " + (currentUsername != null ? currentUsername : "-")
                    + "   |   High Score: " + personalBest;
            font.draw(batch, summary, 84f, 428f, 472f, Align.center, false);
        }

        // Status database
        font.getData().setScale(0.20f);
        font.setColor(loading ? new Color(0.62f, 0.36f, 0.06f, 1f) : UiStyle.TEXT_SUCCESS);
        font.draw(batch, statusText, 84f, 398f, 472f, Align.center, false);

        // Header kolom tabel
        font.getData().setScale(0.22f);
        font.setColor(Color.WHITE);
        font.draw(batch, "RANK", 96f, 364f);
        font.draw(batch, "PEMAIN", 168f, 364f);
        font.draw(batch, "SKOR", 446f, 364f, 96f, Align.right, false);

        // Isi tabel
        if (entries.isEmpty()) {
            font.getData().setScale(0.23f);
            font.setColor(UiStyle.TEXT_MUTED);
            String emptyMsg = loading ? "Mengambil data dari database..." : "Belum ada data skor di leaderboard.";
            font.draw(batch, emptyMsg, 84f, 232f, 472f, Align.center, false);
        } else {
            font.getData().setScale(0.22f);
            for (int i = 0; i < maxRows; i++) {
                ScoreEntry entry = entries.get(i);
                float rowTop = 338f - i * 24f;
                float textY = rowTop - 4f;

                if (i < 3) {
                    font.setColor(0.18f, 0.11f, 0.05f, 1f);
                    font.draw(batch, String.valueOf(i + 1), 94f, textY, 20f, Align.center, false);
                } else {
                    font.setColor(UiStyle.TEXT_MUTED);
                    font.draw(batch, "#" + (i + 1), 94f, textY, 26f, Align.center, false);
                }

                if (i == 0) {
                    font.setColor(0.56f, 0.36f, 0.00f, 1f);
                } else if (i == 1) {
                    font.setColor(0.24f, 0.30f, 0.36f, 1f);
                } else if (i == 2) {
                    font.setColor(0.52f, 0.24f, 0.08f, 1f);
                } else {
                    font.setColor(UiStyle.TEXT_DARK);
                }

                font.draw(batch, entry.getPlayerName(), 168f, textY);
                font.draw(batch, String.valueOf(entry.getPoint()), 446f, textY, 96f, Align.right, false);
            }
        }

        // Label tombol bawah
        if (isGameOverMode) {
            UiStyle.drawButtonLabel(batch, font, "MAIN LAGI", goPlayAgainRect, 0.22f, hoverPlayAgain, true);
            UiStyle.drawButtonLabel(batch, font, "REFRESH", goRefreshRect, 0.22f, hoverGoRefresh, true);
            UiStyle.drawButtonLabel(batch, font, "MENU", goMenuRect, 0.22f, hoverGoMenu, true);
            UiStyle.drawButtonLabel(batch, font, "KELUAR", goExitRect, 0.22f, hoverGoExit, true);
        } else {
            UiStyle.drawButtonLabel(batch, font, "KEMBALI KE MENU", lbMenuRect, 0.23f, hoverLbMenu, true);
            UiStyle.drawButtonLabel(batch, font, "REFRESH", lbRefreshRect, 0.23f, hoverLbRefresh, true);
        }

        font.getData().setScale(UiStyle.DEFAULT_FONT_SCALE);
        font.setColor(Color.WHITE);
        batch.end();
    }

    public void dispose() {
        shapeRenderer.dispose();
    }
}
