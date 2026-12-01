package com.serpentsfeast.frontend.obstacle;

import com.badlogic.gdx.Gdx;
import com.serpentsfeast.frontend.audio.AudioManager;
import com.serpentsfeast.frontend.model.Position;
import com.serpentsfeast.frontend.model.Snake;

/**
 * Rintangan bom dengan timer sumbu sebelum meledak dalam area 3x3 petak.
 * Jika ular menyentuh bom atau berada dalam radius ledakan saat meledak, permainan langsung berakhir.
 */
public class Bomb extends Obstacle {

    public static final float DEFAULT_FUSE_SECONDS = 5f;
    public static final int DEFAULT_BLAST_RADIUS = 1;

    private final float fuseDuration;
    private final int blastRadius;
    private float fuseTimer;

    public Bomb(Position position) {
        this(position, DEFAULT_FUSE_SECONDS, DEFAULT_BLAST_RADIUS);
    }

    public Bomb(Position position, float fuseDuration, int blastRadius) {
        super(position, true);
        this.fuseDuration = Math.max(0.1f, fuseDuration);
        this.blastRadius = Math.max(0, blastRadius);
        this.fuseTimer = 0f;
    }

    @Override
    public void update(float deltaTime) {
        if (!active) {
            return;
        }
        fuseTimer = Math.min(fuseDuration, fuseTimer + Math.max(0f, deltaTime));
    }

    public boolean isFuseExpired() {
        return active && fuseTimer >= fuseDuration;
    }

    public float getRemainingTime() {
        return active ? Math.max(0f, fuseDuration - fuseTimer) : 0f;
    }

    public float getFuseDuration() {
        return fuseDuration;
    }

    public float getFuseProgress() {
        return Math.min(1f, Math.max(0f, fuseTimer / fuseDuration));
    }

    public int getBlastRadius() {
        return blastRadius;
    }

    public boolean isInBlastRadius(Position target) {
        if (target == null || position == null) {
            return false;
        }
        return Math.abs(target.x() - position.x()) <= blastRadius
                && Math.abs(target.y() - position.y()) <= blastRadius;
    }

    public boolean hitsAnySegmentInBlastRadius(Snake snake) {
        if (snake == null || position == null) {
            return false;
        }
        for (Position segment : snake.getBody()) {
            if (isInBlastRadius(segment)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onCollision(Snake snake) {
        if (Gdx.app != null) {
            AudioManager.getInstance().playBomb();
        }
    }

    public void detonate() {
        this.active = false;
        this.fuseTimer = 0f;
    }

    @Override
    public void reset(Position newPosition) {
        super.reset(newPosition);
        this.fuseTimer = 0f;
    }
}
