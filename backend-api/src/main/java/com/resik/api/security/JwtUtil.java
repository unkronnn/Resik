package com.resik.api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;
import java.util.Set;

@Component
public class JwtUtil {

    /** Rahasia yang pernah tertulis di repositori publik, sehingga siapa pun bisa memalsukan token dengannya. */
    private static final Set<String> RAHASIA_BOCOR = Set.of(
            "resik-secret-key-please-change-in-production-at-least-256-bits-long!!",
            "resik-production-jwt-secret-key-256bits-very-long-secure!!"
    );

    private final SecretKey key;
    private final long expiration;

    public JwtUtil(@Value("${jwt.secret:}") String secret, @Value("${jwt.expiration:86400000}") long expiration) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET wajib diisi minimal 32 karakter acak (contoh: openssl rand -base64 48)");
        }
        if (RAHASIA_BOCOR.contains(secret)) {
            throw new IllegalStateException("JWT_SECRET memakai nilai contoh yang ada di repositori publik. Ganti dengan nilai acak baru.");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiration = expiration;
    }

    public record TokenInfo(Long userId, int versi) { }

    public String generateToken(Long userId, String email, String role) {
        return generateToken(userId, email, role, 0);
    }

    public String generateToken(Long userId, String email, String role, int versiToken) {
        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("role", role)
                .claim("ver", versiToken)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key)
                .compact();
    }

    /** Kosong bila token rusak, palsu, atau kedaluwarsa. */
    public Optional<TokenInfo> verifikasi(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        try {
            Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            Long userId = c.get("userId", Long.class);
            Integer versi = c.get("ver", Integer.class);
            return userId == null ? Optional.empty() : Optional.of(new TokenInfo(userId, versi != null ? versi : 0));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
