package com.resik.api.controller;

import com.resik.api.entity.User;
import com.resik.api.repository.UserRepository;
import com.resik.api.repository.TransaksiRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserRepository userRepo;
    private final TransaksiRepository transaksiRepo;

    public UserController(UserRepository userRepo, TransaksiRepository transaksiRepo) {
        this.userRepo = userRepo;
        this.transaksiRepo = transaksiRepo;
    }

    @GetMapping("/me")
    public ResponseEntity<?> getMe(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        User user = userRepo.findById(userId).orElseThrow();
        Map<String, Object> response = new HashMap<>();
        response.put("id", user.getId());
        response.put("nama", user.getNama());
        response.put("email", user.getEmail());
        response.put("role", user.getRole());
        response.put("saldoDompet", user.getSaldoDompet());
        response.put("poinReward", user.getPoinReward());
        response.put("alamat", user.getAlamat());
        response.put("noTelp", user.getNoTelp());
        response.put("fotoId", user.getFotoId());
        response.put("wajibGantiPassword", user.isWajibGantiPassword());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/transaksi")
    public List<?> getMyTransaksi(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return transaksiRepo.findByPenjemputanUserId(userId);
    }

    /** Untuk staf. Data sensitif lengkap hanya tersedia bagi admin. */
    @GetMapping("/all")
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN', 'PETUGAS')")
    public List<?> getAllUsers(Authentication auth) {
        List<User> users = userRepo.findAll(org.springframework.data.domain.Sort.by("id"));
        if (com.resik.api.security.Akses.admin(auth)) return users;
        return users.stream().filter(User::isAktif).map(u -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("nama", u.getNama());
            m.put("role", u.getRole());
            m.put("noTelp", u.getNoTelp());
            m.put("alamat", u.getAlamat());
            return m;
        }).toList();
    }
}
