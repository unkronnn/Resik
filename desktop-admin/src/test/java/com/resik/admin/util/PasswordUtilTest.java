package com.resik.admin.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {

    @Test
    void hashPassword_menghasilkanHashUnikDanTerverifikasi() {
        String hash1 = PasswordUtil.hashPassword("petugas123");
        String hash2 = PasswordUtil.hashPassword("petugas123");

        assertNotEquals("petugas123", hash1);
        assertNotEquals(hash1, hash2, "Salted hash harus unik setiap pemanggilan");
        assertTrue(PasswordUtil.isHashed(hash1));
        assertTrue(PasswordUtil.verifyPassword("petugas123", hash1));
        assertFalse(PasswordUtil.verifyPassword("salah123", hash1));
    }

    @Test
    void hashPassword_menolakPasswordKosongDanVerifyTolakHashRusak() {
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword(""));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword(null));

        assertFalse(PasswordUtil.verifyPassword("admin123", ""));
        assertFalse(PasswordUtil.verifyPassword("admin123", "plaintext"));
        assertFalse(PasswordUtil.verifyPassword("", "pbkdf2$100000$abc$def"));
        assertTrue(PasswordUtil.isHashed("$2a$10$Md4HzL.S7RxBaW/7.Tb4WuOYEm6GolDVq9oVjfi1OIkIBIxxx4woe"));
    }
}
