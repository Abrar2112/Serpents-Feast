package com.serpentsfeast.frontend;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;
import com.serpentsfeast.frontend.model.Direction;
import com.serpentsfeast.frontend.model.Position;
import com.serpentsfeast.frontend.model.Snake;
import com.serpentsfeast.frontend.audio.AudioManager;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends ApplicationAdapter {
    private SpriteBatch batch;
    private Texture image;
    private BitmapFont font;
    private Snake snake;

    @Override
    public void create() {
        batch = new SpriteBatch();
        image = new Texture("libgdx.png");
        font = new BitmapFont();

        snake = new Snake(new Position(10, 10));

        // Inisialisasi Audio Sistem & Jalankan Musik Latar (BGM)
        AudioManager.getInstance().init();
        AudioManager.getInstance().playBGM();
    }

    @Override
    public void render() {
        handleInput();

        ScreenUtils.clear(0.15f, 0.15f, 0.2f, 1f);
        batch.begin();
        batch.draw(image, 140, 210);

        font.draw(batch, "Serpent's Feast - Audio System Active", 20, 460);
        font.draw(batch, "Press WASD / Arrows to move (Play SFX Move)", 20, 430);
        font.draw(batch, "Keys for Audio Testing:", 20, 390);
        font.draw(batch, "[1] Eat Apple   [2] Bomb Explosion", 20, 365);
        font.draw(batch, "[3] Hit Stone   [4] Hit Self (Knot)", 20, 340);
        font.draw(batch, "[5] Get Item (Ability)  [M] Toggle Mute", 20, 315);
        batch.end();
    }

    private void handleInput() {
        AudioManager audio = AudioManager.getInstance();

        // WASD & Tombol Arah menggerakkan ular dan memicu suara taktil unik
        if (Gdx.input.isKeyJustPressed(Input.Keys.W) || Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
            snake.setDirection(Direction.UP);
            audio.playMove();
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.S) || Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            snake.setDirection(Direction.DOWN);
            audio.playMove();
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.A) || Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) {
            snake.setDirection(Direction.LEFT);
            audio.playMove();
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.D) || Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) {
            snake.setDirection(Direction.RIGHT);
            audio.playMove();
        }

        // Test hotkeys untuk menguji semua efek suara yang baru ditambahkan
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) {
            audio.playEat();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) {
            audio.playBomb();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) {
            audio.playHitStone();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_4)) {
            audio.playHitSelf();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_5)) {
            audio.playGetItem();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            audio.toggleMute();
        }
    }

    @Override
    public void dispose() {
        batch.dispose();
        image.dispose();
        font.dispose();
        AudioManager.getInstance().dispose();
    }
}
