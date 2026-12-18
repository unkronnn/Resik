package com.resik.admin.service;

import com.resik.admin.config.AppConfig;
import com.resik.admin.dao.PenggunaDAO;
import com.resik.admin.model.Pengguna;
import com.resik.admin.util.FormValidator;

import java.util.Set;

/**
 * Authentication and Role-Based Access Control (RBAC) service for Resik Desktop Admin.
 * Separates login validation, session management, and permission checks from JavaFX views.
 */
public class AuthService {

    private static final Set<String> ADMIN_ONLY_ROUTES = Set.of("users", "audit", "verifikasi", "bankmanage");

    private static Pengguna currentUser;
    private final PenggunaDAO penggunaDAO;

    public AuthService() {
        this(new PenggunaDAO());
    }

    public AuthService(PenggunaDAO penggunaDAO) {
        this.penggunaDAO = penggunaDAO;
    }

    public Pengguna login(String email, String password) {
        String validEmail = FormValidator.validateEmail(email);
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password tidak boleh kosong.");
        }

        Pengguna user = penggunaDAO.authenticate(validEmail, password);
        if (!user.isDesktopAllowed()) {
            throw new SecurityException("Akun Masyarakat tidak memiliki akses ke aplikasi Desktop. Gunakan aplikasi Mobile.");
        }

        setSession(user);
        return user;
    }

    public static void setSession(Pengguna user) {
        currentUser = user;
        if (user != null) {
            AppConfig.authToken = user.getToken();
            AppConfig.userId = user.getId();
            AppConfig.userRole = user.getRole();
            AppConfig.userName = user.getNama();
            AppConfig.userEmail = user.getEmail();
        }
    }

    public static void logout() {
        currentUser = null;
        AppConfig.authToken = null;
        AppConfig.userId = null;
        AppConfig.userRole = null;
        AppConfig.userName = null;
        AppConfig.userEmail = null;
    }

    public static Pengguna getCurrentUser() {
        if (currentUser != null) return currentUser;
        if (AppConfig.userRole != null) {
            return new Pengguna(AppConfig.userId, AppConfig.userName, AppConfig.userEmail,
                    null, AppConfig.userRole, AppConfig.authToken);
        }
        return null;
    }

    public static String activeRole() {
        if (currentUser != null && currentUser.getRole() != null) {
            return currentUser.getRole().toUpperCase();
        }
        return AppConfig.userRole != null ? AppConfig.userRole.trim().toUpperCase() : Pengguna.ROLE_ADMIN;
    }

    public static boolean isAdmin() {
        return Pengguna.ROLE_ADMIN.equalsIgnoreCase(activeRole());
    }

    public static boolean isPetugas() {
        String role = activeRole();
        return Pengguna.ROLE_PETUGAS.equalsIgnoreCase(role) || Pengguna.ROLE_BANK_SAMPAH.equalsIgnoreCase(role);
    }

    public static boolean canManageMasterData() { return isAdmin(); }
    public static boolean canVoidTransaksi() { return isAdmin(); }
    public static boolean canTopupDompet() { return isAdmin(); }
    public static boolean canManageLokasi() { return isAdmin(); }

    public static boolean canAccessRoute(String routeId) {
        if (routeId == null) return true;
        if (ADMIN_ONLY_ROUTES.contains(routeId.toLowerCase())) {
            return isAdmin();
        }
        return true;
    }
}
