package com.serpentsfeast.frontend;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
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
import com.serpentsfeast.frontend.ui.LoadingScreen;

import java.util.List;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends ApplicationAdapter {
    // Ukuran resolusi virtual dunia game
    public static final float VIRTUAL_WIDTH = 640f;
    public static final float VIRTUAL_HEIGHT = 512f;
    private static final int LEADERBOARD_LIMIT = 10;

    private enum AppScreen {
        LOADING,
        AUTH,
        MENU,
        LEADERBOARD,
        PLAYING
    }

    private SpriteBatch batch;
    private BitmapFont font;
    private ShapeRenderer shape;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private Snake snake;
    private GamePanel gamePanel;

    private BackendFacade backend;
    private LoadingScreen loadingScreen;
    private AuthScreen authScreen;
    private LeaderboardOverlay leaderboardOverlay;
    private UserSession currentSession;
    private AppScreen currentScreen = AppScreen.LOADING;

    // --- Pause, High Score & Cursor ---
    private boolean paused = false;
    private boolean scoreSubmitted = false;
    private int highScore;
    private Preferences prefs;
    private final Vector2 mousePos = new Vector2();
    private boolean lastHandCursor = false;

    // --- Tombol Main Menu ---
    private final Rectangle menuPlayBtn = new Rectangle(160, 294, 320, 42);
    private final Rectangle menuLeaderboardBtn = new Rectangle(160, 240, 320, 40);
    private final Rectangle menuMuteBtn = new Rectangle(160, 188, 154, 38);
    private final Rectangle menuLogoutBtn = new Rectangle(326, 188, 154, 38);
    private final Rectangle menuExitBtn = new Rectangle(160, 136, 320, 38);

    // --- Tombol HUD Atas Saat Bermain ---
    private final Rectangle hudPauseBtn = new Rectangle(386, 464, 76, 32);
    private final Rectangle hudMuteBtn = new Rectangle(468, 464, 76, 32);
    private final Rectangle hudMenuBtn = new Rectangle(550, 464, 76, 32);

    // --- Tombol Pause Overlay ---
    private final Rectangle pauseResumeBtn = new Rectangle(190, 282, 260, 38);
    private final Rectangle pauseMuteBtn = new Rectangle(190, 232, 260, 36);
    private final Rectangle pauseMenuBtn = new Rectangle(190, 182, 260, 36);
    private final Rectangle pauseExitBtn = new Rectangle(190, 132, 260, 36);

    @Override
    public void create() {
        camera = new OrthographicCamera();
        viewport = new FitViewport(VIRTUAL_WIDTH, VIRTUAL_HEIGHT, camera);
        viewport.apply();
        camera.position.set(VIRTUAL_WIDTH / 2f, VIRTUAL_HEIGHT / 2f, 0);
        camera.update();

        batch = new SpriteBatch();
        // font ukuran besar (60px) lalu dikecilkan, supaya tajam waktu full screen
        Texture fontTexture = new Texture(Gdx.files.internal("font/ui.png"), true);
        fontTexture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        font = new BitmapFont(Gdx.files.internal("font/ui.fnt"), new TextureRegion(fontTexture), false);
        font.setOwnsTexture(true);
        font.setUseIntegerPositions(false);
        font.getData().setScale(0.25f); // ukuran normal
        shape = new ShapeRenderer();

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
        loadingScreen = new LoadingScreen(backend, viewport, new Runnable() {
            @Override
            public void run() {
                currentScreen = AppScreen.AUTH;
                Gdx.input.setInputProcessor(authScreen.getInputProcessor());
            }
        });

        // Inisialisasi Aset Gambar & Audio
        AssetManager.getInstance();
        AudioManager.getInstance().init();
        initGame();

        // Mulai di layar Intro/Loading animasi sambil membangunkan server cloud
        currentScreen = AppScreen.LOADING;
        Gdx.input.setInputProcessor(null);
        loadingScreen.start();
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

    private void updateMousePos() {
        mousePos.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(mousePos);
    }

    private void setHandCursor(boolean hand) {
        if (hand == lastHandCursor) return;
        lastHandCursor = hand;
        try {
            Gdx.graphics.setSystemCursor(hand ? Cursor.SystemCursor.Hand : Cursor.SystemCursor.Arrow);
        } catch (Exception ignored) {}
    }

    @Override
    public void render() {
        viewport.apply();
        camera.update();
        float delta = Gdx.graphics.getDeltaTime();

        switch (currentScreen) {
            case LOADING:
                loadingScreen.render(delta, camera, batch, font);
                return;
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
        updateMousePos();
        float mx = mousePos.x;
        float my = mousePos.y;

        boolean hoverPlay = menuPlayBtn.contains(mx, my);
        boolean hoverLb = menuLeaderboardBtn.contains(mx, my);
        boolean hoverMute = menuMuteBtn.contains(mx, my);
        boolean hoverLogout = menuLogoutBtn.contains(mx, my);
        boolean hoverExit = menuExitBtn.contains(mx, my);
        setHandCursor(hoverPlay || hoverLb || hoverMute || hoverLogout || hoverExit);

        if (Gdx.input.justTouched()) {
            if (hoverPlay) {
                initGame();
                AudioManager.getInstance().playBGM();
                setHandCursor(false);
                currentScreen = AppScreen.PLAYING;
                return;
            }
            if (hoverLb) {
                openStandaloneLeaderboard();
                return;
            }
            if (hoverMute) {
                AudioManager.getInstance().toggleMute();
            } else if (hoverLogout) {
                logoutToAuth();
                return;
            } else if (hoverExit) {
                exitGame();
                return;
            }
        }

        Gdx.gl.glClearColor(0.13f, 0.32f, 0.23f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        shape.setProjectionMatrix(camera.combined);
        shape.begin(ShapeRenderer.ShapeType.Filled);
        // Kotak menu utama
        shape.setColor(0.23f, 0.15f, 0.09f, 1f);
        shape.rect(106, 102, 428, 358);
        shape.setColor(0.91f, 0.83f, 0.63f, 1f);
        shape.rect(110, 106, 420, 350);

        // Tombol klik kursor
        boolean isMuted = AudioManager.getInstance().isMuted();
        drawButton(menuPlayBtn, 0.76f, 0.23f, 0.16f, hoverPlay);
        drawButton(menuLeaderboardBtn, 0.25f, 0.46f, 0.15f, hoverLb);
        drawButton(menuMuteBtn, isMuted ? 0.55f : 0.42f, isMuted ? 0.28f : 0.48f, isMuted ? 0.20f : 0.22f, hoverMute);
        drawButton(menuLogoutBtn, 0.52f, 0.40f, 0.24f, hoverLogout);
        drawButton(menuExitBtn, 0.42f, 0.18f, 0.14f, hoverExit);
        shape.end();

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        font.getData().setScale(0.5f);
        font.setColor(0.25f, 0.42f, 0.12f, 1f);
        font.draw(batch, "SERPENT'S FEAST", 0, 432, VIRTUAL_WIDTH, Align.center, false);
        font.getData().setScale(0.25f);

        font.setColor(0.23f, 0.15f, 0.09f, 1f);
        String playerLabel = currentSession != null ? currentSession.getUsername() : "-";
        font.draw(batch, "Pemain: " + playerLabel + "   |   High Score: " + highScore, 0, 374, VIRTUAL_WIDTH, Align.center, false);

        font.setColor(Color.WHITE);
        font.draw(batch, "MULAI GAME", menuPlayBtn.x, menuPlayBtn.y + 28, menuPlayBtn.width, Align.center, false);
        font.draw(batch, "LEADERBOARD", menuLeaderboardBtn.x, menuLeaderboardBtn.y + 26, menuLeaderboardBtn.width, Align.center, false);
        font.draw(batch, isMuted ? "AUDIO: MUTED" : "AUDIO: ON", menuMuteBtn.x, menuMuteBtn.y + 25, menuMuteBtn.width, Align.center, false);
        font.draw(batch, "LOGOUT", menuLogoutBtn.x, menuLogoutBtn.y + 25, menuLogoutBtn.width, Align.center, false);
        font.draw(batch, "EXIT", menuExitBtn.x, menuExitBtn.y + 25, menuExitBtn.width, Align.center, false);
        batch.end();
    }

    private void renderPause(float mx, float my) {
        boolean hoverResume = pauseResumeBtn.contains(mx, my);
        boolean hoverMute = pauseMuteBtn.contains(mx, my);
        boolean hoverMenu = pauseMenuBtn.contains(mx, my);
        boolean hoverExit = pauseExitBtn.contains(mx, my);
        setHandCursor(hoverResume || hoverMute || hoverMenu || hoverExit);

        if (Gdx.input.justTouched()) {
            if (hoverResume) {
                paused = false;
                AudioManager.getInstance().resumeBGM();
                setHandCursor(false);
                return;
            }
            if (hoverMute) {
                AudioManager.getInstance().toggleMute();
            } else if (hoverMenu) {
                paused = false;
                AudioManager.getInstance().resumeBGM();
                currentScreen = AppScreen.MENU;
                return;
            } else if (hoverExit) {
                exitGame();
                return;
            }
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shape.setProjectionMatrix(camera.combined);
        shape.begin(ShapeRenderer.ShapeType.Filled);
        // Gelapkan layar game
        shape.setColor(0f, 0f, 0f, 0.65f);
        shape.rect(0, 0, VIRTUAL_WIDTH, VIRTUAL_HEIGHT);
        // Kotak pause
        shape.setColor(0.23f, 0.15f, 0.09f, 1f);
        shape.rect(156, 102, 328, 320);
        shape.setColor(0.91f, 0.83f, 0.63f, 1f);
        shape.rect(160, 106, 320, 312);

        boolean isMuted = AudioManager.getInstance().isMuted();
        drawButton(pauseResumeBtn, 0.25f, 0.46f, 0.15f, hoverResume);
        drawButton(pauseMuteBtn, isMuted ? 0.55f : 0.42f, isMuted ? 0.28f : 0.48f, isMuted ? 0.20f : 0.22f, hoverMute);
        drawButton(pauseMenuBtn, 0.52f, 0.40f, 0.24f, hoverMenu);
        drawButton(pauseExitBtn, 0.76f, 0.23f, 0.16f, hoverExit);
        shape.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        font.getData().setScale(0.5f);
        font.setColor(0.76f, 0.23f, 0.16f, 1f);
        font.draw(batch, "PAUSE", 0, 398, VIRTUAL_WIDTH, Align.center, false);
        font.getData().setScale(0.25f);

        font.setColor(0.23f, 0.15f, 0.09f, 1f);
        font.draw(batch, "Score: " + gamePanel.getScore(), 0, 350, VIRTUAL_WIDTH, Align.center, false);

        font.setColor(Color.WHITE);
        font.draw(batch, "LANJUT MAIN", pauseResumeBtn.x, pauseResumeBtn.y + 25, pauseResumeBtn.width, Align.center, false);
        font.draw(batch, isMuted ? "AUDIO: MUTED" : "AUDIO: ON", pauseMuteBtn.x, pauseMuteBtn.y + 24, pauseMuteBtn.width, Align.center, false);
        font.draw(batch, "KEMBALI KE MENU", pauseMenuBtn.x, pauseMenuBtn.y + 24, pauseMenuBtn.width, Align.center, false);
        font.draw(batch, "EXIT", pauseExitBtn.x, pauseExitBtn.y + 24, pauseExitBtn.width, Align.center, false);
        batch.end();
    }

    private void renderLeaderboardScreen() {
        updateMousePos();
        float mx = mousePos.x;
        float my = mousePos.y;

        setHandCursor(leaderboardOverlay.isHoveringButton(mx, my, false));
        if (Gdx.input.justTouched()) {
            LeaderboardOverlay.Action action = leaderboardOverlay.handleClick(mx, my, false);
            if (action == LeaderboardOverlay.Action.MENU) {
                currentScreen = AppScreen.MENU;
                return;
            } else if (action == LeaderboardOverlay.Action.REFRESH) {
                refreshLeaderboard("Memuat ulang leaderboard...");
            }
        }

        Gdx.gl.glClearColor(0.13f, 0.32f, 0.23f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        String username = currentSession != null ? currentSession.getUsername() : "-";
        leaderboardOverlay.render(camera, batch, font, false, username, 0, highScore, mx, my);
    }

    private void renderPlaying(float delta) {
        updateMousePos();
        float mx = mousePos.x;
        float my = mousePos.y;

        if (!paused) {
            if (!gamePanel.isGameOver()) {
                handleSnakeMovementInput();
            }
            gamePanel.update(delta);
        }

        // Simpan skor ke database & tampilkan leaderboard sekali saat game over
        if (gamePanel.isGameOver() && !scoreSubmitted) {
            onGameOverReached();
        }

        // Render arena game (Tiled Map, ular, apel, batu, rintangan bergerak, bom, power-up)
        gamePanel.render(camera);

        // Render HUD atas + tombol Pause / Mute / Menu
        boolean hudInteractive = !paused && !gamePanel.isGameOver();
        boolean hoverPause = hudInteractive && hudPauseBtn.contains(mx, my);
        boolean hoverMute = hudInteractive && hudMuteBtn.contains(mx, my);
        boolean hoverMenu = hudInteractive && hudMenuBtn.contains(mx, my);

        if (hudInteractive) {
            setHandCursor(hoverPause || hoverMute || hoverMenu);
            if (Gdx.input.justTouched()) {
                if (hoverPause) {
                    paused = true;
                    AudioManager.getInstance().pauseBGM();
                } else if (hoverMute) {
                    AudioManager.getInstance().toggleMute();
                } else if (hoverMenu) {
                    currentScreen = AppScreen.MENU;
                    return;
                }
            }
        }

        shape.setProjectionMatrix(camera.combined);
        shape.begin(ShapeRenderer.ShapeType.Filled);
        // Latar bar HUD atas (di atas arena 640x448)
        shape.setColor(0.10f, 0.14f, 0.11f, 1f);
        shape.rect(0, 448, VIRTUAL_WIDTH, 64);

        boolean isMuted = AudioManager.getInstance().isMuted();
        drawButton(hudPauseBtn, 0.25f, 0.46f, 0.15f, hoverPause);
        drawButton(hudMuteBtn, isMuted ? 0.55f : 0.48f, isMuted ? 0.25f : 0.40f, isMuted ? 0.18f : 0.22f, hoverMute);
        drawButton(hudMenuBtn, 0.72f, 0.23f, 0.16f, hoverMenu);
        shape.end();

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        font.setColor(Color.WHITE);
        String playerName = currentSession != null ? currentSession.getUsername() : "-";
        font.draw(batch, "Player: " + playerName + "   |   Best: " + highScore, 14, 498);
        font.setColor(0.95f, 0.88f, 0.48f, 1f);
        font.draw(batch, "Score: " + gamePanel.getScore(), 14, 472);

        font.setColor(Color.WHITE);
        font.draw(batch, "PAUSE", hudPauseBtn.x, hudPauseBtn.y + 22, hudPauseBtn.width, Align.center, false);
        font.draw(batch, isMuted ? "UNMUTE" : "MUTE", hudMuteBtn.x, hudMuteBtn.y + 22, hudMuteBtn.width, Align.center, false);
        font.draw(batch, "MENU", hudMenuBtn.x, hudMenuBtn.y + 22, hudMenuBtn.width, Align.center, false);
        batch.end();

        if (paused && !gamePanel.isGameOver()) {
            renderPause(mx, my);
        }

        // Tampilkan Leaderboard dari database saat Game Over (setelah animasi ledakan selesai) + tangani klik tombolnya
        if (gamePanel.isGameOver() && !gamePanel.isExplosionActive()) {
            setHandCursor(leaderboardOverlay.isHoveringButton(mx, my, true));
            if (Gdx.input.justTouched()) {
                LeaderboardOverlay.Action action = leaderboardOverlay.handleClick(mx, my, true);
                switch (action) {
                    case PLAY_AGAIN:
                        initGame();
                        setHandCursor(false);
                        return;
                    case REFRESH:
                        refreshLeaderboard("Leaderboard diperbarui dari database");
                        break;
                    case MENU:
                        currentScreen = AppScreen.MENU;
                        return;
                    case EXIT:
                        exitGame();
                        return;
                    default:
                        break;
                }
            }
            leaderboardOverlay.render(camera, batch, font, true, playerName, gamePanel.getScore(), highScore, mx, my);
        }
    }

    private void drawButton(Rectangle rect, float r, float g, float b, boolean hovered) {
        shape.setColor(0.23f, 0.15f, 0.09f, 1f);
        shape.rect(rect.x - 2, rect.y - 2, rect.width + 4, rect.height + 4);
        float boost = hovered ? 0.10f : 0f;
        shape.setColor(Math.min(1f, r + boost), Math.min(1f, g + boost), Math.min(1f, b + boost), 1f);
        shape.rect(rect.x, rect.y, rect.width, rect.height);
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
        setHandCursor(false);
        currentScreen = AppScreen.AUTH;
        Gdx.input.setInputProcessor(authScreen.getInputProcessor());
    }

    private void exitGame() {
        if (Gdx.app != null && Gdx.app.getType() != Application.ApplicationType.WebGL) {
            Gdx.app.exit();
        } else {
            // Di browser/HTML tab tidak bisa ditutup lewat kode, sehingga kembali ke layar Login
            logoutToAuth();
        }
    }

    private void handleSnakeMovementInput() {
        AudioManager audio = AudioManager.getInstance();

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

    @Override
    public void dispose() {
        batch.dispose();
        font.dispose();
        shape.dispose();
        if (gamePanel != null) {
            gamePanel.dispose();
        }
        if (loadingScreen != null) {
            loadingScreen.dispose();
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
