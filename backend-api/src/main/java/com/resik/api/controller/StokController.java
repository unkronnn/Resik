package com.resik.api.controller;

import com.resik.api.entity.PenjualanStok;
import com.resik.api.service.StokService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stok")
@PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
public class StokController {

    private final StokService service;

    public StokController(StokService service) {
        this.service = service;
    }

    @GetMapping
    public List<Map<String, Object>> ringkasan() {
        return service.ringkasan();
    }

    @GetMapping("/penjualan")
    public List<PenjualanStok> riwayat() {
        return service.riwayat();
    }

    @PostMapping("/jual")
    @PreAuthorize("hasRole('ADMIN')")
    public PenjualanStok jual(@RequestBody StokService.JualRequest req) {
        return service.jual(req);
    }
}
