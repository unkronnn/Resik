package com.resik.api.controller;

import com.resik.api.entity.Transaksi;
import com.resik.api.service.LaporanService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/laporan")
public class LaporanController {

    private final LaporanService laporanService;

    public LaporanController(LaporanService laporanService) {
        this.laporanService = laporanService;
    }

    @GetMapping("/lingkungan")
    public Map<String, Object> getLaporanLingkungan(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return laporanService.getLaporanLingkungan(startDate, endDate);
    }

    @GetMapping("/ringkasan")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public Map<String, Object> getRingkasanPeriode(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return laporanService.getRingkasanPeriode(startDate, endDate);
    }

    @GetMapping("/transaksi")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public List<Transaksi> getAllTransaksi(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return laporanService.getByPeriode(startDate, endDate);
    }
}
