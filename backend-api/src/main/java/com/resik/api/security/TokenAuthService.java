package com.resik.api.security;

import com.resik.api.entity.User;
import com.resik.api.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

/** Satu pintu verifikasi token untuk REST dan WebSocket: peran dan status akun selalu dibaca dari database. */
@Service
public class TokenAuthService {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepo;

    public TokenAuthService(JwtUtil jwtUtil, UserRepository userRepo) {
        this.jwtUtil = jwtUtil;
        this.userRepo = userRepo;
    }

    public Optional<User> autentikasi(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) return Optional.empty();
        return jwtUtil.verifikasi(authorizationHeader.substring(7).trim())
                .flatMap(info -> userRepo.findById(info.userId())
                        .filter(User::isAktif)
                        .filter(u -> u.getVersiToken() == info.versi()));
    }
}
