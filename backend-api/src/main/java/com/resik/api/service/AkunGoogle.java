package com.resik.api.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwsHeader;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Jwk;
import io.jsonwebtoken.security.Jwks;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.Key;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/** Memeriksa ID token dari tombol "Masuk dengan Google": tanda tangan, tujuan, masa berlaku, dan nonce sekali pakai. */
@Component
public class AkunGoogle {

    public record Identitas(String sub, String email, String nama) { }

    private static final Set<String> PENERBIT = Set.of("accounts.google.com", "https://accounts.google.com");
    private static final long UMUR_KUNCI = Duration.ofHours(1).toMillis();
    private static final long UMUR_NONCE = Duration.ofMinutes(10).toMillis();
    private static final int NONCE_MAKS = 20_000;

    private final String clientId;
    private final URI alamatKunci;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Map<String, Long> nonce = new ConcurrentHashMap<>();
    private volatile Map<String, Key> kunci = Map.of();
    private volatile long diambil = 0;

    public AkunGoogle(@Value("${resik.google.client-id:}") String clientId,
                      @Value("${resik.google.alamat-kunci:https://www.googleapis.com/oauth2/v3/certs}") String alamatKunci) {
        this.clientId = clientId.trim();
        this.alamatKunci = URI.create(alamatKunci);
    }

    public String clientId() { return clientId; }

    public boolean aktif() { return !clientId.isEmpty(); }

    public String buatNonce() {
        long kini = System.currentTimeMillis();
        nonce.values().removeIf(habis -> habis < kini);
        if (nonce.size() >= NONCE_MAKS) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Server sedang sibuk. Coba lagi sebentar.");
        String n = UUID.randomUUID().toString();
        nonce.put(n, kini + UMUR_NONCE);
        return n;
    }

    public Identitas periksa(String idToken) {
        if (!aktif()) throw new IllegalStateException("Login Google belum diaktifkan");
        if (idToken == null || idToken.isBlank()) throw new IllegalArgumentException("Token Google wajib diisi");
        Claims c;
        try {
            c = Jwts.parser().keyLocator(h -> cariKunci(((JwsHeader) h).getKeyId())).requireAudience(clientId)
                    .clockSkewSeconds(30).build().parseSignedClaims(idToken).getPayload();
        } catch (JwtException | IllegalArgumentException | ClassCastException e) {
            throw new BadCredentialsException("Login Google gagal diperiksa. Coba lagi.");
        }
        Long habis = c.get("nonce") instanceof String n ? nonce.remove(n) : null;
        boolean emailSah = Boolean.TRUE.equals(c.get("email_verified")) || "true".equals(c.get("email_verified"));
        if (!PENERBIT.contains(String.valueOf(c.getIssuer())) || c.getExpiration() == null || c.getSubject() == null
                || habis == null || habis < System.currentTimeMillis()) {
            throw new BadCredentialsException("Login Google gagal diperiksa. Coba lagi.");
        }
        String email = c.get("email") instanceof String s ? s : "";
        if (!emailSah || email.isBlank()) throw new BadCredentialsException("Email akun Google ini belum terverifikasi");
        String nama = c.get("name") instanceof String s && !s.isBlank() ? s.trim() : email.substring(0, email.indexOf('@'));
        return new Identitas(c.getSubject(), email, nama.length() > 100 ? nama.substring(0, 100) : nama);
    }

    private Key cariKunci(String kid) {
        if (kid == null) return null;
        long umur = System.currentTimeMillis() - diambil;
        // Kunci tak dikenal memicu pengambilan ulang, paling sering semenit sekali.
        if (umur > UMUR_KUNCI || (!kunci.containsKey(kid) && umur > 60_000)) ambilKunci();
        return kunci.get(kid);
    }

    private synchronized void ambilKunci() {
        if (System.currentTimeMillis() - diambil < 60_000) return;
        try {
            HttpResponse<String> r = http.send(HttpRequest.newBuilder(alamatKunci).timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) throw new java.io.IOException("HTTP " + r.statusCode());
            kunci = Jwks.setParser().build().parse(r.body()).getKeys().stream().collect(Collectors.toMap(Jwk::getId, k -> (Key) k.toKey()));
            diambil = System.currentTimeMillis();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Google sedang tidak bisa dihubungi. Coba lagi.");
        } catch (java.io.IOException | RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger(AkunGoogle.class).warn("Kunci Google gagal diambil: {}", e.toString());
            if (kunci.isEmpty()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Google sedang tidak bisa dihubungi. Coba lagi.");
        }
    }
}
