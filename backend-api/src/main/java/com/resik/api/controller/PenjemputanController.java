package com.resik.api.controller;

import com.resik.api.dto.PenjemputanDtos;
import com.resik.api.entity.Penjemputan;
import com.resik.api.entity.Transaksi;
import com.resik.api.service.PenjemputanService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/penjemputan")
public class PenjemputanController {

    private final PenjemputanService penjemputanService;

    public PenjemputanController(PenjemputanService penjemputanService) {
        this.penjemputanService = penjemputanService;
    }

    @PostMapping
    public ResponseEntity<Penjemputan> create(@RequestBody PenjemputanDtos.CreateRequest req, Authentication auth) {
        Long userId = (auth != null && auth.getPrincipal() instanceof Long) ? (Long) auth.getPrincipal() : 1L;
        return ResponseEntity.ok(penjemputanService.createPenjemputan(userId, req));
    }

    @GetMapping("/qr/{qrCode}")
    public ResponseEntity<Penjemputan> getByQr(@PathVariable String qrCode) {
        return penjemputanService.getByQrCode(qrCode)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public ResponseEntity<Penjemputan> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        if (body == null || body.get("status") == null || body.get("status").isBlank()) {
            throw new IllegalArgumentException("Status penjemputan wajib diisi");
        }
        String raw = body.get("status").trim().toUpperCase();
        return ResponseEntity.ok(penjemputanService.updateStatus(id, parseStatus(raw)));
    }

    @PostMapping("/{id}/void")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public ResponseEntity<Penjemputan> voidTransaksi(@PathVariable Long id, Authentication auth) {
        String actor = auth != null && auth.getCredentials() != null ? auth.getCredentials().toString() : "Admin";
        return ResponseEntity.ok(penjemputanService.batalkanTransaksi(id, actor));
    }

    @GetMapping("/my")
    public List<Penjemputan> getMy(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return penjemputanService.getByUser(userId);
    }

    @GetMapping
    public List<Penjemputan> getAll(@RequestParam(required = false) String q) {
        return (q != null && !q.isBlank()) ? penjemputanService.search(q) : penjemputanService.getAll();
    }

    @GetMapping("/search")
    public List<Penjemputan> search(@RequestParam String q) {
        return penjemputanService.search(q);
    }

    @GetMapping("/status/{status}")
    public List<Penjemputan> getByStatus(@PathVariable String status) {
        return penjemputanService.getByStatus(parseStatus(status));
    }

    private Penjemputan.PenjemputanStatus parseStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Status penjemputan wajib diisi");
        }
        try {
            return Penjemputan.PenjemputanStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Status penjemputan tidak valid: " + raw);
        }
    }

    @PutMapping("/{id}/assign/{petugasId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public ResponseEntity<Penjemputan> assignPetugas(@PathVariable Long id, @PathVariable Long petugasId) {
        return ResponseEntity.ok(penjemputanService.assignPetugas(id, petugasId));
    }

    @PostMapping("/timbang")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public ResponseEntity<Transaksi> timbang(@RequestBody PenjemputanDtos.TimbangRequest req) {
        return ResponseEntity.ok(penjemputanService.timbangSampah(req));
    }
}
