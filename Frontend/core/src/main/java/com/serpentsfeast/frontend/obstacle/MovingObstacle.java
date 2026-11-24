package com.serpentsfeast.frontend.obstacle;

import com.serpentsfeast.frontend.model.Direction;
import com.serpentsfeast.frontend.model.Position;
import com.serpentsfeast.frontend.model.Snake;

/**
 * Rintangan dinamis yang bergerak di dalam batas arena grid.
 * Turunan dari Obstacle yang membalik arah otomatis saat menyentuh batas.
 */
public class MovingObstacle extends Obstacle {

    private Direction direction;
    private float moveInterval;
    private float moveTimer;
    private int minX;
    private int maxX;
    private int minY;
    private int maxY;

    public MovingObstacle(Position startPosition, Direction initialDirection, float moveInterval) {
        this(startPosition, initialDirection, moveInterval, 0, 19, 0, 14);
    }

    public MovingObstacle(
            Position startPosition,
            Direction initialDirection,
            float moveInterval,
            int minX,
            int maxX,
            int minY,
            int maxY) {
        super(startPosition, true);
        this.direction = initialDirection != null ? initialDirection : Direction.RIGHT;
        this.moveInterval = Math.max(0.05f, moveInterval);
        this.moveTimer = 0f;
        this.minX = minX;
        this.maxX = maxX;
        this.minY = minY;
        this.maxY = maxY;
    }

    @Override
    public void update(float deltaTime) {
        if (!active) return;

        moveTimer += deltaTime;
        while (moveTimer >= moveInterval) {
            moveTimer -= moveInterval;
            step();
        }
    }

    //Melangkah 1 kotak grid sesuai arah saat ini, atau berbalik jika mencapai batas area patroli.
    public void step() {
        Position next = position.move(direction);
        if (!isWithinBounds(next)) {
            reverseDirection();
            Position bounced = position.move(direction);
            if (isWithinBounds(bounced)) {
                position = bounced;
            }
        } else {
            position = next;
        }
    }

    private boolean isWithinBounds(Position p) {
        return p.x() >= minX && p.x() <= maxX && p.y() >= minY && p.y() <= maxY;
    }

    @Override
    public boolean hitsSnake(Snake snake) {
        return active && snake != null && snake.occupies(position);
    }

    public void reverseDirection() {
        this.direction = this.direction.opposite();
    }

    @Override
    public void reset(Position newPosition) {
        super.reset(newPosition);
        this.moveTimer = 0f;
    }

    /**
     * Memindahkan rintangan ke posisi, arah, dan batas patroli baru.
     */
    public void relocatePatrol(
            Position newPosition,
            Direction newDirection,
            int minX,
            int maxX,
            int minY,
            int maxY) {
        super.reset(newPosition);
        if (newDirection != null) {
            this.direction = newDirection;
        }
        this.minX = minX;
        this.maxX = maxX;
        this.minY = minY;
        this.maxY = maxY;
        this.moveTimer = 0f;
    }

    public Direction getDirection() {
        return direction;
    }

    public void setDirection(Direction direction) {
        if (direction != null) {
            this.direction = direction;
        }
    }

    public float getMoveInterval() {
        return moveInterval;
    }

    public void setMoveInterval(float moveInterval) {
        this.moveInterval = Math.max(0.05f, moveInterval);
    }
}
