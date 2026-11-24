package com.serpentsfeast.frontend.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.serpentsfeast.frontend.audio.AudioManager;
import com.serpentsfeast.frontend.entity.Apple;
import com.serpentsfeast.frontend.model.Direction;
import com.serpentsfeast.frontend.model.Position;
import com.serpentsfeast.frontend.model.Snake;
import com.serpentsfeast.frontend.obstacle.MovingObstacle;
import com.serpentsfeast.frontend.obstacle.Wall;
import com.serpentsfeast.frontend.systems.AssetManager;
import java.util.ArrayList;
import java.util.List;

public class GamePanel {
    private static final int TILE_SIZE = 32;
    private static final int GRID_COLS = 20;
    private static final int GRID_ROWS = 14;
    public static final int OFFSET_X = 0;
    public static final int OFFSET_Y = 0;
    private static final float BOUNCE_DURATION = 0.18f;

    private static final int PLAY_MIN_X = 1;
    private static final int PLAY_MAX_X = GRID_COLS - 2; // 18
    private static final int PLAY_MIN_Y = 1;
    private static final int PLAY_MAX_Y = GRID_ROWS - 2; // 12

    private final SpriteBatch batch;
    private final ShapeRenderer shapeRenderer;
    private final Snake snake;

    private TiledMap tiledMap;
    private OrthogonalTiledMapRenderer mapRenderer;

    private final Apple apple = new Apple(new Position(5, 5));
    private final Wall wall = new Wall(new Position(10, 7));
    private final MovingObstacle movingStone = new MovingObstacle(
        new Position(6, 9),
        Direction.RIGHT,
        0.35f,
        PLAY_MIN_X, PLAY_MAX_X,
        PLAY_MIN_Y, PLAY_MAX_Y
    );

    private Position bombPos = new Position(3, 9);
    private Position boostPos = new Position(14, 5);
    private Position shrinkPos = new Position(7, 3);
    private Position slowPos = new Position(13, 8);

    private float moveTimer = 0f;
    private float moveInterval = 0.15f;
    private float bounceTimer = 0f;
    private final List<Position> bounceFromBody = new ArrayList<>();
    private boolean gameOver = false;
    private int score = 0;

    public GamePanel(Snake snake) {
        this.batch = new SpriteBatch();
        this.shapeRenderer = new ShapeRenderer();
        this.snake = snake;

        try {
            this.tiledMap = new TmxMapLoader().load("maps/arena.tmx");
            // Unit scale 2.0f karena tile di Tiled berukuran 16x16 px, sedangkan arena 32x32 px per petak
            this.mapRenderer = new OrthogonalTiledMapRenderer(tiledMap, 2.0f);
        } catch (Exception e) {
            Gdx.app.error("GamePanel", "Gagal memuat TiledMap maps/arena.tmx: " + e.getMessage());
            this.tiledMap = null;
            this.mapRenderer = null;
        }
    }

    public void update(float delta) {
        if (gameOver) {
            if (bounceTimer > 0f) {
                bounceTimer = Math.max(0f, bounceTimer - delta);
            }
            return;
        }

        movingStone.update(delta);
        if (movingStone.hitsSnake(snake)) {
            movingStone.onCollision(snake);
            triggerCrash(false);
            return;
        }

        moveTimer += delta;
        if (moveTimer >= moveInterval) {
            moveTimer = 0f;
            snake.move();
            checkCollisions();
        }
    }

    private void triggerCrash(boolean undoFatalStep) {
        if (undoFatalStep) {
            // Kembalikan dulu dari kotak rintangan agar posisi awal pantulan tepat di tepi tabrakan
            snake.undoLastMove();
        }

        // Simpan posisi tubuh sebelum mundur untuk animasi geser mulus 1 kotak
        bounceFromBody.clear();
        for (Position segment : snake.getBody()) {
            bounceFromBody.add(segment);
        }

        // Mundurkan seluruh tubuh ular 1 kotak menjauhi obstacle/dinding
        snake.stepBack(PLAY_MIN_X, PLAY_MAX_X, PLAY_MIN_Y, PLAY_MAX_Y);
        bounceTimer = BOUNCE_DURATION;
        gameOver = true;
    }

    private void checkCollisions() {
        Position head = snake.getHead();
        AudioManager audio = AudioManager.getInstance();

        // 1. Cek batas arena (dinding)
        if (head.x() < PLAY_MIN_X || head.x() > PLAY_MAX_X
            || head.y() < PLAY_MIN_Y || head.y() > PLAY_MAX_Y) {
            audio.playHitStone();
            triggerCrash(true);
            return;
        }

        // 2. Cek tabrak diri sendiri
        if (snake.hitsItself()) {
            audio.playHitSelf();
            triggerCrash(true);
            return;
        }

        // 3. Makan Apel
        if (apple.isEatenBy(snake)) {
            apple.onEaten(snake);
            score += apple.getPoints();
            apple.respawn(randomFreePosition());
        }

        // 4. Tabrak Batu Statis (Wall) atau Rintangan Bergerak
        if (wall.hitsSnake(snake)) {
            wall.onCollision(snake);
            triggerCrash(true);
            return;
        }
        if (movingStone.hitsSnake(snake)) {
            movingStone.onCollision(snake);
            triggerCrash(true);
            return;
        }

        // 5. Tabrak Bom
        if (head.equals(bombPos)) {
            audio.playBomb();
            triggerCrash(true);
            return;
        }

        // 6. Power-Up: Boost (percepat gerak)
        if (head.equals(boostPos)) {
            moveInterval = Math.max(0.06f, moveInterval - 0.03f);
            audio.playGetItem();
            boostPos = randomFreePosition();
        }

        // 7. Power-Up: Shrink (pendekkan tubuh ular)
        if (head.equals(shrinkPos)) {
            snake.shrink(2);
            audio.playGetItem();
            shrinkPos = randomFreePosition();
        }

        // 8. Power-Up: Slow (perlambat gerak)
        if (head.equals(slowPos)) {
            moveInterval = Math.min(0.30f, moveInterval + 0.04f);
            audio.playGetItem();
            slowPos = randomFreePosition();
        }
    }

    private Position randomFreePosition() {
        Position candidate;
        do {
            candidate = new Position(
                MathUtils.random(PLAY_MIN_X, PLAY_MAX_X),
                MathUtils.random(PLAY_MIN_Y, PLAY_MAX_Y)
            );
        } while (snake.occupies(candidate)
            || candidate.equals(wall.getPosition())
            || candidate.equals(movingStone.getPosition())
            || candidate.equals(apple.getPosition())
            || candidate.equals(bombPos)
            || candidate.equals(boostPos)
            || candidate.equals(shrinkPos)
            || candidate.equals(slowPos));
        return candidate;
    }

    public void render() {
        render(null);
    }

    public void render(OrthographicCamera camera) {
        Gdx.gl.glClearColor(0.08f, 0.09f, 0.08f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        if (camera != null) {
            shapeRenderer.setProjectionMatrix(camera.combined);
            batch.setProjectionMatrix(camera.combined);
        }

        float arenaX = OFFSET_X;
        float arenaY = OFFSET_Y;
        float arenaWidth = GRID_COLS * TILE_SIZE;
        float arenaHeight = GRID_ROWS * TILE_SIZE;
        float borderWidth = 4f;

        // Render Tiled Map jika tersedia
        if (mapRenderer != null && camera != null) {
            // Gambar warna dasar arena senada lantai map
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            shapeRenderer.setColor(0.78f, 0.66f, 0.44f, 1f);
            shapeRenderer.rect(arenaX, arenaY, arenaWidth, arenaHeight);
            shapeRenderer.end();

            // Pasang kamera & geser ke posisi arena (OFFSET_X = 32, OFFSET_Y = 24)
            mapRenderer.setView(camera);
            Matrix4 mapMatrix = camera.combined.cpy().translate(OFFSET_X, OFFSET_Y, 0);
            mapRenderer.getBatch().setProjectionMatrix(mapMatrix);

            // Render layer Tiled Map
            mapRenderer.getBatch().begin();
            for (MapLayer layer : tiledMap.getLayers()) {
                if (layer.isVisible() && layer instanceof TiledMapTileLayer) {
                    mapRenderer.renderTileLayer((TiledMapTileLayer) layer);
                }
            }
            mapRenderer.getBatch().end();
        } else {
            // Fallback jika map belum siap
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            shapeRenderer.setColor(0.14f, 0.17f, 0.14f, 1f);
            shapeRenderer.rect(arenaX, arenaY, arenaWidth, arenaHeight);

            // Border walls
            shapeRenderer.setColor(0.45f, 0.58f, 0.45f, 1f);
            shapeRenderer.rect(arenaX - borderWidth, arenaY - borderWidth, borderWidth, arenaHeight + borderWidth * 2);
            shapeRenderer.rect(arenaX + arenaWidth, arenaY - borderWidth, borderWidth, arenaHeight + borderWidth * 2);
            shapeRenderer.rect(arenaX - borderWidth, arenaY - borderWidth, arenaWidth + borderWidth * 2, borderWidth);
            shapeRenderer.rect(arenaX - borderWidth, arenaY + arenaHeight, arenaWidth + borderWidth * 2, borderWidth);
            shapeRenderer.end();
        }

        AssetManager assets = AssetManager.getInstance();

        // Render seluruh elemen gambar
        batch.begin();
        if (apple.isActive()) {
            drawElement(assets.getTexture("apple"), apple.getPosition());
        }
        if (wall.isActive()) {
            drawElement(assets.getTexture("stone"), wall.getPosition());
        }
        if (movingStone.isActive()) {
            drawElement(assets.getTexture("stone"), movingStone.getPosition());
        }
        drawElement(assets.getTexture("bomb"), bombPos);
        drawElement(assets.getTexture("boost"), boostPos);
        drawElement(assets.getTexture("shrink"), shrinkPos);
        drawElement(assets.getTexture("slow"), slowPos);
        batch.end();

        // Render tubuh ular (dengan animasi mundur 1 kotak saat baru menabrak)
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(gameOver ? 0.85f : 0.2f, gameOver ? 0.2f : 0.85f, 0.3f, 1f);

        List<Position> currentBody = new ArrayList<>();
        for (Position segment : snake.getBody()) {
            currentBody.add(segment);
        }

        if (bounceTimer > 0f && bounceFromBody.size() == currentBody.size()) {
            float t = 1f - (bounceTimer / BOUNCE_DURATION);
            float eased = 1f - (1f - t) * (1f - t);

            for (int i = 0; i < currentBody.size(); i++) {
                Position from = bounceFromBody.get(i);
                Position to = currentBody.get(i);

                // Tutup celah siku jika tubuh ular sedang berbelok saat mundur
                if (i > 0) {
                    Position prevFrom = bounceFromBody.get(i - 1);
                    Position prevTo = currentBody.get(i - 1);
                    boolean prevHorizontal = prevTo.x() != prevFrom.x();
                    boolean currVertical = to.y() != from.y();
                    boolean prevVertical = prevTo.y() != prevFrom.y();
                    boolean currHorizontal = to.x() != from.x();
                    if ((prevHorizontal && currVertical) || (prevVertical && currHorizontal)) {
                        shapeRenderer.rect(OFFSET_X + from.x() * TILE_SIZE, OFFSET_Y + from.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
                    }
                }

                float drawX = OFFSET_X + MathUtils.lerp(from.x(), to.x(), eased) * TILE_SIZE;
                float drawY = OFFSET_Y + MathUtils.lerp(from.y(), to.y(), eased) * TILE_SIZE;
                shapeRenderer.rect(drawX, drawY, TILE_SIZE, TILE_SIZE);
            }
        } else {
            for (Position segment : currentBody) {
                shapeRenderer.rect(OFFSET_X + segment.x() * TILE_SIZE, OFFSET_Y + segment.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            }
        }
        shapeRenderer.end();
    }

    private void drawElement(Texture texture, Position pos) {
        if (texture != null && pos != null) {
            batch.draw(texture, OFFSET_X + pos.x() * TILE_SIZE, OFFSET_Y + pos.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
        }
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public int getScore() {
        return score;
    }

    public void dispose() {
        batch.dispose();
        shapeRenderer.dispose();
        if (mapRenderer != null) {
            mapRenderer.dispose();
        }
        if (tiledMap != null) {
            tiledMap.dispose();
        }
    }
}
