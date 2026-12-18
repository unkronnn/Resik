package com.resik.api.controller;

import com.resik.api.entity.LokasiBankSampah;
import com.resik.api.repository.LokasiBankSampahRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/lokasi")
public class LokasiController {

    private final LokasiBankSampahRepository repo;

    public LokasiController(LokasiBankSampahRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<LokasiBankSampah> getAll() {
        return repo.findByIsActiveTrue();
    }

    @GetMapping("/all")
    public List<LokasiBankSampah> getAllAdmin() {
        return repo.findAll();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public LokasiBankSampah create(@RequestBody LokasiBankSampah lokasi) {
        validateLokasi(lokasi);
        if (lokasi.getIsActive() == null) lokasi.setIsActive(true);
        return repo.save(lokasi);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public ResponseEntity<LokasiBankSampah> update(@PathVariable Long id, @RequestBody LokasiBankSampah req) {
        validateLokasi(req);
        return repo.findById(id).map(l -> {
            l.setNama(req.getNama().trim());
            l.setAlamat(req.getAlamat().trim());
            l.setJamOperasional(req.getJamOperasional());
            l.setTelepon(req.getTelepon());
            l.setLatitude(req.getLatitude());
            l.setLongitude(req.getLongitude());
            if (req.getIsActive() != null) l.setIsActive(req.getIsActive());
            return ResponseEntity.ok(repo.save(l));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            throw new IllegalArgumentException("Lokasi #" + id + " tidak ditemukan");
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    private void validateLokasi(LokasiBankSampah lokasi) {
        if (lokasi == null) {
            throw new IllegalArgumentException("Data lokasi wajib diisi");
        }
        if (lokasi.getNama() == null || lokasi.getNama().isBlank()) {
            throw new IllegalArgumentException("Nama lokasi bank sampah wajib diisi");
        }
        if (lokasi.getAlamat() == null || lokasi.getAlamat().isBlank()) {
            throw new IllegalArgumentException("Alamat lokasi bank sampah wajib diisi");
        }
        lokasi.setNama(lokasi.getNama().trim());
        lokasi.setAlamat(lokasi.getAlamat().trim());
    }
}
