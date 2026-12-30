package com.resik.admin.service;

import com.resik.admin.dao.PenggunaDAO;
import com.resik.admin.model.Pengguna;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    @AfterEach
    void tearDown() {
        AuthService.logout();
    }

    @Test
    void login_petugasMenyimpanSesiDanTandaWajibGantiPassword() {
        PenggunaDAO stubDao = new PenggunaDAO() {
            @Override
            public Pengguna authenticate(String email, String password) {
                Pengguna p = new Pengguna(13L, "Petugas", email, null, Pengguna.ROLE_PETUGAS, "tok");
                p.setWajibGantiPassword(true);
                return p;
            }
        };
        new AuthService(stubDao).login("petugas@resik.id", "sandi-contoh");

        assertTrue(AuthService.isPetugas());
        assertTrue(AuthService.wajibGantiPassword());

        AuthService.logout();
        assertFalse(AuthService.wajibGantiPassword());
    }

    @Test
    void rbac_adminMemilikiAksesPenuhSedangkanPetugasDibatasi() {
        Pengguna admin = new Pengguna(1L, "Admin", "admin@resik.id", null, Pengguna.ROLE_ADMIN, "tok");
        AuthService.setSession(admin);

        assertTrue(AuthService.isAdmin());
        assertFalse(AuthService.isPetugas());
        assertTrue(AuthService.canManageMasterData());
        assertTrue(AuthService.canVoidTransaksi());
        assertTrue(AuthService.canTopupDompet());
        assertTrue(AuthService.canManageLokasi());
        assertTrue(AuthService.canAccessRoute("users"));
        assertTrue(AuthService.canAccessRoute("audit"));

        Pengguna petugas = new Pengguna(13L, "Petugas", "petugas@resik.id", null, Pengguna.ROLE_PETUGAS, "tok2");
        AuthService.setSession(petugas);

        assertFalse(AuthService.isAdmin());
        assertTrue(AuthService.isPetugas());
        assertFalse(AuthService.canManageMasterData());
        assertFalse(AuthService.canVoidTransaksi());
        assertFalse(AuthService.canTopupDompet());
        assertFalse(AuthService.canManageLokasi());
        assertFalse(AuthService.canAccessRoute("users"));
        assertFalse(AuthService.canAccessRoute("audit"));
        assertTrue(AuthService.canAccessRoute("penjemputan"));
        assertTrue(AuthService.canAccessRoute("timbangan"));
        assertTrue(AuthService.canAccessRoute("laporan"));
    }

    @Test
    void login_menolakInputKosongFormatSalahDanRoleMasyarakat() {
        PenggunaDAO stubDao = new PenggunaDAO() {
            @Override
            public Pengguna authenticate(String email, String password) {
                return new Pengguna(5L, "Warga", email, null, Pengguna.ROLE_MASYARAKAT, "tok");
            }
        };
        AuthService service = new AuthService(stubDao);

        assertThrows(IllegalArgumentException.class, () -> service.login("", "admin123"));
        assertThrows(IllegalArgumentException.class, () -> service.login("   ", "admin123"));
        assertThrows(IllegalArgumentException.class, () -> service.login("admin@resik.id", ""));
        assertThrows(SecurityException.class, () -> service.login("warga@resik.id", "test123"));
    }
}
