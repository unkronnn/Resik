package com.resik.api.controller;

import com.resik.api.entity.Notifikasi;
import com.resik.api.repository.NotifikasiRepository;
import com.resik.api.security.Akses;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifikasi")
public class NotifikasiController {

    private final NotifikasiRepository notifRepo;

    public NotifikasiController(NotifikasiRepository notifRepo) {
        this.notifRepo = notifRepo;
    }

    @GetMapping
    public List<Notifikasi> getMy(Authentication auth) {
        return notifRepo.findByUserIdOrderByCreatedAtDesc(Akses.userId(auth));
    }

    @GetMapping("/belum-dibaca")
    public Map<String, Long> belumDibaca(Authentication auth) {
        return Map.of("jumlah", notifRepo.countByUserIdAndStatus(Akses.userId(auth), Notifikasi.NotifikasiStatus.TERKIRIM));
    }

    @PutMapping("/{id}/read")
    @Transactional
    public Notifikasi markAsRead(@PathVariable Long id, Authentication auth) {
        // Milik orang lain dijawab sama dengan tidak ada, supaya id tidak bisa ditebak-tebak.
        Notifikasi n = notifRepo.findById(id).filter(x -> x.getUser().getId().equals(Akses.userId(auth)))
                .orElseThrow(() -> new IllegalArgumentException("Notifikasi tidak ditemukan"));
        n.setStatus(Notifikasi.NotifikasiStatus.DIBACA);
        return notifRepo.save(n);
    }

    @PutMapping("/baca-semua")
    @Transactional
    public Map<String, Integer> bacaSemua(Authentication auth) {
        return Map.of("diperbarui", notifRepo.tandaiSemua(Akses.userId(auth), Notifikasi.NotifikasiStatus.DIBACA));
    }
}
