package com.serpentsfeast.frontend.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.serpentsfeast.frontend.systems.AssetManager;

/**
 * Modal Panduan Cara Bermain Serpent's Feast (dibuka lewat tombol ikon buku).
 * Menampilkan tabel kontrol bergaya keycap modern (WASD, Panah, P, M, Mouse)
 * serta panduan item power-up & rintangan menggunakan sprite asli game.
 */
public class GuideOverlay {

    private final ShapeRenderer shapeRenderer = new ShapeRenderer();

    private final Rectangle cardRect = new Rectangle(40, 20, 560, 472);
    private final Rectangle tabControlsRect = new Rectangle(68, 408, 250, 30);
    private final Rectangle tabItemsRect = new Rectangle(322, 408, 250, 30);
    private final Rectangle closeBtnRect = new Rectangle(206, 36, 228, 38);

    private boolean open = false;
    private boolean itemsTab = false;

    private static final String[] CONTROL_LABELS = new String[] {
        "Gerak ke Atas",
        "Gerak ke Bawah",
        "Gerak ke Kiri",
        "Gerak ke Kanan",
        "Pause / Lanjut Main",
        "Mute / Unmute Audio",
        "Menu & Slider Volume"
    };

    private static final String[] PRIMARY_KEYS = new String[] {
        "W", "S", "A", "D", "P", "M", ""
    };

    private static final String[] ALT_MOUSE_LABELS = new String[] {
        "", "", "", "", "Tombol PAUSE", "Tombol MUTE", "Klik / Geser"
    };

    private static final String[] ITEM_KEYS = new String[] {
        "apple", "boost", "shrink", "slow", "stone", "bomb"
    };

    private static final String[] ITEM_TITLES = new String[] {
        "Apel (+10 Poin | Stage 2 di Skor 200)",
        "Power-Up: Boost (10 Detik)",
        "Power-Up: Body Shrinkage",
        "Power-Up: Time Slows Down (10 Detik)",
        "Rintangan: Batu Statis & Patroli",
        "Rintangan: Bom Waktu (4 Detik)"
    };

    private static final String[] ITEM_DESCS = new String[] {
        "Memperpanjang ular +1 segmen; skor 200 membuka arena Stage 2.",
        "Mempercepat laju gerak ular sementara (memudar dalam 10 detik).",
        "Menyusutkan panjang tubuh ular sebanyak 2 segmen.",
        "Memperlambat laju gerak ular selama 10 detik agar mudah belok.",
        "Tabrakan fatal: ular memantul mundur & pusing (Game Over).",
        "Meledak di zona merah 3x3 petak! Di Stage 2 ada 2 bom aktif."
    };

    public boolean isOpen() {
        return open;
    }

    public void open() {
        this.open = true;
        this.itemsTab = false;
    }

    public void close() {
        this.open = false;
    }

    public boolean isHoveringInteractive(float worldX, float worldY) {
        if (!open) return false;
        return tabControlsRect.contains(worldX, worldY)
            || tabItemsRect.contains(worldX, worldY)
            || closeBtnRect.contains(worldX, worldY);
    }

    /**
     * Menangani klik pada modal panduan. Mengembalikan true jika event dikonsumsi modal.
     */
    public boolean handleClick(float worldX, float worldY) {
        if (!open) return false;

        if (tabControlsRect.contains(worldX, worldY)) {
            itemsTab = false;
            return true;
        }
        if (tabItemsRect.contains(worldX, worldY)) {
            itemsTab = true;
            return true;
        }
        if (closeBtnRect.contains(worldX, worldY) || !cardRect.contains(worldX, worldY)) {
            open = false;
            return true;
        }
        return true;
    }

    public void render(
            OrthographicCamera camera,
            SpriteBatch batch,
            BitmapFont font,
            float hoverX,
            float hoverY) {
        if (!open) return;

        boolean hoverTabControls = tabControlsRect.contains(hoverX, hoverY);
        boolean hoverTabItems = tabItemsRect.contains(hoverX, hoverY);
        boolean hoverClose = closeBtnRect.contains(hoverX, hoverY);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Backdrop gelap semi-transparan
        shapeRenderer.setColor(0.02f, 0.07f, 0.04f, 0.78f);
        shapeRenderer.rect(0, 0, 640, 512);

        // Kartu utama buku panduan
        UiStyle.drawCard(shapeRenderer, cardRect.x, cardRect.y, cardRect.width, cardRect.height, 14f);

        // Segmented tab Kontrol vs Item & Rintangan
        UiStyle.drawInsetPanel(shapeRenderer, 64f, 404f, 512f, 38f, 10f);
        UiStyle.drawButton(shapeRenderer, tabControlsRect,
                !itemsTab ? 0.18f : 0.62f,
                !itemsTab ? 0.50f : 0.52f,
                !itemsTab ? 0.22f : 0.36f,
                hoverTabControls, true);
        UiStyle.drawButton(shapeRenderer, tabItemsRect,
                itemsTab ? 0.18f : 0.62f,
                itemsTab ? 0.50f : 0.52f,
                itemsTab ? 0.22f : 0.36f,
                hoverTabItems, true);

        // Wadah konten utama
        UiStyle.drawInsetPanel(shapeRenderer, 64f, 88f, 512f, 306f, 10f);

        if (!itemsTab) {
            renderControlsShapes();
        } else {
            renderItemsShapes();
        }

        // Tombol tutup di bawah
        UiStyle.drawButton(shapeRenderer, closeBtnRect, 0.18f, 0.52f, 0.22f, hoverClose, true);

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // Render teks & sprite item
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        UiStyle.drawTitle(batch, font, "PANDUAN BERMAIN", cardRect.x, 476f, cardRect.width, 0.44f, UiStyle.TEXT_TITLE_GREEN);
        UiStyle.drawButtonLabel(batch, font, "KONTROL & TOMBOL", tabControlsRect, 0.22f, hoverTabControls, true);
        UiStyle.drawButtonLabel(batch, font, "ITEM & RINTANGAN", tabItemsRect, 0.22f, hoverTabItems, true);

        if (!itemsTab) {
            renderControlsTexts(batch, font);
        } else {
            renderItemsContent(batch, font);
        }

        UiStyle.drawButtonLabel(batch, font, "MENGERTI & TUTUP", closeBtnRect, 0.23f, hoverClose, true);

        font.getData().setScale(UiStyle.DEFAULT_FONT_SCALE);
        font.setColor(Color.WHITE);
        batch.end();
    }

    private void renderControlsShapes() {
        // Header tabel hijau zamrud
        shapeRenderer.setColor(0.18f, 0.44f, 0.20f, 1f);
        UiStyle.drawRoundedRect(shapeRenderer, 68f, 362f, 504f, 28f, 7f);

        // 7 baris kontrol bergaya tabel keybinding modern
        float startTop = 356f;
        float rowStep = 37.5f;
        for (int i = 0; i < CONTROL_LABELS.length; i++) {
            float rowY = startTop - (i + 1) * rowStep + 4f;
            float rowH = 33f;
            float centerY = rowY + rowH * 0.5f;

            if (i % 2 == 0) {
                shapeRenderer.setColor(0.95f, 0.89f, 0.74f, 0.90f);
            } else {
                shapeRenderer.setColor(0.91f, 0.84f, 0.66f, 0.72f);
            }
            UiStyle.drawRoundedRect(shapeRenderer, 70f, rowY, 500f, rowH, 6f);

            // Kolom KEYBOARD (keycap 3D untuk W, S, A, D, P, M)
            if (!PRIMARY_KEYS[i].isEmpty()) {
                UiStyle.drawKeycap(shapeRenderer, 336f, centerY, 34f, 24f);
            }

            // Kolom ALTERNATIF / MOUSE
            if (i < 4) {
                // Keycap panah (Atas=0, Bawah=1, Kiri=2, Kanan=3)
                UiStyle.drawKeycap(shapeRenderer, 488f, centerY, 34f, 24f);
                UiStyle.drawArrowIcon(shapeRenderer, 488f, centerY + 1.2f, 10f, i);
            } else {
                // Ikon mouse klik kiri di samping label tombol HUD/Menu
                UiStyle.drawMouseIcon(shapeRenderer, 434f, centerY);
            }
        }
    }

    private void renderControlsTexts(SpriteBatch batch, BitmapFont font) {
        // Header kolom
        font.getData().setScale(0.21f);
        font.setColor(Color.WHITE);
        font.draw(batch, "AKSI", 84f, 381f);
        font.draw(batch, "KEYBOARD", 276f, 381f, 120f, Align.center, false);
        font.draw(batch, "ALT / MOUSE", 418f, 381f, 144f, Align.center, false);

        float startTop = 356f;
        float rowStep = 37.5f;
        for (int i = 0; i < CONTROL_LABELS.length; i++) {
            float rowY = startTop - (i + 1) * rowStep + 4f;
            float rowH = 33f;
            float centerY = rowY + rowH * 0.5f;

            font.getData().setScale(0.21f);
            float textY = centerY + font.getCapHeight() * 0.5f + 1f;

            // Nama aksi
            font.setColor(UiStyle.TEXT_DARK);
            font.draw(batch, CONTROL_LABELS[i], 84f, textY);

            // Huruf pada keycap utama
            if (!PRIMARY_KEYS[i].isEmpty()) {
                font.getData().setScale(0.22f);
                float keyY = centerY + font.getCapHeight() * 0.5f + 2f;
                font.setColor(UiStyle.TEXT_TITLE_GREEN);
                font.draw(batch, PRIMARY_KEYS[i], 316f, keyY, 40f, Align.center, false);
            } else {
                font.setColor(UiStyle.TEXT_MUTED);
                font.draw(batch, "-", 316f, textY, 40f, Align.center, false);
            }

            // Label mouse untuk baris Pause / Mute / Menu
            if (i >= 4) {
                font.getData().setScale(0.19f);
                float altY = centerY + font.getCapHeight() * 0.5f + 1f;
                font.setColor(UiStyle.TEXT_DARK);
                font.draw(batch, ALT_MOUSE_LABELS[i], 448f, altY);
            }
        }
    }

    private void renderItemsShapes() {
        float startTop = 388f;
        float rowStep = 48.5f;
        for (int i = 0; i < ITEM_KEYS.length; i++) {
            float rowY = startTop - (i + 1) * rowStep + 4f;
            float rowH = 44f;

            if (i >= 4) {
                // Baris rintangan diberi sedikit semburat hangat merah-pasir
                shapeRenderer.setColor(0.95f, 0.85f, 0.72f, 0.92f);
            } else if (i % 2 == 0) {
                shapeRenderer.setColor(0.96f, 0.91f, 0.76f, 0.92f);
            } else {
                shapeRenderer.setColor(0.92f, 0.86f, 0.68f, 0.85f);
            }
            UiStyle.drawRoundedRect(shapeRenderer, 72f, rowY, 496f, rowH, 7f);

            // Latar kotak kecil untuk sprite item
            shapeRenderer.setColor(0.82f, 0.72f, 0.52f, 1f);
            UiStyle.drawRoundedRect(shapeRenderer, 80f, rowY + 5f, 34f, 34f, 6f);
        }
    }

    private void renderItemsContent(SpriteBatch batch, BitmapFont font) {
        AssetManager assets = AssetManager.getInstance();
        float startTop = 388f;
        float rowStep = 48.5f;

        for (int i = 0; i < ITEM_KEYS.length; i++) {
            float rowY = startTop - (i + 1) * rowStep + 4f;
            Texture tex = assets.getTexture(ITEM_KEYS[i]);
            if (tex != null) {
                batch.setColor(Color.WHITE);
                batch.draw(tex, 83f, rowY + 8f, 28f, 28f);
            }

            font.getData().setScale(0.21f);
            font.setColor(i >= 4 ? UiStyle.TEXT_TITLE_CRIMSON : UiStyle.TEXT_TITLE_GREEN);
            font.draw(batch, ITEM_TITLES[i], 124f, rowY + 38f);

            font.getData().setScale(0.185f);
            font.setColor(UiStyle.TEXT_DARK);
            font.draw(batch, ITEM_DESCS[i], 124f, rowY + 19f);
        }
    }

    public void dispose() {
        shapeRenderer.dispose();
    }
}
