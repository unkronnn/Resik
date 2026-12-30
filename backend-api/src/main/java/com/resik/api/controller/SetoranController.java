package com.resik.api.controller;

import com.resik.api.entity.Penjemputan;
import com.resik.api.service.BerkasService;
import com.resik.api.service.SetoranService;
import com.resik.api.security.Akses;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/penjemputan")
public class SetoranController {

    private final SetoranService setoran;
    private final BerkasService berkas;

    public SetoranController(SetoranService setoran, BerkasService berkas) {
        this.setoran = setoran;
        this.berkas = berkas;
    }

    @PostMapping("/langsung")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public Penjemputan langsung(@RequestBody SetoranService.LangsungRequest req, Authentication auth) {
        berkas.pastikanMilik(req.fotoBuktiId(), Akses.userId(auth));
        return setoran.langsung(req, Akses.userId(auth));
    }

    @PostMapping("/{id}/konfirmasi")
    public Penjemputan konfirmasi(@PathVariable Long id, @RequestBody SetoranService.KonfirmasiRequest req, Authentication auth) {
        return setoran.konfirmasi(id, Akses.userId(auth), req);
    }

    @GetMapping("/ulasan")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public List<Map<String, Object>> ulasan() { return setoran.ulasan(); }

    @PutMapping("/{id}/tanggapan")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> tanggapi(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return setoran.tanggapi(id, body.get("tanggapan"));
    }
}
