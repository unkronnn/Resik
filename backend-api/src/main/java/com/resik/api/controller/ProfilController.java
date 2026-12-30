package com.resik.api.controller;

import com.resik.api.dto.AuthDtos.AuthResponse;
import com.resik.api.dto.AuthDtos.GantiPasswordRequest;
import com.resik.api.entity.User;
import com.resik.api.repository.UserRepository;
import com.resik.api.security.Akses;
import com.resik.api.security.PembatasPercobaan;
import com.resik.api.dto.AuthDtos.GoogleRequest;
import com.resik.api.dto.AuthDtos.HapusAkunRequest;
import com.resik.api.service.AkunGoogle;
import com.resik.api.service.AkunService;
import com.resik.api.service.HapusAkunService;
import com.resik.api.service.AuthService;
import com.resik.api.service.BerkasService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/profil")
public class ProfilController {

    private final UserRepository userRepo;
    private final AkunService akunService;
    private final AuthService authService;
    private final BerkasService berkasService;
    private final PembatasPercobaan pembatas;
    private final AkunGoogle google;
    private final HapusAkunService hapusAkun;

    public ProfilController(UserRepository userRepo, AkunService akunService, AuthService authService,
                            BerkasService berkasService, PembatasPercobaan pembatas, AkunGoogle google, HapusAkunService hapusAkun) {
        this.google = google;
        this.hapusAkun = hapusAkun;
        this.userRepo = userRepo;
        this.akunService = akunService;
        this.authService = authService;
        this.berkasService = berkasService;
        this.pembatas = pembatas;
    }

    @GetMapping
    public User getProfil(Authentication auth) {
        return ambil(auth);
    }

    @PutMapping
    public User updateProfil(Authentication auth, @RequestBody Map<String, String> req) {
        User user = ambil(auth);
        if (req.containsKey("nama")) user.setNama(AkunService.validasiNama(req.get("nama")));
        if (req.containsKey("alamat")) user.setAlamat(AkunService.validasiAlamat(req.get("alamat")));
        if (req.containsKey("noTelp")) AkunService.pasangTelp(userRepo, user, req.get("noTelp"));
        if (req.containsKey("username")) AkunService.pasangUsername(userRepo, user, req.get("username"));
        if (req.get("fotoId") != null && !req.get("fotoId").isBlank()) {
            user.setFotoId(berkasService.pastikanMilik(UUID.fromString(req.get("fotoId")), user.getId()));
        }
        return userRepo.save(user);
    }

    /** Semua sesi lama dikeluarkan; token baru dikembalikan untuk perangkat ini. */
    @PutMapping("/password")
    public AuthResponse gantiPassword(Authentication auth, @RequestBody GantiPasswordRequest req) {
        String kunci = batasi(auth);
        User user = akunService.gantiPassword(Akses.userId(auth), req.passwordLama(), req.passwordBaru());
        pembatas.bersihkan(kunci);
        return authService.buatRespons(user);
    }

    @PostMapping("/google")
    public User hubungkanGoogle(Authentication auth, @RequestBody GoogleRequest req) {
        String kunci = batasi(auth);
        User user = authService.hubungkanGoogle(Akses.userId(auth), req.password(), google.periksa(req.idToken()));
        pembatas.bersihkan(kunci);
        return user;
    }

    @DeleteMapping("/google")
    public User putuskanGoogle(Authentication auth) {
        return authService.putuskanGoogle(Akses.userId(auth));
    }

    @PostMapping("/hapus")
    public Map<String, String> hapus(Authentication auth, @RequestBody HapusAkunRequest req) {
        batasi(auth);
        hapusAkun.hapus(Akses.userId(auth), req);
        return Map.of("status", "DIHAPUS");
    }

    /** Password yang ditebak lewat sesi curian dibatasi bersama, apa pun tindakannya. */
    private String batasi(Authentication auth) {
        String kunci = "ganti-password:" + Akses.userId(auth);
        pembatas.periksa(kunci, 5, Duration.ofMinutes(15));
        pembatas.catat(kunci);
        return kunci;
    }

    private User ambil(Authentication auth) {
        return userRepo.findById(Akses.userId(auth)).orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
    }
}
