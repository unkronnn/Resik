package com.resik.admin.model;

/**
 * Authenticated desktop user entity supporting role-based access control (RBAC)
 * between ADMIN (full privileges) and PETUGAS / BANK_SAMPAH (operational role).
 */
public class Pengguna {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_PETUGAS = "PETUGAS";
    public static final String ROLE_BANK_SAMPAH = "BANK_SAMPAH";
    public static final String ROLE_MASYARAKAT = "MASYARAKAT";

    private Long id;
    private String nama;
    private String email;
    private String passwordHash;
    private String role;
    private String token;
    private boolean wajibGantiPassword;

    public Pengguna() {}

    public Pengguna(Long id, String nama, String email, String passwordHash, String role, String token) {
        this.id = id;
        this.nama = nama;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role != null ? role.trim().toUpperCase() : ROLE_MASYARAKAT;
        this.token = token;
    }

    public boolean isWajibGantiPassword() { return wajibGantiPassword; }
    public void setWajibGantiPassword(boolean nilai) { this.wajibGantiPassword = nilai; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role != null ? role.trim().toUpperCase() : ROLE_MASYARAKAT; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public boolean isAdmin() {
        return ROLE_ADMIN.equalsIgnoreCase(role);
    }

    public boolean isPetugas() {
        return ROLE_PETUGAS.equalsIgnoreCase(role) || ROLE_BANK_SAMPAH.equalsIgnoreCase(role);
    }

    public boolean isDesktopAllowed() {
        return isAdmin() || isPetugas();
    }

    public boolean canManageMasterData() { return isAdmin(); }
    public boolean canVoidTransaksi() { return isAdmin(); }
    public boolean canTopupDompet() { return isAdmin(); }
    public boolean canManageLokasi() { return isAdmin(); }
    public boolean canAccessAdminMenus() { return isAdmin(); }
}
