package com.resik.admin.dao;

import com.resik.admin.model.Pengguna;
import com.resik.admin.service.ApiService;

import java.util.Map;

/** Mengambil akun dari server. Aplikasi desktop tidak menyimpan akun atau password apa pun. */
public class PenggunaDAO {

    public Pengguna authenticate(String email, String password) {
        Map<String, Object> result = ApiService.login(email, password);
        Long id = result.get("userId") instanceof Number n ? n.longValue() : null;
        String nama = String.valueOf(result.getOrDefault("nama", "User"));
        String role = String.valueOf(result.getOrDefault("role", Pengguna.ROLE_MASYARAKAT)).toUpperCase();
        Pengguna pengguna = new Pengguna(id, nama, String.valueOf(result.getOrDefault("email", email)), null, role, (String) result.get("token"));
        pengguna.setWajibGantiPassword(Boolean.TRUE.equals(result.get("wajibGantiPassword")));
        return pengguna;
    }
}