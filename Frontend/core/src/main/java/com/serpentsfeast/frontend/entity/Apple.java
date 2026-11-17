package com.serpentsfeast.frontend.entity;

import com.badlogic.gdx.Gdx;
import com.serpentsfeast.frontend.audio.AudioManager;
import com.serpentsfeast.frontend.model.Position;
import com.serpentsfeast.frontend.model.Snake;

/**
 * Representasi makanan (apel) di arena Serpent's Feast.
 * Mendukung daur ulang posisi melalui respawn() untuk Object Pool Pattern.
 */
public class Apple {

    private Position position;
    private final int points;
    private boolean active;

    public Apple(Position position) {
        this(position, 10);
    }

    public Apple(Position position, int points) {
        this.position = position;
        this.points = points;
        this.active = true;
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position position) {
        this.position = position;
    }

    public int getPoints() {
        return points;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    /**
     * Mengecek apakah kepala ular berada di koordinat apel yang masih aktif.
     */
    public boolean isEatenBy(Snake snake) {
        return active && snake != null && position.equals(snake.getHead());
    }

    /**
     * Menjalankan efek saat apel dimakan ular: memperpanjang tubuh ular,
     * menonaktifkan apel untuk didaur ulang, dan memutar SFX makan.
     */
    public void onEaten(Snake snake) {
        if (snake != null) {
            snake.grow();
        }
        this.active = false;
        if (Gdx.app != null) {
            AudioManager.getInstance().playEat();
        }
    }

    /**
     * Mengaktifkan kembali apel di posisi baru (siap dipakai Object Pool).
     */
    public void respawn(Position newPosition) {
        this.position = newPosition;
        this.active = true;
    }
}
