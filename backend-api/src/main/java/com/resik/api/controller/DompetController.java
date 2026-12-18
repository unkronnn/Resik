package com.resik.api.controller;

import com.resik.api.service.DompetService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/dompet")
public class DompetController {

    private final DompetService dompetService;

    public DompetController(DompetService dompetService) {
        this.dompetService = dompetService;
    }

    @GetMapping("/saldo")
    public ResponseEntity<Map<String, Object>> getSaldo(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(dompetService.getSaldo(userId));
    }

    @GetMapping("/riwayat")
    public List<Map<String, Object>> getRiwayat(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return dompetService.getRiwayat(userId);
    }

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public List<Map<String, Object>> getAllSaldo() {
        return dompetService.getAllSaldo();
    }

    @PutMapping("/topup/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public ResponseEntity<Map<String, Object>> topup(@PathVariable Long userId, @RequestBody Map<String, Object> req) {
        if (req == null) {
            throw new IllegalArgumentException("Payload top-up wajib diisi");
        }
        BigDecimal jumlah = toBigDecimal(req.get("jumlah"));
        String deskripsi = req.get("deskripsi") != null ? req.get("deskripsi").toString() : null;
        return ResponseEntity.ok(dompetService.topup(userId, jumlah, deskripsi));
    }

    @PutMapping("/tarik")
    public ResponseEntity<Map<String, Object>> tarik(Authentication auth, @RequestBody Map<String, Object> req) {
        if (req == null) {
            throw new IllegalArgumentException("Payload penarikan saldo wajib diisi");
        }
        Long userId = (Long) auth.getPrincipal();
        BigDecimal jumlah = toBigDecimal(req.get("jumlah"));
        String rekening = req.get("rekening") != null ? req.get("rekening").toString() : null;
        return ResponseEntity.ok(dompetService.tarik(userId, jumlah, rekening));
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) return null;
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        String raw = val.toString().trim();
        if (raw.isEmpty()) return null;
        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Format nominal tidak valid. Gunakan angka yang benar.");
        }
    }
}
