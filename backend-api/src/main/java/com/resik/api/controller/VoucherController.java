package com.resik.api.controller;

import com.resik.api.entity.PenukaranVoucher;
import com.resik.api.entity.Voucher;
import com.resik.api.security.Akses;
import com.resik.api.service.VoucherService;
import com.resik.api.service.VoucherService.VoucherRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/voucher")
public class VoucherController {

    private final VoucherService service;

    public VoucherController(VoucherService service) {
        this.service = service;
    }

    @GetMapping
    public List<Voucher> katalog() {
        return service.katalog();
    }

    @GetMapping("/semua")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Voucher> semua() {
        return service.semua();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Voucher buat(@RequestBody VoucherRequest req) {
        return service.simpan(null, req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Voucher ubah(@PathVariable Long id, @RequestBody VoucherRequest req) {
        return service.simpan(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> hapus(@PathVariable Long id) {
        service.hapus(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/tukar")
    @PreAuthorize("hasRole('MASYARAKAT')")
    public PenukaranVoucher tukar(@PathVariable Long id, Authentication auth) {
        return service.tukar(id, Akses.userId(auth));
    }

    @GetMapping("/penukaran/saya")
    public List<PenukaranVoucher> milikSaya(Authentication auth) {
        return service.milik(Akses.userId(auth));
    }

    @GetMapping("/penukaran")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public List<PenukaranVoucher> semuaPenukaran() {
        return service.semuaPenukaran();
    }

    @PutMapping("/penukaran/{id}/pakai")
    @PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public PenukaranVoucher pakai(@PathVariable Long id) {
        return service.tandaiDipakai(id);
    }
}
