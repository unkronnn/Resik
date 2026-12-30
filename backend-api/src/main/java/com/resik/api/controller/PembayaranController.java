package com.resik.api.controller;

import com.resik.api.service.PembayaranService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Alamat yang didaftarkan di Midtrans: https://DOMAIN/api/pembayaran/midtrans */
@RestController
@RequestMapping("/api/pembayaran")
public class PembayaranController {

    private final PembayaranService pembayaran;

    public PembayaranController(PembayaranService pembayaran) {
        this.pembayaran = pembayaran;
    }

    @PostMapping("/midtrans")
    public Map<String, String> midtrans(@RequestBody Map<String, Object> isi) {
        pembayaran.terimaNotifikasi(isi);
        return Map.of("status", "OK");
    }
}
