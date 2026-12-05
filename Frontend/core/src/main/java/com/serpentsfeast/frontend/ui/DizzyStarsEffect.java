package com.serpentsfeast.frontend.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Efek animasi kartun pusing (bintang emas berputar-putar dalam orbit elips 3D)
 * di atas kepala ular saat menabrak rintangan, dinding, atau tubuhnya sendiri.
 */
public class DizzyStarsEffect {

    private static final int STAR_COUNT = 3;
    private static final int STAR_POINTS = 5;
    private static final float ORBIT_RX = 18f;
    private static final float ORBIT_RY = 6.5f;
    private static final float ORBIT_SPEED = 4.9f;
    private static final float POP_IN_DURATION = 0.24f;
    private static final float IMPACT_FLASH_DURATION = 0.26f;
    private static final float SHAKE_DURATION = 0.16f;

    private boolean active = false;
    private float elapsed = 0f;

    // Buffer ringan untuk mengurutkan 3 bintang dari belakang ke depan tanpa alokasi per frame
    private final float[] starX = new float[STAR_COUNT];
    private final float[] starY = new float[STAR_COUNT];
    private final float[] starDepth = new float[STAR_COUNT];
    private final float[] starSpin = new float[STAR_COUNT];
    private final int[] drawOrder = new int[STAR_COUNT];

    public void trigger() {
        this.active = true;
        this.elapsed = 0f;
    }

    public void reset() {
        this.active = false;
        this.elapsed = 0f;
    }

    public boolean isActive() {
        return active;
    }

    public void update(float delta) {
        if (!active) {
            return;
        }
        elapsed += Math.max(0f, delta);
    }

    public float getShakeOffset(float maxPixels) {
        if (!active || elapsed >= SHAKE_DURATION) {
            return 0f;
        }
        float intensity = 1f - (elapsed / SHAKE_DURATION);
        return MathUtils.random(-maxPixels, maxPixels) * intensity * intensity;
    }

    public void render(ShapeRenderer shapeRenderer, float headCenterX, float headCenterY, float maxArenaY) {
        if (!active) {
            return;
        }

        // Pop-in elastis saat tabrakan baru terjadi
        float popProgress = MathUtils.clamp(elapsed / POP_IN_DURATION, 0f, 1f);
        float popScale = popProgress < 0.7f
            ? MathUtils.lerp(0.25f, 1.15f, popProgress / 0.7f)
            : MathUtils.lerp(1.15f, 1.0f, (popProgress - 0.7f) / 0.3f);

        // Pusat orbit bintang berada tepat di atas kepala ular (dijaga agar tidak terpotong HUD atas)
        float wobbleX = MathUtils.sin(elapsed * 9f) * 1.4f;
        float bobY = MathUtils.sin(elapsed * 5.2f) * 1.8f;
        float haloX = headCenterX + wobbleX;
        float haloY = Math.min(maxArenaY - 14f, headCenterY + 18f + bobY);

        // Kemiringan elips bergoyang lembut ala kartun pusing
        float tiltRad = MathUtils.degreesToRadians * (10f * MathUtils.sin(elapsed * 3.8f));
        float cosTilt = MathUtils.cos(tiltRad);
        float sinTilt = MathUtils.sin(tiltRad);

        float rx = ORBIT_RX * popScale;
        float ry = ORBIT_RY * popScale;

        // Hitung posisi masing-masing bintang pada orbit elips miring
        for (int i = 0; i < STAR_COUNT; i++) {
            float angle = elapsed * ORBIT_SPEED + (MathUtils.PI2 * i) / STAR_COUNT;
            float localX = MathUtils.cos(angle) * rx;
            float localY = MathUtils.sin(angle) * ry;
            starX[i] = haloX + localX * cosTilt - localY * sinTilt;
            starY[i] = haloY + localX * sinTilt + localY * cosTilt;
            // depth > 0 berarti di depan (bagian bawah elips), depth < 0 berarti di belakang
            starDepth[i] = -MathUtils.sin(angle);
            starSpin[i] = elapsed * 5.5f + i * 1.4f;
            drawOrder[i] = i;
        }

        // Urutkan belakang -> depan (3 elemen) agar bintang depan menutupi bintang belakang
        for (int a = 0; a < STAR_COUNT - 1; a++) {
            for (int b = a + 1; b < STAR_COUNT; b++) {
                if (starDepth[drawOrder[a]] > starDepth[drawOrder[b]]) {
                    int tmp = drawOrder[a];
                    drawOrder[a] = drawOrder[b];
                    drawOrder[b] = tmp;
                }
            }
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // 1. Kilatan benturan singkat di awal tabrakan (0 .. 0.26 detik)
        if (elapsed < IMPACT_FLASH_DURATION) {
            float t = elapsed / IMPACT_FLASH_DURATION;
            float fade = 1f - t;
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            shapeRenderer.setColor(1f, 0.96f, 0.65f, 0.45f * fade);
            shapeRenderer.circle(headCenterX, headCenterY, 10f + 16f * t, 20);
            shapeRenderer.end();

            shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
            shapeRenderer.setColor(1f, 0.92f, 0.45f, 0.85f * fade);
            int rays = 8;
            for (int r = 0; r < rays; r++) {
                float rayAngle = (MathUtils.PI2 * r) / rays + 0.3f;
                float inner = 8f + 6f * t;
                float outer = 16f + 14f * t;
                shapeRenderer.line(
                    headCenterX + MathUtils.cos(rayAngle) * inner,
                    headCenterY + MathUtils.sin(rayAngle) * inner,
                    headCenterX + MathUtils.cos(rayAngle) * outer,
                    headCenterY + MathUtils.sin(rayAngle) * outer
                );
            }
            shapeRenderer.end();
        }

        // 2. Jalur orbit elips samar (spiral halo) & jejak kilau bintang
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(1f, 0.96f, 0.72f, 0.42f * popProgress);
        int orbitSegs = 28;
        for (int s = 0; s < orbitSegs; s++) {
            float a0 = (MathUtils.PI2 * s) / orbitSegs;
            float a1 = (MathUtils.PI2 * (s + 1)) / orbitSegs;
            float lx0 = MathUtils.cos(a0) * rx;
            float ly0 = MathUtils.sin(a0) * ry;
            float lx1 = MathUtils.cos(a1) * rx;
            float ly1 = MathUtils.sin(a1) * ry;
            shapeRenderer.line(
                haloX + lx0 * cosTilt - ly0 * sinTilt,
                haloY + lx0 * sinTilt + ly0 * cosTilt,
                haloX + lx1 * cosTilt - ly1 * sinTilt,
                haloY + lx1 * sinTilt + ly1 * cosTilt
            );
        }
        shapeRenderer.end();

        // 3. Jejak percikan kecil di belakang setiap bintang + bintang 5 sudut kartun
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < STAR_COUNT; i++) {
            float baseAngle = elapsed * ORBIT_SPEED + (MathUtils.PI2 * i) / STAR_COUNT;
            for (int trail = 1; trail <= 3; trail++) {
                float ta = baseAngle - trail * 0.24f;
                float lx = MathUtils.cos(ta) * rx;
                float ly = MathUtils.sin(ta) * ry;
                float tx = haloX + lx * cosTilt - ly * sinTilt;
                float ty = haloY + lx * sinTilt + ly * cosTilt;
                float trailAlpha = (0.55f - trail * 0.14f) * popProgress;
                float trailRadius = (2.2f - trail * 0.45f) * popScale;
                shapeRenderer.setColor(1f, 0.94f, 0.55f, trailAlpha);
                shapeRenderer.circle(tx, ty, Math.max(0.8f, trailRadius), 8);
            }
        }

        for (int k = 0; k < STAR_COUNT; k++) {
            int idx = drawOrder[k];
            float depthFactor = 0.80f + 0.36f * ((starDepth[idx] + 1f) * 0.5f); // 0.80 .. 1.16
            float outerR = 6.2f * popScale * depthFactor;
            float innerR = outerR * 0.44f;

            // Bayangan / outline cokelat gelap agar bintang tajam di lantai terang maupun gelap
            shapeRenderer.setColor(0.24f, 0.14f, 0.04f, 0.92f * popProgress);
            drawFivePointStar(shapeRenderer, starX[idx], starY[idx], outerR * 1.28f, innerR * 1.28f, starSpin[idx]);

            // Isi bintang emas cerah (lebih hangat jika di bagian belakang orbit)
            float frontMix = (starDepth[idx] + 1f) * 0.5f;
            float gCol = MathUtils.lerp(0.74f, 0.92f, frontMix);
            float bCol = MathUtils.lerp(0.14f, 0.34f, frontMix);
            shapeRenderer.setColor(1f, gCol, bCol, popProgress);
            drawFivePointStar(shapeRenderer, starX[idx], starY[idx], outerR, innerR, starSpin[idx]);

            // Kilau inti putih kekuningan di tengah bintang
            shapeRenderer.setColor(1f, 0.99f, 0.86f, 0.90f * popProgress);
            shapeRenderer.circle(starX[idx], starY[idx], outerR * 0.28f, 8);
        }
        shapeRenderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawFivePointStar(
            ShapeRenderer shapeRenderer,
            float cx,
            float cy,
            float outerRadius,
            float innerRadius,
            float rotationRad) {
        int vertices = STAR_POINTS * 2;
        float step = MathUtils.PI2 / vertices;
        for (int i = 0; i < vertices; i++) {
            float a0 = rotationRad + i * step;
            float a1 = rotationRad + (i + 1) * step;
            float r0 = (i % 2 == 0) ? outerRadius : innerRadius;
            float r1 = ((i + 1) % 2 == 0) ? outerRadius : innerRadius;
            shapeRenderer.triangle(
                cx, cy,
                cx + MathUtils.cos(a0) * r0, cy + MathUtils.sin(a0) * r0,
                cx + MathUtils.cos(a1) * r1, cy + MathUtils.sin(a1) * r1
            );
        }
    }
}
