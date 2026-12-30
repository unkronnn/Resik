package com.resik.api.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Penghubung ke Midtrans Snap. Tidak menyentuh database. Acuan: https://docs.midtrans.com */
@Component
public class Midtrans {

    /** @param status transaction_status dari Midtrans, atau null bila warga belum memilih cara bayar. */
    public record Status(String status, String kode, String fraud, String jumlah, String matauang, String cara) {
        public boolean lunas() {
            return ("settlement".equals(status) || "capture".equals(status)) && "200".equals(kode) && (fraud == null || "accept".equalsIgnoreCase(fraud));
        }
    }

    static final int JAM_BERLAKU = 24;
    private static final DateTimeFormatter WAKTU = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss Z");

    private final String serverKey;
    private final List<String> kunciTandaTangan;
    private final List<String> cara;
    private final String snap;
    private final String api;
    private final String urlPublik;
    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    public Midtrans(@Value("${resik.midtrans.server-key:}") String serverKey,
                    @Value("${resik.midtrans.signature-key:}") String signatureKey,
                    @Value("${resik.midtrans.production:false}") boolean production,
                    @Value("${resik.midtrans.metode:}") String metode,
                    @Value("${resik.midtrans.snap-url:}") String snapUrl,
                    @Value("${resik.midtrans.api-url:}") String apiUrl,
                    @Value("${resik.url-publik:}") String urlPublik,
                    ObjectMapper mapper) {
        this.serverKey = serverKey.trim();
        // Akun yang dibuat sebelum 28 Oktober 2026 memakai nilai yang sama untuk kedua kunci.
        this.kunciTandaTangan = pisah(signatureKey.isBlank() ? serverKey : signatureKey);
        this.cara = pisah(metode);
        String lingkungan = production ? "" : "sandbox.";
        this.snap = snapUrl.isBlank() ? "https://app." + lingkungan + "midtrans.com" : snapUrl;
        this.api = apiUrl.isBlank() ? "https://api." + lingkungan + "midtrans.com" : apiUrl;
        this.urlPublik = urlPublik.trim().replaceAll("/+$", "");
        this.mapper = mapper;
    }

    public boolean aktif() { return !serverKey.isEmpty(); }

    /** @return alamat halaman pembayaran Midtrans untuk dibuka di browser. */
    public String buatHalaman(String orderId, long jumlah, String nama) throws IOException {
        Map<String, Object> isi = new LinkedHashMap<>();
        isi.put("transaction_details", Map.of("order_id", orderId, "gross_amount", jumlah));
        isi.put("item_details", List.of(Map.of("id", "ISI-SALDO", "price", jumlah, "quantity", 1, "name", "Isi saldo Resik")));
        isi.put("customer_details", Map.of("first_name", nama.length() > 60 ? nama.substring(0, 60) : nama));
        if (!cara.isEmpty()) isi.put("enabled_payments", cara);
        isi.put("expiry", Map.of("start_time", ZonedDateTime.now(ZoneId.of("Asia/Jakarta")).format(WAKTU), "unit", "hours", "duration", JAM_BERLAKU));
        isi.put("page_expiry", Map.of("unit", "hours", "duration", JAM_BERLAKU));
        HttpRequest.Builder b = permintaan(snap + "/snap/v1/transactions");
        if (urlPublik.startsWith("https://")) {
            isi.put("callbacks", Map.of("finish", urlPublik + "/pembayaran/selesai"));
            b.header("X-Override-Notification", urlPublik + "/api/pembayaran/midtrans");
        }
        HttpResponse<String> r = kirim(b.POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(isi))).build());
        JsonNode j = baca(r);
        String url = j.path("redirect_url").asText("");
        if (r.statusCode() != 201 || !url.startsWith("http")) {
            throw new IOException("Midtrans menolak pembuatan pembayaran: HTTP " + r.statusCode() + " " + j.path("error_messages"));
        }
        return url;
    }

    public Status status(String orderId) throws IOException {
        HttpResponse<String> r = kirim(permintaan(api + "/v2/" + orderId + "/status").GET().build());
        JsonNode j = baca(r);
        String kode = teks(j, "status_code");
        if (r.statusCode() == 404 || "404".equals(kode)) return new Status(null, "404", null, null, null, null);
        if (r.statusCode() >= 300 || teks(j, "transaction_status") == null) throw new IOException("Status Midtrans gagal dibaca: HTTP " + r.statusCode() + ", kode " + kode);
        if (!orderId.equals(teks(j, "order_id"))) throw new IOException("Midtrans menjawab untuk pesanan lain");
        return new Status(teks(j, "transaction_status"), kode, teks(j, "fraud_status"), teks(j, "gross_amount"), teks(j, "currency"), teks(j, "payment_type"));
    }

    /** SHA512(order_id + status_code + gross_amount + Signature Secret Key). Beberapa kunci boleh berlaku bersama saat rotasi. */
    public boolean tandaTanganSah(String orderId, String kode, String jumlah, String tandaTangan) {
        if (!aktif() || orderId == null || kode == null || jumlah == null || tandaTangan == null) return false;
        byte[] diterima = tandaTangan.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        boolean sah = false;
        for (String k : kunciTandaTangan) sah |= MessageDigest.isEqual(sha512(orderId + kode + jumlah + k).getBytes(StandardCharsets.UTF_8), diterima);
        return sah;
    }

    public static String sha512(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private HttpRequest.Builder permintaan(String url) {
        String kredensial = Base64.getEncoder().encodeToString((serverKey + ":").getBytes(StandardCharsets.UTF_8));
        return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15)).header("Accept", "application/json")
                .header("Content-Type", "application/json").header("Authorization", "Basic " + kredensial);
    }

    private HttpResponse<String> kirim(HttpRequest r) throws IOException {
        try {
            return http.send(r, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Permintaan ke Midtrans terhenti", e);
        }
    }

    private JsonNode baca(HttpResponse<String> r) throws IOException {
        try {
            return mapper.readTree(r.body().isBlank() ? "{}" : r.body());
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IOException("Jawaban Midtrans bukan JSON: HTTP " + r.statusCode());
        }
    }

    private static String teks(JsonNode j, String nama) {
        JsonNode n = j.path(nama);
        return n.isMissingNode() || n.isNull() ? null : n.asText();
    }

    private static List<String> pisah(String s) {
        return Arrays.stream(s.split(",")).map(String::trim).filter(x -> !x.isEmpty()).toList();
    }
}
