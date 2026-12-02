package com.serpentsfeast.frontend.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.serpentsfeast.frontend.model.Position;

import java.util.ArrayList;
import java.util.List;

/**
 * Efek visual ledakan bom area 3x3 petak (kilatan petak, bola api, gelombang kejut, dan partikel percikan/asap).
 */
public class ExplosionEffect {

    public static final float DEFAULT_DURATION = 0.65f;
    private static final float SHAKE_DURATION = 0.25f;
    private static final int PARTICLE_COUNT = 30;

    private static final int KIND_SPARK = 0;
    private static final int KIND_FIRE = 1;
    private static final int KIND_SMOKE = 2;

    private static class Particle {
        float offsetX;
        float offsetY;
        float vx;
        float vy;
        float size;
        float maxLife;
        int kind;
    }

    private final List<Particle> particles = new ArrayList<>();
    private final float duration;

    private Position center;
    private int blastRadius = 1;
    private float elapsed = 0f;
    private boolean active = false;

    public ExplosionEffect() {
        this(DEFAULT_DURATION);
    }

    public ExplosionEffect(float duration) {
        this.duration = Math.max(0.1f, duration);
    }

    public void trigger(Position center, int blastRadius, int tileSize) {
        if (center == null) {
            return;
        }
        this.center = center;
        this.blastRadius = Math.max(0, blastRadius);
        this.elapsed = 0f;
        this.active = true;
        spawnParticles(tileSize);
    }

    private void spawnParticles(int tileSize) {
        particles.clear();
        float maxRange = (blastRadius + 0.6f) * tileSize;
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            Particle p = new Particle();
            float angle = MathUtils.random(0f, MathUtils.PI2);
            int kind = i % 3;
            p.kind = kind;

            float speedFactor;
            if (kind == KIND_SPARK) {
                speedFactor = MathUtils.random(1.35f, 2.25f);
                p.size = MathUtils.random(2.5f, 4.5f);
                p.maxLife = MathUtils.random(0.32f, 0.55f);
            } else if (kind == KIND_FIRE) {
                speedFactor = MathUtils.random(0.65f, 1.45f);
                p.size = MathUtils.random(6f, 11f);
                p.maxLife = MathUtils.random(0.35f, 0.58f);
            } else {
                speedFactor = MathUtils.random(0.35f, 1.05f);
                p.size = MathUtils.random(8f, 14f);
                p.maxLife = duration;
            }

            float speed = maxRange * speedFactor;
            p.offsetX = MathUtils.random(-4f, 4f);
            p.offsetY = MathUtils.random(-4f, 4f);
            p.vx = MathUtils.cos(angle) * speed;
            p.vy = MathUtils.sin(angle) * speed;
            particles.add(p);
        }
    }

    public void update(float delta) {
        if (!active) {
            return;
        }
        float dt = Math.max(0f, delta);
        elapsed += dt;

        float drag = (float) Math.pow(0.08, dt);
        for (Particle p : particles) {
            p.offsetX += p.vx * dt;
            p.offsetY += p.vy * dt;
            p.vx *= drag;
            p.vy *= drag;
            if (p.kind == KIND_SMOKE) {
                p.vy += 18f * dt;
            }
        }

        if (elapsed >= duration) {
            reset();
        }
    }

    public void reset() {
        active = false;
        elapsed = 0f;
        center = null;
        particles.clear();
    }

    public boolean isActive() {
        return active;
    }

    public float getShakeOffset(float maxPixels) {
        if (!active || elapsed >= SHAKE_DURATION) {
            return 0f;
        }
        float intensity = 1f - (elapsed / SHAKE_DURATION);
        return MathUtils.random(-maxPixels, maxPixels) * intensity * intensity;
    }

    public void render(
            ShapeRenderer shapeRenderer,
            float originX,
            float originY,
            int tileSize,
            int minX,
            int maxX,
            int minY,
            int maxY) {
        if (!active || center == null) {
            return;
        }

        float t = MathUtils.clamp(elapsed / duration, 0f, 1f);
        float centerPxX = originX + (center.x() + 0.5f) * tileSize;
        float centerPxY = originY + (center.y() + 0.5f) * tileSize;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        renderBlastTiles(shapeRenderer, originX, originY, tileSize, minX, maxX, minY, maxY, t);
        renderFireballCore(shapeRenderer, centerPxX, centerPxY, tileSize, t);
        renderParticles(shapeRenderer, centerPxX, centerPxY);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        renderShockwaveAndBounds(shapeRenderer, originX, originY, centerPxX, centerPxY, tileSize, minX, maxX, minY, maxY, t);
        shapeRenderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void renderBlastTiles(
            ShapeRenderer shapeRenderer,
            float originX,
            float originY,
            int tileSize,
            int minX,
            int maxX,
            int minY,
            int maxY,
            float t) {
        float fade = (1f - t) * (1f - t * 0.45f);
        for (int dx = -blastRadius; dx <= blastRadius; dx++) {
            for (int dy = -blastRadius; dy <= blastRadius; dy++) {
                int gx = center.x() + dx;
                int gy = center.y() + dy;
                if (gx < minX || gx > maxX || gy < minY || gy > maxY) {
                    continue;
                }

                boolean isCenter = (dx == 0 && dy == 0);
                float alpha = (isCenter ? 0.78f : 0.56f) * fade;
                if (t < 0.22f) {
                    shapeRenderer.setColor(1f, 0.94f, 0.55f, alpha);
                } else if (t < 0.55f) {
                    shapeRenderer.setColor(1f, 0.45f, 0.10f, alpha);
                } else {
                    shapeRenderer.setColor(0.55f, 0.14f, 0.08f, alpha * 0.75f);
                }

                shapeRenderer.rect(
                        originX + gx * tileSize + 1f,
                        originY + gy * tileSize + 1f,
                        tileSize - 2f,
                        tileSize - 2f
                );
            }
        }
    }

    private void renderFireballCore(
            ShapeRenderer shapeRenderer,
            float centerPxX,
            float centerPxY,
            int tileSize,
            float t) {
        float expand = (float) Math.sin(Math.min(1f, t * 1.4f) * MathUtils.PI * 0.5f);
        float fade = 1f - t;

        float outerRadius = tileSize * (0.45f + 1.15f * expand);
        shapeRenderer.setColor(0.95f, 0.24f, 0.08f, 0.68f * fade);
        shapeRenderer.circle(centerPxX, centerPxY, outerRadius, 28);

        float midRadius = tileSize * (0.35f + 0.85f * expand) * (1f - t * 0.35f);
        shapeRenderer.setColor(1f, 0.62f, 0.12f, 0.82f * fade);
        shapeRenderer.circle(centerPxX, centerPxY, midRadius, 24);

        if (t < 0.55f) {
            float innerFade = 1f - (t / 0.55f);
            float innerRadius = tileSize * (0.25f + 0.45f * expand) * innerFade;
            shapeRenderer.setColor(1f, 0.97f, 0.75f, 0.95f * innerFade);
            shapeRenderer.circle(centerPxX, centerPxY, innerRadius, 20);
        }
    }

    private void renderParticles(ShapeRenderer shapeRenderer, float centerPxX, float centerPxY) {
        for (Particle p : particles) {
            float lifeProgress = elapsed / p.maxLife;
            if (lifeProgress >= 1f) {
                continue;
            }

            float fade = 1f - lifeProgress;
            float px = centerPxX + p.offsetX;
            float py = centerPxY + p.offsetY;

            if (p.kind == KIND_SPARK) {
                shapeRenderer.setColor(1f, 0.92f, 0.35f, fade);
                shapeRenderer.circle(px, py, p.size * (0.4f + 0.6f * fade), 8);
            } else if (p.kind == KIND_FIRE) {
                shapeRenderer.setColor(1f, 0.48f * (1f - lifeProgress * 0.5f), 0.08f, 0.85f * fade);
                shapeRenderer.circle(px, py, p.size * (0.55f + 0.55f * fade), 12);
            } else {
                float grow = 0.7f + 0.8f * lifeProgress;
                shapeRenderer.setColor(0.24f, 0.22f, 0.22f, 0.55f * fade);
                shapeRenderer.circle(px, py, p.size * grow, 12);
            }
        }
    }

    private void renderShockwaveAndBounds(
            ShapeRenderer shapeRenderer,
            float originX,
            float originY,
            float centerPxX,
            float centerPxY,
            int tileSize,
            int minX,
            int maxX,
            int minY,
            int maxY,
            float t) {
        float shockFade = 1f - t;
        float shockRadius = tileSize * (0.35f + 1.55f * t);
        shapeRenderer.setColor(1f, 0.88f, 0.42f, 0.85f * shockFade);
        shapeRenderer.circle(centerPxX, centerPxY, shockRadius, 32);

        int bx0 = Math.max(minX, center.x() - blastRadius);
        int bx1 = Math.min(maxX, center.x() + blastRadius);
        int by0 = Math.max(minY, center.y() - blastRadius);
        int by1 = Math.min(maxY, center.y() + blastRadius);
        if (bx0 <= bx1 && by0 <= by1) {
            shapeRenderer.setColor(1f, 0.42f, 0.15f, 0.75f * shockFade);
            shapeRenderer.rect(
                    originX + bx0 * tileSize,
                    originY + by0 * tileSize,
                    (bx1 - bx0 + 1) * tileSize,
                    (by1 - by0 + 1) * tileSize
            );
        }
    }
}
