package com.resik.api.controller;

import com.resik.api.entity.Pengumuman;
import com.resik.api.service.PengumumanService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pengumuman")
@PreAuthorize("hasRole('ADMIN')")
public class PengumumanController {

    private final PengumumanService layanan;

    public PengumumanController(PengumumanService layanan) { this.layanan = layanan; }

    @GetMapping
    public List<Pengumuman> riwayat() { return layanan.riwayat(); }

    @PostMapping
    public Pengumuman kirim(@RequestBody PengumumanService.Permintaan req, Authentication auth) {
        return layanan.kirim(req, auth.getCredentials() instanceof String email ? email : null);
    }
}
