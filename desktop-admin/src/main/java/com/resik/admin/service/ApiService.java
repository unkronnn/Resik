package com.resik.admin.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.resik.admin.config.AppConfig;
import com.resik.admin.model.Penjemputan;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Satu-satunya pintu ke backend Resik. Setiap kegagalan dilempar sebagai {@link ApiException};
 * tidak ada kesalahan yang ditelan atau diganti data tiruan. Jangan dipanggil dari thread JavaFX.
 */
public final class ApiService {

    private static final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private static final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private static volatile Runnable sesiBerakhir = () -> { };

    private ApiService() { }

    /** Dipanggil saat token ditolak server (kedaluwarsa, akun dinonaktifkan, atau password diganti). */
    public static void saatSesiBerakhir(Runnable aksi) {
        sesiBerakhir = aksi;
    }

    public static JsonNode get(String path) { return kirim("GET", path, null); }
    public static JsonNode post(String path, Object body) { return kirim("POST", path, body); }
    public static JsonNode put(String path, Object body) { return kirim("PUT", path, body); }
    public static JsonNode delete(String path) { return kirim("DELETE", path, null); }

    /** Larik JSON sebagai daftar node. */
    public static List<JsonNode> daftar(String path) {
        List<JsonNode> hasil = new ArrayList<>();
        get(path).forEach(hasil::add);
        return hasil;
    }

    public static Map<String, Object> login(String email, String password) {
        return peta(post("/auth/login", Map.of("email", email, "password", password)));
    }

    public static List<Penjemputan> getPenjemputan() {
        return mapper.convertValue(get("/penjemputan"), new TypeReference<>() { });
    }

    public static Penjemputan penjemputanDariQr(String kode) {
        return mapper.convertValue(get("/penjemputan/qr/" + enkode(kode)), Penjemputan.class);
    }

    public static List<Map<String, Object>> getUsers() {
        return mapper.convertValue(get("/user/all"), new TypeReference<>() { });
    }

    public static Map<String, Object> getRingkasanPeriode(LocalDate mulai, LocalDate akhir) {
        String q = mulai != null && akhir != null ? "?startDate=" + mulai + "&endDate=" + akhir : "";
        return peta(get("/laporan/ringkasan" + q));
    }

    /** Mengunggah gambar dan mengembalikan id berkasnya. */
    public static String unggah(File file) {
        String batas = "resik" + UUID.randomUUID();
        ByteArrayOutputStream isi = new ByteArrayOutputStream();
        try {
            isi.write(("--" + batas + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"foto\"\r\n"
                    + "Content-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            isi.write(Files.readAllBytes(file.toPath()));
            isi.write(("\r\n--" + batas + "--\r\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ApiException(0, "Berkas tidak bisa dibaca: " + file.getName());
        }
        HttpRequest req = dasar("/berkas").header("Content-Type", "multipart/form-data; boundary=" + batas)
                .POST(HttpRequest.BodyPublishers.ofByteArray(isi.toByteArray())).build();
        return parse(jalankan(req)).path("id").asText();
    }

    public static byte[] berkas(String id) {
        return jalankan(dasar("/berkas/" + enkode(id)).GET().build());
    }

    public static String enkode(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static Map<String, Object> peta(JsonNode n) {
        return mapper.convertValue(n, new TypeReference<>() { });
    }

    private static JsonNode kirim(String metode, String path, Object body) {
        try {
            HttpRequest.BodyPublisher isi = metode.equals("POST") || metode.equals("PUT")
                    ? HttpRequest.BodyPublishers.ofString(body == null ? "{}" : mapper.writeValueAsString(body))
                    : HttpRequest.BodyPublishers.noBody();
            return parse(jalankan(dasar(path).header("Content-Type", "application/json").method(metode, isi).build()));
        } catch (IOException e) {
            throw new ApiException(0, "Data tidak bisa dikirim.");
        }
    }

    private static HttpRequest.Builder dasar(String path) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(AppConfig.API_BASE_URL + path)).timeout(Duration.ofSeconds(20));
        String token = AppConfig.authToken;
        if (token != null) b.header("Authorization", "Bearer " + token);
        return b;
    }

    private static byte[] jalankan(HttpRequest req) {
        HttpResponse<byte[]> res;
        try {
            res = client.send(req, HttpResponse.BodyHandlers.ofByteArray());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "Permintaan dibatalkan.");
        } catch (IOException e) {
            throw new ApiException(0, "Server tidak bisa dihubungi. Periksa koneksi internet, lalu coba lagi.");
        }
        if (res.statusCode() < 400) return res.body();
        if (res.statusCode() == 401 && AppConfig.authToken != null) sesiBerakhir.run();
        String pesan = "";
        try {
            JsonNode n = mapper.readTree(res.body());
            pesan = n.path("error").asText(n.path("message").asText(""));
        } catch (IOException ignored) {
            // Badan jawaban bukan JSON: pakai pesan umum di bawah.
        }
        throw new ApiException(res.statusCode(), pesan.isBlank() ? "Server menolak permintaan (kode " + res.statusCode() + ")." : pesan);
    }

    private static JsonNode parse(byte[] isi) {
        if (isi == null || isi.length == 0) return mapper.nullNode();
        try {
            return mapper.readTree(isi);
        } catch (IOException e) {
            throw new ApiException(0, "Jawaban server tidak bisa dibaca.");
        }
    }
}
