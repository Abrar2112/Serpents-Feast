package com.serpentsfeast.frontend.ui;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.serpentsfeast.frontend.audio.AudioManager;
import com.serpentsfeast.frontend.network.BackendFacade;
import com.serpentsfeast.frontend.network.UserSession;

/**
 * Layar Autentikasi (Login & Buat Akun) untuk Serpent's Feast.
 * Seluruh navigasi tombol menggunakan klik kursor, dilengkapi pengaturan volume
 * BGM/SFX interaktif, indikator kriteria password real-time, dan gaya UI perkamen modern.
 */
public class AuthScreen {

    public interface AuthSuccessListener {
        void onAuthenticated(UserSession session);
    }

    private static final int MAX_USERNAME_LEN = 24;
    private static final int MAX_PASSWORD_LEN = 48;

    private final BackendFacade backend;
    private final Viewport viewport;
    private final AuthSuccessListener listener;
    private final ShapeRenderer shapeRenderer;

    // Area tombol, input, & slider audio (koordinat virtual 640 x 512)
    private final Rectangle guideBtnRect = new Rectangle(536, 448, 44, 34);
    private final Rectangle loginTabRect = new Rectangle(64, 404, 250, 32);
    private final Rectangle registerTabRect = new Rectangle(326, 404, 250, 32);
    private final Rectangle usernameRect = new Rectangle(60, 340, 520, 34);
    private final Rectangle passwordRect = new Rectangle(60, 278, 412, 34);
    private final Rectangle toggleMaskRect = new Rectangle(480, 278, 100, 34);

    // Pengaturan audio pada mode Login
    private final Rectangle bgmSliderRect = new Rectangle(192, 200, 232, 10);
    private final Rectangle sfxSliderRect = new Rectangle(192, 162, 232, 10);
    private final Rectangle audioMuteRect = new Rectangle(498, 160, 66, 52);

    private final Rectangle submitRect = new Rectangle(60, 88, 392, 40);
    private final Rectangle exitRect = new Rectangle(464, 88, 116, 40);

    private boolean registerMode = false;
    private boolean focusUsername = true;
    private boolean showPassword = false;
    private boolean submitting = false;
    private boolean lastHandCursor = false;
    private boolean draggingBgm = false;
    private boolean draggingSfx = false;

    private final StringBuilder usernameBuilder = new StringBuilder();
    private final StringBuilder passwordBuilder = new StringBuilder();
    private String statusMessage = "Klik kolom untuk mengetik, lalu pilih Login atau Buat Akun Baru.";
    private int statusKind = 0; // 0 = netral, 1 = sukses, 2 = error
    private float animTime = 0f;

    private final Vector2 touchPoint = new Vector2();
    private final Vector2 hoverPoint = new Vector2();
    private final GuideOverlay guideOverlay = new GuideOverlay();
    private final InputAdapter inputProcessor;

    public AuthScreen(BackendFacade backend, Viewport viewport, AuthSuccessListener listener) {
        this.backend = backend;
        this.viewport = viewport;
        this.listener = listener;
        this.shapeRenderer = new ShapeRenderer();
        this.inputProcessor = createInputProcessor();
    }

    public InputProcessor getInputProcessor() {
        return inputProcessor;
    }

    public void resetForLogout() {
        passwordBuilder.setLength(0);
        submitting = false;
        draggingBgm = false;
        draggingSfx = false;
        guideOverlay.close();
        focusUsername = true;
        registerMode = false;
        statusMessage = "Anda telah logout. Silakan login kembali atau buat akun baru.";
        statusKind = 0;
    }

    private InputAdapter createInputProcessor() {
        return new InputAdapter() {
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                // Pastikan BGM aktif (termasuk membuka blokir autoplay browser di versi HTML/itch.io)
                AudioManager.getInstance().playBGM();

                touchPoint.set(screenX, screenY);
                viewport.unproject(touchPoint);
                float x = touchPoint.x;
                float y = touchPoint.y;

                if (guideOverlay.isOpen()) {
                    return guideOverlay.handleClick(x, y);
                }
                if (guideBtnRect.contains(x, y)) {
                    draggingBgm = false;
                    draggingSfx = false;
                    guideOverlay.open();
                    return true;
                }

                if (loginTabRect.contains(x, y)) {
                    setRegisterMode(false);
                    return true;
                }
                if (registerTabRect.contains(x, y)) {
                    setRegisterMode(true);
                    return true;
                }
                if (usernameRect.contains(x, y)) {
                    focusUsername = true;
                    return true;
                }
                if (passwordRect.contains(x, y)) {
                    focusUsername = false;
                    return true;
                }
                if (toggleMaskRect.contains(x, y)) {
                    showPassword = !showPassword;
                    return true;
                }
                if (!registerMode) {
                    if (UiStyle.isSliderHit(bgmSliderRect, x, y)) {
                        draggingBgm = true;
                        AudioManager.getInstance().setBgmVolume(UiStyle.computeSliderValue(bgmSliderRect, x));
                        return true;
                    }
                    if (UiStyle.isSliderHit(sfxSliderRect, x, y)) {
                        draggingSfx = true;
                        AudioManager.getInstance().setSfxVolume(UiStyle.computeSliderValue(sfxSliderRect, x));
                        return true;
                    }
                    if (audioMuteRect.contains(x, y)) {
                        AudioManager.getInstance().toggleMute();
                        return true;
                    }
                }
                if (submitRect.contains(x, y)) {
                    submitForm();
                    return true;
                }
                if (exitRect.contains(x, y)) {
                    handleExit();
                    return true;
                }
                return false;
            }

            @Override
            public boolean touchDragged(int screenX, int screenY, int pointer) {
                if (!draggingBgm && !draggingSfx) {
                    return false;
                }
                touchPoint.set(screenX, screenY);
                viewport.unproject(touchPoint);
                if (draggingBgm) {
                    AudioManager.getInstance().setBgmVolume(UiStyle.computeSliderValue(bgmSliderRect, touchPoint.x));
                }
                if (draggingSfx) {
                    AudioManager.getInstance().setSfxVolume(UiStyle.computeSliderValue(sfxSliderRect, touchPoint.x));
                }
                return true;
            }

            @Override
            public boolean touchUp(int screenX, int screenY, int pointer, int button) {
                if (draggingSfx) {
                    AudioManager.getInstance().playMove();
                }
                draggingBgm = false;
                draggingSfx = false;
                return false;
            }

            @Override
            public boolean keyDown(int keycode) {
                if (guideOverlay.isOpen()) {
                    if (keycode == Input.Keys.ESCAPE) {
                        guideOverlay.close();
                    }
                    return true;
                }
                if (keycode == Input.Keys.BACKSPACE) {
                    deleteLastChar();
                    return true;
                }
                return false;
            }

            @Override
            public boolean keyTyped(char character) {
                if (guideOverlay.isOpen() || submitting) return true;
                if (character == '\r' || character == '\n' || character == '\t' || character == '\b') {
                    return true;
                }
                // Terima karakter ASCII yang bisa dicetak (huruf, angka, simbol) tanpa spasi
                if (character >= 33 && character <= 126) {
                    if (focusUsername) {
                        if (usernameBuilder.length() < MAX_USERNAME_LEN) {
                            usernameBuilder.append(character);
                        }
                    } else {
                        if (passwordBuilder.length() < MAX_PASSWORD_LEN) {
                            passwordBuilder.append(character);
                        }
                    }
                    return true;
                }
                return false;
            }
        };
    }

    private void handleExit() {
        if (Gdx.app != null && Gdx.app.getType() != Application.ApplicationType.WebGL) {
            Gdx.app.exit();
        } else {
            usernameBuilder.setLength(0);
            passwordBuilder.setLength(0);
            statusMessage = "Tutup tab browser untuk keluar dari game versi web.";
            statusKind = 0;
        }
    }

    private void deleteLastChar() {
        if (submitting) return;
        StringBuilder active = focusUsername ? usernameBuilder : passwordBuilder;
        if (active.length() > 0) {
            active.deleteCharAt(active.length() - 1);
        }
    }

    private void setRegisterMode(boolean register) {
        if (submitting) return;
        this.registerMode = register;
        this.draggingBgm = false;
        this.draggingSfx = false;
        if (register) {
            statusMessage = "Lengkapi username & password sesuai seluruh kriteria di atas.";
        } else {
            statusMessage = "Masukkan username dan password akun yang sudah terdaftar.";
        }
        statusKind = 0;
    }

    private void submitForm() {
        if (submitting) return;

        String username = usernameBuilder.toString().trim();
        String password = passwordBuilder.toString();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Username dan password wajib diisi.");
            return;
        }

        if (registerMode) {
            String validationError = validateRegisterClientSide(username, password);
            if (validationError != null) {
                showError(validationError);
                return;
            }
        }

        submitting = true;
        statusMessage = registerMode ? "Mendaftarkan akun ke database..." : "Memverifikasi login ke server...";
        statusKind = 0;

        BackendFacade.ResultCallback<UserSession> onSuccess = new BackendFacade.ResultCallback<UserSession>() {
            @Override
            public void onSuccess(UserSession session) {
                submitting = false;
                passwordBuilder.setLength(0);
                statusMessage = session.getMessage();
                statusKind = 1;
                setHandCursor(false);
                listener.onAuthenticated(session);
            }
        };

        BackendFacade.ErrorCallback onError = new BackendFacade.ErrorCallback() {
            @Override
            public void onError(String errorMessage) {
                submitting = false;
                showError(errorMessage);
            }
        };

        if (registerMode) {
            backend.register(username, password, onSuccess, onError);
        } else {
            backend.login(username, password, onSuccess, onError);
        }
    }

    private String validateRegisterClientSide(String username, String password) {
        if (username.length() < 3 || username.length() > MAX_USERNAME_LEN) {
            return "Username harus terdiri dari 3 sampai 24 karakter.";
        }
        if (!hasMinLength(password)) {
            return "Password minimal sepanjang 8 karakter.";
        }
        if (!hasAllCharacterTypes(password)) {
            return "Password wajib menggabungkan huruf besar, huruf kecil, angka, dan simbol.";
        }
        if (containsPersonalInfo(username, password)) {
            return "Password tidak boleh memuat informasi pribadi (username / tanggal lahir).";
        }
        return null;
    }

    private boolean hasMinLength(String password) {
        return password.length() >= 8;
    }

    private boolean hasAllCharacterTypes(String password) {
        boolean upper = false;
        boolean lower = false;
        boolean digit = false;
        boolean symbol = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (c >= 'A' && c <= 'Z') upper = true;
            else if (c >= 'a' && c <= 'z') lower = true;
            else if (c >= '0' && c <= '9') digit = true;
            else if (c > 32) symbol = true;
        }
        return upper && lower && digit && symbol;
    }

    private boolean containsPersonalInfo(String username, String password) {
        String lowerPass = password.toLowerCase();
        String lowerUser = username.trim().toLowerCase();
        if (lowerUser.length() >= 3 && lowerPass.contains(lowerUser)) {
            return true;
        }
        StringBuilder token = new StringBuilder();
        for (int i = 0; i <= lowerUser.length(); i++) {
            char c = (i < lowerUser.length()) ? lowerUser.charAt(i) : ' ';
            if (c >= 'a' && c <= 'z') {
                token.append(c);
            } else {
                if (token.length() >= 3 && lowerPass.contains(token.toString())) {
                    return true;
                }
                token.setLength(0);
            }
        }
        int digitsRun = 0;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (c >= '0' && c <= '9') {
                digitsRun++;
                if (digitsRun >= 8) {
                    String seq = password.substring(i - 7, i + 1);
                    if (isBirthDate8Digit(seq)) {
                        return true;
                    }
                }
            } else {
                digitsRun = 0;
            }
        }
        return false;
    }

    private boolean isBirthDate8Digit(String seq) {
        int y1 = Integer.parseInt(seq.substring(0, 4));
        int m1 = Integer.parseInt(seq.substring(4, 6));
        int d1 = Integer.parseInt(seq.substring(6, 8));
        if (y1 >= 1900 && y1 <= 2099 && m1 >= 1 && m1 <= 12 && d1 >= 1 && d1 <= 31) {
            return true;
        }
        int d2 = Integer.parseInt(seq.substring(0, 2));
        int m2 = Integer.parseInt(seq.substring(2, 4));
        int y2 = Integer.parseInt(seq.substring(4, 8));
        return y2 >= 1900 && y2 <= 2099 && m2 >= 1 && m2 <= 12 && d2 >= 1 && d2 <= 31;
    }

    private void showError(String msg) {
        statusMessage = msg;
        statusKind = 2;
    }

    private void setHandCursor(boolean hand) {
        if (hand == lastHandCursor) return;
        lastHandCursor = hand;
        try {
            Gdx.graphics.setSystemCursor(hand ? Cursor.SystemCursor.Hand : Cursor.SystemCursor.Arrow);
        } catch (Exception ignored) {}
    }

    public void render(float delta, OrthographicCamera camera, SpriteBatch batch, BitmapFont font) {
        animTime += delta;
        boolean showCursor = ((int) (animTime * 2.2f)) % 2 == 0;

        hoverPoint.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(hoverPoint);
        float hx = hoverPoint.x;
        float hy = hoverPoint.y;

        boolean guideOpen = guideOverlay.isOpen();
        boolean hoverGuide = !guideOpen && guideBtnRect.contains(hx, hy);
        boolean hoverLogin = !guideOpen && loginTabRect.contains(hx, hy);
        boolean hoverRegister = !guideOpen && registerTabRect.contains(hx, hy);
        boolean hoverUser = !guideOpen && usernameRect.contains(hx, hy);
        boolean hoverPass = !guideOpen && passwordRect.contains(hx, hy);
        boolean hoverToggle = !guideOpen && toggleMaskRect.contains(hx, hy);
        boolean hoverSubmit = !guideOpen && submitRect.contains(hx, hy);
        boolean hoverExit = !guideOpen && exitRect.contains(hx, hy);
        boolean hoverBgm = !guideOpen && !registerMode && UiStyle.isSliderHit(bgmSliderRect, hx, hy);
        boolean hoverSfx = !guideOpen && !registerMode && UiStyle.isSliderHit(sfxSliderRect, hx, hy);
        boolean hoverMute = !guideOpen && !registerMode && audioMuteRect.contains(hx, hy);

        boolean hoverAny = guideOpen
                ? guideOverlay.isHoveringInteractive(hx, hy)
                : (hoverGuide || hoverLogin || hoverRegister || hoverUser || hoverPass || hoverToggle
                    || hoverSubmit || hoverExit || hoverBgm || hoverSfx || hoverMute
                    || draggingBgm || draggingSfx);
        setHandCursor(hoverAny);

        AudioManager audio = AudioManager.getInstance();
        boolean isMuted = audio.isMuted();

        Gdx.gl.glClearColor(0.08f, 0.21f, 0.14f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // 1. Latar hutan zamrud berdimensi & kartu utama perkamen membulat
        UiStyle.drawAmbientBackdrop(shapeRenderer, 640f, 512f, animTime);
        UiStyle.drawCard(shapeRenderer, 34f, 16f, 572f, 480f, 14f);

        // Tombol ikon buku Panduan Bermain di pojok kanan atas kartu
        UiStyle.drawBookIconButton(shapeRenderer, guideBtnRect, hoverGuide);
        if (hoverGuide) {
            shapeRenderer.setColor(0.16f, 0.34f, 0.19f, 0.94f);
            UiStyle.drawRoundedRect(shapeRenderer, 456f, 454f, 74f, 22f, 6f);
        }

        // 2. Wadah segmented tab Login / Buat Akun Baru
        UiStyle.drawInsetPanel(shapeRenderer, 58f, 400f, 524f, 40f, 10f);
        UiStyle.drawButton(shapeRenderer, loginTabRect,
                !registerMode ? 0.18f : 0.62f,
                !registerMode ? 0.50f : 0.52f,
                !registerMode ? 0.22f : 0.36f,
                hoverLogin, true);
        UiStyle.drawButton(shapeRenderer, registerTabRect,
                registerMode ? 0.18f : 0.62f,
                registerMode ? 0.50f : 0.52f,
                registerMode ? 0.22f : 0.36f,
                hoverRegister, true);

        // 3. Input Username & Password modern dengan highlight fokus zamrud
        UiStyle.drawInputBox(shapeRenderer, usernameRect, focusUsername, hoverUser);
        UiStyle.drawInputBox(shapeRenderer, passwordRect, !focusUsername, hoverPass);
        UiStyle.drawButton(shapeRenderer, toggleMaskRect, 0.68f, 0.52f, 0.28f, hoverToggle, true);

        // 4. Panel tengah dinamis (Kriteria Password saat Register, atau Kontrol Volume Audio saat Login)
        UiStyle.drawInsetPanel(shapeRenderer, 60f, 142f, 520f, 124f, 10f);
        if (!registerMode) {
            UiStyle.drawSlider(shapeRenderer, bgmSliderRect, audio.getBgmVolume(), isMuted, hoverBgm, draggingBgm);
            UiStyle.drawSlider(shapeRenderer, sfxSliderRect, audio.getSfxVolume(), isMuted, hoverSfx, draggingSfx);
            UiStyle.drawButton(shapeRenderer, audioMuteRect,
                    isMuted ? 0.66f : 0.22f,
                    isMuted ? 0.26f : 0.50f,
                    isMuted ? 0.18f : 0.24f,
                    hoverMute, true);
        }

        // 5. Tombol Submit & Keluar 3D
        UiStyle.drawButton(shapeRenderer, submitRect, 0.18f, 0.52f, 0.22f, hoverSubmit, !submitting);
        UiStyle.drawButton(shapeRenderer, exitRect, 0.72f, 0.22f, 0.16f, hoverExit, true);

        // 6. Pill banner status di bagian bawah
        if (statusKind == 2) {
            shapeRenderer.setColor(0.92f, 0.76f, 0.72f, 0.92f);
        } else if (statusKind == 1) {
            shapeRenderer.setColor(0.76f, 0.89f, 0.72f, 0.92f);
        } else {
            shapeRenderer.setColor(0.89f, 0.82f, 0.64f, 0.92f);
        }
        UiStyle.drawRoundedRect(shapeRenderer, 60f, 32f, 520f, 44f, 8f);

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // 7. Render teks & tipografi tajam
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        UiStyle.drawTitle(batch, font, "SERPENT'S FEAST", 60f, 480f, 520f, 0.48f, UiStyle.TEXT_TITLE_GREEN);

        if (hoverGuide) {
            font.getData().setScale(0.18f);
            font.setColor(Color.WHITE);
            font.draw(batch, "Panduan", 456f, 470f, 74f, Align.center, false);
            font.getData().setScale(UiStyle.DEFAULT_FONT_SCALE);
        }

        // Label Tab
        UiStyle.drawButtonLabel(batch, font, "LOGIN", loginTabRect, 0.23f, hoverLogin, true);
        UiStyle.drawButtonLabel(batch, font, "BUAT AKUN BARU", registerTabRect, 0.23f, hoverRegister, true);

        // Label & isi Username
        font.getData().setScale(0.22f);
        font.setColor(UiStyle.TEXT_DARK);
        font.draw(batch, "Username Pemain (3-24 karakter)", usernameRect.x + 2f, usernameRect.y + 50f);

        font.getData().setScale(0.24f);
        if (usernameBuilder.length() == 0 && !focusUsername) {
            font.setColor(UiStyle.TEXT_MUTED);
            font.draw(batch, "Ketik username kamu...", usernameRect.x + 12f, usernameRect.y + 23f);
        } else {
            font.setColor(UiStyle.TEXT_DARK);
            String userDisplay = usernameBuilder.toString() + ((focusUsername && showCursor && !submitting) ? "|" : "");
            font.draw(batch, userDisplay, usernameRect.x + 12f, usernameRect.y + 23f);
        }

        // Label & isi Password
        font.getData().setScale(0.22f);
        font.setColor(UiStyle.TEXT_DARK);
        font.draw(batch, "Password", passwordRect.x + 2f, passwordRect.y + 50f);

        font.getData().setScale(0.24f);
        String rawPass = passwordBuilder.toString();
        if (rawPass.isEmpty() && focusUsername) {
            font.setColor(UiStyle.TEXT_MUTED);
            font.draw(batch, "Ketik password akun...", passwordRect.x + 12f, passwordRect.y + 23f);
        } else {
            font.setColor(UiStyle.TEXT_DARK);
            String passText = showPassword ? rawPass : maskPassword(rawPass);
            String passDisplay = passText + ((!focusUsername && showCursor && !submitting) ? "|" : "");
            font.draw(batch, passDisplay, passwordRect.x + 12f, passwordRect.y + 23f);
        }

        UiStyle.drawButtonLabel(batch, font, showPassword ? "TUTUP" : "LIHAT", toggleMaskRect, 0.22f, hoverToggle, true);

        // Konten Panel Tengah
        if (registerMode) {
            String passNow = passwordBuilder.toString();
            String userNow = usernameBuilder.toString();
            boolean okLen = hasMinLength(passNow);
            boolean okMix = hasAllCharacterTypes(passNow);
            boolean okPersonal = !passNow.isEmpty() && !containsPersonalInfo(userNow, passNow);

            font.getData().setScale(0.22f);
            font.setColor(UiStyle.TEXT_DARK);
            font.draw(batch, "Kriteria Keamanan Password Akun Baru:", 74f, 254f);

            font.getData().setScale(0.21f);
            drawRuleLine(batch, font, 74f, 231f, okLen, "Minimal sepanjang 8 karakter");
            drawRuleLine(batch, font, 74f, 210f, okMix, "Gabungkan huruf besar, huruf kecil, angka, & simbol (!@#..)");
            drawRuleLine(batch, font, 74f, 189f, okPersonal, "Tidak memuat informasi pribadi (username / tanggal lahir)");

            font.setColor(UiStyle.TEXT_MUTED);
            font.draw(batch, "[*] Password unik untuk setiap akun (dicek otomatis di server)", 74f, 167f);
        } else {
            font.getData().setScale(0.22f);
            font.setColor(UiStyle.TEXT_DARK);
            font.draw(batch, "Pengaturan Audio (Musik & Efek Suara)", 74f, 250f);

            int bgmPct = Math.round(audio.getBgmVolume() * 100f);
            int sfxPct = Math.round(audio.getSfxVolume() * 100f);

            font.getData().setScale(0.21f);
            font.setColor(UiStyle.TEXT_DARK);
            float bgmTextY = bgmSliderRect.y + bgmSliderRect.height * 0.5f + font.getCapHeight() * 0.5f + 1f;
            float sfxTextY = sfxSliderRect.y + sfxSliderRect.height * 0.5f + font.getCapHeight() * 0.5f + 1f;
            font.draw(batch, "Musik (BGM)", 74f, bgmTextY);
            font.draw(batch, isMuted ? "MUTE" : (bgmPct + "%"), 432f, bgmTextY, 56f, Align.right, false);

            font.draw(batch, "Efek (SFX)", 74f, sfxTextY);
            font.draw(batch, isMuted ? "MUTE" : (sfxPct + "%"), 432f, sfxTextY, 56f, Align.right, false);

            UiStyle.drawButtonLabel(batch, font, isMuted ? "UNMUTE" : "MUTE", audioMuteRect, 0.19f, hoverMute, true);
        }

        // Label Tombol Submit & Keluar
        String submitLabel = submitting
                ? "MEMPROSES..."
                : (registerMode ? "DAFTAR & MASUK" : "MASUK KE GAME");
        UiStyle.drawButtonLabel(batch, font, submitLabel, submitRect, 0.25f, hoverSubmit, !submitting);
        UiStyle.drawButtonLabel(batch, font, "KELUAR", exitRect, 0.24f, hoverExit, true);

        // Pesan Status / Error di pill bawah
        font.getData().setScale(0.21f);
        if (statusKind == 2) {
            font.setColor(UiStyle.TEXT_ERROR);
        } else if (statusKind == 1) {
            font.setColor(UiStyle.TEXT_SUCCESS);
        } else {
            font.setColor(UiStyle.TEXT_DARK);
        }
        font.draw(batch, statusMessage, 74f, 62f, 492f, Align.center, true);

        font.getData().setScale(UiStyle.DEFAULT_FONT_SCALE);
        font.setColor(Color.WHITE);
        batch.end();

        // Modal Panduan Bermain (jika ikon buku diklik)
        if (guideOpen) {
            guideOverlay.render(camera, batch, font, hx, hy);
        }
    }

    private void drawRuleLine(SpriteBatch batch, BitmapFont font, float x, float y, boolean met, String text) {
        if (met) {
            font.setColor(UiStyle.TEXT_SUCCESS);
            font.draw(batch, "[OK] " + text, x, y);
        } else {
            font.setColor(UiStyle.TEXT_DARK);
            font.draw(batch, "[ - ] " + text, x, y);
        }
    }

    private String maskPassword(String raw) {
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            sb.append('*');
        }
        return sb.toString();
    }

    public void dispose() {
        shapeRenderer.dispose();
        guideOverlay.dispose();
    }
}
