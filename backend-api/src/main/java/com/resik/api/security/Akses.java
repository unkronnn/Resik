package com.resik.api.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

/** Pemeriksaan kepemilikan data dan peran untuk endpoint yang dipakai bersama warga dan staf. */
public final class Akses {

    private Akses() { }

    public static Long userId(Authentication auth) {
        if (auth == null || !(auth.getPrincipal() instanceof Long id)) {
            throw new AccessDeniedException("Sesi login tidak ditemukan");
        }
        return id;
    }

    public static boolean punyaPeran(Authentication auth, String role) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }

    public static boolean admin(Authentication auth) {
        return punyaPeran(auth, "ADMIN");
    }

    public static boolean staf(Authentication auth) {
        return admin(auth) || punyaPeran(auth, "PETUGAS");
    }

    public static void pastikanPemilikAtauStaf(Authentication auth, Long pemilikId) {
        if (!staf(auth) && !userId(auth).equals(pemilikId)) {
            throw new AccessDeniedException("Bukan data milik Anda");
        }
    }
}
