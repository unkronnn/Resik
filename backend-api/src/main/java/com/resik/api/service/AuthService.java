package com.resik.api.service;

import com.resik.api.dto.AuthDtos.*;
import com.resik.api.entity.Masyarakat;
import com.resik.api.entity.User;
import com.resik.api.repository.UserRepository;
import com.resik.api.security.JwtUtil;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    /** BCrypt dari string acak: menyamakan waktu respons saat email tidak terdaftar. */
    private static final String HASH_PENGALIH = "$2a$10$MKuCTx317pEUfCr1Kh1Lp.5D2NL018BER9QoqXk7DiCzhIQgg7dP.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (req == null) throw new IllegalArgumentException("Data registrasi wajib diisi");
        String nama = AkunService.validasiNama(req.nama());
        String email = AkunService.validasiEmail(req.email());
        String password = AkunService.validasiPassword(req.password());
        String telp = AkunService.validasiTelp(req.noTelp());
        String alamat = AkunService.validasiAlamat(req.alamat());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalStateException("Email sudah terdaftar");
        }
        User user = new Masyarakat();
        user.setNama(nama);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setAlamat(alamat);
        AkunService.pasangTelp(userRepository, user, telp);
        AkunService.pasangUsername(userRepository, user, req.username());
        return buatRespons(userRepository.save(user));
    }

    /** Masuk dengan akun Google yang sudah diverifikasi [AkunGoogle], atau membuat akun warga baru. */
    @Transactional
    public AuthResponse masukGoogle(AkunGoogle.Identitas g) {
        User user = userRepository.findByGoogleSub(g.sub()).orElse(null);
        if (user == null) {
            // Email di akun lama belum tentu milik pembuatnya, jadi tidak pernah disambungkan otomatis.
            if (userRepository.existsByEmailIgnoreCase(g.email())) {
                throw new IllegalStateException("Email ini sudah punya akun. Masuk dengan password, lalu hubungkan Google dari Profil.");
            }
            user = new Masyarakat();
            user.setNama(AkunService.validasiNama(g.nama()));
            user.setEmail(AkunService.validasiEmail(g.email()));
            user.setGoogleSub(g.sub());
            user.setTanpaPassword(true);
            user.setPassword(passwordEncoder.encode(java.util.UUID.randomUUID().toString()));
            user = userRepository.save(user);
        }
        if (!user.isAktif()) throw new BadCredentialsException("Akun dinonaktifkan. Hubungi admin Resik.");
        return buatRespons(user);
    }

    /** Menghubungkan Google perlu password supaya sesi yang tertinggal di HP orang lain tidak bisa dipakai mengambil alih akun. */
    @Transactional
    public User hubungkanGoogle(Long userId, String password, AkunGoogle.Identitas g) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
        if (password == null || !passwordEncoder.matches(password, user.getPassword())) throw new IllegalArgumentException("Password tidak sesuai");
        if (userRepository.findByGoogleSub(g.sub()).filter(x -> !x.getId().equals(userId)).isPresent()) {
            throw new IllegalStateException("Akun Google ini sudah terhubung ke akun Resik lain");
        }
        user.setGoogleSub(g.sub());
        return userRepository.save(user);
    }

    @Transactional
    public User putuskanGoogle(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User tidak ditemukan"));
        if (user.isTanpaPassword()) throw new IllegalStateException("Buat password dulu supaya Anda tetap bisa masuk");
        user.setGoogleSub(null);
        return userRepository.save(user);
    }

    public AuthResponse login(LoginRequest req) {
        if (req == null) throw new IllegalArgumentException("Data login wajib diisi");
        if (req.email() == null || req.email().isBlank()) throw new IllegalArgumentException("Email, nomor WA, atau username wajib diisi");
        if (req.password() == null || req.password().isBlank()) throw new IllegalArgumentException("Password wajib diisi");
        User user = AkunService.cari(userRepository, req.email()).orElse(null);
        boolean cocok = passwordEncoder.matches(req.password(), user != null ? user.getPassword() : HASH_PENGALIH);
        if (user == null || !cocok) throw new BadCredentialsException("Akun atau password salah");
        if (!user.isAktif()) throw new BadCredentialsException("Akun dinonaktifkan. Hubungi admin Resik.");
        return buatRespons(user);
    }

    public AuthResponse buatRespons(User user) {
        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole(), user.getVersiToken());
        return new AuthResponse(token, user.getId(), user.getNama(), user.getEmail(), user.getRole(), user.isWajibGantiPassword());
    }
}
