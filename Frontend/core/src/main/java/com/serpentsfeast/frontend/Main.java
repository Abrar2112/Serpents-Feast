package com.serpentsfeast.frontend;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.serpentsfeast.frontend.audio.AudioManager;
import com.serpentsfeast.frontend.model.Direction;
import com.serpentsfeast.frontend.model.Position;
import com.serpentsfeast.frontend.model.Snake;
import com.serpentsfeast.frontend.systems.AssetManager;
import com.serpentsfeast.frontend.ui.GamePanel;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends ApplicationAdapter {
    private SpriteBatch batch;
    private BitmapFont font;
    private Snake snake;
    private GamePanel gamePanel;

    @Override
    public void create() {
        batch = new SpriteBatch();
        font = new BitmapFont();

        // Inisialisasi Aset Gambar
        AssetManager.getInstance();
        initGame();

        // Inisialisasi Audio Sistem & Jalankan Musik Latar (BGM)
        AudioManager.getInstance().init();
        AudioManager.getInstance().playBGM();
    }

    private void initGame() {
        if (gamePanel != null) {
            gamePanel.dispose();
        }
        snake = new Snake(new Position(8, 6));
        gamePanel = new GamePanel(snake);
    }

    @Override
    public void render() {
        float delta = Gdx.graphics.getDeltaTime();

        handleInput();
        gamePanel.update(delta);

        // Render arena game (ular, apel, batu, rintangan bergerak, bom, power-up)
        gamePanel.render();

        // Render HUD skor & panduan di atas arena
        batch.begin();
        font.draw(batch, "Score: " + gamePanel.getScore() + (gamePanel.isGameOver() ? "  [GAME OVER - Press R to Restart]" : ""), GamePanel.OFFSET_X, 460);
        font.draw(batch, "WASD / Arrows: Move   |   [M] Mute   |   [1-5] Test SFX", GamePanel.OFFSET_X, 435);
        batch.end();
    }

    private void handleInput() {
        AudioManager audio = AudioManager.getInstance();

        if (gamePanel.isGameOver() && Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            initGame();
            return;
        }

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

        // Test hotkeys untuk menguji seluruh efek suara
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
        font.dispose();
        if (gamePanel != null) {
            gamePanel.dispose();
        }
        AudioManager.getInstance().dispose();
        AssetManager.getInstance().dispose();
    }
}
