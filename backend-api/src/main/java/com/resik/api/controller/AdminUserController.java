package com.resik.api.controller;

import com.resik.api.dto.AuthDtos.AkunRequest;
import com.resik.api.entity.User;
import com.resik.api.security.Akses;
import com.resik.api.service.AkunService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Pengelolaan akun oleh admin. Seluruh jalur /api/admin/** dijaga hasRole('ADMIN') di SecurityConfig. */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AkunService akunService;

    public AdminUserController(AkunService akunService) {
        this.akunService = akunService;
    }

    @GetMapping
    public List<User> semua() {
        return akunService.semua();
    }

    @PostMapping
    public User buat(@RequestBody AkunRequest req) {
        return akunService.buat(req);
    }

    @PutMapping("/{id}")
    public User ubah(@PathVariable Long id, @RequestBody AkunRequest req) {
        return akunService.ubah(id, req);
    }

    @PutMapping("/{id}/status")
    public User ubahStatus(@PathVariable Long id, @RequestBody Map<String, Boolean> body, Authentication auth) {
        Boolean aktif = body.get("aktif");
        if (aktif == null) throw new IllegalArgumentException("Status aktif wajib diisi");
        return akunService.ubahStatus(id, aktif, Akses.userId(auth));
    }

    @PostMapping("/{id}/reset-password")
    public Map<String, String> resetPassword(@PathVariable Long id) {
        return Map.of("passwordSementara", akunService.resetPassword(id));
    }
}
