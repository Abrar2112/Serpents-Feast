package com.serpentsfeast.frontend.obstacle;

import com.badlogic.gdx.Gdx;
import com.serpentsfeast.frontend.audio.AudioManager;
import com.serpentsfeast.frontend.model.Position;
import com.serpentsfeast.frontend.model.Snake;

/**
 * Kelas abstrak induk untuk seluruh rintangan di arena Serpent's Feast.
 * Menyediakan kontrak dasar posisi, deteksi tabrakan, efek tabrakan, serta reset Object Pool.
 */
public abstract class Obstacle {

    protected Position position;
    protected boolean active;
    protected final boolean fatal;

    protected Obstacle(Position position) {
        this(position, true);
    }

    protected Obstacle(Position position, boolean fatal) {
        this.position = position;
        this.fatal = fatal;
        this.active = true;
    }

    /**
     * Memperbarui state/pergerakan rintangan tiap frame sesuai deltaTime Game Loop.
     */
    public abstract void update(float deltaTime);

    /**
     * Mengecek apakah koordinat target bertabrakan dengan rintangan yang aktif.
     */
    public boolean collidesWith(Position target) {
        return active && target != null && position.equals(target);
    }

    /**
     * Mengecek apakah kepala ular menabrak rintangan ini.
     */
    public boolean hitsSnake(Snake snake) {
        return snake != null && collidesWith(snake.getHead());
    }

    /**
     * Efek default saat ular menabrak rintangan: memutar SFX benturan batu/rintangan.
     */
    public void onCollision(Snake snake) {
        if (Gdx.app != null) {
            AudioManager.getInstance().playHitStone();
        }
    }

    /**
     * Mengaktifkan kembali rintangan di posisi baru untuk efisiensi Object Pool.
     */
    public void reset(Position newPosition) {
        this.position = newPosition;
        this.active = true;
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position position) {
        this.position = position;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isFatal() {
        return fatal;
    }
}
