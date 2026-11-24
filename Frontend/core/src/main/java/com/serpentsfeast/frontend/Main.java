package com.serpentsfeast.frontend;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.serpentsfeast.frontend.audio.AudioManager;
import com.serpentsfeast.frontend.model.Direction;
import com.serpentsfeast.frontend.model.Position;
import com.serpentsfeast.frontend.model.Snake;
import com.serpentsfeast.frontend.systems.AssetManager;
import com.serpentsfeast.frontend.ui.GamePanel;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends ApplicationAdapter {
    // Ukuran resolusi virtual dunia game
    public static final float VIRTUAL_WIDTH = 640f;
    public static final float VIRTUAL_HEIGHT = 512f;

    private SpriteBatch batch;
    private BitmapFont font;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private Snake snake;
    private GamePanel gamePanel;

    // --- Menu, Pause, High Score ---
    private boolean inMenu = true;
    private boolean paused = false;
    private boolean scoreSaved = false;
    private int highScore;
    private Preferences prefs;

    @Override
    public void create() {
        camera = new OrthographicCamera();
        viewport = new FitViewport(VIRTUAL_WIDTH, VIRTUAL_HEIGHT, camera);
        viewport.apply();
        camera.position.set(VIRTUAL_WIDTH / 2f, VIRTUAL_HEIGHT / 2f, 0);
        camera.update();

        batch = new SpriteBatch();
        font = new BitmapFont();

        prefs = Gdx.app.getPreferences("serpentsfeast");
        highScore = prefs.getInteger("highScore", 0);

        // Inisialisasi Aset Gambar
        AssetManager.getInstance();
        initGame();

        // Inisialisasi Audio Sistem & Jalankan Musik Latar (BGM)
        AudioManager.getInstance().init();
        AudioManager.getInstance().playBGM();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    private void initGame() {
        if (gamePanel != null) {
            gamePanel.dispose();
        }
        snake = new Snake(new Position(8, 6));
        gamePanel = new GamePanel(snake);
        scoreSaved = false;
        paused = false;
    }

    @Override
    public void render() {
        viewport.apply();
        camera.update();

        if (inMenu) {
            renderMenu();
            return;
        }

        float delta = Gdx.graphics.getDeltaTime();

        handleInput();
        if (!paused) {
            gamePanel.update(delta);
        }

        // Simpan high score sekali saat game over
        if (gamePanel.isGameOver() && !scoreSaved) {
            scoreSaved = true;
            if (gamePanel.getScore() > highScore) {
                highScore = gamePanel.getScore();
                prefs.putInteger("highScore", highScore);
                prefs.flush();
            }
        }

        // Render arena game (Tiled Map, ular, apel, batu, rintangan bergerak, bom, power-up)
        gamePanel.render(camera);

        // Render HUD
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        String status = gamePanel.isGameOver() ? "  [GAME OVER - R: Restart | Esc: Menu]"
            : paused ? "  [PAUSED - P: Resume | Esc: Menu]" : "";
        font.draw(batch, "Score: " + gamePanel.getScore() + "   Best: " + highScore + status, 16, 496);
        font.draw(batch, "WASD / Arrows: Move   |   [P] Pause   |   [M] Mute   |   [1-5] Test SFX", 16, 472);
        batch.end();
    }

    private void renderMenu() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            initGame();
            inMenu = false;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            AudioManager.getInstance().toggleMute();
        }

        Gdx.gl.glClearColor(0.08f, 0.09f, 0.08f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        font.draw(batch, "SERPENT'S FEAST", 250, 320);
        font.draw(batch, "High Score: " + highScore, 255, 280);
        font.draw(batch, "Press ENTER / SPACE to Play", 220, 230);
        font.draw(batch, "[M] Mute", 275, 190);
        batch.end();
    }

    private void handleInput() {
        AudioManager audio = AudioManager.getInstance();

        // Kembali ke menu
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            inMenu = true;
            return;
        }

        if (gamePanel.isGameOver() && Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            initGame();
            return;
        }

        // Pause / Resume
        if (!gamePanel.isGameOver() && Gdx.input.isKeyJustPressed(Input.Keys.P)) {
            paused = !paused;
            if (paused) audio.pauseBGM(); else audio.resumeBGM();
        }

        // Arah ular hanya diproses saat tidak pause dan belum game over
        if (!paused && !gamePanel.isGameOver()) {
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
