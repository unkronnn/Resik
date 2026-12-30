package com.resik.api.controller;

import com.resik.api.entity.JadwalRutin;
import com.resik.api.service.JadwalRutinService;
import com.resik.api.security.Akses;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Setiap warga hanya melihat dan mengubah jadwalnya sendiri. */
@RestController
@RequestMapping("/api/jadwal-rutin")
@PreAuthorize("hasRole('MASYARAKAT')")
public class JadwalRutinController {

    private final JadwalRutinService layanan;

    public JadwalRutinController(JadwalRutinService layanan) { this.layanan = layanan; }

    @GetMapping
    public List<JadwalRutin> milik(Authentication auth) { return layanan.milik(Akses.userId(auth)); }

    @PostMapping
    public JadwalRutin buat(@RequestBody JadwalRutinService.Permintaan req, Authentication auth) { return layanan.buat(Akses.userId(auth), req); }

    @PutMapping("/{id}/status")
    public JadwalRutin status(@PathVariable Long id, @RequestBody Map<String, Boolean> body, Authentication auth) {
        return layanan.ubahStatus(id, Akses.userId(auth), Boolean.TRUE.equals(body.get("aktif")));
    }

    @DeleteMapping("/{id}")
    public void hapus(@PathVariable Long id, Authentication auth) { layanan.hapus(id, Akses.userId(auth)); }
}
