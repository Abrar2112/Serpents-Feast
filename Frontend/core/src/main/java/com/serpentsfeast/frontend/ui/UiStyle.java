package com.serpentsfeast.frontend.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

/**
 * Sistem desain UI terpadu untuk Serpent's Feast (kartu membulat, tombol 3D bevel,
 * input field modern, slider volume interaktif, dan tipografi berbayangan).
 * 100% kompatibel dengan Desktop (LWJGL3) dan HTML/GWT (WebGL).
 */
public final class UiStyle {

    public static final float DEFAULT_FONT_SCALE = 0.25f;

    // Palet warna tema hutan zamrud + perkamen hangat senada cover game
    public static final Color TEXT_DARK = new Color(0.20f, 0.13f, 0.07f, 1f);
    public static final Color TEXT_MUTED = new Color(0.46f, 0.36f, 0.24f, 1f);
    public static final Color TEXT_TITLE_GREEN = new Color(0.18f, 0.44f, 0.18f, 1f);
    public static final Color TEXT_TITLE_CRIMSON = new Color(0.76f, 0.20f, 0.14f, 1f);
    public static final Color TEXT_SUCCESS = new Color(0.15f, 0.46f, 0.16f, 1f);
    public static final Color TEXT_ERROR = new Color(0.72f, 0.13f, 0.11f, 1f);
    public static final Color TEXT_GOLD = new Color(0.98f, 0.89f, 0.48f, 1f);

    private UiStyle() {}

    /**
     * Menggambar persegi panjang bersudut membulat (pastikan ShapeRenderer sudah begin(Filled)).
     */
    public static void drawRoundedRect(ShapeRenderer sr, float x, float y, float w, float h, float radius) {
        if (w <= 0f || h <= 0f) return;
        float r = Math.min(radius, Math.min(w, h) * 0.5f);
        if (r <= 0.5f) {
            sr.rect(x, y, w, h);
            return;
        }
        sr.rect(x + r, y, w - 2f * r, h);
        sr.rect(x, y + r, r, h - 2f * r);
        sr.rect(x + w - r, y + r, r, h - 2f * r);
        sr.circle(x + r, y + r, r, 12);
        sr.circle(x + w - r, y + r, r, 12);
        sr.circle(x + r, y + h - r, r, 12);
        sr.circle(x + w - r, y + h - r, r, 12);
    }

    /**
     * Latar belakang hutan zamrud berlapis dengan partikel cahaya emas lembut.
     */
    public static void drawAmbientBackdrop(ShapeRenderer sr, float width, float height, float time) {
        // Pita kedalaman warna latar
        sr.setColor(0.08f, 0.21f, 0.14f, 1f);
        sr.rect(0, 0, width, height);
        sr.setColor(0.11f, 0.27f, 0.18f, 0.55f);
        sr.rect(0, height * 0.30f, width, height * 0.44f);
        sr.setColor(0.14f, 0.33f, 0.22f, 0.35f);
        sr.rect(0, height * 0.72f, width, height * 0.28f);

        // Titik cahaya kunang-kunang hangat di pinggiran layar
        for (int i = 0; i < 12; i++) {
            float seed = i * 1.73f;
            float px = ((i * 59f + MathUtils.sin(time * 0.8f + seed) * 18f) % width + width) % width;
            float py = ((i * 43f + time * (9f + (i % 4) * 3f)) % (height + 20f)) - 10f;
            float glow = 0.18f + 0.24f * (0.5f + 0.5f * MathUtils.sin(time * 2.2f + seed));
            sr.setColor(0.96f, 0.88f, 0.44f, glow);
            sr.circle(px, py, 2.2f + (i % 3) * 0.9f, 8);
        }
    }

    /**
     * Kartu perkamen utama dengan bayangan jatuh, bingkai kayu gelap, lis emas, dan kilau atas.
     */
    public static void drawCard(ShapeRenderer sr, float x, float y, float w, float h, float radius) {
        // Bayangan jatuh lembut
        sr.setColor(0.02f, 0.06f, 0.04f, 0.42f);
        drawRoundedRect(sr, x + 5f, y - 6f, w, h, radius + 2f);

        // Bingkai kayu cokelat tua
        sr.setColor(0.20f, 0.12f, 0.06f, 1f);
        drawRoundedRect(sr, x, y, w, h, radius);

        // Lis emas hangat di dalam bingkai
        sr.setColor(0.78f, 0.63f, 0.34f, 1f);
        drawRoundedRect(sr, x + 3f, y + 3f, w - 6f, h - 6f, Math.max(2f, radius - 2f));

        // Isi perkamen cerah hangat
        sr.setColor(0.95f, 0.89f, 0.74f, 1f);
        drawRoundedRect(sr, x + 5f, y + 5f, w - 10f, h - 10f, Math.max(2f, radius - 3f));

        // Kilau tipis di bagian atas kartu
        sr.setColor(1f, 0.98f, 0.90f, 0.38f);
        drawRoundedRect(sr, x + 10f, y + h - 22f, w - 20f, 12f, 5f);
    }

    /**
     * Sub-panel cekung di dalam kartu (untuk kriteria password, panel audio, ringkasan skor).
     */
    public static void drawInsetPanel(ShapeRenderer sr, float x, float y, float w, float h, float radius) {
        sr.setColor(0.75f, 0.64f, 0.44f, 1f);
        drawRoundedRect(sr, x, y, w, h, radius);
        sr.setColor(0.89f, 0.81f, 0.61f, 1f);
        drawRoundedRect(sr, x + 1.5f, y + 1.5f, w - 3f, h - 3f, Math.max(2f, radius - 1f));
    }

    /**
     * Tombol 3D membulat dengan bayangan, bevel bawah, efek angkat saat hover, dan kilau atas.
     */
    public static void drawButton(
            ShapeRenderer sr,
            Rectangle rect,
            float r,
            float g,
            float b,
            boolean hovered,
            boolean enabled) {
        float radius = Math.min(9f, rect.height * 0.30f);
        float liftY = (hovered && enabled) ? 1.2f : 0f;
        float x = rect.x;
        float y = rect.y + liftY;
        float w = rect.width;
        float h = rect.height;

        // Bayangan jatuh tombol
        sr.setColor(0.08f, 0.05f, 0.02f, hovered && enabled ? 0.34f : 0.24f);
        drawRoundedRect(sr, x + 1f, rect.y - 3f, w, h, radius);

        // Outline gelap rapi
        sr.setColor(0.18f, 0.11f, 0.06f, 1f);
        drawRoundedRect(sr, x - 1.5f, y - 1.5f, w + 3f, h + 3f, radius + 1f);

        float boost = (hovered && enabled) ? 0.11f : 0f;
        float baseR = Math.min(1f, r + boost);
        float baseG = Math.min(1f, g + boost);
        float baseB = Math.min(1f, b + boost);
        if (!enabled) {
            baseR = 0.50f;
            baseG = 0.46f;
            baseB = 0.39f;
        }

        // Lapisan bevel bawah (lebih gelap untuk kesan 3D)
        sr.setColor(baseR * 0.72f, baseG * 0.72f, baseB * 0.72f, 1f);
        drawRoundedRect(sr, x, y, w, h, radius);

        // Permukaan utama tombol
        float bevel = 3.2f;
        sr.setColor(baseR, baseG, baseB, 1f);
        drawRoundedRect(sr, x, y + bevel, w, Math.max(4f, h - bevel), Math.max(2f, radius - 1f));

        // Kilau glossy tipis di sisi atas tombol
        if (enabled && h >= 22f) {
            sr.setColor(1f, 1f, 1f, hovered ? 0.26f : 0.16f);
            drawRoundedRect(sr, x + 5f, y + h - 9f, w - 10f, 5f, 2.5f);
        }
    }

    /**
     * Kotak input teks modern bersudut membulat dengan cincin fokus zamrud.
     */
    public static void drawInputBox(ShapeRenderer sr, Rectangle rect, boolean focused, boolean hovered) {
        float radius = 8f;
        if (focused) {
            // Cahaya fokus hijau zamrud
            sr.setColor(0.20f, 0.62f, 0.28f, 0.35f);
            drawRoundedRect(sr, rect.x - 3f, rect.y - 3f, rect.width + 6f, rect.height + 6f, radius + 2f);
            sr.setColor(0.18f, 0.52f, 0.22f, 1f);
        } else if (hovered) {
            sr.setColor(0.48f, 0.36f, 0.20f, 1f);
        } else {
            sr.setColor(0.62f, 0.50f, 0.32f, 1f);
        }
        drawRoundedRect(sr, rect.x - 1.5f, rect.y - 1.5f, rect.width + 3f, rect.height + 3f, radius + 1f);

        // Isi krem cerah
        sr.setColor(focused ? 1f : 0.98f, focused ? 0.99f : 0.95f, focused ? 0.94f : 0.86f, 1f);
        drawRoundedRect(sr, rect.x, rect.y, rect.width, rect.height, radius);
    }

    /**
     * Slider volume interaktif (track membulat + isi warna zamrud + kenop bundar).
     */
    public static void drawSlider(
            ShapeRenderer sr,
            Rectangle trackRect,
            float value,
            boolean muted,
            boolean hovered,
            boolean dragging) {
        float clamped = MathUtils.clamp(value, 0f, 1f);
        float trackH = trackRect.height;
        float trackR = trackH * 0.5f;

        // Track latar cekung
        sr.setColor(0.24f, 0.16f, 0.10f, 1f);
        drawRoundedRect(sr, trackRect.x - 1f, trackRect.y - 1f, trackRect.width + 2f, trackH + 2f, trackR + 1f);
        sr.setColor(0.36f, 0.27f, 0.17f, 1f);
        drawRoundedRect(sr, trackRect.x, trackRect.y, trackRect.width, trackH, trackR);

        // Isi progress volume
        float fillW = trackRect.width * clamped;
        if (fillW > 2f) {
            if (muted) {
                sr.setColor(0.58f, 0.50f, 0.38f, 1f);
            } else {
                sr.setColor(0.24f, 0.66f, 0.28f, 1f);
            }
            drawRoundedRect(sr, trackRect.x, trackRect.y, Math.max(trackH, fillW), trackH, trackR);
        }

        // Kenop bundar slider
        float knobX = trackRect.x + fillW;
        float knobY = trackRect.y + trackH * 0.5f;
        float knobR = (hovered || dragging) ? 8.2f : 6.8f;

        sr.setColor(0.12f, 0.08f, 0.04f, 0.35f);
        sr.circle(knobX + 1f, knobY - 1.5f, knobR + 0.8f, 14);

        sr.setColor(0.20f, 0.12f, 0.06f, 1f);
        sr.circle(knobX, knobY, knobR, 14);

        if (muted) {
            sr.setColor(0.76f, 0.70f, 0.58f, 1f);
        } else if (hovered || dragging) {
            sr.setColor(1f, 0.94f, 0.58f, 1f);
        } else {
            sr.setColor(0.98f, 0.89f, 0.52f, 1f);
        }
        sr.circle(knobX, knobY, knobR - 1.8f, 14);
    }

    public static boolean isSliderHit(Rectangle trackRect, float worldX, float worldY) {
        return worldX >= trackRect.x - 10f
            && worldX <= trackRect.x + trackRect.width + 10f
            && worldY >= trackRect.y - 9f
            && worldY <= trackRect.y + trackRect.height + 9f;
    }

    public static float computeSliderValue(Rectangle trackRect, float worldX) {
        if (trackRect.width <= 0f) return 0f;
        return MathUtils.clamp((worldX - trackRect.x) / trackRect.width, 0f, 1f);
    }

    /**
     * Menggambar judul dengan bayangan halus dan mengembalikan skala font ke standar.
     */
    public static void drawTitle(
            SpriteBatch batch,
            BitmapFont font,
            String text,
            float x,
            float y,
            float width,
            float scale,
            Color mainColor) {
        font.getData().setScale(scale);
        font.setColor(0.12f, 0.08f, 0.04f, 0.32f);
        font.draw(batch, text, x + 2f, y - 2.5f, width, Align.center, false);
        font.setColor(mainColor);
        font.draw(batch, text, x, y, width, Align.center, false);
        font.getData().setScale(DEFAULT_FONT_SCALE);
        font.setColor(Color.WHITE);
    }

    /**
     * Menggambar label tombol terpusat dengan bayangan tipis agar teks lebih tajam.
     */
    public static void drawButtonLabel(
            SpriteBatch batch,
            BitmapFont font,
            String text,
            Rectangle rect,
            float scale,
            boolean hovered,
            boolean enabled) {
        font.getData().setScale(scale);
        float liftY = (hovered && enabled) ? 1.2f : 0f;
        float textY = rect.y + liftY + rect.height * 0.5f + font.getCapHeight() * 0.5f + 1f;
        font.setColor(0.08f, 0.05f, 0.02f, 0.45f);
        font.draw(batch, text, rect.x + 1f, textY - 1.2f, rect.width, Align.center, false);
        font.setColor(enabled ? Color.WHITE : new Color(0.88f, 0.85f, 0.78f, 1f));
        font.draw(batch, text, rect.x, textY, rect.width, Align.center, false);
        font.getData().setScale(DEFAULT_FONT_SCALE);
        font.setColor(Color.WHITE);
    }
}
