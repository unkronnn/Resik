package com.resik.admin.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.resik.admin.config.AppConfig;
import com.resik.admin.model.Penjemputan;
import com.resik.admin.model.Sampah;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ApiService — fetch and persist data to the Resik backend API.
 */
public class ApiService {

    private static final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private static final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    // ===== AUTH =====
    public static Map<String, Object> login(String email, String password) {
        try {
            String json = mapper.writeValueAsString(Map.of("email", email, "password", password));
            HttpResponse<String> res = sendChecked(request("POST", "/auth/login", json));
            return mapper.readValue(res.body(), new TypeReference<Map<String, Object>>() {});
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Koneksi gagal. Server tidak dapat dijangkau.", e);
        }
    }

    // ===== SAMPAH (CRUD to VPS) =====
    public static List<Sampah> getSampah() {
        return getList("/sampah", Sampah.class);
    }

    public static List<Sampah> searchSampah(String q) {
        String encoded = java.net.URLEncoder.encode(q == null ? "" : q, java.nio.charset.StandardCharsets.UTF_8);
        return getList("/sampah/search?q=" + encoded, Sampah.class);
    }

    /** Generic JSON POST for admin actions (approval, dll). */
    public static Map<String, Object> post(String path, Map<String, Object> body) {
        try {
            String json = mapper.writeValueAsString(body == null ? Map.of() : body);
            HttpResponse<String> res = sendChecked(request("POST", path, json));
            if (res.body() == null || res.body().isBlank()) return Map.of("ok", true);
            return mapper.readValue(res.body(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new RuntimeException("POST " + path + " failed: " + e.getMessage(), e);
        }
    }

    public static Sampah createSampah(Sampah s) {
        try {
            String json = mapper.writeValueAsString(s);
            HttpResponse<String> res = sendChecked(request("POST", "/sampah", json));
            return mapper.readValue(res.body(), Sampah.class);
        } catch (Exception e) {
            throw new RuntimeException("Create sampah failed: " + e.getMessage(), e);
        }
    }

    public static Sampah updateSampah(Long id, Sampah s) {
        try {
            String json = mapper.writeValueAsString(s);
            HttpResponse<String> res = sendChecked(request("PUT", "/sampah/" + id, json));
            return mapper.readValue(res.body(), Sampah.class);
        } catch (Exception e) {
            throw new RuntimeException("Update sampah failed: " + e.getMessage(), e);
        }
    }

    public static void deleteSampah(Long id) {
        try {
            sendChecked(request("DELETE", "/sampah/" + id, null));
        } catch (Exception e) {
            throw new RuntimeException("Delete sampah failed: " + e.getMessage(), e);
        }
    }

    // ===== PENJEMPUTAN =====
    public static List<Penjemputan> getPenjemputan() {
        return getList("/penjemputan", Penjemputan.class);
    }

    public static List<Penjemputan> getPenjemputanByStatus(String status) {
        return getList("/penjemputan/status/" + status, Penjemputan.class);
    }

    public static Penjemputan createPenjemputan(Map<String, Object> body) {
        try {
            String json = mapper.writeValueAsString(body);
            HttpResponse<String> res = sendChecked(request("POST", "/penjemputan", json));
            return mapper.readValue(res.body(), Penjemputan.class);
        } catch (Exception e) {
            throw new RuntimeException("Create penjemputan failed: " + e.getMessage(), e);
        }
    }

    public static Penjemputan assignPetugas(Long penjemputanId, Long petugasId) {
        try {
            HttpResponse<String> res = sendChecked(
                    request("PUT", "/penjemputan/" + penjemputanId + "/assign/" + petugasId, null));
            return mapper.readValue(res.body(), Penjemputan.class);
        } catch (Exception e) {
            throw new RuntimeException("Assign failed: " + e.getMessage(), e);
        }
    }

    public static Map<String, Object> timbangSampah(Map<String, Object> body) {
        try {
            String json = mapper.writeValueAsString(body);
            HttpResponse<String> res = sendChecked(request("POST", "/penjemputan/timbang", json));
            return mapper.readValue(res.body(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Timbang failed: " + e.getMessage(), e);
        }
    }

    public static Penjemputan updatePenjemputanStatus(Long id, String status) {
        try {
            String json = mapper.writeValueAsString(Map.of("status", status));
            HttpResponse<String> res = sendChecked(request("PUT", "/penjemputan/" + id + "/status", json));
            return mapper.readValue(res.body(), Penjemputan.class);
        } catch (Exception e) {
            throw new RuntimeException("Update status failed: " + e.getMessage(), e);
        }
    }

    public static Penjemputan voidPenjemputan(Long id) {
        try {
            HttpResponse<String> res = sendChecked(request("POST", "/penjemputan/" + id + "/void", "{}"));
            return mapper.readValue(res.body(), Penjemputan.class);
        } catch (Exception e) {
            throw new RuntimeException("Void penjemputan failed: " + e.getMessage(), e);
        }
    }

    public static List<Penjemputan> searchPenjemputan(String q) {
        String encoded = java.net.URLEncoder.encode(q == null ? "" : q, java.nio.charset.StandardCharsets.UTF_8);
        return getList("/penjemputan/search?q=" + encoded, Penjemputan.class);
    }

    public static List<Map<String, Object>> getAuditLogs() {
        return getMapList("/audit");
    }

    public static List<Map<String, Object>> getEdukasi() {
        return getMapList("/edukasi");
    }

    public static Map<String, Object> createEdukasi(String judul, String kategori, String imageUrl, String konten) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("judul", judul);
            body.put("kategori", kategori);
            body.put("imageUrl", imageUrl);
            body.put("konten", konten);
            String json = mapper.writeValueAsString(body);
            HttpResponse<String> res = sendChecked(request("POST", "/edukasi", json));
            return mapper.readValue(res.body(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Create edukasi failed: " + e.getMessage(), e);
        }
    }

    public static void deleteEdukasi(Long id) {
        try {
            sendChecked(request("DELETE", "/edukasi/" + id, null));
        } catch (Exception e) {
            throw new RuntimeException("Delete edukasi failed: " + e.getMessage(), e);
        }
    }

    public static Map<String, Object> updateProfil(String nama, String alamat, String noTelp) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("nama", nama);
            body.put("alamat", alamat);
            body.put("noTelp", noTelp);
            String json = mapper.writeValueAsString(body);
            HttpResponse<String> res = sendChecked(request("PUT", "/profil", json));
            return mapper.readValue(res.body(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Update profil failed: " + e.getMessage(), e);
        }
    }

    // ===== DOMPET =====
    public static List<Map<String, Object>> getAllDompet() {
        return getMapList("/dompet/all");
    }

    public static Map<String, Object> topupDompet(Long userId, double jumlah) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("jumlah", jumlah);
            String json = mapper.writeValueAsString(body);
            HttpResponse<String> res = sendChecked(request("PUT", "/dompet/topup/" + userId, json));
            return mapper.readValue(res.body(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Topup failed: " + e.getMessage(), e);
        }
    }

    // ===== LEADERBOARD & LAPORAN =====
    public static List<Map<String, Object>> getLeaderboard() {
        return getMapList("/leaderboard");
    }

    public static Map<String, Object> getLaporanLingkungan() {
        return getRingkasanPeriode(null, null);
    }

    public static Map<String, Object> getRingkasanPeriode(java.time.LocalDate startDate, java.time.LocalDate endDate) {
        try {
            String path = "/laporan/ringkasan";
            if (startDate != null && endDate != null) {
                path += "?startDate=" + startDate + "&endDate=" + endDate;
            }
            HttpResponse<String> res = sendChecked(request("GET", path, null));
            return mapper.readValue(res.body(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    public static List<Map<String, Object>> getTransaksiPeriode(java.time.LocalDate startDate, java.time.LocalDate endDate) {
        String path = "/laporan/transaksi";
        if (startDate != null && endDate != null) {
            path += "?startDate=" + startDate + "&endDate=" + endDate;
        }
        return getMapList(path);
    }

    // ===== LOKASI BANK SAMPAH (CRUD) =====
    public static List<Map<String, Object>> getLokasi() {
        List<Map<String, Object>> all = getMapList("/lokasi/all");
        return all.isEmpty() ? getMapList("/lokasi") : all;
    }

    public static Map<String, Object> createLokasi(String nama, String alamat, String jam, String telepon) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("nama", nama);
            body.put("alamat", alamat);
            body.put("jamOperasional", jam);
            body.put("telepon", telepon);
            body.put("isActive", true);
            String json = mapper.writeValueAsString(body);
            HttpResponse<String> res = sendChecked(request("POST", "/lokasi", json));
            return mapper.readValue(res.body(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Create lokasi failed: " + e.getMessage(), e);
        }
    }

    public static Map<String, Object> updateLokasi(Long id, String nama, String alamat, String jam, String telepon, boolean active) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("nama", nama);
            body.put("alamat", alamat);
            body.put("jamOperasional", jam);
            body.put("telepon", telepon);
            body.put("isActive", active);
            String json = mapper.writeValueAsString(body);
            HttpResponse<String> res = sendChecked(request("PUT", "/lokasi/" + id, json));
            return mapper.readValue(res.body(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Update lokasi failed: " + e.getMessage(), e);
        }
    }

    public static void deleteLokasi(Long id) {
        try {
            sendChecked(request("DELETE", "/lokasi/" + id, null));
        } catch (Exception e) {
            throw new RuntimeException("Delete lokasi failed: " + e.getMessage(), e);
        }
    }

    // ===== USERS =====
    public static List<Map<String, Object>> getUsers() {
        List<Map<String, Object>> users = getMapList("/user/all");
        if (!users.isEmpty()) return users;
        return getMapList("/leaderboard");
    }

    public static Map<String, Object> registerUser(String nama, String email, String password, String role, String alamat, String noTelp) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("nama", nama);
            body.put("email", email);
            body.put("password", password);
            body.put("role", role);
            body.put("alamat", alamat);
            body.put("noTelp", noTelp);
            String json = mapper.writeValueAsString(body);
            HttpResponse<String> res = sendChecked(request("POST", "/auth/register", json));
            return mapper.readValue(res.body(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Register user failed: " + e.getMessage(), e);
        }
    }

    // ===== HELPER METHODS =====
    private static HttpResponse<String> sendChecked(HttpRequest req) throws Exception {
        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() >= 400) {
            String msg = "HTTP " + res.statusCode();
            if (res.body() != null && !res.body().isBlank()) {
                try {
                    Map<String, Object> err = mapper.readValue(res.body(), new TypeReference<Map<String, Object>>() {});
                    if (err.containsKey("error")) msg = String.valueOf(err.get("error"));
                    else if (err.containsKey("message")) msg = String.valueOf(err.get("message"));
                } catch (Exception ignored) {
                    msg = res.body();
                }
            }
            throw new RuntimeException(msg);
        }
        return res;
    }

    private static HttpRequest.Builder baseRequest(String method, String path, String body) {
        HttpRequest.Builder b = HttpRequest.newBuilder()
                .uri(URI.create(AppConfig.API_BASE_URL + path))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json");
        if (AppConfig.authToken != null) {
            b.header("Authorization", "Bearer " + AppConfig.authToken);
        }
        return b;
    }

    private static HttpRequest request(String method, String path, String body) {
        HttpRequest.Builder b = baseRequest(method, path, body);
        switch (method) {
            case "GET" -> b.GET();
            case "POST" -> b.POST(HttpRequest.BodyPublishers.ofString(body != null ? body : "{}"));
            case "PUT" -> b.PUT(HttpRequest.BodyPublishers.ofString(body != null ? body : "{}"));
            case "DELETE" -> b.DELETE();
        }
        return b.build();
    }

    private static <T> List<T> getList(String path, Class<T> type) {
        try {
            HttpRequest req = request("GET", path, null);
            HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 400) return new ArrayList<>();
            return mapper.readValue(res.body(), mapper.getTypeFactory().constructCollectionType(List.class, type));
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private static List<Map<String, Object>> getMapList(String path) {
        try {
            HttpRequest req = request("GET", path, null);
            HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 400) return new ArrayList<>();
            return mapper.readValue(res.body(), new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
