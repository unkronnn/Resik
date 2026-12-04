package com.resik.api.controller;

import com.resik.api.entity.ArtikelEdukasi;
import com.resik.api.service.EdukasiService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/edukasi")
public class EdukasiController {

    private final EdukasiService edukasiService;

    public EdukasiController(EdukasiService edukasiService) {
        this.edukasiService = edukasiService;
    }

    @GetMapping
    public List<ArtikelEdukasi> list(
            @RequestParam(required = false) String kategori,
            @RequestParam(required = false) String q) {
        return edukasiService.list(kategori, q);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public ArtikelEdukasi create(@RequestBody ArtikelEdukasi artikel) {
        return edukasiService.create(artikel);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public ResponseEntity<ArtikelEdukasi> update(@PathVariable Long id, @RequestBody ArtikelEdukasi req) {
        return edukasiService.update(id, req)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        edukasiService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
