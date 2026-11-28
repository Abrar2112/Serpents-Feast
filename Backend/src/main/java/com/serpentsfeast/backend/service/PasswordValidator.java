package com.serpentsfeast.backend.service;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Component
public class PasswordValidator {

    private static final int MIN_USERNAME_LENGTH = 3;
    private static final int MAX_USERNAME_LENGTH = 24;
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]+$");
    private static final Pattern BIRTHDATE_8DIGIT_PATTERN = Pattern.compile("(19\\d{2}|20\\d{2})(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])|(0[1-9]|[12]\\d|3[01])(0[1-9]|1[0-2])(19\\d{2}|20\\d{2})");

    public void validateUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username tidak boleh kosong.");
        }
        String trimmed = username.trim();
        if (trimmed.length() < MIN_USERNAME_LENGTH || trimmed.length() > MAX_USERNAME_LENGTH) {
            throw new IllegalArgumentException("Username harus terdiri dari 3 sampai 24 karakter.");
        }
        if (!USERNAME_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Username hanya boleh berisi huruf, angka, titik, garis bawah (_), atau strip (-).");
        }
    }

    public void validatePassword(String username, String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password tidak boleh kosong.");
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password minimal sepanjang 8 karakter.");
        }

        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSymbol = false;

        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isWhitespace(c)) {
                throw new IllegalArgumentException("Password tidak boleh mengandung spasi.");
            } else if (Character.isUpperCase(c)) {
                hasUpper = true;
            } else if (Character.isLowerCase(c)) {
                hasLower = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else {
                hasSymbol = true;
            }
        }

        if (!hasUpper) {
            throw new IllegalArgumentException("Password harus mengandung minimal 1 huruf besar (A-Z).");
        }
        if (!hasLower) {
            throw new IllegalArgumentException("Password harus mengandung minimal 1 huruf kecil (a-z).");
        }
        if (!hasDigit) {
            throw new IllegalArgumentException("Password harus mengandung minimal 1 angka (0-9).");
        }
        if (!hasSymbol) {
            throw new IllegalArgumentException("Password harus mengandung minimal 1 simbol (misal !@#$%^&*).");
        }

        if (containsPersonalInfo(username, password)) {
            throw new IllegalArgumentException("Password tidak boleh memuat informasi pribadi (seperti username atau tanggal lahir).");
        }
    }

    private boolean containsPersonalInfo(String username, String password) {
        String lowerPassword = password.toLowerCase(Locale.ROOT);

        if (username != null && !username.trim().isEmpty()) {
            String lowerUser = username.trim().toLowerCase(Locale.ROOT);
            if (lowerUser.length() >= 3 && lowerPassword.contains(lowerUser)) {
                return true;
            }
            // Cek juga potongan kata dari username (dipisahkan ., _, -, atau angka)
            String[] tokens = lowerUser.split("[^a-z]+");
            for (String token : tokens) {
                if (token.length() >= 3 && lowerPassword.contains(token)) {
                    return true;
                }
            }
        }

        // Cek pola tanggal lahir 8 digit (DDMMYYYY atau YYYYMMDD)
        if (BIRTHDATE_8DIGIT_PATTERN.matcher(password).find()) {
            return true;
        }

        return false;
    }

    public List<String> getCriteriaDescriptions() {
        return Arrays.asList(
                "Minimal sepanjang 8 karakter",
                "Menggabungkan huruf besar (A-Z), huruf kecil (a-z), angka (0-9), dan simbol (!@#$%^&*)",
                "Tidak memuat informasi pribadi (seperti username, nama, atau tanggal lahir)",
                "Berbeda untuk setiap akun (tidak boleh sama dengan akun lain)"
        );
    }
}
