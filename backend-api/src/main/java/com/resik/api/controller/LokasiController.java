package com.resik.api.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resik.api.entity.LokasiBankSampah;
import com.resik.api.security.Akses;
import com.resik.api.service.LokasiService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/lokasi")
public class LokasiController {

    private final LokasiService service;
    private final ObjectMapper mapper;

    public LokasiController(LokasiService service, ObjectMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    /** Daftar publik: tanpa rekening, pengelola, dan komisi. */
    @GetMapping
    public List<Map<String, Object>> getAll() {
        return service.aktif().stream().map(l -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", l.getId());
            m.put("nama", l.getNama());
            m.put("alamat", l.getAlamat());
            m.put("jamOperasional", l.getJamOperasional());
            m.put("telepon", l.getTelepon());
            m.put("latitude", l.getLatitude());
            m.put("longitude", l.getLongitude());
            m.put("isActive", l.getIsActive());
            return m;
        }).toList();
    }

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public List<LokasiBankSampah> getAllAdmin() {
        return service.semua();
    }

    @GetMapping("/performa")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public List<Map<String, Object>> performa(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sejak) {
        return service.performa(sejak);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public LokasiBankSampah create(@RequestBody LokasiBankSampah lokasi, Authentication auth) {
        return service.buat(lokasi, Akses.admin(auth));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<LokasiBankSampah> update(@PathVariable Long id, @RequestBody JsonNode body) {
        LokasiBankSampah req;
        try {
            req = mapper.treeToValue(body, LokasiBankSampah.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Format data lokasi tidak valid");
        }
        Set<String> dikirim = new HashSet<>();
        body.fieldNames().forEachRemaining(dikirim::add);
        return service.ubah(id, req, dikirim).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public LokasiBankSampah ubahStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return service.ubahStatus(id, body.get("status"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.hapus(id);
        return ResponseEntity.noContent().build();
    }
}
