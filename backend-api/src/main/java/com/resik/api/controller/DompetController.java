package com.resik.api.controller;

import com.resik.api.security.Akses;
import com.resik.api.security.PembatasPercobaan;
import com.resik.api.service.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;

@RestController
@RequestMapping("/api/dompet")
public class DompetController {

    private final DompetService dompetService;

    private final PembayaranService pembayaran;
    private final KasPetugasService kas;
    private final BerkasService berkas;
    private final PembatasPercobaan pembatas;

    public DompetController(DompetService dompetService, PembayaranService pembayaran, KasPetugasService kas, BerkasService berkas, PembatasPercobaan pembatas) {
        this.pembayaran = pembayaran;
        this.kas = kas;
        this.berkas = berkas;
        this.pembatas = pembatas;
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

    @GetMapping("/mutasi")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public List<Map<String, Object>> getMutasi() {
        return dompetService.getMutasi();
    }

    @GetMapping("/pencairan")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> getPencairan() {
        return dompetService.getPencairan();
    }

    @PutMapping("/pencairan/{id}/bayar")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> bayarPencairan(@PathVariable Long id) {
        return dompetService.prosesPencairan(id, true);
    }

    @PutMapping("/pencairan/{id}/tolak")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> tolakPencairan(@PathVariable Long id) {
        return dompetService.prosesPencairan(id, false);
    }

    @PostMapping("/deposit")
    @PreAuthorize("hasRole('MASYARAKAT')")
    public Map<String, Object> ajukanDeposit(Authentication auth, @RequestBody Map<String, Object> req) {
        Long userId = Akses.userId(auth);
        BigDecimal jumlah = toBigDecimal(req.get("jumlah"));
        String metode = Objects.toString(req.get("metode"), null);
        String kunci = "deposit:" + userId;
        pembatas.periksa(kunci, 30, Duration.ofHours(1));
        pembatas.catat(kunci);
        return "ONLINE".equals(metode) ? pembayaran.buat(userId, jumlah) : dompetService.ajukanDeposit(userId, jumlah, metode);
    }

    @PutMapping("/deposit/{id}/bukti")
    @PreAuthorize("hasRole('MASYARAKAT')")
    public Map<String, Object> kirimBukti(Authentication auth, @PathVariable Long id, @RequestBody Map<String, String> req) {
        if (req.get("berkasId") == null) throw new IllegalArgumentException("Pilih foto bukti transfernya");
        return dompetService.pasangBukti(id, Akses.userId(auth), berkas.pastikanMilik(UUID.fromString(req.get("berkasId")), Akses.userId(auth)));
    }

    @PostMapping("/deposit/{id}/periksa")
    @PreAuthorize("hasRole('MASYARAKAT')")
    public Map<String, Object> periksaOnline(Authentication auth, @PathVariable Long id) {
        String kunci = "periksa-bayar:" + Akses.userId(auth);
        pembatas.periksa(kunci, 60, Duration.ofMinutes(15));
        pembatas.catat(kunci);
        return pembayaran.periksa(id, Akses.userId(auth));
    }

    /** Petugas mencatat uang tunai yang diterimanya saat menjemput. */
    @PostMapping("/tunai")
    @PreAuthorize("hasRole('PETUGAS')")
    public Map<String, Object> terimaTunai(Authentication auth, @RequestBody Map<String, Object> req) {
        BigDecimal jemput = toBigDecimal(req.get("penjemputanId"));
        return kas.terimaTunai(Akses.userId(auth), jemput == null ? null : jemput.longValue(), toBigDecimal(req.get("jumlah")), Objects.toString(req.get("kunci"), null));
    }

    @GetMapping("/kas/saya")
    @PreAuthorize("hasRole('PETUGAS')")
    public Map<String, Object> kasSaya(Authentication auth) {
        return kas.milik(Akses.userId(auth));
    }

    @GetMapping("/kas")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> kasPetugas() {
        return kas.semua();
    }

    @PutMapping("/kas/{petugasId}/setor")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> setorKas(@PathVariable Long petugasId, @RequestBody Map<String, Object> req) {
        return kas.setor(petugasId, toBigDecimal(req.get("jumlah")));
    }

    @GetMapping("/deposit")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> getDeposit() {
        return dompetService.getDeposit();
    }

    @PutMapping("/deposit/{id}/batal")
    @PreAuthorize("hasRole('MASYARAKAT')")
    public Map<String, Object> batalkanDeposit(Authentication auth, @PathVariable Long id) {
        return dompetService.batalkanDeposit(id, (Long) auth.getPrincipal());
    }

    @PutMapping("/deposit/{id}/terima")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> terimaDeposit(@PathVariable Long id) {
        return dompetService.prosesDeposit(id, true);
    }

    @PutMapping("/deposit/{id}/tolak")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> tolakDeposit(@PathVariable Long id) {
        return dompetService.prosesDeposit(id, false);
    }

    @GetMapping("/rekening")
    public Map<String, Object> getRekening() {
        return Map.of("rekening", Objects.toString(dompetService.getRekening(), ""));
    }

    @PutMapping("/rekening")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> setRekening(@RequestBody Map<String, Object> req) {
        dompetService.setRekening(Objects.toString(req.get("rekening"), null));
        return getRekening();
    }

    @PutMapping("/topup/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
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
