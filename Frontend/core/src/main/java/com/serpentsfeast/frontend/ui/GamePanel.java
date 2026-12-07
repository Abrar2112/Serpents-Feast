package com.serpentsfeast.frontend.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.serpentsfeast.frontend.audio.AudioManager;
import com.serpentsfeast.frontend.entity.Apple;
import com.serpentsfeast.frontend.model.Direction;
import com.serpentsfeast.frontend.model.Position;
import com.serpentsfeast.frontend.model.Snake;
import com.serpentsfeast.frontend.obstacle.Bomb;
import com.serpentsfeast.frontend.obstacle.MovingObstacle;
import com.serpentsfeast.frontend.obstacle.Wall;
import com.serpentsfeast.frontend.systems.AssetManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class GamePanel {
    private static final int TILE_SIZE = 32;
    private static final int STAGE1_COLS = 20;
    private static final int STAGE1_ROWS = 14;
    // Stage 2: arena 1.5x lebih besar (rasio sama, jadi pas di layar saat di-zoom out)
    private static final int STAGE2_COLS = 30;
    private static final int STAGE2_ROWS = 21;
    private static final int STAGE2_MIN_SCORE = 200;
    private static final float STAGE2_ZOOM_SECONDS = 1.5f;
    private static final int STAGE2_EXTRA_WALLS = 8;
    private static final int STAGE2_EXTRA_MOVING_STONES = 1;
    private static final int STAGE2_EXTRA_BOMBS = 1; // total 2 bom di stage 2
    private static final float STAGE2_BOMB_OFFSET_SECONDS = 2f;
    private static final float STAGE2_STONE_INTERVAL = 0.24f;
    // Jarak minimal (tile, Chebyshev) antara bom/obstacle baru dengan seluruh segmen badan ular
    private static final int OBSTACLE_MIN_SNAKE_DISTANCE = 3;
    public static final int OFFSET_X = 0;
    public static final int OFFSET_Y = 0;
    private static final float BOUNCE_DURATION = 0.18f;
    // Jeda sebelum tampilan Leaderboard Game Over muncul agar animasi pantulan & bintang pusing terlihat jelas
    private static final float CRASH_GAME_OVER_DELAY = 1.65f;

    private static final int PLAY_MIN_X = 1;
    private static final int PLAY_MIN_Y = 1;

    private static final float OBSTACLE_RELOCATE_SECONDS = 10f;
    private static final float MOVING_OBSTACLE_RELOCATE_SECONDS = 5f;
    private static final float BOMB_FUSE_SECONDS = 4f;
    private static final float BOMB_RESPAWN_DELAY_SECONDS = 0.65f;
    private static final int MOVING_PATROL_TILES = 3;
    private static final float POWERUP_DURATION_SECONDS = 10f;
    private static final float POWERUP_RESPAWN_DELAY_SECONDS = 10f;
    private static final float BASE_MOVE_INTERVAL = 0.15f;
    // Batas awal petak (45%) di mana pemain bisa langsung mengubah arah luncuran secara instan (0 ms delay)
    private static final float INSTANT_REDIRECT_WINDOW = 0.45f;
    // Ambang batas turn-snap (68% petak) agar belokan yang diantrekan langsung dieksekusi di ujung petak
    private static final float TURN_SNAP_THRESHOLD = 0.68f;
    private static final float POWERUP_EFFECT_DURATION_SECONDS = 10f;
    // Penambahan kecepatan awal (+65% kecepatan normal), memudar linear selama 10 detik
    private static final float BOOST_SPEED_BONUS = 0.65f;
    // Perlambatan konstan (65% dari kecepatan normal) selama 10 detik penuh
    private static final float SLOW_SPEED_FACTOR = 0.65f;

    private enum PowerUpType {
        BOOST("boost"),
        SHRINK("shrink"),
        SLOW("slow");

        final String textureKey;

        PowerUpType(String textureKey) {
            this.textureKey = textureKey;
        }
    }

    private static class TimedPowerUp {
        final PowerUpType type;
        Position position;
        boolean active;
        float timer;

        TimedPowerUp(PowerUpType type) {
            this.type = type;
            this.position = null;
            this.active = false;
            this.timer = 0f;
        }

        void spawn(Position position) {
            this.position = position;
            this.active = true;
            this.timer = 0f;
        }

        void deactivate() {
            this.active = false;
            this.position = null;
            this.timer = 0f;
        }
    }

    // Bom tambahan stage 2, masing-masing punya efek ledakan dan timer muncul sendiri
    private static class ExtraBomb {
        final Bomb bomb = new Bomb(new Position(0, 0), BOMB_FUSE_SECONDS, Bomb.DEFAULT_BLAST_RADIUS);
        final ExplosionEffect effect = new ExplosionEffect();
        float respawnTimer;
    }

    private static class ScorePopup {
        String text;
        float x;
        float y;
        float life;
        float maxLife;
        float r = 1f;
        float g = 0.95f;
        float b = 0.40f;
    }

    private static class EatSpark {
        float x;
        float y;
        float vx;
        float vy;
        float life;
        float maxLife;
        float size;
        float r;
        float g;
        float b;
    }

    private final SpriteBatch batch;
    private final ShapeRenderer shapeRenderer;
    private final BitmapFont countdownFont;
    private final BitmapFont popupFont;
    private final Snake snake;

    // Ukuran arena aktif (berubah saat naik ke stage 2)
    private int gridCols = STAGE1_COLS;
    private int gridRows = STAGE1_ROWS;
    private int playMaxX = STAGE1_COLS - 2;
    private int playMaxY = STAGE1_ROWS - 2;
    private int stage = 1;
    private float zoomTimer = 0f;
    private final List<Wall> extraWalls = new ArrayList<>();
    private final List<MovingObstacle> extraStones = new ArrayList<>();
    private final List<ExtraBomb> extraBombs = new ArrayList<>();
    private TiledMap stage2Map;

    private TiledMap tiledMap;
    private OrthogonalTiledMapRenderer mapRenderer;

    private final Apple apple = new Apple(new Position(5, 5));
    private final Wall wall = new Wall(new Position(10, 7));
    private final MovingObstacle movingStone = new MovingObstacle(
        new Position(6, 9),
        Direction.RIGHT,
        0.35f,
        PLAY_MIN_X, STAGE1_COLS - 2,
        PLAY_MIN_Y, STAGE1_ROWS - 2
    );
    private final Bomb bomb = new Bomb(new Position(3, 9), BOMB_FUSE_SECONDS, Bomb.DEFAULT_BLAST_RADIUS);
    private final ExplosionEffect explosionEffect = new ExplosionEffect();
    private final DizzyStarsEffect dizzyEffect = new DizzyStarsEffect();

    private float stoneTimer = 0f;
    private float bombRespawnTimer = 0f;
    private float movingStoneTimer = 0f;

    private final List<TimedPowerUp> powerUps = Arrays.asList(
        new TimedPowerUp(PowerUpType.BOOST),
        new TimedPowerUp(PowerUpType.SHRINK),
        new TimedPowerUp(PowerUpType.SLOW)
    );

    private float moveTimer = 0f;
    private float moveInterval = BASE_MOVE_INTERVAL;
    private float boostTimer = 0f;
    private float slowTimer = 0f;
    private float bounceTimer = 0f;
    private float gameOverDelayTimer = 0f;
    private final List<Position> previousBody = new ArrayList<>();
    private Direction previousDirection = Direction.RIGHT;
    private final List<Position> bounceFromBody = new ArrayList<>();
    private final List<ScorePopup> scorePopups = new ArrayList<>();
    private final List<EatSpark> eatSparks = new ArrayList<>();
    private boolean gameOver = false;
    private int score = 0;

    public GamePanel(Snake snake) {
        this.batch = new SpriteBatch();
        this.shapeRenderer = new ShapeRenderer();
        this.countdownFont = new BitmapFont();
        this.countdownFont.setUseIntegerPositions(false);
        this.countdownFont.getData().setScale(0.85f);
        this.popupFont = loadPopupFont();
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

        spawnInitialEntities();
    }

    private void spawnInitialEntities() {
        apple.setActive(false);
        wall.setActive(false);
        movingStone.setActive(false);
        bomb.setActive(false);
        bombRespawnTimer = 0f;
        explosionEffect.reset();
        dizzyEffect.reset();
        gameOverDelayTimer = 0f;
        scorePopups.clear();
        eatSparks.clear();
        boostTimer = 0f;
        slowTimer = 0f;
        moveInterval = BASE_MOVE_INTERVAL;
        moveTimer = 0f;
        for (TimedPowerUp powerUp : powerUps) {
            powerUp.deactivate();
        }

        apple.respawn(randomFreePosition(false));
        wall.reset(randomObstaclePosition());
        bomb.reset(randomObstaclePosition());
        relocateMovingStoneRandomly();
        for (TimedPowerUp powerUp : powerUps) {
            powerUp.spawn(randomFreePosition(false));
        }
        capturePreviousSnakeState();
    }

    private void capturePreviousSnakeState() {
        previousBody.clear();
        for (Position segment : snake.getBody()) {
            previousBody.add(segment);
        }
        previousDirection = snake.getDirection();
    }

    public void update(float delta) {
        explosionEffect.update(delta);
        for (ExtraBomb extra : extraBombs) {
            extra.effect.update(delta);
        }
        dizzyEffect.update(delta);
        updateEatEffects(delta);

        if (gameOver) {
            if (bounceTimer > 0f) {
                bounceTimer = Math.max(0f, bounceTimer - delta);
            }
            if (gameOverDelayTimer > 0f) {
                gameOverDelayTimer = Math.max(0f, gameOverDelayTimer - delta);
            }
            return;
        }

        // Game ditahan sebentar selama animasi zoom out
        if (zoomTimer > 0f) {
            zoomTimer = Math.max(0f, zoomTimer - delta);
            return;
        }

        updateObstacles(delta);
        if (gameOver) return;

        updatePowerUps(delta);

        moveTimer += delta;
        if (moveTimer >= moveInterval) {
            moveTimer -= moveInterval;
            if (moveTimer >= moveInterval) {
                moveTimer = 0f;
            }
            capturePreviousSnakeState();
            snake.move();
            checkCollisions();
            if (!gameOver && stage == 1 && score >= STAGE2_MIN_SCORE) {
                startStage2();
            }
        }
    }

    private void updateObstacles(float delta) {
        movingStone.update(delta, createMovingStoneBlocker(movingStone));
        if (movingStone.hitsSnake(snake)) {
            movingStone.onCollision(snake);
            triggerCrash(false);
            return;
        }

        for (MovingObstacle stone : extraStones) {
            stone.update(delta, createMovingStoneBlocker(stone));
            if (stone.hitsSnake(snake)) {
                stone.onCollision(snake);
                triggerCrash(false);
                return;
            }
        }

        stoneTimer += delta;
        if (stoneTimer >= OBSTACLE_RELOCATE_SECONDS) {
            stoneTimer = 0f;
            wall.reset(randomObstaclePosition());
            for (Wall extra : extraWalls) {
                extra.reset(randomObstaclePosition());
            }
        }

        updateBomb(delta);
        if (gameOver) {
            return;
        }
        updateExtraBombs(delta);
        if (gameOver) {
            return;
        }

        movingStoneTimer += delta;
        if (movingStoneTimer >= MOVING_OBSTACLE_RELOCATE_SECONDS) {
            movingStoneTimer = 0f;
            relocateMovingStoneRandomly();
            for (MovingObstacle stone : extraStones) {
                relocatePatrolRandomly(stone);
            }
        }
    }

    /**
     * Mencegah batu bergerak menginjak/menimpa apel, power-up, bom, batu statis, atau batu bergerak lain.
     */
    private MovingObstacle.TileBlocker createMovingStoneBlocker(final MovingObstacle self) {
        return new MovingObstacle.TileBlocker() {
            @Override
            public boolean isBlocked(Position candidate) {
                if (candidate == null) {
                    return true;
                }
                if (apple.isActive() && candidate.equals(apple.getPosition())) {
                    return true;
                }
                for (TimedPowerUp powerUp : powerUps) {
                    if (powerUp.active && candidate.equals(powerUp.position)) {
                        return true;
                    }
                }
                if (wall.isActive() && candidate.equals(wall.getPosition())) {
                    return true;
                }
                if (bomb.isActive() && candidate.equals(bomb.getPosition())) {
                    return true;
                }
                for (Wall extra : extraWalls) {
                    if (extra.isActive() && candidate.equals(extra.getPosition())) {
                        return true;
                    }
                }
                for (ExtraBomb extra : extraBombs) {
                    if (extra.bomb.isActive() && candidate.equals(extra.bomb.getPosition())) {
                        return true;
                    }
                }
                if (movingStone != self && movingStone.isActive() && candidate.equals(movingStone.getPosition())) {
                    return true;
                }
                for (MovingObstacle other : extraStones) {
                    if (other != self && other.isActive() && candidate.equals(other.getPosition())) {
                        return true;
                    }
                }
                return false;
            }
        };
    }

    private void updateBomb(float delta) {
        if (bomb.isActive()) {
            bomb.update(delta);
            if (bomb.isFuseExpired()) {
                detonateBomb(false);
            }
        } else {
            bombRespawnTimer += delta;
            if (bombRespawnTimer >= BOMB_RESPAWN_DELAY_SECONDS) {
                bombRespawnTimer = 0f;
                bomb.reset(randomObstaclePosition());
            }
        }
    }

    private void updateExtraBombs(float delta) {
        for (ExtraBomb extra : extraBombs) {
            if (extra.bomb.isActive()) {
                extra.bomb.update(delta);
                if (extra.bomb.isFuseExpired()) {
                    detonate(extra.bomb, extra.effect, false);
                    extra.respawnTimer = 0f;
                }
            } else {
                extra.respawnTimer += delta;
                if (extra.respawnTimer >= BOMB_RESPAWN_DELAY_SECONDS) {
                    extra.respawnTimer = 0f;
                    extra.bomb.reset(randomObstaclePosition());
                }
            }
            if (gameOver) {
                return;
            }
        }
    }

    private void detonateBomb(boolean directContact) {
        detonate(bomb, explosionEffect, directContact);
        bombRespawnTimer = 0f;
    }

    private void detonate(Bomb bomb, ExplosionEffect effect, boolean directContact) {
        Position blastCenter = bomb.getPosition();
        if (blastCenter == null) {
            return;
        }

        bomb.onCollision(snake);
        effect.trigger(blastCenter, bomb.getBlastRadius(), TILE_SIZE);
        boolean snakeHit = directContact || bomb.hitsAnySegmentInBlastRadius(snake);
        bomb.detonate();

        if (snakeHit) {
            triggerExplosionGameOver();
        }
    }

    private void triggerExplosionGameOver() {
        // Ledakan bom langsung mengakhiri permainan tanpa animasi pantulan mundur
        bounceFromBody.clear();
        bounceTimer = 0f;
        dizzyEffect.reset();
        gameOverDelayTimer = 0f;
        gameOver = true;
    }

    private void relocateMovingStoneRandomly() {
        relocatePatrolRandomly(movingStone);
    }

    private void relocatePatrolRandomly(MovingObstacle obstacle) {
        // Nonaktifkan sementara agar jalur lama tidak menghalangi pencarian jalur patroli baru
        obstacle.setActive(false);
        int maxAttempts = gridCols * gridRows * 4;
        for (int minDist = OBSTACLE_MIN_SNAKE_DISTANCE; minDist >= 0; minDist--) {
            boolean avoidFront = minDist > 0;
            for (int attempt = 0; attempt < maxAttempts; attempt++) {
                boolean horizontal = MathUtils.randomBoolean();
                int minX;
                int maxX;
                int minY;
                int maxY;
                Position t0;
                Position t1;
                Position t2;

                if (horizontal) {
                    int x0 = MathUtils.random(PLAY_MIN_X, playMaxX - MOVING_PATROL_TILES + 1);
                    int y0 = MathUtils.random(PLAY_MIN_Y, playMaxY);
                    minX = x0;
                    maxX = x0 + MOVING_PATROL_TILES - 1;
                    minY = y0;
                    maxY = y0;
                    t0 = new Position(x0, y0);
                    t1 = new Position(x0 + 1, y0);
                    t2 = new Position(x0 + 2, y0);
                } else {
                    int x0 = MathUtils.random(PLAY_MIN_X, playMaxX);
                    int y0 = MathUtils.random(PLAY_MIN_Y, playMaxY - MOVING_PATROL_TILES + 1);
                    minX = x0;
                    maxX = x0;
                    minY = y0;
                    maxY = y0 + MOVING_PATROL_TILES - 1;
                    t0 = new Position(x0, y0);
                    t1 = new Position(x0, y0 + 1);
                    t2 = new Position(x0, y0 + 2);
                }

                if (!isPositionBlocked(t0, avoidFront)
                        && !isPositionBlocked(t1, avoidFront)
                        && !isPositionBlocked(t2, avoidFront)
                        && isFarEnoughFromSnake(t0, minDist)
                        && isFarEnoughFromSnake(t1, minDist)
                        && isFarEnoughFromSnake(t2, minDist)) {
                    boolean startFromMin = MathUtils.randomBoolean();
                    Position startPos = startFromMin ? t0 : t2;
                    Direction dir = horizontal
                            ? (startFromMin ? Direction.RIGHT : Direction.LEFT)
                            : (startFromMin ? Direction.UP : Direction.DOWN);
                    obstacle.relocatePatrol(startPos, dir, minX, maxX, minY, maxY);
                    return;
                }
            }
        }

        // Fallback super aman: tempatkan di 1 petak kosong yang aman tanpa memperluas jalur ke atas apel/item
        Position fallback = randomObstaclePosition();
        obstacle.relocatePatrol(fallback, Direction.RIGHT, fallback.x(), fallback.x(), fallback.y(), fallback.y());
    }

    private void updatePowerUps(float delta) {
        if (boostTimer > 0f) {
            boostTimer = Math.max(0f, boostTimer - delta);
        }
        if (slowTimer > 0f) {
            slowTimer = Math.max(0f, slowTimer - delta);
        }
        refreshMoveInterval();

        for (TimedPowerUp powerUp : powerUps) {
            powerUp.timer += delta;
            if (powerUp.active) {
                if (powerUp.timer >= POWERUP_DURATION_SECONDS) {
                    powerUp.deactivate();
                }
            } else {
                if (powerUp.timer >= POWERUP_RESPAWN_DELAY_SECONDS) {
                    powerUp.spawn(randomFreePosition(false));
                }
            }
        }
    }

    private void refreshMoveInterval() {
        float boostMultiplier = boostTimer > 0f
                ? 1f + BOOST_SPEED_BONUS * (boostTimer / POWERUP_EFFECT_DURATION_SECONDS)
                : 1f;
        float slowMultiplier = slowTimer > 0f ? SLOW_SPEED_FACTOR : 1f;
        float nextInterval = BASE_MOVE_INTERVAL / (boostMultiplier * slowMultiplier);
        if (nextInterval != moveInterval && moveInterval > 0f) {
            moveTimer = (moveTimer / moveInterval) * nextInterval;
            moveInterval = nextInterval;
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
        snake.stepBack(PLAY_MIN_X, playMaxX, PLAY_MIN_Y, playMaxY);
        bounceTimer = BOUNCE_DURATION;
        dizzyEffect.trigger();
        gameOverDelayTimer = CRASH_GAME_OVER_DELAY;
        gameOver = true;
    }

    private void checkCollisions() {
        Position head = snake.getHead();
        AudioManager audio = AudioManager.getInstance();

        // 1. Cek batas arena (dinding)
        if (head.x() < PLAY_MIN_X || head.x() > playMaxX
            || head.y() < PLAY_MIN_Y || head.y() > playMaxY) {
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
            Position eatenPos = apple.getPosition();
            int gainedPoints = apple.getPoints();
            apple.onEaten(snake);
            score += gainedPoints;
            if (eatenPos != null) {
                spawnAppleEatEffect(eatenPos, gainedPoints);
            }
            apple.respawn(randomFreePosition(false));
        }

        // 4. Tabrak Batu Statis (Wall) atau Rintangan Bergerak
        if (wall.hitsSnake(snake)) {
            stoneTimer = 0f;
            wall.onCollision(snake);
            triggerCrash(true);
            return;
        }
        if (movingStone.hitsSnake(snake)) {
            movingStoneTimer = 0f;
            movingStone.onCollision(snake);
            triggerCrash(true);
            return;
        }

        // Rintangan tambahan stage 2
        for (Wall extra : extraWalls) {
            if (extra.hitsSnake(snake)) {
                stoneTimer = 0f;
                extra.onCollision(snake);
                triggerCrash(true);
                return;
            }
        }
        for (MovingObstacle stone : extraStones) {
            if (stone.hitsSnake(snake)) {
                movingStoneTimer = 0f;
                stone.onCollision(snake);
                triggerCrash(true);
                return;
            }
        }

        // 5. Tabrak Bom (langsung meledak tanpa ular memantul mundur)
        if (bomb.hitsSnake(snake)) {
            detonateBomb(true);
            return;
        }

        for (ExtraBomb extra : extraBombs) {
            if (extra.bomb.hitsSnake(snake)) {
                detonate(extra.bomb, extra.effect, true);
                extra.respawnTimer = 0f;
                return;
            }
        }

        // 6-8. Power-Up: Boost, Shrink, Slow
        for (TimedPowerUp powerUp : powerUps) {
            if (powerUp.active && head.equals(powerUp.position)) {
                Position pickupPos = powerUp.position;
                applyPowerUp(powerUp.type);
                if (pickupPos != null) {
                    spawnPowerUpEffect(pickupPos, powerUp.type);
                }
                audio.playGetItem();
                powerUp.deactivate();
            }
        }
    }

    private void applyPowerUp(PowerUpType type) {
        switch (type) {
            case BOOST:
                boostTimer = POWERUP_EFFECT_DURATION_SECONDS;
                refreshMoveInterval();
                break;
            case SHRINK:
                snake.shrink(2);
                break;
            case SLOW:
                slowTimer = POWERUP_EFFECT_DURATION_SECONDS;
                refreshMoveInterval();
                break;
            default:
                break;
        }
    }

    private Position randomFreePosition(boolean avoidFrontOfHead) {
        int maxAttempts = gridCols * gridRows * 4;
        Position candidate = null;
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            candidate = new Position(
                MathUtils.random(PLAY_MIN_X, playMaxX),
                MathUtils.random(PLAY_MIN_Y, playMaxY)
            );
            if (!isPositionBlocked(candidate, avoidFrontOfHead)) {
                return candidate;
            }
        }
        for (int x = PLAY_MIN_X; x <= playMaxX; x++) {
            for (int y = PLAY_MIN_Y; y <= playMaxY; y++) {
                Position fallback = new Position(x, y);
                if (!isPositionBlocked(fallback, false)) {
                    return fallback;
                }
            }
        }
        return candidate;
    }

    /**
     * Memilih posisi kosong untuk bom/obstacle dengan jarak minimal 3 tile dari seluruh segmen badan ular.
     * Jika arena sangat penuh, jarak diturunkan bertahap (3 -> 2 -> 1 -> 0) agar game tidak pernah hang.
     */
    private Position randomObstaclePosition() {
        int maxAttempts = gridCols * gridRows * 4;
        for (int minDist = OBSTACLE_MIN_SNAKE_DISTANCE; minDist >= 1; minDist--) {
            for (int attempt = 0; attempt < maxAttempts; attempt++) {
                Position candidate = new Position(
                    MathUtils.random(PLAY_MIN_X, playMaxX),
                    MathUtils.random(PLAY_MIN_Y, playMaxY)
                );
                if (!isPositionBlocked(candidate, true) && isFarEnoughFromSnake(candidate, minDist)) {
                    return candidate;
                }
            }
            // Scan deterministik agar pasti ketemu jika masih ada petak valid pada jarak minDist
            List<Position> validTiles = new ArrayList<>();
            for (int x = PLAY_MIN_X; x <= playMaxX; x++) {
                for (int y = PLAY_MIN_Y; y <= playMaxY; y++) {
                    Position candidate = new Position(x, y);
                    if (!isPositionBlocked(candidate, true) && isFarEnoughFromSnake(candidate, minDist)) {
                        validTiles.add(candidate);
                    }
                }
            }
            if (!validTiles.isEmpty()) {
                return validTiles.get(MathUtils.random(validTiles.size() - 1));
            }
        }
        return randomFreePosition(true);
    }

    private boolean isFarEnoughFromSnake(Position candidate, int minDistance) {
        if (minDistance <= 0) {
            return true;
        }
        for (Position segment : snake.getBody()) {
            int dx = Math.abs(candidate.x() - segment.x());
            int dy = Math.abs(candidate.y() - segment.y());
            if (Math.max(dx, dy) < minDistance) {
                return false;
            }
        }
        return true;
    }

    private boolean isPositionBlocked(Position candidate, boolean avoidFrontOfHead) {
        if (snake.occupies(candidate)) {
            return true;
        }
        if (apple.isActive() && candidate.equals(apple.getPosition())) {
            return true;
        }
        if ((wall.isActive() && candidate.equals(wall.getPosition()))
                || (bomb.isActive() && candidate.equals(bomb.getPosition()))) {
            return true;
        }
        // Blokir seluruh jalur patroli batu gerak agar apel, power-up, & item lain tidak muncul di lintasan batu
        if (movingStone.occupiesPatrol(candidate)) {
            return true;
        }
        for (TimedPowerUp powerUp : powerUps) {
            if (powerUp.active && candidate.equals(powerUp.position)) {
                return true;
            }
        }
        for (Wall extra : extraWalls) {
            if (extra.isActive() && candidate.equals(extra.getPosition())) {
                return true;
            }
        }
        for (MovingObstacle stone : extraStones) {
            if (stone.occupiesPatrol(candidate)) {
                return true;
            }
        }
        for (ExtraBomb extra : extraBombs) {
            if (extra.bomb.isActive() && candidate.equals(extra.bomb.getPosition())) {
                return true;
            }
        }
        if (avoidFrontOfHead) {
            Position head = snake.getHead();
            Direction dir = snake.getDirection();
            if (dir != null) {
                Position ahead1 = head.move(dir);
                Position ahead2 = ahead1.move(dir);
                Position ahead3 = ahead2.move(dir);
                if (candidate.equals(ahead1) || candidate.equals(ahead2) || candidate.equals(ahead3)) {
                    return true;
                }
            }
            Direction nextDir = snake.getNextDirection();
            if (nextDir != null) {
                Position next1 = head.move(nextDir);
                Position next2 = next1.move(nextDir);
                if (candidate.equals(next1) || candidate.equals(next2)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void startStage2() {
        stage = 2;
        gridCols = STAGE2_COLS;
        gridRows = STAGE2_ROWS;
        playMaxX = gridCols - 2;
        playMaxY = gridRows - 2;
        zoomTimer = STAGE2_ZOOM_SECONDS;
        moveTimer = 0f;

        if (tiledMap != null) {
            stage2Map = buildBigMap(tiledMap, gridCols, gridRows);
        }

        movingStone.setMoveInterval(STAGE2_STONE_INTERVAL);
        for (int i = 0; i < STAGE2_EXTRA_WALLS; i++) {
            extraWalls.add(new Wall(randomObstaclePosition()));
        }
        for (int i = 0; i < STAGE2_EXTRA_MOVING_STONES; i++) {
            MovingObstacle stone = new MovingObstacle(randomObstaclePosition(), Direction.RIGHT, STAGE2_STONE_INTERVAL);
            relocatePatrolRandomly(stone);
            extraStones.add(stone);
        }
        for (int i = 0; i < STAGE2_EXTRA_BOMBS; i++) {
            ExtraBomb extra = new ExtraBomb();
            extra.bomb.setActive(false);
            // Muncul belakangan supaya tidak meledak barengan dengan bom pertama
            extra.respawnTimer = BOMB_RESPAWN_DELAY_SECONDS - STAGE2_BOMB_OFFSET_SECONDS * (i + 1);
            extraBombs.add(extra);
        }
    }

    // Membuat map besar dari arena.tmx: tepi tetap jadi tepi, bagian dalam diulang
    private TiledMap buildBigMap(TiledMap source, int cols, int rows) {
        TiledMap big = new TiledMap();
        for (MapLayer layer : source.getLayers()) {
            if (!layer.isVisible() || !(layer instanceof TiledMapTileLayer)) {
                continue;
            }
            TiledMapTileLayer from = (TiledMapTileLayer) layer;
            TiledMapTileLayer to = new TiledMapTileLayer(
                cols, rows, (int) from.getTileWidth(), (int) from.getTileHeight());
            for (int x = 0; x < cols; x++) {
                for (int y = 0; y < rows; y++) {
                    to.setCell(x, y, from.getCell(
                        sourceIndex(x, cols, from.getWidth()),
                        sourceIndex(y, rows, from.getHeight())));
                }
            }
            big.getLayers().add(to);
        }
        return big;
    }

    private int sourceIndex(int index, int size, int sourceSize) {
        if (index == 0) return 0;
        if (index == size - 1) return sourceSize - 1;
        return 1 + (index - 1) % (sourceSize - 2);
    }

    // Skala gambar arena: 1 di stage 1, mengecil halus sampai pas layar di stage 2
    private float getArenaScale() {
        if (stage == 1) {
            return 1f;
        }
        float t = 1f - zoomTimer / STAGE2_ZOOM_SECONDS;
        float eased = t * t * (3f - 2f * t);
        return MathUtils.lerp(1f, (float) STAGE1_COLS / STAGE2_COLS, eased);
    }

    public void render() {
        render(null);
    }

    public void render(OrthographicCamera camera) {
        Gdx.gl.glClearColor(0.08f, 0.09f, 0.08f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        float arenaScale = getArenaScale();
        if (camera != null) {
            Matrix4 arenaMatrix = camera.combined.cpy().scale(arenaScale, arenaScale, 1f);
            shapeRenderer.setProjectionMatrix(arenaMatrix);
            batch.setProjectionMatrix(arenaMatrix);
        }

        float shakeX = explosionEffect.getShakeOffset(4f) + dizzyEffect.getShakeOffset(3f);
        float shakeY = explosionEffect.getShakeOffset(4f) + dizzyEffect.getShakeOffset(3f);
        for (ExtraBomb extra : extraBombs) {
            shakeX += extra.effect.getShakeOffset(4f);
            shakeY += extra.effect.getShakeOffset(4f);
        }
        float renderOriginX = OFFSET_X + shakeX;
        float renderOriginY = OFFSET_Y + shakeY;

        float arenaX = renderOriginX;
        float arenaY = renderOriginY;
        float arenaWidth = gridCols * TILE_SIZE;
        float arenaHeight = gridRows * TILE_SIZE;
        float borderWidth = 4f;

        // Render Tiled Map jika tersedia
        if (mapRenderer != null && camera != null) {
            // Gambar warna dasar arena senada lantai map
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            shapeRenderer.setColor(0.78f, 0.66f, 0.44f, 1f);
            shapeRenderer.rect(arenaX, arenaY, arenaWidth, arenaHeight);
            shapeRenderer.end();

            // Pasang kamera & geser ke posisi arena
            Matrix4 mapMatrix = camera.combined.cpy()
                .scale(arenaScale, arenaScale, 1f)
                .translate(renderOriginX, renderOriginY, 0);
            mapRenderer.setView(mapMatrix, 0f, 0f, arenaWidth, arenaHeight);

            // Render layer Tiled Map
            mapRenderer.getBatch().begin();
            TiledMap activeMap = stage2Map != null ? stage2Map : tiledMap;
            for (MapLayer layer : activeMap.getLayers()) {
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

        // Render area bahaya 3x3 di sekitar bom aktif
        renderBombDangerZone(bomb, renderOriginX, renderOriginY);
        for (ExtraBomb extra : extraBombs) {
            renderBombDangerZone(extra.bomb, renderOriginX, renderOriginY);
        }

        AssetManager assets = AssetManager.getInstance();

        // Render seluruh elemen gambar & ular
        batch.begin();
        if (apple.isActive()) {
            drawElement(assets.getTexture("apple"), apple.getPosition(), renderOriginX, renderOriginY);
        }
        if (wall.isActive()) {
            drawElement(assets.getTexture("stone"), wall.getPosition(), renderOriginX, renderOriginY);
        }
        if (movingStone.isActive()) {
            drawElement(assets.getTexture("stone"), movingStone.getPosition(), renderOriginX, renderOriginY);
        }
        for (Wall extra : extraWalls) {
            drawElement(assets.getTexture("stone"), extra.getPosition(), renderOriginX, renderOriginY);
        }
        for (MovingObstacle stone : extraStones) {
            drawElement(assets.getTexture("stone"), stone.getPosition(), renderOriginX, renderOriginY);
        }
        if (bomb.isActive()) {
            drawBomb(batch, bomb, assets.getTexture("bomb"), renderOriginX, renderOriginY);
        }
        for (ExtraBomb extra : extraBombs) {
            if (extra.bomb.isActive()) {
                drawBomb(batch, extra.bomb, assets.getTexture("bomb"), renderOriginX, renderOriginY);
            }
        }
        for (TimedPowerUp powerUp : powerUps) {
            if (powerUp.active) {
                drawElement(assets.getTexture(powerUp.type.textureKey), powerUp.position, renderOriginX, renderOriginY);
            }
        }

        // Render ular (kepala, badan, ekor dengan rotasi & belokan halus)
        renderSnake(batch, assets, renderOriginX, renderOriginY);
        batch.end();

        // Render bar & angka hitung mundur bom
        if (bomb.isActive()) {
            renderBombFuseBar(bomb, renderOriginX, renderOriginY);
            renderBombCountdownText(bomb, renderOriginX, renderOriginY);
        }
        for (ExtraBomb extra : extraBombs) {
            if (extra.bomb.isActive()) {
                renderBombFuseBar(extra.bomb, renderOriginX, renderOriginY);
                renderBombCountdownText(extra.bomb, renderOriginX, renderOriginY);
            }
        }

        // Render efek percikan & teks "+10" saat makan apel
        renderAppleEatEffects(renderOriginX, renderOriginY);

        // Render animasi bintang pusing berputar di atas kepala ular saat menabrak rintangan
        renderDizzyStars(renderOriginX, renderOriginY);

        // Render efek ledakan 3x3 di atas arena
        explosionEffect.render(
            shapeRenderer,
            renderOriginX,
            renderOriginY,
            TILE_SIZE,
            PLAY_MIN_X,
            playMaxX,
            PLAY_MIN_Y,
            playMaxY
        );
        for (ExtraBomb extra : extraBombs) {
            extra.effect.render(
                shapeRenderer,
                renderOriginX,
                renderOriginY,
                TILE_SIZE,
                PLAY_MIN_X,
                playMaxX,
                PLAY_MIN_Y,
                playMaxY
            );
        }
    }

    private void renderBombDangerZone(Bomb bomb, float originX, float originY) {
        Position bombPos = bomb.getPosition();
        if (!bomb.isActive() || bombPos == null) {
            return;
        }

        float remaining = bomb.getRemainingTime();
        float progress = bomb.getFuseProgress();
        float pulseFreq = remaining <= 2f ? 14f : 5f;
        float pulse = 0.5f + 0.5f * MathUtils.sin(progress * bomb.getFuseDuration() * pulseFreq);

        float fillAlpha = remaining <= 2f
            ? (0.16f + 0.20f * pulse)
            : (0.06f + 0.06f * pulse);
        float borderAlpha = remaining <= 2f
            ? (0.55f + 0.35f * pulse)
            : (0.25f + 0.15f * pulse);

        float r = 1f;
        float g = MathUtils.lerp(0.55f, 0.16f, progress);
        float b = 0.10f;

        int radius = bomb.getBlastRadius();
        int bx0 = Math.max(PLAY_MIN_X, bombPos.x() - radius);
        int bx1 = Math.min(playMaxX, bombPos.x() + radius);
        int by0 = Math.max(PLAY_MIN_Y, bombPos.y() - radius);
        int by1 = Math.min(playMaxY, bombPos.y() + radius);
        if (bx0 > bx1 || by0 > by1) {
            return;
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(r, g, b, fillAlpha);
        for (int gx = bx0; gx <= bx1; gx++) {
            for (int gy = by0; gy <= by1; gy++) {
                shapeRenderer.rect(
                    originX + gx * TILE_SIZE + 1f,
                    originY + gy * TILE_SIZE + 1f,
                    TILE_SIZE - 2f,
                    TILE_SIZE - 2f
                );
            }
        }
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(r, g, b, borderAlpha);
        shapeRenderer.rect(
            originX + bx0 * TILE_SIZE,
            originY + by0 * TILE_SIZE,
            (bx1 - bx0 + 1) * TILE_SIZE,
            (by1 - by0 + 1) * TILE_SIZE
        );
        shapeRenderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawBomb(SpriteBatch batch, Bomb bomb, Texture bombTex, float originX, float originY) {
        Position pos = bomb.getPosition();
        if (pos == null) {
            return;
        }
        float remaining = bomb.getRemainingTime();
        float progress = bomb.getFuseProgress();
        float pulseFreq = remaining <= 2f ? 16f : 6f;
        float pulse = 0.5f + 0.5f * MathUtils.sin(progress * bomb.getFuseDuration() * pulseFreq);

        if (bombTex == null) {
            return;
        }

        float scale = 1f + (remaining <= 2f ? 0.14f * pulse : 0.05f * pulse);
        if (remaining <= 2f) {
            batch.setColor(1f, 0.52f + 0.48f * (1f - pulse), 0.52f + 0.48f * (1f - pulse), 1f);
        } else {
            batch.setColor(Color.WHITE);
        }

        float x = originX + pos.x() * TILE_SIZE;
        float y = originY + pos.y() * TILE_SIZE;
        float halfSize = TILE_SIZE / 2f;
        batch.draw(
            bombTex,
            x, y,
            halfSize, halfSize,
            TILE_SIZE, TILE_SIZE,
            scale, scale,
            0f,
            0, 0,
            bombTex.getWidth(), bombTex.getHeight(),
            false, false
        );
        batch.setColor(Color.WHITE);
    }

    private void renderBombFuseBar(Bomb bomb, float originX, float originY) {
        Position pos = bomb.getPosition();
        if (pos == null) {
            return;
        }
        float remainingRatio = 1f - bomb.getFuseProgress();
        float barWidth = TILE_SIZE - 6f;
        float barHeight = 4f;
        float barX = originX + pos.x() * TILE_SIZE + 3f;
        float barY = originY + pos.y() * TILE_SIZE + 2f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0f, 0f, 0f, 0.72f);
        shapeRenderer.rect(barX - 1f, barY - 1f, barWidth + 2f, barHeight + 2f);

        if (bomb.getRemainingTime() <= 2f) {
            shapeRenderer.setColor(1f, 0.24f, 0.16f, 0.95f);
        } else {
            shapeRenderer.setColor(1f, 0.78f, 0.20f, 0.95f);
        }
        shapeRenderer.rect(barX, barY, barWidth * remainingRatio, barHeight);
        shapeRenderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void renderBombCountdownText(Bomb bomb, float originX, float originY) {
        Position pos = bomb.getPosition();
        if (pos == null || countdownFont == null) {
            return;
        }
        int secondsLeft = Math.max(1, MathUtils.ceil(bomb.getRemainingTime()));
        String label = Integer.toString(secondsLeft);
        float tileX = originX + pos.x() * TILE_SIZE;
        float tileY = originY + pos.y() * TILE_SIZE;

        batch.begin();
        countdownFont.setColor(0f, 0f, 0f, 0.85f);
        countdownFont.draw(batch, label, tileX + 1f, tileY + TILE_SIZE - 4f, TILE_SIZE, Align.center, false);

        if (secondsLeft <= 2) {
            countdownFont.setColor(1f, 0.30f, 0.22f, 1f);
        } else {
            countdownFont.setColor(1f, 0.94f, 0.35f, 1f);
        }
        countdownFont.draw(batch, label, tileX, tileY + TILE_SIZE - 3f, TILE_SIZE, Align.center, false);
        countdownFont.setColor(Color.WHITE);
        batch.end();
    }

    private void renderSnake(SpriteBatch batch, AssetManager assets, float originX, float originY) {
        List<Position> segments = snake.getBodyList();
        if (segments.isEmpty()) return;

        Texture headTex = assets.getTexture("snake_head");
        Texture bodyTex = assets.getTexture("snake_body");
        Texture cornerCwTex = assets.getTexture("snake_corner_cw");
        Texture cornerCcwTex = assets.getTexture("snake_corner_ccw");
        Texture tailTex = assets.getTexture("snake_tail");

        // Fallback ke ShapeRenderer jika tekstur gambar tidak tersedia
        if (headTex == null && bodyTex == null && tailTex == null) {
            renderSnakeShapes(segments, originX, originY);
            return;
        }

        if (gameOver) {
            batch.setColor(1f, 0.45f, 0.45f, 1f);
        } else {
            batch.setColor(Color.WHITE);
        }

        int size = segments.size();
        boolean animatingBounce = bounceTimer > 0f && bounceFromBody.size() == size;
        if (animatingBounce) {
            float t = 1f - (bounceTimer / BOUNCE_DURATION);
            float eased = 1f - (1f - t) * (1f - t);
            for (int i = size - 1; i >= 0; i--) {
                Position current = segments.get(i);
                Position from = bounceFromBody.get(i);
                Texture texture = resolveStaticSegmentTexture(segments, i, headTex, bodyTex, cornerCwTex, cornerCcwTex, tailTex);
                float rotation = resolveStaticSegmentRotation(segments, i);
                if (texture != null) {
                    float tileX = MathUtils.lerp(from.x(), current.x(), eased);
                    float tileY = MathUtils.lerp(from.y(), current.y(), eased);
                    drawRotatedTile(batch, texture, tileX, tileY, rotation, originX, originY);
                }
            }
            batch.setColor(Color.WHITE);
            return;
        }

        boolean canGlide = !gameOver && zoomTimer <= 0f && bounceFromBody.isEmpty() && size >= 2;
        if (canGlide) {
            float moveAlpha = MathUtils.clamp(moveTimer / moveInterval, 0f, 1f);
            renderForwardGlidingSnake(batch, segments, moveAlpha, headTex, bodyTex, cornerCwTex, cornerCcwTex, tailTex, originX, originY);
            batch.setColor(Color.WHITE);
            return;
        }

        for (int i = size - 1; i >= 0; i--) {
            Position current = segments.get(i);
            Texture texture = resolveStaticSegmentTexture(segments, i, headTex, bodyTex, cornerCwTex, cornerCcwTex, tailTex);
            float rotation = resolveStaticSegmentRotation(segments, i);
            if (texture != null) {
                drawRotatedTile(batch, texture, current.x(), current.y(), rotation, originX, originY);
            }
        }

        batch.setColor(Color.WHITE);
    }

    private void renderSnakeShapes(List<Position> segments, float originX, float originY) {
        batch.end();
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(gameOver ? 0.85f : 0.2f, gameOver ? 0.2f : 0.85f, 0.3f, 1f);

        int size = segments.size();
        if (bounceTimer > 0f && bounceFromBody.size() == size) {
            float t = 1f - (bounceTimer / BOUNCE_DURATION);
            float eased = 1f - (1f - t) * (1f - t);

            for (int i = 0; i < size; i++) {
                Position from = bounceFromBody.get(i);
                Position to = segments.get(i);

                if (i > 0) {
                    Position prevFrom = bounceFromBody.get(i - 1);
                    Position prevTo = segments.get(i - 1);
                    boolean prevHorizontal = prevTo.x() != prevFrom.x();
                    boolean currVertical = to.y() != from.y();
                    boolean prevVertical = prevTo.y() != prevFrom.y();
                    boolean currHorizontal = to.x() != from.x();
                    if ((prevHorizontal && currVertical) || (prevVertical && currHorizontal)) {
                        shapeRenderer.rect(originX + from.x() * TILE_SIZE, originY + from.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
                    }
                }

                float drawX = originX + MathUtils.lerp(from.x(), to.x(), eased) * TILE_SIZE;
                float drawY = originY + MathUtils.lerp(from.y(), to.y(), eased) * TILE_SIZE;
                shapeRenderer.rect(drawX, drawY, TILE_SIZE, TILE_SIZE);
            }
        } else if (!gameOver && zoomTimer <= 0f && bounceFromBody.isEmpty() && size >= 2) {
            float alpha = MathUtils.clamp(moveTimer / moveInterval, 0f, 1f);
            Position head = segments.get(0);
            Position nextHead = head.move(snake.getActiveDirection());
            boolean tailMoved = !snake.willGrowNext();
            Position oldTail = segments.get(size - 1);

            for (int i = 0; i < size - 1; i++) {
                Position seg = segments.get(i);
                shapeRenderer.rect(originX + seg.x() * TILE_SIZE, originY + seg.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            }
            if (tailMoved) {
                Position toTail = segments.get(size - 2);
                float tailX = originX + MathUtils.lerp(oldTail.x(), toTail.x(), alpha) * TILE_SIZE;
                float tailY = originY + MathUtils.lerp(oldTail.y(), toTail.y(), alpha) * TILE_SIZE;
                shapeRenderer.rect(tailX, tailY, TILE_SIZE, TILE_SIZE);
            } else {
                shapeRenderer.rect(originX + oldTail.x() * TILE_SIZE, originY + oldTail.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            }
            float headAlpha = isHardObstacleAhead(nextHead) ? Math.min(alpha, 0.50f) : alpha;
            float headX = originX + MathUtils.lerp(head.x(), nextHead.x(), headAlpha) * TILE_SIZE;
            float headY = originY + MathUtils.lerp(head.y(), nextHead.y(), headAlpha) * TILE_SIZE;
            shapeRenderer.rect(headX, headY, TILE_SIZE, TILE_SIZE);
        } else {
            for (Position segment : segments) {
                shapeRenderer.rect(originX + segment.x() * TILE_SIZE, originY + segment.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            }
        }
        shapeRenderer.end();
        batch.begin();
    }

    /**
     * Forward Interpolation: ular meluncur halus dari posisi logika saat ini menuju petak tujuan berikutnya.
     * Menghilangkan lag visual 1 petak penuh sehingga visual kepala ular 100% sinkron dengan posisi nyata
     * dan langsung berbelok instan ketika pemain menekan tombol arah.
     */
    private void renderForwardGlidingSnake(
            SpriteBatch batch,
            List<Position> currentBody,
            float alpha,
            Texture headTex,
            Texture bodyTex,
            Texture cornerCwTex,
            Texture cornerCcwTex,
            Texture tailTex,
            float originX,
            float originY) {
        int bodySize = currentBody.size();
        Position currentHead = currentBody.get(0);
        Direction activeDir = snake.getActiveDirection();
        Position nextHead = currentHead.move(activeDir);

        boolean tailMoved = !snake.willGrowNext();
        Position oldTail = currentBody.get(bodySize - 1);

        // Bangun daftar segmen luncuran: [nextHead, currentHead, ..., toTail]
        List<Position> glideSegments = new ArrayList<>(bodySize + 1);
        glideSegments.add(nextHead);
        int copyLimit = tailMoved ? (bodySize - 1) : bodySize;
        for (int i = 0; i < copyLimit; i++) {
            glideSegments.add(currentBody.get(i));
        }

        int size = glideSegments.size();
        // Cegah kepala ular menembus terlalu dalam ke dinding/batu tepat sebelum tabrakan
        float headAlpha = isHardObstacleAhead(nextHead) ? Math.min(alpha, 0.50f) : alpha;

        // 1. Ekor ular (meluncur halus dari ekor lama ke posisi ekor baru)
        Position toTail = glideSegments.get(size - 1);
        Texture resolvedTail = tailTex != null ? tailTex : bodyTex;
        if (resolvedTail != null) {
            float toTailAngle = getTailRotation(toTail, glideSegments.get(size - 2));
            if (tailMoved) {
                float tailX = MathUtils.lerp(oldTail.x(), toTail.x(), alpha);
                float tailY = MathUtils.lerp(oldTail.y(), toTail.y(), alpha);
                float fromTailAngle = getSegmentAngle(oldTail, toTail);
                float tailRotation = (fromTailAngle == toTailAngle)
                        ? toTailAngle
                        : MathUtils.lerpAngleDeg(fromTailAngle, toTailAngle, alpha * alpha);
                drawRotatedTile(batch, resolvedTail, tailX, tailY, tailRotation, originX, originY);
            } else {
                drawRotatedTile(batch, resolvedTail, toTail.x(), toTail.y(), toTailAngle, originX, originY);
            }
        }

        // 2. Segmen badan & belokan melengkung
        int startIndex = tailMoved ? size - 1 : size - 2;
        for (int i = startIndex; i >= 1; i--) {
            Position current = glideSegments.get(i);
            Position prev = glideSegments.get(i - 1);
            Position next = (i < size - 1) ? glideSegments.get(i + 1) : oldTail;
            boolean isNeck = (i == 1);
            boolean isTailTile = tailMoved && (i == size - 1);
            drawGlidingBodySegment(
                batch, bodyTex, cornerCwTex, cornerCcwTex,
                prev, current, next, isNeck, isTailTile, isNeck ? headAlpha : alpha, originX, originY
            );
        }

        // 3. Kepala ular (sinkron 0-lag & langsung berputar tajam saat berbelok)
        Position toHead = glideSegments.get(0);
        Position fromHead = glideSegments.get(1);
        Texture resolvedHead = headTex != null ? headTex : bodyTex;
        if (resolvedHead != null) {
            float headX = MathUtils.lerp(fromHead.x(), toHead.x(), headAlpha);
            float headY = MathUtils.lerp(fromHead.y(), toHead.y(), headAlpha);
            float toHeadAngle = directionToAngle(activeDir);
            Direction prevDir = snake.getLastMovedDirection();
            float fromHeadAngle = prevDir != null ? directionToAngle(prevDir) : toHeadAngle;
            float turnT = MathUtils.clamp(headAlpha / 0.24f, 0f, 1f);
            float smoothTurn = turnT * turnT * (3f - 2f * turnT);
            float headRotation = (fromHeadAngle == toHeadAngle)
                    ? toHeadAngle
                    : MathUtils.lerpAngleDeg(fromHeadAngle, toHeadAngle, smoothTurn);
            // Antisipasi rotasi halus saat arah berikutnya sudah diantrekan
            if (snake.hasQueuedDirection() && turnT >= 0.80f) {
                Direction queuedDir = snake.getNextDirection();
                if (queuedDir != null && queuedDir != activeDir) {
                    float anticipateT = MathUtils.clamp((alpha - 0.35f) / 0.65f, 0f, 1f) * 0.32f;
                    headRotation = MathUtils.lerpAngleDeg(headRotation, directionToAngle(queuedDir), anticipateT);
                }
            }
            drawRotatedTile(batch, resolvedHead, headX, headY, headRotation, originX, originY);
        }
    }

    private boolean isHardObstacleAhead(Position nextHead) {
        if (nextHead == null) return false;
        if (nextHead.x() < PLAY_MIN_X || nextHead.x() > playMaxX
                || nextHead.y() < PLAY_MIN_Y || nextHead.y() > playMaxY) {
            return true;
        }
        if (wall.isActive() && nextHead.equals(wall.getPosition())) {
            return true;
        }
        for (Wall extra : extraWalls) {
            if (extra.isActive() && nextHead.equals(extra.getPosition())) {
                return true;
            }
        }
        return false;
    }

    private void drawGlidingBodySegment(
            SpriteBatch batch,
            Texture bodyTex,
            Texture cornerCwTex,
            Texture cornerCcwTex,
            Position prev,
            Position current,
            Position next,
            boolean isNeck,
            boolean isTailTile,
            float alpha,
            float originX,
            float originY) {
        if (prev.x() == next.x() || prev.y() == next.y()) {
            if (bodyTex == null) return;
            float u0 = isTailTile ? Math.max(0f, alpha - 0.10f) : 0f;
            float u1 = isNeck ? Math.min(1f, alpha + 0.28f) : 1f;
            if (u1 <= u0 + 0.01f) return;
            float rotation = getSegmentAngle(next, prev);
            drawCroppedRotatedTile(batch, bodyTex, current.x(), current.y(), rotation, u0, u1, 0f, 1f, originX, originY);
            return;
        }

        Direction toPrev = directionBetween(current, prev);
        Direction toNext = directionBetween(current, next);
        if (toPrev != null && toNext != null && cornerCwTex != null && cornerCcwTex != null) {
            Direction inDir = toNext.opposite();
            int cross = inDir.dx * toPrev.dy - inDir.dy * toPrev.dx;
            Texture cornerTex = (cross < 0) ? cornerCwTex : cornerCcwTex;
            float rotation = getCornerRotation(toPrev, toNext);

            float u0 = 0f;
            float v0 = 0f;
            float exitClip = Math.min(1f, 0.55f + alpha * 0.70f);
            float entryStart = Math.max(0f, alpha * 0.95f - 0.05f);
            if (cross < 0) {
                if (isNeck) v0 = Math.max(0f, 1f - exitClip);
                if (isTailTile) u0 = entryStart;
            } else {
                if (isNeck) u0 = Math.max(0f, 1f - exitClip);
                if (isTailTile) v0 = entryStart;
            }
            if (1f <= u0 + 0.01f || 1f <= v0 + 0.01f) return;
            drawCroppedRotatedTile(batch, cornerTex, current.x(), current.y(), rotation, u0, 1f, v0, 1f, originX, originY);
        } else if (bodyTex != null) {
            drawRotatedTile(batch, bodyTex, current.x(), current.y(), getSegmentAngle(current, prev), originX, originY);
        }
    }

    private Texture resolveStaticSegmentTexture(
            List<Position> segments,
            int index,
            Texture headTex,
            Texture bodyTex,
            Texture cornerCwTex,
            Texture cornerCcwTex,
            Texture tailTex) {
        int size = segments.size();
        if (index == 0) {
            return headTex != null ? headTex : bodyTex;
        }
        if (index == size - 1) {
            return tailTex != null ? tailTex : bodyTex;
        }
        Position current = segments.get(index);
        Position prev = segments.get(index - 1);
        Position next = segments.get(index + 1);
        if (prev.x() == next.x() || prev.y() == next.y()) {
            return bodyTex;
        }
        Direction toPrev = directionBetween(current, prev);
        Direction toNext = directionBetween(current, next);
        if (toPrev != null && toNext != null && cornerCwTex != null && cornerCcwTex != null) {
            Direction inDir = toNext.opposite();
            int cross = inDir.dx * toPrev.dy - inDir.dy * toPrev.dx;
            return (cross < 0) ? cornerCwTex : cornerCcwTex;
        }
        return bodyTex;
    }

    private float resolveStaticSegmentRotation(List<Position> segments, int index) {
        int size = segments.size();
        Position current = segments.get(index);
        if (index == 0) {
            return getHeadRotation(current, size > 1 ? segments.get(1) : null);
        }
        if (index == size - 1) {
            return getTailRotation(current, segments.get(index - 1));
        }
        Position prev = segments.get(index - 1);
        Position next = segments.get(index + 1);
        if (prev.x() == next.x() || prev.y() == next.y()) {
            return getSegmentAngle(next, prev);
        }
        Direction toPrev = directionBetween(current, prev);
        Direction toNext = directionBetween(current, next);
        if (toPrev != null && toNext != null) {
            return getCornerRotation(toPrev, toNext);
        }
        return getSegmentAngle(current, prev);
    }

    private float directionToAngle(Direction dir) {
        if (dir == null) return 0f;
        switch (dir) {
            case RIGHT:
                return 0f;
            case UP:
                return 90f;
            case LEFT:
                return 180f;
            case DOWN:
                return 270f;
            default:
                return 0f;
        }
    }

    private float getHeadRotation(Position head, Position nextSegment) {
        if (nextSegment != null) {
            return getSegmentAngle(nextSegment, head);
        }
        return directionToAngle(snake.getDirection());
    }

    private float getTailRotation(Position tail, Position beforeTail) {
        // Arah dari ujung ekor menuju segmen tubuh di depannya
        return getSegmentAngle(tail, beforeTail);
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
        if (dx > 0) return 0f;    // Menghadap kanan
        if (dy > 0) return 90f;   // Menghadap atas
        if (dx < 0) return 180f;  // Menghadap kiri
        if (dy < 0) return 270f;  // Menghadap bawah
        return 0f;
    }

    private void drawCroppedRotatedTile(
            SpriteBatch batch,
            Texture texture,
            float tileX,
            float tileY,
            float rotation,
            float u0,
            float u1,
            float v0,
            float v1,
            float originX,
            float originY) {
        if (texture == null) return;
        int texW = texture.getWidth();
        int texH = texture.getHeight();
        int srcX = MathUtils.clamp(Math.round(u0 * texW), 0, texW - 1);
        int srcXEnd = MathUtils.clamp(Math.round(u1 * texW), srcX + 1, texW);
        int srcWidth = srcXEnd - srcX;

        int srcY = MathUtils.clamp(Math.round((1f - v1) * texH), 0, texH - 1);
        int srcYEnd = MathUtils.clamp(Math.round((1f - v0) * texH), srcY + 1, texH);
        int srcHeight = srcYEnd - srcY;

        float actualU0 = (float) srcX / texW;
        float actualU1 = (float) srcXEnd / texW;
        float actualV1 = 1f - (float) srcY / texH;
        float actualV0 = 1f - (float) srcYEnd / texH;

        float x = originX + (tileX + actualU0) * TILE_SIZE;
        float y = originY + (tileY + actualV0) * TILE_SIZE;
        float width = (actualU1 - actualU0) * TILE_SIZE;
        float height = (actualV1 - actualV0) * TILE_SIZE;
        float rotOriginX = (0.5f - actualU0) * TILE_SIZE;
        float rotOriginY = (0.5f - actualV0) * TILE_SIZE;

        batch.draw(
            texture,
            x, y,
            rotOriginX, rotOriginY,
            width, height,
            1f, 1f,
            rotation,
            srcX, srcY,
            srcWidth, srcHeight,
            false, false
        );
    }

    private void drawRotatedTile(
            SpriteBatch batch,
            Texture texture,
            float tileX,
            float tileY,
            float rotation,
            float originX,
            float originY) {
        if (texture == null) return;
        float x = originX + tileX * TILE_SIZE;
        float y = originY + tileY * TILE_SIZE;
        float halfSize = TILE_SIZE / 2f;
        batch.draw(
            texture,
            x, y,
            halfSize, halfSize,
            TILE_SIZE, TILE_SIZE,
            1f, 1f,
            rotation,
            0, 0,
            texture.getWidth(), texture.getHeight(),
            false, false
        );
    }

    private void drawElement(Texture texture, Position pos, float originX, float originY) {
        if (texture != null && pos != null) {
            batch.draw(texture, originX + pos.x() * TILE_SIZE, originY + pos.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
        }
    }

    private BitmapFont loadPopupFont() {
        try {
            Texture fontTexture = new Texture(Gdx.files.internal("font/ui.png"), true);
            fontTexture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            BitmapFont loaded = new BitmapFont(Gdx.files.internal("font/ui.fnt"), new TextureRegion(fontTexture), false);
            loaded.setOwnsTexture(true);
            loaded.setUseIntegerPositions(false);
            loaded.getData().setScale(0.24f);
            return loaded;
        } catch (Exception e) {
            BitmapFont fallback = new BitmapFont();
            fallback.setUseIntegerPositions(false);
            fallback.getData().setScale(1.0f);
            return fallback;
        }
    }

    private void spawnAppleEatEffect(Position tilePos, int points) {
        spawnFloatingEffect(tilePos, "+" + points, 1f, 0.95f, 0.40f, 1f, 0.35f, 0.25f, 14);
    }

    private void spawnPowerUpEffect(Position tilePos, PowerUpType type) {
        switch (type) {
            case BOOST:
                spawnFloatingEffect(tilePos, "BOOST!", 1f, 0.84f, 0.22f, 1f, 0.56f, 0.14f, 12);
                break;
            case SHRINK:
                spawnFloatingEffect(tilePos, "SHRINK!", 0.34f, 0.94f, 1f, 0.18f, 0.68f, 0.98f, 12);
                break;
            case SLOW:
                spawnFloatingEffect(tilePos, "SLOW!", 0.58f, 0.88f, 1f, 0.34f, 0.62f, 0.98f, 12);
                break;
            default:
                break;
        }
    }

    private void spawnFloatingEffect(
            Position tilePos,
            String text,
            float r1, float g1, float b1,
            float r2, float g2, float b2,
            int sparkCount) {
        float cx = (tilePos.x() + 0.5f) * TILE_SIZE;
        float cy = (tilePos.y() + 0.5f) * TILE_SIZE;

        ScorePopup popup = new ScorePopup();
        popup.text = text;
        popup.x = cx;
        popup.y = cy + 12f;
        popup.maxLife = 0.90f;
        popup.life = popup.maxLife;
        popup.r = r1;
        popup.g = g1;
        popup.b = b1;
        scorePopups.add(popup);

        for (int i = 0; i < sparkCount; i++) {
            EatSpark spark = new EatSpark();
            float angle = (MathUtils.PI2 * i) / sparkCount + MathUtils.random(-0.18f, 0.18f);
            float speed = MathUtils.random(40f, 115f);
            spark.x = cx;
            spark.y = cy;
            spark.vx = MathUtils.cos(angle) * speed;
            spark.vy = MathUtils.sin(angle) * speed;
            spark.maxLife = MathUtils.random(0.30f, 0.55f);
            spark.life = spark.maxLife;
            spark.size = MathUtils.random(2.4f, 4.8f);
            if (i % 2 == 0) {
                spark.r = r1;
                spark.g = g1;
                spark.b = b1;
            } else {
                spark.r = r2;
                spark.g = g2;
                spark.b = b2;
            }
            eatSparks.add(spark);
        }
    }

    private void updateEatEffects(float delta) {
        for (int i = scorePopups.size() - 1; i >= 0; i--) {
            ScorePopup popup = scorePopups.get(i);
            popup.life -= delta;
            popup.y += 28f * delta;
            if (popup.life <= 0f) {
                scorePopups.remove(i);
            }
        }
        for (int i = eatSparks.size() - 1; i >= 0; i--) {
            EatSpark spark = eatSparks.get(i);
            spark.life -= delta;
            spark.x += spark.vx * delta;
            spark.y += spark.vy * delta;
            spark.vx *= Math.max(0f, 1f - 2.8f * delta);
            spark.vy *= Math.max(0f, 1f - 2.8f * delta);
            if (spark.life <= 0f) {
                eatSparks.remove(i);
            }
        }
    }

    private void renderAppleEatEffects(float originX, float originY) {
        if (!eatSparks.isEmpty()) {
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            for (int i = 0; i < eatSparks.size(); i++) {
                EatSpark spark = eatSparks.get(i);
                float alpha = MathUtils.clamp(spark.life / spark.maxLife, 0f, 1f);
                shapeRenderer.setColor(spark.r, spark.g, spark.b, alpha);
                shapeRenderer.circle(originX + spark.x, originY + spark.y, spark.size * alpha, 10);
            }
            shapeRenderer.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }

        if (!scorePopups.isEmpty() && popupFont != null) {
            batch.begin();
            for (int i = 0; i < scorePopups.size(); i++) {
                ScorePopup popup = scorePopups.get(i);
                float alpha = MathUtils.clamp((popup.life / popup.maxLife) * 1.4f, 0f, 1f);
                float drawX = originX + popup.x - 40f;
                float drawY = originY + popup.y;

                popupFont.setColor(0.08f, 0.05f, 0.02f, 0.85f * alpha);
                popupFont.draw(batch, popup.text, drawX + 1.5f, drawY - 1.5f, 80f, Align.center, false);

                popupFont.setColor(popup.r, popup.g, popup.b, alpha);
                popupFont.draw(batch, popup.text, drawX, drawY, 80f, Align.center, false);
            }
            popupFont.setColor(Color.WHITE);
            batch.end();
        }
    }

    private void renderDizzyStars(float originX, float originY) {
        if (!dizzyEffect.isActive()) {
            return;
        }
        List<Position> segments = snake.getBodyList();
        if (segments.isEmpty()) {
            return;
        }

        Position head = segments.get(0);
        float headTileX = head.x();
        float headTileY = head.y();
        if (bounceTimer > 0f && bounceFromBody.size() == segments.size()) {
            float t = 1f - (bounceTimer / BOUNCE_DURATION);
            float eased = 1f - (1f - t) * (1f - t);
            Position fromHead = bounceFromBody.get(0);
            headTileX = MathUtils.lerp(fromHead.x(), head.x(), eased);
            headTileY = MathUtils.lerp(fromHead.y(), head.y(), eased);
        }

        float headCenterX = originX + (headTileX + 0.5f) * TILE_SIZE;
        float headCenterY = originY + (headTileY + 0.5f) * TILE_SIZE;
        dizzyEffect.render(shapeRenderer, headCenterX, headCenterY, originY + gridRows * TILE_SIZE);
    }

    /**
     * Memproses permintaan belok pemain secara instan:
     * - Jika masih di awal petak (alpha <= 45%), langsung membelokkan luncuran ular saat ini (0 ms delay).
     * - Jika sudah melewati pertengahan petak, mengantrekan belokan untuk petak berikutnya dan langsung
     *   melakukan turn-snap bila sudah dekat ujung petak (alpha >= 68%).
     */
    public boolean handleDirectionInput(Direction requested) {
        if (requested == null || gameOver || zoomTimer > 0f || moveInterval <= 0f) {
            return false;
        }
        float alpha = moveTimer / moveInterval;
        boolean canRedirectNow = (alpha <= INSTANT_REDIRECT_WINDOW);
        Snake.TurnResult result = snake.requestDirection(requested, canRedirectNow);
        if (result == Snake.TurnResult.REDIRECTED) {
            // Mulai luncuran arah baru mulus dari sekitar petak saat ini tanpa lompatan kasar
            moveTimer = Math.min(moveTimer, moveInterval * 0.12f);
            return true;
        }
        if (result == Snake.TurnResult.QUEUED) {
            if (alpha >= TURN_SNAP_THRESHOLD && moveTimer < moveInterval) {
                moveTimer = moveInterval;
            }
            return true;
        }
        return false;
    }

    public boolean isZooming() {
        return zoomTimer > 0f;
    }

    public float getZoomProgress() {
        if (zoomTimer <= 0f) return 1f;
        return MathUtils.clamp(1f - (zoomTimer / STAGE2_ZOOM_SECONDS), 0f, 1f);
    }

    public float getBoostRemainingSeconds() {
        return boostTimer;
    }

    public float getSlowRemainingSeconds() {
        return slowTimer;
    }

    public boolean isExplosionActive() {
        return explosionEffect.isActive();
    }

    public boolean isGameOverDelayActive() {
        for (ExtraBomb extra : extraBombs) {
            if (extra.effect.isActive()) {
                return true;
            }
        }
        return explosionEffect.isActive() || gameOverDelayTimer > 0f;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public int getStage() {
        return stage;
    }

    public int getScore() {
        return score;
    }

    public void dispose() {
        batch.dispose();
        shapeRenderer.dispose();
        if (countdownFont != null) {
            countdownFont.dispose();
        }
        if (popupFont != null) {
            popupFont.dispose();
        }
        if (mapRenderer != null) {
            mapRenderer.dispose();
        }
        if (tiledMap != null) {
            tiledMap.dispose();
        }
    }
}
