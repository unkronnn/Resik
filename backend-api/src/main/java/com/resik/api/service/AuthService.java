package com.resik.api.service;

import com.resik.api.dto.AuthDtos.*;
import com.resik.api.entity.*;
import com.resik.api.repository.*;
import com.resik.api.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

@Service
public class AuthService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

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
        if (req == null) {
            throw new IllegalArgumentException("Data registrasi wajib diisi");
        }
        if (req.nama() == null || req.nama().isBlank()) {
            throw new IllegalArgumentException("Nama wajib diisi");
        }
        if (req.email() == null || req.email().isBlank()) {
            throw new IllegalArgumentException("Email wajib diisi");
        }
        String email = req.email().trim();
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException("Format email tidak valid");
        }
        if (req.password() == null || req.password().isBlank()) {
            throw new IllegalArgumentException("Password wajib diisi");
        }
        if (req.password().length() < 6) {
            throw new IllegalArgumentException("Password minimal 6 karakter");
        }
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email sudah terdaftar");
        }

        User user;
        String role = req.role() != null && !req.role().isBlank() ? req.role().trim().toUpperCase() : "MASYARAKAT";

        switch (role) {
            case "PETUGAS", "BANK_SAMPAH" -> user = new Petugas();
            case "ADMIN" -> user = new Admin();
            default -> user = new Masyarakat();
        }

        user.setNama(req.nama().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setAlamat(req.alamat());
        user.setNoTelp(req.noTelp());

        user = userRepository.save(user);

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthResponse(token, user.getId(), user.getNama(), user.getEmail(), user.getRole());
    }

    public AuthResponse login(LoginRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("Data login wajib diisi");
        }
        if (req.email() == null || req.email().isBlank()) {
            throw new IllegalArgumentException("Email wajib diisi");
        }
        if (req.password() == null || req.password().isBlank()) {
            throw new IllegalArgumentException("Password wajib diisi");
        }
        String email = req.email().trim();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Email tidak ditemukan"));

        if (!passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new RuntimeException("Password salah");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthResponse(token, user.getId(), user.getNama(), user.getEmail(), user.getRole());
    }
}
