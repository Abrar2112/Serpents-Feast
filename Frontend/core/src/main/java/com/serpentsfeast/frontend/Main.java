package com.serpentsfeast.frontend;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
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
import com.badlogic.gdx.math.MathUtils;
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
import com.serpentsfeast.frontend.ui.CoverScreen;
import com.serpentsfeast.frontend.ui.GamePanel;
import com.serpentsfeast.frontend.ui.GuideOverlay;
import com.serpentsfeast.frontend.ui.LeaderboardOverlay;
import com.serpentsfeast.frontend.ui.LoadingScreen;
import com.serpentsfeast.frontend.ui.UiStyle;

import java.util.List;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends ApplicationAdapter {
    // Ukuran resolusi virtual dunia game
    public static final float VIRTUAL_WIDTH = 640f;
    public static final float VIRTUAL_HEIGHT = 512f;
    private static final int LEADERBOARD_LIMIT = 15;

    private enum AppScreen {
        LOADING,
        AUTH,
        COVER,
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
    private CoverScreen coverScreen;
    private LeaderboardOverlay leaderboardOverlay;
    private GuideOverlay menuGuideOverlay;
    private InputAdapter playInputProcessor;
    private UserSession currentSession;
    private AppScreen currentScreen = AppScreen.LOADING;

    // --- Pause, High Score, Animasi UI & Cursor ---
    private boolean paused = false;
    private boolean scoreSubmitted = false;
    private int highScore;
    private Preferences prefs;
    private final Vector2 mousePos = new Vector2();
    private boolean lastHandCursor = false;
    private float uiAnimTime = 0f;
    private boolean draggingMenuBgm = false;
    private boolean draggingMenuSfx = false;
    private boolean draggingPauseBgm = false;
    private boolean draggingPauseSfx = false;

    // --- Tombol & Slider Main Menu ---
    private final Rectangle menuGuideBtn = new Rectangle(496, 426, 44, 34);
    private final Rectangle menuPlayBtn = new Rectangle(128, 326, 384, 42);
    private final Rectangle menuLeaderboardBtn = new Rectangle(128, 274, 384, 40);
    private final Rectangle menuBgmSlider = new Rectangle(216, 214, 166, 10);
    private final Rectangle menuSfxSlider = new Rectangle(216, 178, 166, 10);
    private final Rectangle menuMuteBtn = new Rectangle(440, 174, 62, 52);
    private final Rectangle menuLogoutBtn = new Rectangle(128, 96, 186, 38);
    private final Rectangle menuExitBtn = new Rectangle(326, 96, 186, 38);

    // --- Tombol HUD Atas Saat Bermain ---
    private final Rectangle hudPauseBtn = new Rectangle(384, 464, 76, 32);
    private final Rectangle hudMuteBtn = new Rectangle(466, 464, 78, 32);
    private final Rectangle hudMenuBtn = new Rectangle(550, 464, 76, 32);

    // --- Tombol & Slider Pause Overlay ---
    private final Rectangle pauseResumeBtn = new Rectangle(154, 316, 332, 42);
    private final Rectangle pauseBgmSlider = new Rectangle(228, 250, 140, 10);
    private final Rectangle pauseSfxSlider = new Rectangle(228, 214, 140, 10);
    private final Rectangle pauseMuteBtn = new Rectangle(422, 210, 56, 52);
    private final Rectangle pauseMenuBtn = new Rectangle(154, 140, 332, 38);
    private final Rectangle pauseExitBtn = new Rectangle(154, 92, 332, 38);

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
        highScore = 0;

        backend = new BackendFacade();
        leaderboardOverlay = new LeaderboardOverlay();
        menuGuideOverlay = new GuideOverlay();
        playInputProcessor = createPlayInputProcessor();
        authScreen = new AuthScreen(backend, viewport, new AuthScreen.AuthSuccessListener() {
            @Override
            public void onAuthenticated(UserSession session) {
                currentSession = session;
                loadHighScoreForCurrentSession();
                currentScreen = AppScreen.MENU;
                Gdx.input.setInputProcessor(null);
                AudioManager.getInstance().playBGM();
            }
        });
        coverScreen = new CoverScreen(viewport, new Runnable() {
            @Override
            public void run() {
                setHandCursor(false);
                currentScreen = AppScreen.LOADING;
                Gdx.input.setInputProcessor(null);
                loadingScreen.start();
            }
        });
        loadingScreen = new LoadingScreen(backend, viewport, new Runnable() {
            @Override
            public void run() {
                currentScreen = AppScreen.AUTH;
                Gdx.input.setInputProcessor(authScreen.getInputProcessor());
                AudioManager.getInstance().playBGM();
            }
        });

        // Inisialisasi Aset Gambar & Audio (BGM mulai diputar setelah layar loading selesai)
        AssetManager.getInstance();
        AudioManager.getInstance().init();
        initGame();

        // Mulai di layar Cover Game paling awal & langsung bangunkan server cloud di latar belakang
        backend.warmUp();
        currentScreen = AppScreen.COVER;
        Gdx.input.setInputProcessor(null);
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
        uiAnimTime += delta;

        switch (currentScreen) {
            case LOADING:
                loadingScreen.render(delta, camera, batch, font);
                return;
            case AUTH:
                authScreen.render(delta, camera, batch, font);
                return;
            case COVER:
                coverScreen.render(delta, camera, batch, font);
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
        AudioManager audio = AudioManager.getInstance();

        boolean guideOpen = menuGuideOverlay.isOpen();
        boolean hoverGuide = !guideOpen && menuGuideBtn.contains(mx, my);
        boolean hoverPlay = !guideOpen && menuPlayBtn.contains(mx, my);
        boolean hoverLb = !guideOpen && menuLeaderboardBtn.contains(mx, my);
        boolean hoverBgm = !guideOpen && UiStyle.isSliderHit(menuBgmSlider, mx, my);
        boolean hoverSfx = !guideOpen && UiStyle.isSliderHit(menuSfxSlider, mx, my);
        boolean hoverMute = !guideOpen && menuMuteBtn.contains(mx, my);
        boolean hoverLogout = !guideOpen && menuLogoutBtn.contains(mx, my);
        boolean hoverExit = !guideOpen && menuExitBtn.contains(mx, my);

        if (guideOpen) {
            setHandCursor(menuGuideOverlay.isHoveringInteractive(mx, my));
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                menuGuideOverlay.close();
            } else if (Gdx.input.justTouched()) {
                menuGuideOverlay.handleClick(mx, my);
            }
        } else {
            setHandCursor(hoverGuide || hoverPlay || hoverLb || hoverBgm || hoverSfx || hoverMute || hoverLogout || hoverExit
                    || draggingMenuBgm || draggingMenuSfx);

            if (Gdx.input.justTouched()) {
                if (hoverGuide) {
                    menuGuideOverlay.open();
                } else if (hoverBgm) {
                    draggingMenuBgm = true;
                    audio.setBgmVolume(UiStyle.computeSliderValue(menuBgmSlider, mx));
                } else if (hoverSfx) {
                    draggingMenuSfx = true;
                    audio.setSfxVolume(UiStyle.computeSliderValue(menuSfxSlider, mx));
                } else if (hoverPlay) {
                    initGame();
                    audio.playBGM();
                    setHandCursor(false);
                    currentScreen = AppScreen.PLAYING;
                    Gdx.input.setInputProcessor(playInputProcessor);
                    return;
                } else if (hoverLb) {
                    openStandaloneLeaderboard();
                    return;
                } else if (hoverMute) {
                    audio.toggleMute();
                } else if (hoverLogout) {
                    logoutToAuth();
                    return;
                } else if (hoverExit) {
                    exitGame();
                    return;
                }
            } else if (Gdx.input.isTouched()) {
                if (draggingMenuBgm) {
                    audio.setBgmVolume(UiStyle.computeSliderValue(menuBgmSlider, mx));
                } else if (draggingMenuSfx) {
                    audio.setSfxVolume(UiStyle.computeSliderValue(menuSfxSlider, mx));
                }
            } else {
                if (draggingMenuSfx) {
                    audio.playMove();
                }
                draggingMenuBgm = false;
                draggingMenuSfx = false;
            }
        }

        Gdx.gl.glClearColor(0.08f, 0.21f, 0.14f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shape.setProjectionMatrix(camera.combined);
        shape.begin(ShapeRenderer.ShapeType.Filled);
        UiStyle.drawAmbientBackdrop(shape, VIRTUAL_WIDTH, VIRTUAL_HEIGHT, uiAnimTime);
        UiStyle.drawCard(shape, 86f, 44f, 468f, 434f, 14f);
        UiStyle.drawBookIconButton(shape, menuGuideBtn, hoverGuide);
        if (hoverGuide) {
            shape.setColor(0.16f, 0.34f, 0.19f, 0.94f);
            UiStyle.drawRoundedRect(shape, 416f, 432f, 74f, 22f, 6f);
        }

        // Pill info pemain & high score
        UiStyle.drawInsetPanel(shape, 128f, 382f, 384f, 30f, 8f);

        // Panel pengaturan volume audio (BGM & SFX)
        UiStyle.drawInsetPanel(shape, 128f, 152f, 384f, 108f, 10f);

        boolean isMuted = audio.isMuted();
        UiStyle.drawButton(shape, menuPlayBtn, 0.78f, 0.24f, 0.16f, hoverPlay, true);
        UiStyle.drawButton(shape, menuLeaderboardBtn, 0.18f, 0.50f, 0.22f, hoverLb, true);
        UiStyle.drawSlider(shape, menuBgmSlider, audio.getBgmVolume(), isMuted, hoverBgm, draggingMenuBgm);
        UiStyle.drawSlider(shape, menuSfxSlider, audio.getSfxVolume(), isMuted, hoverSfx, draggingMenuSfx);
        UiStyle.drawButton(shape, menuMuteBtn,
                isMuted ? 0.66f : 0.22f,
                isMuted ? 0.26f : 0.50f,
                isMuted ? 0.18f : 0.24f,
                hoverMute, true);
        UiStyle.drawButton(shape, menuLogoutBtn, 0.50f, 0.38f, 0.22f, hoverLogout, true);
        UiStyle.drawButton(shape, menuExitBtn, 0.44f, 0.18f, 0.14f, hoverExit, true);
        shape.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        UiStyle.drawTitle(batch, font, "SERPENT'S FEAST", 0f, 456f, VIRTUAL_WIDTH, 0.48f, UiStyle.TEXT_TITLE_GREEN);

        if (hoverGuide) {
            font.getData().setScale(0.18f);
            font.setColor(Color.WHITE);
            font.draw(batch, "Panduan", 416f, 448f, 74f, Align.center, false);
            font.getData().setScale(UiStyle.DEFAULT_FONT_SCALE);
        }

        font.getData().setScale(0.22f);
        font.setColor(UiStyle.TEXT_DARK);
        String playerLabel = currentSession != null ? currentSession.getUsername() : "-";
        font.draw(batch, "Pemain: " + playerLabel + "   |   High Score: " + highScore, 128f, 403f, 384f, Align.center, false);

        UiStyle.drawButtonLabel(batch, font, "MULAI GAME", menuPlayBtn, 0.26f, hoverPlay, true);
        UiStyle.drawButtonLabel(batch, font, "LEADERBOARD", menuLeaderboardBtn, 0.24f, hoverLb, true);

        // Label pengaturan volume BGM & SFX
        int bgmPct = Math.round(audio.getBgmVolume() * 100f);
        int sfxPct = Math.round(audio.getSfxVolume() * 100f);
        font.getData().setScale(0.21f);
        font.setColor(UiStyle.TEXT_DARK);
        font.draw(batch, "Pengaturan Audio", 142f, 250f);
        float menuBgmTextY = menuBgmSlider.y + menuBgmSlider.height * 0.5f + font.getCapHeight() * 0.5f + 1f;
        float menuSfxTextY = menuSfxSlider.y + menuSfxSlider.height * 0.5f + font.getCapHeight() * 0.5f + 1f;
        font.draw(batch, "Musik", 142f, menuBgmTextY);
        font.draw(batch, isMuted ? "MUTE" : (bgmPct + "%"), 384f, menuBgmTextY, 48f, Align.right, false);
        font.draw(batch, "Efek", 142f, menuSfxTextY);
        font.draw(batch, isMuted ? "MUTE" : (sfxPct + "%"), 384f, menuSfxTextY, 48f, Align.right, false);

        UiStyle.drawButtonLabel(batch, font, isMuted ? "ON" : "MUTE", menuMuteBtn, 0.20f, hoverMute, true);
        UiStyle.drawButtonLabel(batch, font, "LOGOUT", menuLogoutBtn, 0.23f, hoverLogout, true);
        UiStyle.drawButtonLabel(batch, font, "KELUAR", menuExitBtn, 0.23f, hoverExit, true);

        font.getData().setScale(UiStyle.DEFAULT_FONT_SCALE);
        font.setColor(Color.WHITE);
        batch.end();

        if (guideOpen) {
            menuGuideOverlay.render(camera, batch, font, mx, my);
        }
    }

    private void renderPause(float mx, float my) {
        AudioManager audio = AudioManager.getInstance();
        boolean hoverResume = pauseResumeBtn.contains(mx, my);
        boolean hoverBgm = UiStyle.isSliderHit(pauseBgmSlider, mx, my);
        boolean hoverSfx = UiStyle.isSliderHit(pauseSfxSlider, mx, my);
        boolean hoverMute = pauseMuteBtn.contains(mx, my);
        boolean hoverMenu = pauseMenuBtn.contains(mx, my);
        boolean hoverExit = pauseExitBtn.contains(mx, my);
        setHandCursor(hoverResume || hoverBgm || hoverSfx || hoverMute || hoverMenu || hoverExit
                || draggingPauseBgm || draggingPauseSfx);

        if (Gdx.input.justTouched()) {
            if (hoverBgm) {
                draggingPauseBgm = true;
                audio.setBgmVolume(UiStyle.computeSliderValue(pauseBgmSlider, mx));
                audio.resumeBGM();
            } else if (hoverSfx) {
                draggingPauseSfx = true;
                audio.setSfxVolume(UiStyle.computeSliderValue(pauseSfxSlider, mx));
            } else if (hoverResume) {
                paused = false;
                draggingPauseBgm = false;
                draggingPauseSfx = false;
                audio.resumeBGM();
                setHandCursor(false);
                return;
            } else if (hoverMute) {
                audio.toggleMute();
            } else if (hoverMenu) {
                paused = false;
                draggingPauseBgm = false;
                draggingPauseSfx = false;
                audio.resumeBGM();
                currentScreen = AppScreen.MENU;
                Gdx.input.setInputProcessor(null);
                return;
            } else if (hoverExit) {
                exitGame();
                return;
            }
        } else if (Gdx.input.isTouched()) {
            if (draggingPauseBgm) {
                audio.setBgmVolume(UiStyle.computeSliderValue(pauseBgmSlider, mx));
            } else if (draggingPauseSfx) {
                audio.setSfxVolume(UiStyle.computeSliderValue(pauseSfxSlider, mx));
            }
        } else {
            if (draggingPauseSfx) {
                audio.playMove();
            }
            draggingPauseBgm = false;
            draggingPauseSfx = false;
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shape.setProjectionMatrix(camera.combined);
        shape.begin(ShapeRenderer.ShapeType.Filled);
        // Gelapkan layar game
        shape.setColor(0.03f, 0.08f, 0.05f, 0.72f);
        shape.rect(0, 0, VIRTUAL_WIDTH, VIRTUAL_HEIGHT);

        // Kartu modal Pause
        UiStyle.drawCard(shape, 118f, 56f, 404f, 404f, 14f);
        UiStyle.drawInsetPanel(shape, 154f, 372f, 332f, 28f, 8f);
        UiStyle.drawInsetPanel(shape, 154f, 194f, 332f, 108f, 10f);

        boolean isMuted = audio.isMuted();
        UiStyle.drawButton(shape, pauseResumeBtn, 0.18f, 0.52f, 0.22f, hoverResume, true);
        UiStyle.drawSlider(shape, pauseBgmSlider, audio.getBgmVolume(), isMuted, hoverBgm, draggingPauseBgm);
        UiStyle.drawSlider(shape, pauseSfxSlider, audio.getSfxVolume(), isMuted, hoverSfx, draggingPauseSfx);
        UiStyle.drawButton(shape, pauseMuteBtn,
                isMuted ? 0.66f : 0.22f,
                isMuted ? 0.26f : 0.50f,
                isMuted ? 0.18f : 0.24f,
                hoverMute, true);
        UiStyle.drawButton(shape, pauseMenuBtn, 0.50f, 0.38f, 0.22f, hoverMenu, true);
        UiStyle.drawButton(shape, pauseExitBtn, 0.74f, 0.22f, 0.16f, hoverExit, true);
        shape.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        UiStyle.drawTitle(batch, font, "PAUSE", 0f, 442f, VIRTUAL_WIDTH, 0.46f, UiStyle.TEXT_TITLE_CRIMSON);

        font.getData().setScale(0.22f);
        font.setColor(UiStyle.TEXT_DARK);
        font.draw(batch, "Score Saat Ini: " + gamePanel.getScore(), 154f, 392f, 332f, Align.center, false);

        UiStyle.drawButtonLabel(batch, font, "LANJUT MAIN", pauseResumeBtn, 0.25f, hoverResume, true);

        int bgmPct = Math.round(audio.getBgmVolume() * 100f);
        int sfxPct = Math.round(audio.getSfxVolume() * 100f);
        font.getData().setScale(0.20f);
        font.setColor(UiStyle.TEXT_DARK);
        font.draw(batch, "Pengaturan Audio", 168f, 290f);
        float pauseBgmTextY = pauseBgmSlider.y + pauseBgmSlider.height * 0.5f + font.getCapHeight() * 0.5f + 1f;
        float pauseSfxTextY = pauseSfxSlider.y + pauseSfxSlider.height * 0.5f + font.getCapHeight() * 0.5f + 1f;
        font.draw(batch, "Musik", 168f, pauseBgmTextY);
        font.draw(batch, isMuted ? "MUTE" : (bgmPct + "%"), 370f, pauseBgmTextY, 44f, Align.right, false);
        font.draw(batch, "Efek", 168f, pauseSfxTextY);
        font.draw(batch, isMuted ? "MUTE" : (sfxPct + "%"), 370f, pauseSfxTextY, 44f, Align.right, false);

        UiStyle.drawButtonLabel(batch, font, isMuted ? "ON" : "MUTE", pauseMuteBtn, 0.19f, hoverMute, true);
        UiStyle.drawButtonLabel(batch, font, "KEMBALI KE MENU", pauseMenuBtn, 0.23f, hoverMenu, true);
        UiStyle.drawButtonLabel(batch, font, "KELUAR", pauseExitBtn, 0.23f, hoverExit, true);

        font.getData().setScale(UiStyle.DEFAULT_FONT_SCALE);
        font.setColor(Color.WHITE);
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
                refreshLeaderboard("Data leaderboard terbaru berhasil dimuat dari database!");
            }
        }

        Gdx.gl.glClearColor(0.08f, 0.21f, 0.14f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shape.setProjectionMatrix(camera.combined);
        shape.begin(ShapeRenderer.ShapeType.Filled);
        UiStyle.drawAmbientBackdrop(shape, VIRTUAL_WIDTH, VIRTUAL_HEIGHT, uiAnimTime);
        shape.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        String username = currentSession != null ? currentSession.getUsername() : "-";
        leaderboardOverlay.render(camera, batch, font, false, username, 0, highScore, mx, my);
    }

    private void renderPlaying(float delta) {
        if (Gdx.input.getInputProcessor() != playInputProcessor) {
            Gdx.input.setInputProcessor(playInputProcessor);
        }
        updateMousePos();
        float mx = mousePos.x;
        float my = mousePos.y;

        // Shortcut keyboard saat bermain: P untuk Pause/Lanjut, M untuk Mute/Unmute (tombol HUD tetap dipertahankan)
        if (!gamePanel.isGameOver()) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.P)) {
                paused = !paused;
                draggingPauseBgm = false;
                draggingPauseSfx = false;
                if (paused) {
                    AudioManager.getInstance().pauseBGM();
                } else {
                    AudioManager.getInstance().resumeBGM();
                    setHandCursor(false);
                }
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
                AudioManager.getInstance().toggleMute();
            }
        }

        if (!paused) {
            gamePanel.update(delta);
        }

        // Simpan skor ke database & tampilkan leaderboard sekali saat game over
        if (gamePanel.isGameOver() && !scoreSubmitted) {
            onGameOverReached();
        }

        // Render arena game (Tiled Map, ular, apel, batu, rintangan bergerak, bom, power-up)
        gamePanel.render(camera);

        // Banner epik transisi Stage 2 selama animasi zoom-out berlangsung
        if (gamePanel.isZooming() && !paused && !gamePanel.isGameOver()) {
            renderStage2Banner(gamePanel.getZoomProgress());
        }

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
                    Gdx.input.setInputProcessor(null);
                    return;
                }
            }
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shape.setProjectionMatrix(camera.combined);
        shape.begin(ShapeRenderer.ShapeType.Filled);
        // Latar bar HUD atas (hijau hutan gelap + lis emas di bawah)
        shape.setColor(0.08f, 0.16f, 0.11f, 1f);
        shape.rect(0, 448, VIRTUAL_WIDTH, 64);
        shape.setColor(0.78f, 0.63f, 0.34f, 0.85f);
        shape.rect(0, 448, VIRTUAL_WIDTH, 2.5f);

        boolean isMuted = AudioManager.getInstance().isMuted();
        float boostLeft = gamePanel.getBoostRemainingSeconds();
        float slowLeft = gamePanel.getSlowRemainingSeconds();
        boolean hasBoost = boostLeft > 0f;
        boolean hasSlow = slowLeft > 0f;

        // Lencana indikator sisa waktu Power-Up aktif (Boost / Slow) di HUD atas
        if (hasBoost && hasSlow) {
            shape.setColor(0.84f, 0.56f, 0.10f, 0.95f);
            UiStyle.drawRoundedRect(shape, 276f, 483f, 98f, 21f, 6f);
            shape.setColor(0.16f, 0.54f, 0.78f, 0.95f);
            UiStyle.drawRoundedRect(shape, 276f, 458f, 98f, 21f, 6f);
        } else if (hasBoost) {
            shape.setColor(0.84f, 0.56f, 0.10f, 0.95f);
            UiStyle.drawRoundedRect(shape, 276f, 467f, 98f, 26f, 7f);
        } else if (hasSlow) {
            shape.setColor(0.16f, 0.54f, 0.78f, 0.95f);
            UiStyle.drawRoundedRect(shape, 276f, 467f, 98f, 26f, 7f);
        }

        UiStyle.drawButton(shape, hudPauseBtn, 0.18f, 0.50f, 0.22f, hoverPause, true);
        UiStyle.drawButton(shape, hudMuteBtn,
                isMuted ? 0.64f : 0.54f,
                isMuted ? 0.24f : 0.42f,
                isMuted ? 0.18f : 0.22f,
                hoverMute, true);
        UiStyle.drawButton(shape, hudMenuBtn, 0.74f, 0.22f, 0.16f, hoverMenu, true);
        shape.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        String playerName = currentSession != null ? currentSession.getUsername() : "-";
        font.getData().setScale(0.22f);
        font.setColor(0.86f, 0.94f, 0.86f, 1f);
        font.draw(batch, "Player: " + playerName + "   |   Best: " + highScore, 16, 498);
        font.getData().setScale(0.26f);
        font.setColor(UiStyle.TEXT_GOLD);
        font.draw(batch, "Score: " + gamePanel.getScore() + "   |   Stage " + gamePanel.getStage(), 16, 473);

        // Teks sisa detik Power-Up aktif di HUD atas
        if (hasBoost && hasSlow) {
            font.getData().setScale(0.18f);
            font.setColor(Color.WHITE);
            font.draw(batch, "BOOST " + MathUtils.ceil(boostLeft) + "s", 276f, 498f, 98f, Align.center, false);
            font.draw(batch, "SLOW " + MathUtils.ceil(slowLeft) + "s", 276f, 473f, 98f, Align.center, false);
        } else if (hasBoost) {
            font.getData().setScale(0.20f);
            font.setColor(Color.WHITE);
            font.draw(batch, "BOOST " + MathUtils.ceil(boostLeft) + "s", 276f, 486f, 98f, Align.center, false);
        } else if (hasSlow) {
            font.getData().setScale(0.20f);
            font.setColor(Color.WHITE);
            font.draw(batch, "SLOW " + MathUtils.ceil(slowLeft) + "s", 276f, 486f, 98f, Align.center, false);
        }

        UiStyle.drawButtonLabel(batch, font, "PAUSE", hudPauseBtn, 0.20f, hoverPause, true);
        UiStyle.drawButtonLabel(batch, font, isMuted ? "UNMUTE" : "MUTE", hudMuteBtn, 0.19f, hoverMute, true);
        UiStyle.drawButtonLabel(batch, font, "MENU", hudMenuBtn, 0.20f, hoverMenu, true);
        font.getData().setScale(UiStyle.DEFAULT_FONT_SCALE);
        font.setColor(Color.WHITE);
        batch.end();

        if (paused && !gamePanel.isGameOver()) {
            renderPause(mx, my);
        }

        // Tampilkan Leaderboard dari database saat Game Over (setelah animasi ledakan / pantulan + bintang pusing selesai)
        if (gamePanel.isGameOver()) {
            if (gamePanel.isGameOverDelayActive()) {
                setHandCursor(false);
            } else {
                setHandCursor(leaderboardOverlay.isHoveringButton(mx, my, true));
                if (Gdx.input.justTouched()) {
                    LeaderboardOverlay.Action action = leaderboardOverlay.handleClick(mx, my, true);
                    switch (action) {
                        case PLAY_AGAIN:
                            initGame();
                            setHandCursor(false);
                            return;
                        case REFRESH:
                            refreshLeaderboard("Data leaderboard terbaru berhasil dimuat dari database!");
                            break;
                        case MENU:
                            currentScreen = AppScreen.MENU;
                            Gdx.input.setInputProcessor(null);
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
    }

    private void renderStage2Banner(float progress) {
        float fade;
        if (progress < 0.18f) {
            fade = progress / 0.18f;
        } else if (progress > 0.78f) {
            fade = (1f - progress) / 0.22f;
        } else {
            fade = 1f;
        }
        fade = MathUtils.clamp(fade, 0f, 1f);
        if (fade <= 0.01f) return;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shape.setProjectionMatrix(camera.combined);
        shape.begin(ShapeRenderer.ShapeType.Filled);
        shape.setColor(0.06f, 0.14f, 0.09f, 0.84f * fade);
        UiStyle.drawRoundedRect(shape, 126f, 184f, 388f, 88f, 14f);
        shape.setColor(0.88f, 0.72f, 0.30f, 0.92f * fade);
        UiStyle.drawRoundedRect(shape, 130f, 188f, 380f, 80f, 12f);
        shape.setColor(0.10f, 0.25f, 0.16f, 0.96f * fade);
        UiStyle.drawRoundedRect(shape, 133f, 191f, 374f, 74f, 10f);
        shape.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        font.getData().setScale(0.46f);
        font.setColor(0.05f, 0.10f, 0.06f, 0.70f * fade);
        font.draw(batch, "STAGE 2!", 132f, 254f, 380f, Align.center, false);
        font.setColor(1f, 0.90f, 0.44f, fade);
        font.draw(batch, "STAGE 2!", 130f, 256f, 380f, Align.center, false);

        font.getData().setScale(0.21f);
        font.setColor(0.88f, 0.96f, 0.86f, fade);
        font.draw(batch, "Arena Diperluas & Rintangan Bertambah!", 130f, 214f, 380f, Align.center, false);
        font.getData().setScale(UiStyle.DEFAULT_FONT_SCALE);
        font.setColor(Color.WHITE);
        batch.end();
    }

    private String getHighScorePrefKey() {
        if (currentSession != null && currentSession.getUsername() != null && !currentSession.getUsername().trim().isEmpty()) {
            return "highScore_" + currentSession.getUsername().trim().toLowerCase();
        }
        return "highScore";
    }

    private void loadHighScoreForCurrentSession() {
        highScore = prefs.getInteger(getHighScorePrefKey(), 0);
    }

    private void saveHighScoreIfBeaten(int candidateScore) {
        if (candidateScore > highScore) {
            highScore = candidateScore;
            prefs.putInteger(getHighScorePrefKey(), highScore);
            prefs.flush();
        }
    }

    private void onGameOverReached() {
        scoreSubmitted = true;
        int finalScore = gamePanel.getScore();
        saveHighScoreIfBeaten(finalScore);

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
                if (currentSession != null && currentSession.getUsername() != null && entries != null) {
                    for (int i = 0; i < entries.size(); i++) {
                        ScoreEntry entry = entries.get(i);
                        if (entry.getPlayerName() != null
                                && currentSession.getUsername().equalsIgnoreCase(entry.getPlayerName())) {
                            saveHighScoreIfBeaten(entry.getPoint());
                            break;
                        }
                    }
                }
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
        highScore = 0;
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

    private InputAdapter createPlayInputProcessor() {
        return new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (currentScreen != AppScreen.PLAYING || paused || snake == null
                        || gamePanel == null || gamePanel.isGameOver() || gamePanel.isZooming()) {
                    return false;
                }

                Direction requested = null;
                if (keycode == Input.Keys.W || keycode == Input.Keys.UP) {
                    requested = Direction.UP;
                } else if (keycode == Input.Keys.S || keycode == Input.Keys.DOWN) {
                    requested = Direction.DOWN;
                } else if (keycode == Input.Keys.A || keycode == Input.Keys.LEFT) {
                    requested = Direction.LEFT;
                } else if (keycode == Input.Keys.D || keycode == Input.Keys.RIGHT) {
                    requested = Direction.RIGHT;
                }

                if (requested != null) {
                    if (gamePanel.handleDirectionInput(requested)) {
                        AudioManager.getInstance().playMove();
                    }
                    return true;
                }
                return false;
            }
        };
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
        if (coverScreen != null) {
            coverScreen.dispose();
        }
        if (leaderboardOverlay != null) {
            leaderboardOverlay.dispose();
        }
        if (menuGuideOverlay != null) {
            menuGuideOverlay.dispose();
        }
        AudioManager.getInstance().dispose();
        AssetManager.getInstance().dispose();
    }
}
