package com.resik.api.controller;

import com.resik.api.repository.BerkasRepository;
import com.resik.api.repository.DompetTransaksiRepository;
import com.resik.api.security.Akses;
import com.resik.api.security.PembatasPercobaan;
import com.resik.api.service.BerkasService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/berkas")
public class BerkasController {

    private final BerkasService berkasService;
    private final BerkasRepository berkasRepo;
    private final PembatasPercobaan pembatas;
    private final DompetTransaksiRepository dompetRepo;

    public BerkasController(BerkasService berkasService, BerkasRepository berkasRepo, PembatasPercobaan pembatas, DompetTransaksiRepository dompetRepo) {
        this.dompetRepo = dompetRepo;
        this.berkasService = berkasService;
        this.berkasRepo = berkasRepo;
        this.pembatas = pembatas;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, UUID> unggah(@RequestParam("file") MultipartFile file, Authentication auth) throws IOException {
        String kunci = "unggah:" + Akses.userId(auth);
        pembatas.periksa(kunci, 30, Duration.ofHours(1));
        pembatas.catat(kunci);
        return Map.of("id", berkasService.simpan(Akses.userId(auth), file.getBytes()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> ambil(@PathVariable UUID id, Authentication auth) {
        return berkasRepo.findById(id)
                // Bukti transfer memuat data bank, jadi hanya untuk pemiliknya dan admin.
                .filter(b -> Akses.admin(auth) || b.getPemilikId().equals(Akses.userId(auth)) || !dompetRepo.existsByBuktiId(id))
                .map(b -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(b.getTipeKonten()))
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePrivate())
                        .body(b.getData()))
                .orElse(ResponseEntity.notFound().build());
    }
}
