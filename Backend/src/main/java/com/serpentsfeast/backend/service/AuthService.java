package com.serpentsfeast.backend.service;

import com.serpentsfeast.backend.dto.AuthRequest;
import com.serpentsfeast.backend.dto.AuthResponse;
import com.serpentsfeast.backend.model.PlayerAccount;
import com.serpentsfeast.backend.repository.PlayerAccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    @Autowired
    private PlayerAccountRepository accountRepository;

    @Autowired
    private PasswordValidator passwordValidator;

    @Autowired
    private PasswordHasher passwordHasher;

    // Session token sederhana di memori untuk melacak login aktif
    private final Map<String, UUID> activeTokens = new ConcurrentHashMap<>();

    public AuthResponse register(AuthRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Data registrasi tidak boleh kosong.");
        }

        String username = request.getUsername() != null ? request.getUsername().trim() : "";
        String password = request.getPassword() != null ? request.getPassword() : "";

        passwordValidator.validateUsername(username);
        passwordValidator.validatePassword(username, password);

        if (accountRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException("Username sudah terdaftar, silakan pilih username lain.");
        }

        String fingerprint = passwordHasher.fingerprint(password);
        if (accountRepository.existsByPasswordFingerprint(fingerprint)) {
            throw new IllegalArgumentException("Password sudah dipakai akun lain. Password harus berbeda untuk setiap akun.");
        }

        String salt = passwordHasher.generateSalt();
        String hash = passwordHasher.hashPassword(password, salt);

        PlayerAccount saved = accountRepository.save(new PlayerAccount(username, hash, salt, fingerprint));
        String token = issueToken(saved.getAccountId());

        return new AuthResponse(
                saved.getAccountId(),
                saved.getUsername(),
                token,
                "Akun berhasil dibuat! Selamat datang, " + saved.getUsername() + "."
        );
    }

    public AuthResponse login(AuthRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Data login tidak boleh kosong.");
        }

        String username = request.getUsername() != null ? request.getUsername().trim() : "";
        String password = request.getPassword() != null ? request.getPassword() : "";

        if (username.isEmpty() || password.isEmpty()) {
            throw new IllegalArgumentException("Username dan password wajib diisi.");
        }

        PlayerAccount account = accountRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new IllegalArgumentException("Username atau password salah."));

        if (!passwordHasher.verifyPassword(password, account.getPasswordSalt(), account.getPasswordHash())) {
            throw new IllegalArgumentException("Username atau password salah.");
        }

        String token = issueToken(account.getAccountId());
        return new AuthResponse(
                account.getAccountId(),
                account.getUsername(),
                token,
                "Login berhasil! Selamat bermain, " + account.getUsername() + "."
        );
    }

    public List<String> getPasswordRules() {
        return passwordValidator.getCriteriaDescriptions();
    }

    public boolean isValidToken(String token) {
        return token != null && activeTokens.containsKey(token);
    }

    private String issueToken(UUID accountId) {
        String token = UUID.randomUUID().toString();
        activeTokens.put(token, accountId);
        return token;
    }
}
