package com.serpentsfeast.frontend.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.serpentsfeast.frontend.audio.AudioManager;
import com.serpentsfeast.frontend.entity.Apple;
import com.serpentsfeast.frontend.model.Direction;
import com.serpentsfeast.frontend.model.Position;
import com.serpentsfeast.frontend.model.Snake;
import com.serpentsfeast.frontend.obstacle.MovingObstacle;
import com.serpentsfeast.frontend.systems.AssetManager;

public class GamePanel {
    private static final int TILE_SIZE = 32;
    private static final int GRID_COLS = 20;
    private static final int GRID_ROWS = 15;

    private final SpriteBatch batch;
    private final ShapeRenderer shapeRenderer;
    private final Snake snake;

    private final Apple apple = new Apple(new Position(5, 5));
    private final MovingObstacle movingStone = new MovingObstacle(
            new Position(6, 10),
            Direction.RIGHT,
            0.35f,
            0, GRID_COLS - 1,
            0, GRID_ROWS - 1
    );

    private Position stonePos = new Position(10, 8);
    private Position bombPos = new Position(3, 12);
    private Position boostPos = new Position(15, 6);
    private Position shrinkPos = new Position(8, 3);
    private Position slowPos = new Position(14, 11);

    private float moveTimer = 0f;
    private float moveInterval = 0.15f;
    private boolean gameOver = false;
    private int score = 0;

    public GamePanel(Snake snake) {
        this.batch = new SpriteBatch();
        this.shapeRenderer = new ShapeRenderer();
        this.snake = snake;
    }

    public void update(float delta) {
        if (gameOver) return;

        movingStone.update(delta);
        if (movingStone.hitsSnake(snake)) {
            movingStone.onCollision(snake);
            gameOver = true;
            return;
        }

        moveTimer += delta;
        if (moveTimer >= moveInterval) {
            moveTimer = 0f;
            snake.move();
            checkCollisions();
        }
    }

    private void checkCollisions() {
        Position head = snake.getHead();
        AudioManager audio = AudioManager.getInstance();

        // 1. Cek batas arena (dinding)
        if (head.x() < 0 || head.x() >= GRID_COLS || head.y() < 0 || head.y() >= GRID_ROWS) {
            audio.playHitStone();
            gameOver = true;
            return;
        }

        // 2. Cek tabrak diri sendiri
        if (snake.hitsItself()) {
            audio.playHitSelf();
            gameOver = true;
            return;
        }

        // 3. Makan Apel
        if (apple.isEatenBy(snake)) {
            apple.onEaten(snake);
            score += apple.getPoints();
            apple.respawn(randomFreePosition());
        }

        // 4. Tabrak Batu Statis atau Rintangan Bergerak
        if (head.equals(stonePos)) {
            audio.playHitStone();
            gameOver = true;
            return;
        }
        if (movingStone.hitsSnake(snake)) {
            movingStone.onCollision(snake);
            gameOver = true;
            return;
        }

        // 5. Tabrak Bom
        if (head.equals(bombPos)) {
            audio.playBomb();
            gameOver = true;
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
            candidate = new Position(MathUtils.random(0, GRID_COLS - 1), MathUtils.random(0, GRID_ROWS - 1));
        } while (snake.occupies(candidate));
        return candidate;
    }

    public void render() {
        Gdx.gl.glClearColor(0.12f, 0.14f, 0.12f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        AssetManager assets = AssetManager.getInstance();

        // Render seluruh elemen gambar
        batch.begin();
        if (apple.isActive()) {
            drawElement(assets.getTexture("apple"), apple.getPosition());
        }
        drawElement(assets.getTexture("stone"), stonePos);
        if (movingStone.isActive()) {
            drawElement(assets.getTexture("stone"), movingStone.getPosition());
        }
        drawElement(assets.getTexture("bomb"), bombPos);
        drawElement(assets.getTexture("boost"), boostPos);
        drawElement(assets.getTexture("shrink"), shrinkPos);
        drawElement(assets.getTexture("slow"), slowPos);
        batch.end();

        // Render tubuh ular
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(gameOver ? 0.85f : 0.2f, gameOver ? 0.2f : 0.85f, 0.3f, 1f);
        for (Position segment : snake.getBody()) {
            shapeRenderer.rect(segment.x() * TILE_SIZE, segment.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
        }
        shapeRenderer.end();
    }

    private void drawElement(Texture texture, Position pos) {
        if (texture != null && pos != null) {
            batch.draw(texture, pos.x() * TILE_SIZE, pos.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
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
    }
}
