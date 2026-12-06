package com.serpentsfeast.frontend.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.serpentsfeast.frontend.model.Direction;
import com.serpentsfeast.frontend.model.Position;
import com.serpentsfeast.frontend.network.BackendFacade;
import com.serpentsfeast.frontend.systems.AssetManager;

/**
 * Layar Intro & Loading beranimasi sebelum halaman Login/Register.
 * Memainkan mini-animasi ular di arena sekaligus memeriksa /api/health
 * agar server cloud (Render + Neon) memiliki waktu bangun dari mode sleep (cold start).
 */
public class LoadingScreen {
    private static final float VIRTUAL_WIDTH = 640f;
    private static final float VIRTUAL_HEIGHT = 512f;

    // Area panggung mini-animasi (16 x 7 petak berukuran 32 px)
    private static final float STAGE_X = 64f;
    private static final float STAGE_Y = 184f;
    private static final int STAGE_COLS = 16;
    private static final int STAGE_ROWS = 7;
    private static final float TILE = 32f;
    private static final float STAGE_W = STAGE_COLS * TILE;
    private static final float STAGE_H = STAGE_ROWS * TILE;

    // Durasi minimal intro animasi agar transisi terasa halus & sinematik
    private static final float MIN_INTRO_SECONDS = 3.2f;
    private static final float HEALTH_RETRY_INTERVAL = 3.5f;
    private static final float SKIP_REVEAL_SECONDS = 4.0f;
    private static final float FADE_OUT_DURATION = 0.50f;

    private static final String[] GAMEPLAY_TIPS = new String[] {
        "Tips: Gerakkan ular memakai tombol WASD atau tombol Panah.",
        "Tips: Jauhi zona merah bom sebelum hitungan mundur habis!",
        "Tips: Ambil Boost, Shrink, dan Slow untuk bertahan lebih lama.",
        "Tips: Skor tertinggimu otomatis tersimpan ke Leaderboard online!"
    };

    private static class Spark {
        float x;
        float y;
        float vx;
        float vy;
        float life;
        float maxLife;
        float size;
        boolean golden;
    }

    private static class Firefly {
        float x;
        float y;
        float speedY;
        float phase;
        float radius;
    }

    private final BackendFacade backend;
    private final Viewport viewport;
    private final Runnable onComplete;
    private final ShapeRenderer shape = new ShapeRenderer();
    private final Vector2 mousePos = new Vector2();

    private final Rectangle skipBtn = new Rectangle(210, 24, 220, 34);
    private final Spark[] sparks = new Spark[18];
    private final Firefly[] fireflies = new Firefly[16];

    private float elapsed = 0f;
    private float visualProgress = 0.04f;
    private float retryCountdown = 0f;
    private boolean healthInFlight = false;
    private boolean serverReady = false;
    private boolean finishing = false;
    private boolean completed = false;
    private float fadeOutTimer = 0f;
    private boolean lastHandCursor = false;

    // Interval gerak petak per petak persis seperti logika GamePanel asli
    private static final float DEMO_MOVE_INTERVAL = 0.15f;
    private static final int INITIAL_SNAKE_LENGTH = 5;
    private static final int MAX_DEMO_SNAKE_LENGTH = 9;

    // Jalur loop tertutup 26 petak (hanya gerak 4 arah: atas, bawah, kiri, kanan & belokan 90 derajat)
    // Seluruh jalur berada di x=2..12, y=1..4 sehingga selalu menghindari batu, bom (14,5) beserta zona 3x3-nya, dan power-up
    private static final Position[] DEMO_LOOP = new Position[] {
        new Position(2, 1), new Position(3, 1), new Position(4, 1), new Position(5, 1),
        new Position(6, 1), new Position(7, 1), new Position(8, 1), new Position(9, 1),
        new Position(10, 1), new Position(11, 1), new Position(12, 1),
        new Position(12, 2), new Position(12, 3),
        new Position(11, 3), new Position(10, 3), new Position(9, 3),
        new Position(9, 4),
        new Position(8, 4), new Position(7, 4), new Position(6, 4), new Position(5, 4),
        new Position(5, 3),
        new Position(4, 3), new Position(3, 3), new Position(2, 3),
        new Position(2, 2)
    };

    private static final int BOMB_TILE_X = 14;
    private static final int BOMB_TILE_Y = 5;

    // State animasi mini-arena (gerak grid 4 arah asli sesuai GamePanel)
    private int headLoopIndex = 6;
    private int snakeLength = INITIAL_SNAKE_LENGTH;
    private float moveStepTimer = 0f;
    private int appleLoopIndex = 13;
    private float appleSpawnAnim = 1f;
    private float popupTimer = 0f;
    private float popupX = 0f;
    private float popupY = 0f;

    private String statusText = "Menghubungkan ke server cloud...";

    public LoadingScreen(BackendFacade backend, Viewport viewport, Runnable onComplete) {
        this.backend = backend;
        this.viewport = viewport;
        this.onComplete = onComplete;

        for (int i = 0; i < sparks.length; i++) {
            sparks[i] = new Spark();
        }
        for (int i = 0; i < fireflies.length; i++) {
            Firefly f = new Firefly();
            f.x = MathUtils.random(16f, VIRTUAL_WIDTH - 16f);
            f.y = MathUtils.random(16f, VIRTUAL_HEIGHT - 16f);
            f.speedY = MathUtils.random(10f, 24f);
            f.phase = MathUtils.random(0f, MathUtils.PI2);
            f.radius = MathUtils.random(1.8f, 3.6f);
            fireflies[i] = f;
        }
    }

    public void start() {
        elapsed = 0f;
        visualProgress = 0.04f;
        retryCountdown = 0f;
        healthInFlight = false;
        serverReady = false;
        finishing = false;
        completed = false;
        fadeOutTimer = 0f;
        headLoopIndex = 6;
        snakeLength = INITIAL_SNAKE_LENGTH;
        moveStepTimer = 0f;
        appleLoopIndex = 13;
        popupTimer = 0f;
        appleSpawnAnim = 1f;
        statusText = "Menghubungkan & membangunkan server...";
        triggerHealthCheck();
    }

    private void triggerHealthCheck() {
        if (healthInFlight || serverReady || finishing) {
            return;
        }
        healthInFlight = true;
        backend.checkHealth(new Runnable() {
            @Override
            public void run() {
                healthInFlight = false;
                serverReady = true;
                statusText = "Server aktif! Menyiapkan halaman Login...";
            }
        }, new BackendFacade.ErrorCallback() {
            @Override
            public void onError(String errorMessage) {
                healthInFlight = false;
                retryCountdown = HEALTH_RETRY_INTERVAL;
                statusText = "Membangunkan server cloud (mohon tunggu)...";
            }
        });
    }

    public void render(float rawDelta, OrthographicCamera camera, SpriteBatch batch, BitmapFont font) {
        float delta = Math.min(rawDelta, 0.05f);
        update(delta);

        // Input kursor untuk tombol "LANJUT KE LOGIN" (fallback jika server masih bangun / offline)
        mousePos.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(mousePos);
        boolean showSkip = !finishing && !serverReady && elapsed >= SKIP_REVEAL_SECONDS;
        boolean hoverSkip = showSkip && skipBtn.contains(mousePos.x, mousePos.y);
        setHandCursor(hoverSkip);

        if (hoverSkip && Gdx.input.justTouched()) {
            beginFinish();
        }

        // 1. Latar belakang hutan gelap
        Gdx.gl.glClearColor(0.08f, 0.20f, 0.14f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        shape.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);

        // 2. Efek kunang-kunang latar & bingkai panggung animasi
        renderBackdropAndStageFloor();

        // 3. Elemen mini-animasi (batu, bom berdenyut, power-up, apel, ular bergerak)
        renderAnimatedStageSprites(batch);

        // 4. Partikel ledakan makan apel & bar progress loading
        renderStageParticlesAndProgressBar(showSkip, hoverSkip);

        // 5. Teks judul, status server live, persentase, tips, dan tombol skip
        renderTexts(batch, font, showSkip);

        // 6. Efek fade-in awal & fade-out menuju layar Login
        renderFadeOverlay();
    }

    private void update(float delta) {
        elapsed += delta;

        // Retry health check berkala jika server Render sedang bangun
        if (!serverReady && !healthInFlight && !finishing) {
            retryCountdown -= delta;
            if (retryCountdown <= 0f) {
                triggerHealthCheck();
            }
        }

        // Update kunang-kunang latar
        for (int i = 0; i < fireflies.length; i++) {
            Firefly f = fireflies[i];
            f.y += f.speedY * delta;
            f.x += MathUtils.sin(elapsed * 1.4f + f.phase) * 10f * delta;
            if (f.y > VIRTUAL_HEIGHT + 12f) {
                f.y = -12f;
                f.x = MathUtils.random(16f, VIRTUAL_WIDTH - 16f);
            }
        }

        // Update gerak ular petak demi petak (4 arah kardinal) sesuai logika GamePanel asli
        moveStepTimer += delta;
        if (moveStepTimer >= DEMO_MOVE_INTERVAL) {
            moveStepTimer -= DEMO_MOVE_INTERVAL;
            headLoopIndex = (headLoopIndex + 1) % DEMO_LOOP.length;

            // Cek apakah kepala ular mendarat tepat di petak apel
            if (headLoopIndex == appleLoopIndex) {
                Position eatenTile = DEMO_LOOP[appleLoopIndex];
                float cx = tileCenterX(eatenTile.x());
                float cy = tileCenterY(eatenTile.y());
                spawnEatSparks(cx, cy);
                popupX = cx;
                popupY = cy + 14f;
                popupTimer = 0.85f;
                if (snakeLength < MAX_DEMO_SNAKE_LENGTH) {
                    snakeLength++;
                }

                // Spawn apel berikutnya di depan jalur ular (tidak menimpa badan ular)
                int offset = MathUtils.random(7, 13);
                appleLoopIndex = (headLoopIndex + offset) % DEMO_LOOP.length;
                appleSpawnAnim = 0f;
            }
        }

        if (appleSpawnAnim < 1f) {
            appleSpawnAnim = Math.min(1f, appleSpawnAnim + delta * 4.5f);
        }

        if (popupTimer > 0f) {
            popupTimer = Math.max(0f, popupTimer - delta);
            popupY += 26f * delta;
        }

        // Update partikel percikan apel
        for (int i = 0; i < sparks.length; i++) {
            Spark s = sparks[i];
            if (s.life > 0f) {
                s.life = Math.max(0f, s.life - delta);
                s.x += s.vx * delta;
                s.y += s.vy * delta;
                s.vx *= (1f - 2.6f * delta);
                s.vy *= (1f - 2.6f * delta);
            }
        }

        // Hitung progress bar halus
        float targetProgress;
        if (finishing) {
            targetProgress = 1f;
        } else if (serverReady) {
            float introRatio = Math.min(1f, elapsed / MIN_INTRO_SECONDS);
            targetProgress = 0.25f + 0.75f * introRatio;
            if (elapsed >= MIN_INTRO_SECONDS) {
                beginFinish();
            }
        } else {
            // Asimtotik halus 0% -> 92% sambil menunggu server cloud bangun dari mode sleep
            targetProgress = 0.92f * (1f - (float) Math.exp(-elapsed / 18.0f));
        }
        visualProgress = MathUtils.lerp(visualProgress, targetProgress, Math.min(1f, delta * 6f));

        // Transisi fade-out menuju AuthScreen
        if (finishing && !completed) {
            fadeOutTimer += delta;
            if (fadeOutTimer >= FADE_OUT_DURATION) {
                completed = true;
                setHandCursor(false);
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        }
    }

    private void beginFinish() {
        if (finishing) return;
        finishing = true;
        fadeOutTimer = 0f;
        visualProgress = 1f;
        statusText = serverReady ? "Server siap! Membuka halaman Login..." : "Membuka halaman Login...";
    }

    private float tileCenterX(int col) {
        return STAGE_X + (col + 0.5f) * TILE;
    }

    private float tileCenterY(int row) {
        return STAGE_Y + (row + 0.5f) * TILE;
    }

    private Position getSnakeSegment(int segmentIndex) {
        int idx = (headLoopIndex - segmentIndex) % DEMO_LOOP.length;
        if (idx < 0) {
            idx += DEMO_LOOP.length;
        }
        return DEMO_LOOP[idx];
    }

    private void spawnEatSparks(float cx, float cy) {
        for (int i = 0; i < sparks.length; i++) {
            Spark s = sparks[i];
            float angle = (MathUtils.PI2 * i) / sparks.length + MathUtils.random(-0.15f, 0.15f);
            float speed = MathUtils.random(45f, 125f);
            s.x = cx;
            s.y = cy;
            s.vx = MathUtils.cos(angle) * speed;
            s.vy = MathUtils.sin(angle) * speed;
            s.maxLife = MathUtils.random(0.35f, 0.65f);
            s.life = s.maxLife;
            s.size = MathUtils.random(2.5f, 5.2f);
            s.golden = (i % 2 == 0);
        }
    }

    private void renderBackdropAndStageFloor() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shape.begin(ShapeRenderer.ShapeType.Filled);

        // Garis cahaya diagonal halus di latar
        shape.setColor(0.14f, 0.34f, 0.23f, 0.35f);
        shape.rect(0, 0, VIRTUAL_WIDTH, 165);
        shape.setColor(0.11f, 0.28f, 0.19f, 0.45f);
        shape.rect(0, 428, VIRTUAL_WIDTH, 84);

        // Kunang-kunang melayang
        for (int i = 0; i < fireflies.length; i++) {
            Firefly f = fireflies[i];
            float glow = 0.30f + 0.40f * (0.5f + 0.5f * MathUtils.sin(elapsed * 2.5f + f.phase));
            shape.setColor(0.95f, 0.88f, 0.42f, glow);
            shape.circle(f.x, f.y, f.radius, 10);
        }

        // Bingkai luar panggung (kayu/batu hangat senada UI menu)
        shape.setColor(0.20f, 0.13f, 0.08f, 1f);
        shape.rect(STAGE_X - 8f, STAGE_Y - 8f, STAGE_W + 16f, STAGE_H + 16f);
        shape.setColor(0.86f, 0.76f, 0.52f, 1f);
        shape.rect(STAGE_X - 4f, STAGE_Y - 4f, STAGE_W + 8f, STAGE_H + 8f);

        // Lantai kotak-kotak arena dungeon hangat
        for (int col = 0; col < STAGE_COLS; col++) {
            for (int row = 0; row < STAGE_ROWS; row++) {
                boolean alt = ((col + row) % 2 == 0);
                if (alt) {
                    shape.setColor(0.79f, 0.67f, 0.45f, 1f);
                } else {
                    shape.setColor(0.74f, 0.62f, 0.41f, 1f);
                }
                shape.rect(STAGE_X + col * TILE, STAGE_Y + row * TILE, TILE, TILE);
            }
        }

        // Zona bahaya bom 3x3 petak (sesuai GamePanel.renderBombDangerZone)
        float bombPulse = 0.5f + 0.5f * MathUtils.sin(elapsed * 7f);
        int bx0 = Math.max(0, BOMB_TILE_X - 1);
        int bx1 = Math.min(STAGE_COLS - 1, BOMB_TILE_X + 1);
        int by0 = Math.max(0, BOMB_TILE_Y - 1);
        int by1 = Math.min(STAGE_ROWS - 1, BOMB_TILE_Y + 1);
        shape.setColor(1f, 0.30f, 0.12f, 0.12f + 0.12f * bombPulse);
        for (int gx = bx0; gx <= bx1; gx++) {
            for (int gy = by0; gy <= by1; gy++) {
                shape.rect(STAGE_X + gx * TILE + 1f, STAGE_Y + gy * TILE + 1f, TILE - 2f, TILE - 2f);
            }
        }

        // Lingkaran cahaya lembut di petak apel aktif
        Position appleTile = DEMO_LOOP[appleLoopIndex];
        float applePulse = 0.5f + 0.5f * MathUtils.sin(elapsed * 5f);
        shape.setColor(1f, 0.85f, 0.30f, 0.22f + 0.12f * applePulse);
        shape.circle(tileCenterX(appleTile.x()), tileCenterY(appleTile.y()), 14f + 2.5f * applePulse, 20);

        shape.end();

        // Garis batas zona 3x3 bom
        shape.begin(ShapeRenderer.ShapeType.Line);
        shape.setColor(1f, 0.32f, 0.14f, 0.45f + 0.30f * bombPulse);
        shape.rect(
            STAGE_X + bx0 * TILE,
            STAGE_Y + by0 * TILE,
            (bx1 - bx0 + 1) * TILE,
            (by1 - by0 + 1) * TILE
        );
        shape.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void renderAnimatedStageSprites(SpriteBatch batch) {
        AssetManager assets = AssetManager.getInstance();
        Texture stoneTex = assets.getTexture("stone");
        Texture bombTex = assets.getTexture("bomb");
        Texture appleTex = assets.getTexture("apple");
        Texture boostTex = assets.getTexture("boost");
        Texture slowTex = assets.getTexture("slow");
        Texture shrinkTex = assets.getTexture("shrink");
        Texture headTex = assets.getTexture("snake_head");
        Texture bodyTex = assets.getTexture("snake_body");
        Texture cornerCwTex = assets.getTexture("snake_corner_cw");
        Texture cornerCcwTex = assets.getTexture("snake_corner_ccw");
        Texture tailTex = assets.getTexture("snake_tail");

        batch.begin();
        batch.setColor(Color.WHITE);

        // Dekorasi batu dungeon pada petak grid tetap (tidak dilalui ular)
        drawTileElement(batch, stoneTex, 1, 5, TILE);
        drawTileElement(batch, stoneTex, 14, 1, TILE);

        // Ikon power-up pada petak grid tetap di tepi arena
        drawTileElement(batch, boostTex, 4, 5, 28f);
        drawTileElement(batch, slowTex, 10, 5, 28f);
        drawTileElement(batch, shrinkTex, 14, 3, 28f);

        // Bom berdenyut pada petak (14, 5)
        float bombScale = 1f + 0.08f * (0.5f + 0.5f * MathUtils.sin(elapsed * 7f));
        drawCentered(batch, bombTex, tileCenterX(BOMB_TILE_X), tileCenterY(BOMB_TILE_Y), TILE * bombScale, 0f);

        // Apel tepat di petak grid jalur ular
        Position appleTile = DEMO_LOOP[appleLoopIndex];
        float appleSize = TILE * (0.35f + 0.65f * appleSpawnAnim);
        drawCentered(batch, appleTex, tileCenterX(appleTile.x()), tileCenterY(appleTile.y()), appleSize, 0f);

        // Render ular grid 4 arah asli (kepala, badan lurus, belokan 90 derajat CW/CCW, dan ekor)
        for (int i = snakeLength - 1; i >= 0; i--) {
            Position current = getSnakeSegment(i);
            Texture texture;
            float rotation;

            if (i == 0) {
                Position nextSeg = getSnakeSegment(1);
                texture = headTex != null ? headTex : bodyTex;
                rotation = getSegmentAngle(nextSeg, current);
            } else if (i == snakeLength - 1) {
                Position beforeTail = getSnakeSegment(i - 1);
                texture = tailTex != null ? tailTex : bodyTex;
                rotation = getSegmentAngle(current, beforeTail);
            } else {
                Position prev = getSnakeSegment(i - 1);
                Position next = getSnakeSegment(i + 1);
                if (prev.x() == next.x() || prev.y() == next.y()) {
                    texture = bodyTex;
                    rotation = getSegmentAngle(next, prev);
                } else {
                    Direction toPrev = directionBetween(current, prev);
                    Direction toNext = directionBetween(current, next);
                    if (toPrev != null && toNext != null && cornerCwTex != null && cornerCcwTex != null) {
                        Direction inDir = toNext.opposite();
                        int cross = inDir.dx * toPrev.dy - inDir.dy * toPrev.dx;
                        texture = (cross < 0) ? cornerCwTex : cornerCcwTex;
                        rotation = getCornerRotation(toPrev, toNext);
                    } else {
                        texture = bodyTex;
                        rotation = getSegmentAngle(current, prev);
                    }
                }
            }

            if (texture != null) {
                drawCentered(batch, texture, tileCenterX(current.x()), tileCenterY(current.y()), TILE, rotation);
            }
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    private void drawTileElement(SpriteBatch batch, Texture tex, int col, int row, float size) {
        drawCentered(batch, tex, tileCenterX(col), tileCenterY(row), size, 0f);
    }

    private Direction directionBetween(Position from, Position to) {
        int dx = to.x() - from.x();
        int dy = to.y() - from.y();
        if (dx > 0 && dy == 0) return Direction.RIGHT;
        if (dx < 0 && dy == 0) return Direction.LEFT;
        if (dy > 0 && dx == 0) return Direction.UP;
        if (dy < 0 && dx == 0) return Direction.DOWN;
        return null;
    }

    private float getCornerRotation(Direction a, Direction b) {
        if ((a == Direction.LEFT && b == Direction.DOWN) || (a == Direction.DOWN && b == Direction.LEFT)) {
            return 0f;
        }
        if ((a == Direction.DOWN && b == Direction.RIGHT) || (a == Direction.RIGHT && b == Direction.DOWN)) {
            return 90f;
        }
        if ((a == Direction.RIGHT && b == Direction.UP) || (a == Direction.UP && b == Direction.RIGHT)) {
            return 180f;
        }
        return 270f;
    }

    private float getSegmentAngle(Position from, Position to) {
        int dx = to.x() - from.x();
        int dy = to.y() - from.y();
        if (dx > 0) return 0f;
        if (dy > 0) return 90f;
        if (dx < 0) return 180f;
        if (dy < 0) return 270f;
        return 0f;
    }

    private void drawCentered(SpriteBatch batch, Texture tex, float cx, float cy, float size, float rotationDeg) {
        if (tex == null) return;
        float half = size * 0.5f;
        batch.draw(
            tex,
            cx - half, cy - half,
            half, half,
            size, size,
            1f, 1f,
            rotationDeg,
            0, 0,
            tex.getWidth(), tex.getHeight(),
            false, false
        );
    }

    private void renderStageParticlesAndProgressBar(boolean showSkip, boolean hoverSkip) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shape.begin(ShapeRenderer.ShapeType.Filled);

        // Partikel percikan saat ular makan apel
        for (int i = 0; i < sparks.length; i++) {
            Spark s = sparks[i];
            if (s.life > 0f) {
                float alpha = s.life / s.maxLife;
                if (s.golden) {
                    shape.setColor(1f, 0.90f, 0.30f, alpha);
                } else {
                    shape.setColor(1f, 0.35f, 0.25f, alpha);
                }
                shape.circle(s.x, s.y, s.size * alpha, 10);
            }
        }

        // Progress Bar (bingkai + latar + isi + efek kilau berjalan)
        float barX = 64f;
        float barY = 112f;
        float barW = 512f;
        float barH = 20f;

        shape.setColor(0.20f, 0.13f, 0.08f, 1f);
        shape.rect(barX - 3f, barY - 3f, barW + 6f, barH + 6f);
        shape.setColor(0.09f, 0.16f, 0.12f, 1f);
        shape.rect(barX, barY, barW, barH);

        float fillW = Math.max(8f, barW * MathUtils.clamp(visualProgress, 0f, 1f));
        if (serverReady) {
            shape.setColor(0.28f, 0.78f, 0.34f, 1f);
        } else {
            shape.setColor(0.26f, 0.64f, 0.28f, 1f);
        }
        shape.rect(barX, barY, fillW, barH);

        // Kilau highlight berjalan di atas progress bar
        float shimmerPos = ((elapsed * 180f) % (fillW + 60f)) - 30f;
        float sx0 = Math.max(barX, barX + shimmerPos);
        float sx1 = Math.min(barX + fillW, barX + shimmerPos + 36f);
        if (sx1 > sx0) {
            shape.setColor(1f, 0.96f, 0.70f, 0.35f);
            shape.rect(sx0, barY, sx1 - sx0, barH);
        }

        // Indikator lampu status server (bulatan hijau / kuning berkedip)
        if (serverReady) {
            shape.setColor(0.32f, 0.92f, 0.42f, 1f);
        } else {
            float blink = 0.45f + 0.55f * (0.5f + 0.5f * MathUtils.sin(elapsed * 6f));
            shape.setColor(0.98f, 0.78f, 0.24f, blink);
        }
        shape.circle(72f, 148f, 5f, 14);

        // Tombol "LANJUT KE LOGIN" (muncul setelah 4 detik jika server belum merespons)
        if (showSkip) {
            shape.setColor(0.20f, 0.13f, 0.08f, 1f);
            shape.rect(skipBtn.x - 2f, skipBtn.y - 2f, skipBtn.width + 4f, skipBtn.height + 4f);
            float boost = hoverSkip ? 0.10f : 0f;
            shape.setColor(0.45f + boost, 0.35f + boost, 0.20f + boost, 1f);
            shape.rect(skipBtn.x, skipBtn.y, skipBtn.width, skipBtn.height);
        }

        shape.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void renderTexts(SpriteBatch batch, BitmapFont font, boolean showSkip) {
        batch.begin();

        // Judul utama dengan bayangan lembut
        float titleIntro = Math.min(1f, elapsed / 0.65f);
        font.getData().setScale(0.50f + 0.03f * MathUtils.sin(elapsed * 2.2f));
        font.setColor(0.05f, 0.11f, 0.07f, 0.85f * titleIntro);
        font.draw(batch, "SERPENT'S FEAST", 2f, 491f, VIRTUAL_WIDTH, Align.center, false);
        font.setColor(0.96f, 0.87f, 0.54f, titleIntro);
        font.draw(batch, "SERPENT'S FEAST", 0f, 493f, VIRTUAL_WIDTH, Align.center, false);

        // Subjudul
        font.getData().setScale(0.20f);
        font.setColor(0.75f, 0.88f, 0.76f, 0.90f * titleIntro);
        font.draw(batch, "ARCADE SURVIVAL SNAKE   |   ONLINE LEADERBOARD", 0f, 446f, VIRTUAL_WIDTH, Align.center, false);

        // Efek teks "+10" saat ular memakan apel di animasi
        if (popupTimer > 0f) {
            font.getData().setScale(0.24f);
            font.setColor(0.08f, 0.05f, 0.02f, 0.80f * Math.min(1f, popupTimer * 1.6f));
            font.draw(batch, "+10", popupX - 23f, popupY - 1f, 48f, Align.center, false);
            font.setColor(1f, 0.95f, 0.45f, Math.min(1f, popupTimer * 1.6f));
            font.draw(batch, "+10", popupX - 24f, popupY, 48f, Align.center, false);
        }

        // Status server live + persentase
        font.getData().setScale(0.22f);
        String liveStatus = statusText;
        if (!serverReady && elapsed >= 4.0f) {
            liveStatus = statusText + " (" + (int) elapsed + " dtk)";
        }
        if (serverReady) {
            font.setColor(0.58f, 0.96f, 0.62f, 1f);
        } else {
            font.setColor(0.96f, 0.90f, 0.68f, 1f);
        }
        font.draw(batch, liveStatus, 84f, 155f, 420f, Align.left, false);

        int pct = MathUtils.clamp(Math.round(visualProgress * 100f), 0, 100);
        font.setColor(Color.WHITE);
        font.draw(batch, pct + "%", 500f, 155f, 76f, Align.right, false);

        // Tips gameplay bergantian setiap 4 detik
        int tipIndex = ((int) (elapsed / 4.0f)) % GAMEPLAY_TIPS.length;
        font.getData().setScale(0.21f);
        font.setColor(0.84f, 0.90f, 0.80f, 0.95f);
        font.draw(batch, GAMEPLAY_TIPS[tipIndex], 40f, 94f, VIRTUAL_WIDTH - 80f, Align.center, false);

        // Teks tombol skip fallback
        if (showSkip) {
            font.getData().setScale(0.22f);
            font.setColor(Color.WHITE);
            font.draw(batch, "LANJUT KE LOGIN", skipBtn.x, skipBtn.y + 23f, skipBtn.width, Align.center, false);
        }

        // Kembalikan skala font standar aplikasi
        font.getData().setScale(0.25f);
        font.setColor(Color.WHITE);
        batch.end();
    }

    private void renderFadeOverlay() {
        float alpha = 0f;
        if (elapsed < 0.45f) {
            alpha = 1f - (elapsed / 0.45f);
        } else if (finishing) {
            alpha = MathUtils.clamp(fadeOutTimer / FADE_OUT_DURATION, 0f, 1f);
        }

        if (alpha <= 0.01f) {
            return;
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shape.begin(ShapeRenderer.ShapeType.Filled);
        shape.setColor(0.05f, 0.12f, 0.08f, alpha);
        shape.rect(0, 0, VIRTUAL_WIDTH, VIRTUAL_HEIGHT);
        shape.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void setHandCursor(boolean hand) {
        if (hand == lastHandCursor) return;
        lastHandCursor = hand;
        try {
            Gdx.graphics.setSystemCursor(hand ? Cursor.SystemCursor.Hand : Cursor.SystemCursor.Arrow);
        } catch (Exception ignored) {}
    }

    public void dispose() {
        shape.dispose();
    }
}
