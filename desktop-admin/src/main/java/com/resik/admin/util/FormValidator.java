package com.resik.admin.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Centralized input validation helpers for Resik Desktop Admin forms.
 * Prevents raw NumberFormatException, NullPointerException, and silent data corruption
 * when users submit empty values or malformed formats.
 */
public final class FormValidator {

    private static final Set<String> VALID_KATEGORI = Set.of("ORGANIK", "ANORGANIK", "B3", "RESIDU");
    private static final Set<String> VALID_ROLES = Set.of("MASYARAKAT", "PETUGAS", "BANK_SAMPAH", "ADMIN");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private FormValidator() {}

    public static String requireText(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(fieldLabel + " wajib diisi.");
        }
        return raw.trim();
    }

    public static BigDecimal parsePositiveDecimal(String raw, String fieldLabel) {
        BigDecimal value = parseDecimal(raw, fieldLabel);
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(fieldLabel + " harus lebih besar dari 0.");
        }
        return value;
    }

    public static BigDecimal parseNonNegativeDecimal(String raw, String fieldLabel) {
        BigDecimal value = parseDecimal(raw, fieldLabel);
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(fieldLabel + " tidak boleh bernilai negatif.");
        }
        return value;
    }

    public static BigDecimal parseWeightKg(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(fieldLabel + " wajib diisi dengan angka positif.");
        }
        String cleaned = raw.replace("kg", "").replace("KG", "").replace("Kg", "").replace(",", ".").trim();
        return parsePositiveDecimal(cleaned, fieldLabel);
    }

    public static String parseKategoriSampah(String raw) {
        String normalized = requireText(raw, "Kategori sampah").toUpperCase();
        if (!VALID_KATEGORI.contains(normalized)) {
            throw new IllegalArgumentException(
                    "Kategori sampah tidak valid. Gunakan salah satu dari: ORGANIK, ANORGANIK, B3, RESIDU.");
        }
        return normalized;
    }

    public static String parseUserRole(String raw) {
        if (raw == null || raw.isBlank()) {
            return "MASYARAKAT";
        }
        String normalized = raw.trim().toUpperCase();
        if (!VALID_ROLES.contains(normalized)) {
            throw new IllegalArgumentException("Role tidak valid. Gunakan: MASYARAKAT, PETUGAS, atau ADMIN.");
        }
        return normalized;
    }

    public static LocalDate parseIsoDate(String raw, String fieldLabel) {
        String text = requireText(raw, fieldLabel);
        try {
            return LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Format " + fieldLabel.toLowerCase() + " tidak valid. Gunakan format YYYY-MM-DD (contoh: 2026-12-18).");
        }
    }

    public static String validateEmail(String raw) {
        String email = requireText(raw, "Email");
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException("Format email tidak valid (contoh: admin@resik.id).");
        }
        return email;
    }

    public static String validatePassword(String raw, int minLength) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Password wajib diisi.");
        }
        if (raw.length() < minLength) {
            throw new IllegalArgumentException("Password minimal " + minLength + " karakter.");
        }
        return raw;
    }

    public static Long parseOptionalLongId(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public static boolean canTimbangStatus(String status) {
        if (status == null) return true;
        return !"SELESAI".equalsIgnoreCase(status) && !"DIBATALKAN".equalsIgnoreCase(status);
    }

    private static BigDecimal parseDecimal(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(fieldLabel + " wajib diisi dengan angka.");
        }
        String normalized = raw.trim().replace(",", ".");
        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Format " + fieldLabel.toLowerCase() + " tidak valid. Masukkan angka yang benar.");
        }
    }
}
