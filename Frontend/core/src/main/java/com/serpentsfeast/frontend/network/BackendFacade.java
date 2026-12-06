package com.serpentsfeast.frontend.network;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net.HttpMethods;
import com.badlogic.gdx.Net.HttpRequest;
import com.badlogic.gdx.Net.HttpResponse;
import com.badlogic.gdx.Net.HttpResponseListener;
import com.badlogic.gdx.net.HttpRequestBuilder;
import com.badlogic.gdx.net.HttpStatus;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.List;

/**
 * Facade Pattern untuk komunikasi HTTP antara Frontend LibGDX (Desktop & HTML/GWT)
 * dengan Spring Boot Backend (Autentikasi & Database Leaderboard).
 * Menggunakan JsonReader agar 100% aman di GWT tanpa perlu konfigurasi refleksi.
 */
public class BackendFacade {
    // URL Backend Spring Boot publik (HTTPS) di SnapDeploy yang terhubung ke Neon PostgreSQL
    public static final String BASE_URL = "https://serpents-feast-backend-a2c7e.containers.snapdeploy.app/api";
    // Timeout 45 detik untuk mengantisipasi cold start server gratis (Render + Neon)
    private static final int TIMEOUT_MS = 45000;

    private final JsonReader jsonReader = new JsonReader();

    public interface ResultCallback<T> {
        void onSuccess(T result);
    }

    public interface ErrorCallback {
        void onError(String errorMessage);
    }

    private interface RawResponseHandler {
        void handle(int status, String body);
    }

    /**
     * Memeriksa apakah Server Backend sudah bangun & merespons /api/health (HTTP 200).
     * Dipakai oleh LoadingScreen untuk memberi waktu cold start server cloud (Render + Neon).
     */
    public void checkHealth(final Runnable onReady, final ErrorCallback onError) {
        if (Gdx.net == null) {
            if (onError != null) {
                onError.onError("Jaringan tidak tersedia.");
            }
            return;
        }
        send(get("/health"), new RawResponseHandler() {
            @Override
            public void handle(int status, String body) {
                if (status == HttpStatus.SC_OK) {
                    if (onReady != null) {
                        onReady.run();
                    }
                } else if (onError != null) {
                    onError.onError("Server sedang memulai (HTTP " + status + ")...");
                }
            }
        }, new ErrorCallback() {
            @Override
            public void onError(String errorMessage) {
                if (onError != null) {
                    onError.onError(errorMessage);
                }
            }
        });
    }

    /**
     * Mengirim ping ringan ke /api/health agar server cloud bangun (cold start)
     * sebelum pemain selesai mengetik username dan password.
     */
    public void warmUp() {
        checkHealth(null, null);
    }

    public void register(
            String username,
            String password,
            final ResultCallback<UserSession> onSuccess,
            final ErrorCallback onError) {
        String payload = "{\"username\":\"" + escapeJson(username) + "\",\"password\":\"" + escapeJson(password) + "\"}";
        send(post("/auth/register", payload), new RawResponseHandler() {
            @Override
            public void handle(int status, String body) {
                if (status == HttpStatus.SC_CREATED || status == HttpStatus.SC_OK) {
                    onSuccess.onSuccess(parseUserSession(body));
                } else {
                    onError.onError(extractErrorMessage(body, "Registrasi gagal (HTTP " + status + ")"));
                }
            }
        }, onError);
    }

    public void login(
            String username,
            String password,
            final ResultCallback<UserSession> onSuccess,
            final ErrorCallback onError) {
        String payload = "{\"username\":\"" + escapeJson(username) + "\",\"password\":\"" + escapeJson(password) + "\"}";
        send(post("/auth/login", payload), new RawResponseHandler() {
            @Override
            public void handle(int status, String body) {
                if (status == HttpStatus.SC_OK) {
                    onSuccess.onSuccess(parseUserSession(body));
                } else {
                    onError.onError(extractErrorMessage(body, "Login gagal (HTTP " + status + ")"));
                }
            }
        }, onError);
    }

    public void submitScore(
            UserSession session,
            int points,
            final ResultCallback<ScoreEntry> onSaved,
            final ErrorCallback onError) {
        int safePoints = Math.max(0, points);
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        if (session != null && session.getAccountId() != null && !session.getAccountId().isEmpty()) {
            sb.append("\"accountId\":\"").append(escapeJson(session.getAccountId())).append("\",");
        }
        String playerName = (session != null && session.getUsername() != null) ? session.getUsername() : "Guest";
        sb.append("\"playerName\":\"").append(escapeJson(playerName)).append("\",");
        sb.append("\"point\":").append(safePoints);
        sb.append("}");

        send(post("/scores", sb.toString()), new RawResponseHandler() {
            @Override
            public void handle(int status, String body) {
                if (status == HttpStatus.SC_CREATED || status == HttpStatus.SC_OK) {
                    onSaved.onSuccess(parseScoreEntry(jsonReader.parse(body)));
                } else {
                    onError.onError(extractErrorMessage(body, "Gagal menyimpan skor (HTTP " + status + ")"));
                }
            }
        }, onError);
    }

    public void fetchLeaderboard(
            int limit,
            final ResultCallback<List<ScoreEntry>> onLoaded,
            final ErrorCallback onError) {
        send(get("/scores/leaderboard?limit=" + limit), new RawResponseHandler() {
            @Override
            public void handle(int status, String body) {
                if (status == HttpStatus.SC_OK) {
                    List<ScoreEntry> entries = new ArrayList<>();
                    JsonValue root = jsonReader.parse(body);
                    if (root != null && root.isArray()) {
                        for (JsonValue item = root.child; item != null; item = item.next) {
                            entries.add(parseScoreEntry(item));
                        }
                    }
                    onLoaded.onSuccess(entries);
                } else {
                    onError.onError(extractErrorMessage(body, "Gagal memuat leaderboard (HTTP " + status + ")"));
                }
            }
        }, onError);
    }

    private UserSession parseUserSession(String body) {
        JsonValue root = jsonReader.parse(body);
        String accountId = root.getString("accountId", "");
        String username = root.getString("username", "");
        String token = root.getString("token", "");
        String message = root.getString("message", "Berhasil masuk.");
        return new UserSession(accountId, username, token, message);
    }

    private ScoreEntry parseScoreEntry(JsonValue node) {
        String scoreId = node.getString("scoreId", "");
        String accountId = node.getString("accountId", "");
        String playerName = node.getString("playerName", "Unknown");
        int point = node.getInt("point", 0);
        String createdAt = node.getString("createdAt", "");
        return new ScoreEntry(scoreId, accountId, playerName, point, createdAt);
    }

    private String extractErrorMessage(String body, String fallback) {
        if (body == null || body.trim().isEmpty()) {
            return fallback;
        }
        try {
            JsonValue root = jsonReader.parse(body);
            if (root != null) {
                String err = root.getString("error", null);
                if (err != null && !err.trim().isEmpty()) {
                    return err;
                }
                String msg = root.getString("message", null);
                if (msg != null && !msg.trim().isEmpty()) {
                    return msg;
                }
            }
        } catch (Exception ignored) {}
        return fallback;
    }

    private HttpRequest get(String path) {
        return new HttpRequestBuilder().newRequest()
                .method(HttpMethods.GET)
                .url(BASE_URL + path)
                .timeout(TIMEOUT_MS)
                .build();
    }

    private HttpRequest post(String path, String jsonBody) {
        return new HttpRequestBuilder().newRequest()
                .method(HttpMethods.POST)
                .url(BASE_URL + path)
                .header("Content-Type", "application/json")
                .content(jsonBody)
                .timeout(TIMEOUT_MS)
                .build();
    }

    private void send(HttpRequest request, final RawResponseHandler onResponse, final ErrorCallback onError) {
        if (Gdx.net == null) {
            onError.onError("Backend offline (jaringan tidak tersedia).");
            return;
        }

        Gdx.net.sendHttpRequest(request, new HttpResponseListener() {
            @Override
            public void handleHttpResponse(HttpResponse response) {
                final int status = response.getStatus().getStatusCode();
                final String body = response.getResultAsString();
                onRenderThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            onResponse.handle(status, body);
                        } catch (RuntimeException e) {
                            onError.onError("Respons backend tidak terbaca.");
                        }
                    }
                });
            }

            @Override
            public void failed(final Throwable t) {
                onRenderThread(new Runnable() {
                    @Override
                    public void run() {
                        onError.onError("Server cloud sedang bangun dari sleep (~30-60 dtk). Tunggu sebentar lalu coba lagi.");
                    }
                });
            }

            @Override
            public void cancelled() {
                onRenderThread(new Runnable() {
                    @Override
                    public void run() {
                        onError.onError("Permintaan ke server dibatalkan.");
                    }
                });
            }
        });
    }

    private void onRenderThread(Runnable task) {
        if (Gdx.app != null) {
            Gdx.app.postRunnable(task);
        } else {
            task.run();
        }
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\':
                    sb.append("\\\\");
                    break;
                case '"':
                    sb.append("\\\"");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    sb.append(c);
                    break;
            }
        }
        return sb.toString();
    }
}
