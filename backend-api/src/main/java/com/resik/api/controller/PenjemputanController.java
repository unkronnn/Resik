package com.resik.api.controller;

import com.resik.api.dto.PenjemputanDtos;
import com.resik.api.entity.Penjemputan;
import com.resik.api.entity.Transaksi;
import com.resik.api.security.Akses;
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
    private final com.resik.api.service.BerkasService berkasService;

    public PenjemputanController(PenjemputanService penjemputanService, com.resik.api.service.BerkasService berkasService) {
        this.berkasService = berkasService;
        this.penjemputanService = penjemputanService;
    }

    @PostMapping
    public ResponseEntity<Penjemputan> create(@RequestBody PenjemputanDtos.CreateRequest req, Authentication auth) {
        Long pelaku = Akses.userId(auth);
        berkasService.pastikanMilik(req.fotoId(), pelaku);
        Long pemilik = Akses.staf(auth) && req.userId() != null ? req.userId() : pelaku;
        return ResponseEntity.ok(penjemputanService.createPenjemputan(pemilik, req));
    }

    @GetMapping("/qr/{qrCode}")
    public ResponseEntity<Penjemputan> getByQr(@PathVariable String qrCode, Authentication auth) {
        return penjemputanService.getByQrCode(qrCode)
                .filter(p -> Akses.staf(auth) || Akses.userId(auth).equals(p.getUser().getId()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public ResponseEntity<Penjemputan> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body, Authentication auth) {
        if (body == null || body.get("status") == null || body.get("status").isBlank()) {
            throw new IllegalArgumentException("Status penjemputan wajib diisi");
        }
        String raw = body.get("status").trim().toUpperCase();
        Penjemputan.PenjemputanStatus status = parseStatus(raw);
        // Pembatalan bisa menarik kembali saldo warga, jadi aturannya sama dengan endpoint void.
        if (status == Penjemputan.PenjemputanStatus.DIBATALKAN && !Akses.admin(auth)) {
            throw new org.springframework.security.access.AccessDeniedException("Pembatalan khusus admin");
        }
        if (Akses.punyaPeran(auth, "PETUGAS")) penjemputanService.ambilTugas(id, Akses.userId(auth));
        return ResponseEntity.ok(penjemputanService.updateStatus(id, status));
    }

    @PostMapping("/{id}/void")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Penjemputan> voidTransaksi(@PathVariable Long id, Authentication auth) {
        String actor = auth != null && auth.getCredentials() != null ? auth.getCredentials().toString() : "Admin";
        return ResponseEntity.ok(penjemputanService.batalkanTransaksi(id, actor));
    }

    @PostMapping("/{id}/batal")
    public Penjemputan batalkanMilikSendiri(@PathVariable Long id, Authentication auth) {
        return penjemputanService.batalkanOlehPemilik(id, Akses.userId(auth));
    }

    @GetMapping("/my")
    public List<Penjemputan> getMy(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return penjemputanService.getByUser(userId);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public List<Penjemputan> getAll(@RequestParam(required = false) String q) {
        return (q != null && !q.isBlank()) ? penjemputanService.search(q) : penjemputanService.getAll();
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public List<Penjemputan> search(@RequestParam String q) {
        return penjemputanService.search(q);
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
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
    public ResponseEntity<Transaksi> timbang(@RequestBody PenjemputanDtos.TimbangRequest req, Authentication auth) {
        berkasService.pastikanMilik(req.fotoBuktiId(), Akses.userId(auth));
        if (Akses.punyaPeran(auth, "PETUGAS") && req.penjemputanId() != null) penjemputanService.ambilTugas(req.penjemputanId(), Akses.userId(auth));
        return ResponseEntity.ok(penjemputanService.timbangSampah(req));
    }
}
