package com.resik.api.controller;

import com.resik.api.entity.Sampah;
import com.resik.api.service.SampahService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/sampah")
public class SampahController {

    private final SampahService sampahService;

    public SampahController(SampahService sampahService) {
        this.sampahService = sampahService;
    }

    @GetMapping
    public List<Sampah> getAll(@RequestParam(required = false) String q) {
        return (q != null && !q.isBlank()) ? sampahService.search(q) : sampahService.getAllActive();
    }

    @GetMapping("/search")
    public List<Sampah> search(@RequestParam String q) {
        return sampahService.search(q);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Sampah> getById(@PathVariable Long id) {
        return sampahService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/kategori/{kategori}")
    public List<Sampah> getByKategori(@PathVariable String kategori) {
        return sampahService.getByKategori(kategori);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public Sampah create(@RequestBody Sampah sampah) {
        return sampahService.create(sampah);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public ResponseEntity<Sampah> update(@PathVariable Long id, @RequestBody Sampah req) {
        return sampahService.update(id, req)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        sampahService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
