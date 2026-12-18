package com.resik.admin.dao;

import com.resik.admin.config.AppConfig;
import com.resik.admin.model.Pengguna;
import com.resik.admin.service.ApiService;
import com.resik.admin.util.PasswordUtil;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Data Access Object for desktop user accounts and authentication.
 * Connects to live VPS PostgreSQL API when {@code DEMO_MODE == false},
 * and retains salted PBKDF2 default accounts (ADMIN & PETUGAS) for offline/test verification.
 */
public class PenggunaDAO {

    private final Map<String, Pengguna> localHashedAccounts = new LinkedHashMap<>();

    public PenggunaDAO() {
        seedDefaultHashedAccounts();
    }

    private void seedDefaultHashedAccounts() {
        registerLocalAccount(1L, "Admin RESIK", "admin@resik.id", "admin123", Pengguna.ROLE_ADMIN);
        registerLocalAccount(7L, "Admin Resik", "admin2@resik.id", "admin123", Pengguna.ROLE_ADMIN);
        registerLocalAccount(13L, "Petugas Bank Sampah", "petugas@resik.id", "petugas123", Pengguna.ROLE_PETUGAS);
    }

    private void registerLocalAccount(Long id, String nama, String email, String plainPassword, String role) {
        String hashed = PasswordUtil.hashPassword(plainPassword);
        localHashedAccounts.put(email.toLowerCase(), new Pengguna(id, nama, email, hashed, role, null));
    }

    public Map<String, Pengguna> getLocalHashedAccounts() {
        return Collections.unmodifiableMap(localHashedAccounts);
    }

    public Optional<Pengguna> findLocalByEmail(String email) {
        if (email == null || email.isBlank()) return Optional.empty();
        return Optional.ofNullable(localHashedAccounts.get(email.trim().toLowerCase()));
    }

    /**
     * Authenticates a user against the live VPS PostgreSQL backend (BCrypt + JWT)
     * or verifies against local PBKDF2-hashed accounts when in demo mode.
     */
    public Pengguna authenticate(String email, String password) {
        if (AppConfig.DEMO_MODE) {
            Pengguna user = findLocalByEmail(email)
                    .orElseThrow(() -> new IllegalArgumentException("Email tidak ditemukan."));
            if (!PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
                throw new IllegalArgumentException("Password salah. Coba lagi.");
            }
            return new Pengguna(user.getId(), user.getNama(), user.getEmail(),
                    user.getPasswordHash(), user.getRole(), "demo-token-" + user.getRole().toLowerCase());
        }

        Map<String, Object> result = ApiService.login(email, password);
        Object uidObj = result.get("userId");
        Long id = uidObj instanceof Number n ? n.longValue() : null;
        String nama = String.valueOf(result.getOrDefault("nama", "User"));
        String role = String.valueOf(result.getOrDefault("role", Pengguna.ROLE_MASYARAKAT)).toUpperCase();
        String token = (String) result.get("token");
        return new Pengguna(id, nama, email, null, role, token);
    }

    public List<Map<String, Object>> findAllRemote() {
        if (AppConfig.DEMO_MODE) {
            return localHashedAccounts.values().stream()
                    .map(p -> Map.<String, Object>of(
                            "id", p.getId(),
                            "nama", p.getNama(),
                            "email", p.getEmail(),
                            "role", p.getRole()
                    ))
                    .toList();
        }
        return ApiService.getUsers();
    }
}
