package com.resik.api.controller;

import com.resik.api.dto.AuthDtos.*;
import com.resik.api.security.PembatasPercobaan;
import com.resik.api.service.AkunGoogle;
import com.resik.api.service.AkunService;
import com.resik.api.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Duration JENDELA = Duration.ofMinutes(15);
    private static final int GAGAL_PER_AKUN = 5;
    private static final int GAGAL_PER_IP = 50;
    private static final int DAFTAR_PER_IP = 20;

    private final AuthService authService;
    private final AkunService akunService;
    private final PembatasPercobaan pembatas;
    private final AkunGoogle google;

    public AuthController(AuthService authService, AkunService akunService, PembatasPercobaan pembatas, AkunGoogle google) {
        this.google = google;
        this.authService = authService;
        this.akunService = akunService;
        this.pembatas = pembatas;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest req, HttpServletRequest http) {
        String kunci = "daftar:" + http.getRemoteAddr();
        pembatas.periksa(kunci, DAFTAR_PER_IP, JENDELA);
        AuthResponse hasil = authService.register(req);
        pembatas.catat(kunci);
        return ResponseEntity.ok(hasil);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest req, HttpServletRequest http) {
        String ip = http.getRemoteAddr();
        String kunciIp = "login-ip:" + ip;
        String email = AkunService.rapikanPengenal(req.email());
        String kunciAkun = "login:" + ip + ":" + email.substring(0, Math.min(email.length(), 255));
        pembatas.periksa(kunciIp, GAGAL_PER_IP, JENDELA);
        pembatas.periksa(kunciAkun, GAGAL_PER_AKUN, JENDELA);
        try {
            AuthResponse hasil = authService.login(req);
            pembatas.bersihkan(kunciAkun);
            return ResponseEntity.ok(hasil);
        } catch (BadCredentialsException ex) {
            pembatas.catat(kunciIp);
            pembatas.catat(kunciAkun);
            throw ex;
        }
    }

    /** Nonce sekali pakai yang harus ikut ditandatangani Google. */
    @GetMapping("/google/nonce")
    public Map<String, String> nonceGoogle(HttpServletRequest http) {
        String kunci = "nonce:" + http.getRemoteAddr();
        pembatas.periksa(kunci, 60, JENDELA);
        pembatas.catat(kunci);
        return Map.of("nonce", google.buatNonce());
    }

    @PostMapping("/google")
    public AuthResponse google(@RequestBody GoogleRequest req, HttpServletRequest http) {
        String kunci = "google:" + http.getRemoteAddr();
        pembatas.periksa(kunci, GAGAL_PER_IP, JENDELA);
        pembatas.catat(kunci);
        return authService.masukGoogle(google.periksa(req.idToken()));
    }

    /** Permintaan masuk ke daftar user di aplikasi admin; admin lalu memberikan password sementara. */
    @PostMapping("/lupa-password")
    public Map<String, String> lupaPassword(@RequestBody LupaPasswordRequest req, HttpServletRequest http) {
        String kunci = "lupa:" + http.getRemoteAddr();
        pembatas.periksa(kunci, 5, JENDELA);
        pembatas.catat(kunci);
        akunService.mintaReset(req.email());
        return Map.of("status", "DITERIMA",
                "pesan", "Jika akunnya terdaftar, permintaan Anda sudah diteruskan ke admin Resik.");
    }
}
