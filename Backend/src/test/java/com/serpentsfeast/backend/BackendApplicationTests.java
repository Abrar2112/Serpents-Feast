package com.serpentsfeast.backend;

import com.serpentsfeast.backend.dto.AuthRequest;
import com.serpentsfeast.backend.dto.AuthResponse;
import com.serpentsfeast.backend.dto.ScoreRequest;
import com.serpentsfeast.backend.dto.ScoreResponse;
import com.serpentsfeast.backend.service.AuthService;
import com.serpentsfeast.backend.service.ScoreService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:serpentsfeast_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class BackendApplicationTests {

    @Autowired
    private AuthService authService;

    @Autowired
    private ScoreService scoreService;

    @Test
    void testPasswordValidationRules() {
        // Kurang dari 8 karakter
        assertThrows(IllegalArgumentException.class,
                () -> authService.register(new AuthRequest("player_a", "Ab1!xyz")));

        // Tanpa huruf besar
        assertThrows(IllegalArgumentException.class,
                () -> authService.register(new AuthRequest("player_a", "abcd1234!")));

        // Tanpa huruf kecil
        assertThrows(IllegalArgumentException.class,
                () -> authService.register(new AuthRequest("player_a", "ABCD1234!")));

        // Tanpa angka
        assertThrows(IllegalArgumentException.class,
                () -> authService.register(new AuthRequest("player_a", "Abcdefgh!")));

        // Tanpa simbol
        assertThrows(IllegalArgumentException.class,
                () -> authService.register(new AuthRequest("player_a", "Abcd1234")));

        // Memuat informasi pribadi (username)
        assertThrows(IllegalArgumentException.class,
                () -> authService.register(new AuthRequest("alystio", "Alystio99!")));

        // Memuat pola tanggal lahir 8 digit
        assertThrows(IllegalArgumentException.class,
                () -> authService.register(new AuthRequest("player_b", "Zx!17082005")));
    }

    @Test
    void testRegisterUniquePasswordLoginAndLeaderboard() {
        AuthResponse user1 = authService.register(new AuthRequest("serpent_one", "Viper#9821"));
        assertNotNull(user1.getAccountId());
        assertEquals("serpent_one", user1.getUsername());
        assertNotNull(user1.getToken());

        // Password yang sama tidak boleh dipakai akun lain
        assertThrows(IllegalArgumentException.class,
                () -> authService.register(new AuthRequest("serpent_two", "Viper#9821")));

        // Akun kedua dengan password berbeda berhasil
        AuthResponse user2 = authService.register(new AuthRequest("serpent_two", "Cobra@7342"));
        assertNotNull(user2.getAccountId());

        // Login gagal jika password salah
        assertThrows(IllegalArgumentException.class,
                () -> authService.login(new AuthRequest("serpent_one", "Wrong#1234")));

        // Login sukses jika password benar
        AuthResponse loggedIn = authService.login(new AuthRequest("serpent_one", "Viper#9821"));
        assertEquals(user1.getAccountId(), loggedIn.getAccountId());

        // Simpan beberapa skor per akun dan cek leaderboard hanya tampil 1x per akun dengan skor tertinggi
        scoreService.createScore(new ScoreRequest(user1.getAccountId(), user1.getUsername(), 50));
        scoreService.createScore(new ScoreRequest(user2.getAccountId(), user2.getUsername(), 120));
        scoreService.createScore(new ScoreRequest(user1.getAccountId(), user1.getUsername(), 90));
        scoreService.createScore(new ScoreRequest(user2.getAccountId(), user2.getUsername(), 40));

        List<ScoreResponse> top = scoreService.getLeaderboard(10);
        assertEquals(2, top.size());
        assertEquals("serpent_two", top.get(0).getPlayerName());
        assertEquals(120, top.get(0).getPoint());
        assertEquals("serpent_one", top.get(1).getPlayerName());
        assertEquals(90, top.get(1).getPoint());
    }
}
