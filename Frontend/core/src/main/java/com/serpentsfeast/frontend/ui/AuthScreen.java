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
import com.serpentsfeast.frontend.network.BackendFacade;
import com.serpentsfeast.frontend.network.UserSession;

/**
 * Layar Autentikasi (Login & Buat Akun) untuk Serpent's Feast.
 * Seluruh navigasi tombol menggunakan klik kursor, menampilkan keterangan
 * kriteria password secara real-time, dan terhubung ke Backend Spring Boot.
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

    // Area tombol & input (koordinat dunia virtual 640 x 512)
    private final Rectangle loginTabRect = new Rectangle(60, 412, 255, 34);
    private final Rectangle registerTabRect = new Rectangle(325, 412, 255, 34);
    private final Rectangle usernameRect = new Rectangle(60, 346, 520, 34);
    private final Rectangle passwordRect = new Rectangle(60, 282, 410, 34);
    private final Rectangle toggleMaskRect = new Rectangle(478, 282, 102, 34);
    private final Rectangle submitRect = new Rectangle(60, 96, 396, 38);
    private final Rectangle exitRect = new Rectangle(466, 96, 114, 38);

    private boolean registerMode = false;
    private boolean focusUsername = true;
    private boolean showPassword = false;
    private boolean submitting = false;
    private boolean lastHandCursor = false;

    private final StringBuilder usernameBuilder = new StringBuilder();
    private final StringBuilder passwordBuilder = new StringBuilder();
    private String statusMessage = "Klik kolom untuk mengetik, lalu pilih Login atau Buat Akun Baru.";
    private Color statusColor = new Color(0.23f, 0.15f, 0.09f, 1f);
    private float cursorTimer = 0f;

    private final Vector2 touchPoint = new Vector2();
    private final Vector2 hoverPoint = new Vector2();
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
        focusUsername = true;
        registerMode = false;
        statusMessage = "Anda telah logout. Silakan login kembali atau buat akun baru.";
        statusColor = new Color(0.23f, 0.15f, 0.09f, 1f);
    }

    private InputAdapter createInputProcessor() {
        return new InputAdapter() {
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                touchPoint.set(screenX, screenY);
                viewport.unproject(touchPoint);
                float x = touchPoint.x;
                float y = touchPoint.y;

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
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.BACKSPACE) {
                    deleteLastChar();
                    return true;
                }
                return false;
            }

            @Override
            public boolean keyTyped(char character) {
                if (submitting) return true;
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
            statusColor = new Color(0.23f, 0.15f, 0.09f, 1f);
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
        if (register) {
            statusMessage = "Lengkapi username & password sesuai seluruh kriteria di atas.";
        } else {
            statusMessage = "Masukkan username dan password akun yang sudah terdaftar.";
        }
        statusColor = new Color(0.23f, 0.15f, 0.09f, 1f);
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
        statusColor = new Color(0.23f, 0.15f, 0.09f, 1f);

        BackendFacade.ResultCallback<UserSession> onSuccess = new BackendFacade.ResultCallback<UserSession>() {
            @Override
            public void onSuccess(UserSession session) {
                submitting = false;
                passwordBuilder.setLength(0);
                statusMessage = session.getMessage();
                statusColor = new Color(0.20f, 0.40f, 0.10f, 1f);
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
        statusColor = new Color(0.70f, 0.10f, 0.10f, 1f);
    }

    private void setHandCursor(boolean hand) {
        if (hand == lastHandCursor) return;
        lastHandCursor = hand;
        try {
            Gdx.graphics.setSystemCursor(hand ? Cursor.SystemCursor.Hand : Cursor.SystemCursor.Arrow);
        } catch (Exception ignored) {}
    }

    public void render(float delta, OrthographicCamera camera, SpriteBatch batch, BitmapFont font) {
        cursorTimer += delta;
        boolean showCursor = ((int) (cursorTimer * 2f)) % 2 == 0;

        hoverPoint.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(hoverPoint);
        float hx = hoverPoint.x;
        float hy = hoverPoint.y;

        boolean hoverLogin = loginTabRect.contains(hx, hy);
        boolean hoverRegister = registerTabRect.contains(hx, hy);
        boolean hoverToggle = toggleMaskRect.contains(hx, hy);
        boolean hoverSubmit = submitRect.contains(hx, hy);
        boolean hoverExit = exitRect.contains(hx, hy);
        boolean hoverAny = hoverLogin || hoverRegister || hoverToggle || hoverSubmit || hoverExit
                || usernameRect.contains(hx, hy) || passwordRect.contains(hx, hy);
        setHandCursor(hoverAny);

        Gdx.gl.glClearColor(0.13f, 0.32f, 0.23f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Papan belakang
        shapeRenderer.setColor(0.23f, 0.15f, 0.09f, 1f);
        shapeRenderer.rect(32, 16, 576, 480);
        shapeRenderer.setColor(0.91f, 0.83f, 0.63f, 1f);
        shapeRenderer.rect(36, 20, 568, 472);

        // Tab Login & Register
        drawButtonBox(loginTabRect, !registerMode ? 0.25f : 0.55f, !registerMode ? 0.42f : 0.45f, !registerMode ? 0.12f : 0.30f, hoverLogin);
        drawButtonBox(registerTabRect, registerMode ? 0.25f : 0.55f, registerMode ? 0.42f : 0.45f, registerMode ? 0.12f : 0.30f, hoverRegister);

        // Kotak input Username & Password
        shapeRenderer.setColor(0.98f, 0.94f, 0.82f, 1f);
        shapeRenderer.rect(usernameRect.x, usernameRect.y, usernameRect.width, usernameRect.height);
        shapeRenderer.rect(passwordRect.x, passwordRect.y, passwordRect.width, passwordRect.height);

        // Tombol Lihat/Sembunyi Password
        drawButtonBox(toggleMaskRect, 0.78f, 0.66f, 0.43f, hoverToggle);

        // Kotak Keterangan Kriteria Password
        shapeRenderer.setColor(0.85f, 0.75f, 0.53f, 1f);
        shapeRenderer.rect(60, 146, 520, 124);

        // Tombol Submit & Tombol Exit
        if (submitting) {
            drawButtonBox(submitRect, 0.43f, 0.33f, 0.21f, false);
        } else {
            drawButtonBox(submitRect, 0.25f, 0.46f, 0.15f, hoverSubmit);
        }
        drawButtonBox(exitRect, 0.72f, 0.22f, 0.16f, hoverExit);
        shapeRenderer.end();

        // Border kotak input aktif
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(focusUsername ? Color.RED : Color.BROWN);
        shapeRenderer.rect(usernameRect.x, usernameRect.y, usernameRect.width, usernameRect.height);
        shapeRenderer.setColor(!focusUsername ? Color.RED : Color.BROWN);
        shapeRenderer.rect(passwordRect.x, passwordRect.y, passwordRect.width, passwordRect.height);
        shapeRenderer.end();

        // Render teks UI
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        font.getData().setScale(0.5f);
        font.setColor(0.25f, 0.42f, 0.12f, 1f);
        font.draw(batch, "SERPENT'S FEAST", 60, 480, 520, Align.center, false);
        font.getData().setScale(0.25f);

        // Label Tab
        font.setColor(Color.WHITE);
        font.draw(batch, "LOGIN", loginTabRect.x, loginTabRect.y + 23, loginTabRect.width, Align.center, false);
        font.draw(batch, "BUAT AKUN BARU", registerTabRect.x, registerTabRect.y + 23, registerTabRect.width, Align.center, false);

        // Label & isi Username
        font.setColor(0.23f, 0.15f, 0.09f, 1f);
        font.draw(batch, "Username Pemain (3-24 karakter):", usernameRect.x, usernameRect.y + 52);
        String userDisplay = usernameBuilder.toString() + ((focusUsername && showCursor && !submitting) ? "|" : "");
        font.draw(batch, userDisplay, usernameRect.x + 10, usernameRect.y + 23);

        // Label & isi Password
        font.draw(batch, "Password:", passwordRect.x, passwordRect.y + 52);
        String rawPass = passwordBuilder.toString();
        String passText = showPassword ? rawPass : maskPassword(rawPass);
        String passDisplay = passText + ((!focusUsername && showCursor && !submitting) ? "|" : "");
        font.draw(batch, passDisplay, passwordRect.x + 10, passwordRect.y + 23);

        // Tombol Lihat/Sembunyi
        font.draw(batch, showPassword ? "Sembunyi" : "Lihat", toggleMaskRect.x, toggleMaskRect.y + 23, toggleMaskRect.width, Align.center, false);

        // Keterangan Kriteria Password
        String passNow = passwordBuilder.toString();
        String userNow = usernameBuilder.toString();
        boolean okLen = hasMinLength(passNow);
        boolean okMix = hasAllCharacterTypes(passNow);
        boolean okPersonal = !passNow.isEmpty() && !containsPersonalInfo(userNow, passNow);

        font.setColor(0.23f, 0.15f, 0.09f, 1f);
        font.draw(batch, "Keterangan Kriteria Account & Password:", 72, 260);

        drawRuleLine(batch, font, 72, 236, okLen, "Minimal sepanjang 8 karakter", registerMode);
        drawRuleLine(batch, font, 72, 214, okMix, "Gabungkan huruf besar, huruf kecil, angka, & simbol (!@#..)", registerMode);
        drawRuleLine(batch, font, 72, 192, okPersonal, "Tidak memuat informasi pribadi (username / tanggal lahir)", registerMode);

        font.setColor(0.23f, 0.15f, 0.09f, 1f);
        font.draw(batch, "[*] Berbeda untuk setiap akun (dicek otomatis di database)", 72, 170);

        // Label Tombol Submit & Exit
        font.setColor(Color.WHITE);
        String submitLabel = submitting
                ? "MEMPROSES..."
                : (registerMode ? "DAFTAR & MASUK" : "MASUK KE GAME");
        font.draw(batch, submitLabel, submitRect.x, submitRect.y + 25, submitRect.width, Align.center, false);
        font.draw(batch, "EXIT", exitRect.x, exitRect.y + 25, exitRect.width, Align.center, false);

        // Status / Pesan Error
        font.setColor(statusColor);
        font.draw(batch, statusMessage, 60, 74, 520, Align.center, true);

        font.setColor(Color.WHITE);
        batch.end();
    }

    private void drawButtonBox(Rectangle rect, float r, float g, float b, boolean hovered) {
        // Bingkai cokelat gelap
        shapeRenderer.setColor(0.23f, 0.15f, 0.09f, 1f);
        shapeRenderer.rect(rect.x - 2, rect.y - 2, rect.width + 4, rect.height + 4);
        // Isi tombol lebih cerah saat di-hover kursor
        float boost = hovered ? 0.10f : 0f;
        shapeRenderer.setColor(Math.min(1f, r + boost), Math.min(1f, g + boost), Math.min(1f, b + boost), 1f);
        shapeRenderer.rect(rect.x, rect.y, rect.width, rect.height);
    }

    private void drawRuleLine(SpriteBatch batch, BitmapFont font, float x, float y, boolean met, String text, boolean liveCheck) {
        if (liveCheck && met) {
            font.setColor(0.20f, 0.40f, 0.10f, 1f);
            font.draw(batch, "[OK] " + text, x, y);
        } else {
            font.setColor(0.23f, 0.15f, 0.09f, 1f);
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
    }
}
