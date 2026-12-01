package com.serpentsfeast.frontend;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.serpentsfeast.frontend.audio.AudioManager;
import com.serpentsfeast.frontend.model.Direction;
import com.serpentsfeast.frontend.model.Position;
import com.serpentsfeast.frontend.model.Snake;
import com.serpentsfeast.frontend.network.BackendFacade;
import com.serpentsfeast.frontend.network.ScoreEntry;
import com.serpentsfeast.frontend.network.UserSession;
import com.serpentsfeast.frontend.systems.AssetManager;
import com.serpentsfeast.frontend.ui.AuthScreen;
import com.serpentsfeast.frontend.ui.GamePanel;
import com.serpentsfeast.frontend.ui.LeaderboardOverlay;

import java.util.List;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends ApplicationAdapter {
    // Ukuran resolusi virtual dunia game
    public static final float VIRTUAL_WIDTH = 640f;
    public static final float VIRTUAL_HEIGHT = 512f;
    private static final int LEADERBOARD_LIMIT = 10;

    private enum AppScreen {
        AUTH,
        MENU,
        LEADERBOARD,
        PLAYING
    }

    private SpriteBatch batch;
    private BitmapFont font;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private Snake snake;
    private GamePanel gamePanel;

    private BackendFacade backend;
    private AuthScreen authScreen;
    private LeaderboardOverlay leaderboardOverlay;
    private UserSession currentSession;
    private AppScreen currentScreen = AppScreen.AUTH;

    // --- Pause & High Score ---
    private boolean paused = false;
    private boolean scoreSubmitted = false;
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

        backend = new BackendFacade();
        leaderboardOverlay = new LeaderboardOverlay();
        authScreen = new AuthScreen(backend, viewport, new AuthScreen.AuthSuccessListener() {
            @Override
            public void onAuthenticated(UserSession session) {
                currentSession = session;
                currentScreen = AppScreen.MENU;
                Gdx.input.setInputProcessor(null);
                AudioManager.getInstance().playBGM();
            }
        });

        // Inisialisasi Aset Gambar & Audio
        AssetManager.getInstance();
        AudioManager.getInstance().init();
        initGame();

        // Mulai di layar Login / Buat Akun
        currentScreen = AppScreen.AUTH;
        Gdx.input.setInputProcessor(authScreen.getInputProcessor());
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
        scoreSubmitted = false;
        paused = false;
        leaderboardOverlay.clear();
    }

    @Override
    public void render() {
        viewport.apply();
        camera.update();
        float delta = Gdx.graphics.getDeltaTime();

        switch (currentScreen) {
            case AUTH:
                authScreen.render(delta, camera, batch, font);
                return;
            case MENU:
                renderMenu();
                return;
            case LEADERBOARD:
                renderLeaderboardScreen();
                return;
            case PLAYING:
            default:
                renderPlaying(delta);
                return;
        }
    }

    private void renderMenu() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            initGame();
            AudioManager.getInstance().playBGM();
            currentScreen = AppScreen.PLAYING;
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.L)) {
            openStandaloneLeaderboard();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.O)) {
            logoutToAuth();
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            AudioManager.getInstance().toggleMute();
        }

        Gdx.gl.glClearColor(0.08f, 0.09f, 0.08f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        font.setColor(0.35f, 0.95f, 0.52f, 1f);
        font.draw(batch, "SERPENT'S FEAST", 0, 355, VIRTUAL_WIDTH, Align.center, false);

        font.setColor(0.95f, 0.88f, 0.45f, 1f);
        String playerLabel = currentSession != null ? currentSession.getUsername() : "-";
        font.draw(batch, "Pemain: " + playerLabel + "   |   High Score: " + highScore, 0, 315, VIRTUAL_WIDTH, Align.center, false);

        font.setColor(Color.WHITE);
        font.draw(batch, "Press [ENTER] / [SPACE] to Play", 0, 255, VIRTUAL_WIDTH, Align.center, false);
        font.draw(batch, "[L] Lihat Leaderboard Database", 0, 222, VIRTUAL_WIDTH, Align.center, false);
        font.draw(batch, "[M] Mute Audio   |   [O] Logout / Ganti Akun", 0, 188, VIRTUAL_WIDTH, Align.center, false);
        batch.end();
    }

    private void renderLeaderboardScreen() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            currentScreen = AppScreen.MENU;
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.L)) {
            refreshLeaderboard("Memuat ulang leaderboard...");
        }

        Gdx.gl.glClearColor(0.08f, 0.09f, 0.08f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        String username = currentSession != null ? currentSession.getUsername() : "-";
        leaderboardOverlay.render(camera, batch, font, false, username, 0, highScore);
    }

    private void renderPlaying(float delta) {
        handleInput();
        if (!paused) {
            gamePanel.update(delta);
        }

        // Simpan skor ke database & tampilkan leaderboard sekali saat game over
        if (gamePanel.isGameOver() && !scoreSubmitted) {
            onGameOverReached();
        }

        // Render arena game (Tiled Map, ular, apel, batu, rintangan bergerak, bom, power-up)
        gamePanel.render(camera);

        // Render HUD atas
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        font.setColor(Color.WHITE);
        String playerName = currentSession != null ? currentSession.getUsername() : "-";
        String status = paused ? "  [PAUSED - P: Resume | Esc: Menu]" : "";
        font.draw(batch, "Player: " + playerName + "   Score: " + gamePanel.getScore() + "   Best: " + highScore + status, 16, 496);
        font.draw(batch, "WASD / Arrows: Move   |   [P] Pause   |   [M] Mute   |   [Esc] Menu", 16, 472);
        batch.end();

        // Tampilkan tampilan Leaderboard dari database saat Game Over (tunggu efek ledakan selesai terlebih dahulu)
        if (gamePanel.isGameOver() && !gamePanel.isExplosionActive()) {
            leaderboardOverlay.render(camera, batch, font, true, playerName, gamePanel.getScore(), highScore);
        }
    }

    private void onGameOverReached() {
        scoreSubmitted = true;
        int finalScore = gamePanel.getScore();
        if (finalScore > highScore) {
            highScore = finalScore;
            prefs.putInteger("highScore", highScore);
            prefs.flush();
        }

        leaderboardOverlay.setLoading("Menyimpan skor ke database...");
        backend.submitScore(currentSession, finalScore, new BackendFacade.ResultCallback<ScoreEntry>() {
            @Override
            public void onSuccess(ScoreEntry saved) {
                refreshLeaderboard("Skor " + saved.getPoint() + " tersimpan sebagai " + saved.getPlayerName() + "!");
            }
        }, new BackendFacade.ErrorCallback() {
            @Override
            public void onError(String errorMessage) {
                leaderboardOverlay.setStatus(errorMessage);
            }
        });
    }

    private void openStandaloneLeaderboard() {
        currentScreen = AppScreen.LEADERBOARD;
        refreshLeaderboard("Leaderboard terbaru dari database");
    }

    private void refreshLeaderboard(final String successBanner) {
        leaderboardOverlay.setLoading("Memuat leaderboard dari database...");
        backend.fetchLeaderboard(LEADERBOARD_LIMIT, new BackendFacade.ResultCallback<List<ScoreEntry>>() {
            @Override
            public void onSuccess(List<ScoreEntry> entries) {
                leaderboardOverlay.setEntries(entries, successBanner);
            }
        }, new BackendFacade.ErrorCallback() {
            @Override
            public void onError(String errorMessage) {
                leaderboardOverlay.setStatus(errorMessage);
            }
        });
    }

    private void logoutToAuth() {
        currentSession = null;
        paused = false;
        scoreSubmitted = false;
        leaderboardOverlay.clear();
        authScreen.resetForLogout();
        currentScreen = AppScreen.AUTH;
        Gdx.input.setInputProcessor(authScreen.getInputProcessor());
    }

    private void handleInput() {
        AudioManager audio = AudioManager.getInstance();

        // Kembali ke menu
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            currentScreen = AppScreen.MENU;
            return;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            audio.toggleMute();
        }

        if (gamePanel.isGameOver()) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
                initGame();
                return;
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.L)) {
                refreshLeaderboard("Leaderboard diperbarui dari database");
                return;
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.O)) {
                logoutToAuth();
                return;
            }
            return;
        }

        // Pause / Resume
        if (Gdx.input.isKeyJustPressed(Input.Keys.P)) {
            paused = !paused;
            if (paused) audio.pauseBGM(); else audio.resumeBGM();
        }

        // Arah ular hanya diproses saat tidak pause dan belum game over
        if (!paused) {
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
        if (authScreen != null) {
            authScreen.dispose();
        }
        if (leaderboardOverlay != null) {
            leaderboardOverlay.dispose();
        }
        AudioManager.getInstance().dispose();
        AssetManager.getInstance().dispose();
    }
}
