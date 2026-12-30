package com.resik.api.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.jsonwebtoken.Jwts;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.interfaces.RSAPublicKey;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/** Menjalankan server utuh di atas PostgreSQL 16 asli dengan seluruh migrasi Flyway. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class KeamananDanAlurIntegrasiTest {

    private static final String ADMIN_EMAIL = "admin.uji@resik.test";
    private static final String SANDI = "SandiUji-12345";
    private static EmbeddedPostgres pg;

    @DynamicPropertySource
    static void konfigurasi(DynamicPropertyRegistry r) throws Exception {
        pg = EmbeddedPostgres.start();
        r.add("spring.datasource.url", () -> pg.getJdbcUrl("postgres", "postgres"));
        r.add("jwt.secret", () -> UUID.randomUUID() + "-" + UUID.randomUUID());
        r.add("resik.admin.email", () -> ADMIN_EMAIL);
        r.add("resik.admin.password", () -> SANDI);

        tiruan = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        tiruan.setExecutor(Executors.newCachedThreadPool());
        String alamat = "http://127.0.0.1:" + tiruan.getAddress().getPort();
        tiruan.createContext("/snap/v1/transactions", x -> {
            snapTerakhir = new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            snapOtorisasi = x.getRequestHeaders().getFirst("Authorization");
            if (snapRusak) jawab(x, 500, "{\"error_messages\":[\"rusak\"]}");
            else jawab(x, 201, "{\"token\":\"t\",\"redirect_url\":\"https://bayar.test/t\"}");
        });
        tiruan.createContext("/v2/", x -> {
            String order = x.getRequestURI().getPath().split("/")[2];
            jawab(x, 200, statusMidtrans.getOrDefault(order, "{\"status_code\":\"404\",\"status_message\":\"tidak ada\"}"));
        });
        RSAPublicKey pub = (RSAPublicKey) KUNCI_GOOGLE.getPublic();
        var b64 = Base64.getUrlEncoder().withoutPadding();
        tiruan.createContext("/certs", x -> jawab(x, 200, "{\"keys\":[{\"kty\":\"RSA\",\"alg\":\"RS256\",\"use\":\"sig\",\"kid\":\"k1\",\"n\":\""
                + b64.encodeToString(pub.getModulus().toByteArray()) + "\",\"e\":\"" + b64.encodeToString(pub.getPublicExponent().toByteArray()) + "\"}]}"));
        tiruan.start();
        r.add("resik.midtrans.server-key", () -> "server-uji");
        r.add("resik.midtrans.signature-key", () -> "kunci-baru,kunci-lama");
        r.add("resik.midtrans.snap-url", () -> alamat);
        r.add("resik.midtrans.api-url", () -> alamat);
        r.add("resik.url-publik", () -> "https://resik.test");
        r.add("resik.google.client-id", () -> "klien-uji");
        r.add("resik.google.alamat-kunci", () -> alamat + "/certs");
    }

    private static HttpServer tiruan;
    private static final KeyPair KUNCI_GOOGLE = Jwts.SIG.RS256.keyPair().build();
    private static final ConcurrentMap<String, String> statusMidtrans = new ConcurrentHashMap<>();
    private static volatile String snapTerakhir, snapOtorisasi;
    private static volatile boolean snapRusak;

    private static void jawab(HttpExchange x, int kode, String isi) throws java.io.IOException {
        byte[] b = isi.getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().add("Content-Type", "application/json");
        x.sendResponseHeaders(kode, b.length);
        try (var o = x.getResponseBody()) { o.write(b); }
    }

    @AfterAll
    static void tutup() throws Exception {
        tiruan.stop(0);
        pg.close();
    }

    record Hasil(int status, JsonNode body) { }

    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired com.resik.api.service.JadwalRutinService rutin;
    @Autowired com.resik.api.security.PembatasPercobaan pembatas;
    @Autowired com.resik.api.service.PembayaranService pembayaran;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newHttpClient();
    private String admin;

    @BeforeEach
    void loginAdmin() throws Exception {
        // Semua tes memakai satu alamat IP, jadi hitungan percobaan dimulai lagi di tiap tes.
        ((java.util.Map<?, ?>) org.springframework.test.util.ReflectionTestUtils.getField(pembatas, "catatan")).clear();
        admin = login(ADMIN_EMAIL, SANDI).body().get("token").asText();
    }

    private Hasil kirim(String metode, String path, String token, String json) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(metode, json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json));
        if (token != null) b.header("Authorization", "Bearer " + token);
        HttpResponse<String> res = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
        return new Hasil(res.statusCode(), res.body().isBlank() ? mapper.nullNode() : mapper.readTree(res.body()));
    }

    private Hasil login(String email, String sandi) throws Exception {
        return kirim("POST", "/api/auth/login", null, "{\"email\":\"" + email + "\",\"password\":\"" + sandi + "\"}");
    }

    private JsonNode daftar(String nama) throws Exception {
        String email = UUID.randomUUID() + "@warga.test";
        Hasil h = kirim("POST", "/api/auth/register", null,
                "{\"nama\":\"" + nama + "\",\"email\":\"" + email + "\",\"password\":\"" + SANDI + "\",\"role\":\"ADMIN\"}");
        assertEquals(200, h.status(), h.body().toString());
        return h.body();
    }

    /** Petugas dibuat admin, lalu wajib mengganti password sebelum bisa bekerja. */
    private JsonNode petugas() throws Exception {
        String email = UUID.randomUUID() + "@petugas.test";
        assertEquals(200, kirim("POST", "/api/admin/users", admin,
                "{\"nama\":\"Petugas Uji\",\"email\":\"" + email + "\",\"password\":\"" + SANDI + "\",\"role\":\"PETUGAS\"}").status());
        JsonNode awal = login(email, SANDI).body();
        assertTrue(awal.get("wajibGantiPassword").asBoolean());
        assertEquals(403, kirim("GET", "/api/penjemputan", awal.get("token").asText(), null).status());
        Hasil ganti = kirim("PUT", "/api/profil/password", awal.get("token").asText(),
                "{\"passwordLama\":\"" + SANDI + "\",\"passwordBaru\":\"" + SANDI + "-baru\"}");
        assertEquals(200, ganti.status());
        assertEquals(401, kirim("GET", "/api/user/me", awal.get("token").asText(), null).status(), "token lama harus mati");
        return ganti.body();
    }

    private JsonNode buatPenjemputan(String token) throws Exception {
        Hasil h = kirim("POST", "/api/penjemputan", token, "{\"alamat\":\"Jl. Uji 1\",\"tanggalJemput\":\"" + LocalDate.now().plusDays(1)
                + "\",\"latitude\":-6.2,\"longitude\":106.82,\"details\":[{\"sampahId\":3,\"estimasiBerat\":2}]}");
        assertEquals(200, h.status(), h.body().toString());
        return h.body();
    }

    private String timbang(JsonNode p, String berat) {
        return "{\"penjemputanId\":" + p.get("id") + ",\"details\":[{\"detailId\":" + p.get("detailList").get(0).get("id") + ",\"beratAktual\":" + berat + "}]}";
    }

    @Test
    void pendaftaranPublikTidakBisaMenjadiAdmin() throws Exception {
        JsonNode u = daftar("Penyerang");
        assertEquals("MASYARAKAT", u.get("role").asText());
        String t = u.get("token").asText();
        for (String path : List.of("/api/user/all", "/api/penjemputan", "/api/penjemputan/search?q=a", "/api/penjemputan/status/MENUNGGU",
                "/api/laporan/ringkasan", "/api/laporan/transaksi", "/api/chat/latest", "/api/dompet/all", "/api/dompet/mutasi",
                "/api/dompet/pencairan", "/api/dompet/deposit", "/api/dompet/kas", "/api/dompet/kas/saya", "/api/admin/users", "/api/audit", "/api/lokasi/all", "/api/stok", "/api/voucher/semua",
                "/api/penjemputan/ulasan", "/api/pengumuman",
                "/api/chat/1")) {
            assertEquals(403, kirim("GET", path, t, null).status(), path);
            assertEquals(401, kirim("GET", path, null, null).status(), path + " tanpa login");
        }
    }

    @Test
    void loginSalahTidakMembocorkanEmailDanDibatasi() throws Exception {
        Hasil a = login("tidak-ada@resik.test", "salah-sekali");
        Hasil b = login(ADMIN_EMAIL, "salah-sekali");
        assertEquals(401, a.status());
        assertEquals(a.body(), b.body());
        String korban = UUID.randomUUID() + "@resik.test";
        for (int i = 0; i < 5; i++) assertEquals(401, login(korban, "salah-sekali").status());
        assertEquals(429, login(korban, "salah-sekali").status());
    }

    @Test
    void alurPenjemputanSampaiPencairan() throws Exception {
        JsonNode warga = daftar("Warga Alur");
        String tw = warga.get("token").asText();
        String tp = petugas().get("token").asText();
        JsonNode p = buatPenjemputan(tw);
        assertEquals("Bank Sampah Resik Pusat", p.get("lokasi").get("nama").asText(), "unit terdekat terpilih otomatis");
        assertNull(p.get("lokasi").get("rekening"));

        JsonNode hasil = kirim("GET", "/api/penjemputan/qr/" + p.get("qrCode").asText(), tp, null).body();
        assertEquals(p.get("id"), hasil.get("id"));
        String orangLain = daftar("Orang Lain").get("token").asText();
        assertEquals(404, kirim("GET", "/api/penjemputan/qr/" + p.get("qrCode").asText(), orangLain, null).status());

        assertEquals(403, kirim("PUT", "/api/penjemputan/" + p.get("id") + "/status", tp, "{\"status\":\"DIBATALKAN\"}").status());
        assertEquals(400, kirim("PUT", "/api/penjemputan/" + p.get("id") + "/assign/" + warga.get("userId"), admin, null).status());
        assertEquals(200, kirim("PUT", "/api/penjemputan/" + p.get("id") + "/status", tp, "{\"status\":\"DIPROSES\"}").status());
        assertEquals(409, kirim("PUT", "/api/penjemputan/" + p.get("id") + "/status", tp, "{\"status\":\"MENUNGGU\"}").status());
        assertEquals(409, kirim("POST", "/api/penjemputan/" + p.get("id") + "/batal", tw, null).status());
        assertEquals(403, kirim("POST", "/api/penjemputan/timbang", tw, timbang(p, "10")).status());
        assertEquals(200, kirim("POST", "/api/penjemputan/timbang", tp, timbang(p, "10")).status());

        JsonNode saldo = kirim("GET", "/api/dompet/saldo", tw, null).body();
        assertEquals(0, new BigDecimal("-25000").compareTo(saldo.get("saldo").decimalValue()));
        assertEquals(25, saldo.get("poinReward").asInt());
        Hasil ditolak = kirim("POST", "/api/penjemputan", tw, "{\"alamat\":\"Jl. Uji 1\",\"details\":[]}");
        assertEquals(409, ditolak.status(), "saldo minus harus dilunasi dulu");
        assertTrue(ditolak.body().toString().contains("Rp 25.000"));
        assertEquals(200, kirim("PUT", "/api/dompet/topup/" + warga.get("userId"), admin, "{\"jumlah\":50000}").status());

        assertEquals(409, kirim("PUT", "/api/dompet/tarik", tw, "{\"jumlah\":25001,\"rekening\":\"BCA 1\"}").status());
        assertEquals(400, kirim("PUT", "/api/dompet/tarik", tw, "{\"jumlah\":1000}").status());
        assertEquals(200, kirim("PUT", "/api/dompet/tarik", tw, "{\"jumlah\":20000,\"rekening\":\"BCA 1\"}").status());
        long pid = -1;
        for (JsonNode n : kirim("GET", "/api/dompet/pencairan", admin, null).body()) {
            if (n.get("userId").equals(warga.get("userId"))) pid = n.get("id").asLong();
        }
        assertEquals(403, kirim("PUT", "/api/dompet/pencairan/" + pid + "/bayar", tp, null).status());
        assertEquals(200, kirim("PUT", "/api/dompet/pencairan/" + pid + "/tolak", admin, null).status());
        assertEquals(409, kirim("PUT", "/api/dompet/pencairan/" + pid + "/tolak", admin, null).status());
        assertEquals(0, new BigDecimal("25000").compareTo(kirim("GET", "/api/dompet/saldo", tw, null).body().get("saldo").decimalValue()));

        JsonNode notif = kirim("GET", "/api/notifikasi", tw, null).body();
        assertTrue(notif.size() >= 2);
        assertEquals(400, kirim("PUT", "/api/notifikasi/" + notif.get(0).get("id") + "/read", orangLain, null).status());
        assertEquals(200, kirim("PUT", "/api/notifikasi/baca-semua", tw, null).status());
        assertEquals(0, kirim("GET", "/api/notifikasi/belum-dibaca", tw, null).body().get("jumlah").asInt());

        assertEquals(200, kirim("POST", "/api/penjemputan/" + p.get("id") + "/void", admin, null).status());
        assertEquals(0, new BigDecimal("50000").compareTo(kirim("GET", "/api/dompet/saldo", tw, null).body().get("saldo").decimalValue()), "biaya kembali utuh");
        boolean tercatat = false;
        for (JsonNode a : kirim("GET", "/api/audit", admin, null).body()) {
            tercatat |= a.get("aksi").asText().equals("VOID") && a.get("adminNama").asText().equals(ADMIN_EMAIL);
        }
        assertTrue(tercatat, "audit harus menunjuk akun yang melakukan void");
    }

    @Test
    void isiSaldoBaruMasukSetelahAdminMenerimaDanHanyaSekali() throws Exception {
        JsonNode warga = daftar("Warga Deposit");
        String tw = warga.get("token").asText();
        String lain = daftar("Bukan Pemilik").get("token").asText();
        kirim("PUT", "/api/dompet/rekening", admin, "{\"rekening\":\"\"}");
        String transfer = "{\"jumlah\":50000,\"metode\":\"TRANSFER\"}", tunai = transfer.replace("TRANSFER", "TUNAI");
        assertEquals(409, kirim("POST", "/api/dompet/deposit", tw, transfer).status(), "rekening belum diisi");
        assertEquals(403, kirim("PUT", "/api/dompet/rekening", tw, "{\"rekening\":\"Rekening palsu\"}").status());
        assertEquals(200, kirim("PUT", "/api/dompet/rekening", admin, "{\"rekening\":\"Bank Uji 123 a.n. Resik\"}").status());
        assertEquals("Bank Uji 123 a.n. Resik", kirim("GET", "/api/dompet/rekening", tw, null).body().get("rekening").asText());

        for (String salah : List.of("9999", "10000001", "-50000", "20000.5", "\"\"")) {
            assertEquals(400, kirim("POST", "/api/dompet/deposit", tw, "{\"jumlah\":" + salah + ",\"metode\":\"TUNAI\"}").status(), salah);
        }
        assertEquals(400, kirim("POST", "/api/dompet/deposit", tw, "{\"jumlah\":50000,\"metode\":\"KARTU\"}").status());
        assertEquals(403, kirim("POST", "/api/dompet/deposit", admin, tunai).status());

        JsonNode pertama = kirim("POST", "/api/dompet/deposit", tw, transfer).body();
        BigDecimal jumlahSatu = pertama.get("jumlah").decimalValue();
        String satu = "/api/dompet/deposit/" + pertama.get("id");
        String dua = "/api/dompet/deposit/" + kirim("POST", "/api/dompet/deposit", tw, tunai).body().get("id");
        String tiga = "/api/dompet/deposit/" + kirim("POST", "/api/dompet/deposit", tw, tunai).body().get("id");
        assertEquals(409, kirim("POST", "/api/dompet/deposit", tw, tunai).status(), "paling banyak tiga yang menunggu");
        assertEquals(0, BigDecimal.ZERO.compareTo(kirim("GET", "/api/dompet/saldo", tw, null).body().get("saldo").decimalValue()));
        assertEquals(403, kirim("PUT", satu + "/terima", tw, null).status(), "warga tidak bisa menerima isi saldonya sendiri");
        assertEquals(400, kirim("PUT", satu.replace("deposit", "pencairan") + "/tolak", admin, null).status(), "isi saldo bukan pencairan");
        assertEquals(400, kirim("PUT", dua + "/batal", lain, null).status());
        assertEquals(200, kirim("PUT", dua + "/batal", tw, null).status());
        assertEquals(409, kirim("PUT", dua + "/terima", admin, null).status());
        assertEquals(200, kirim("PUT", tiga + "/tolak", admin, null).status());

        ExecutorService pool = Executors.newFixedThreadPool(5);
        List<Future<Integer>> hasil = new ArrayList<>();
        for (int i = 0; i < 5; i++) hasil.add(pool.submit(() -> kirim("PUT", satu + "/terima", admin, null).status()));
        int sukses = 0;
        for (Future<Integer> h : hasil) if (h.get() == 200) sukses++;
        pool.shutdown();
        assertEquals(1, sukses);
        assertEquals(0, jumlahSatu.compareTo(saldo(tw)));
        assertTrue(kirim("GET", "/api/notifikasi", tw, null).body().toString().contains("Saldo bertambah"));
    }

    @Test
    void timbangBersamaanHanyaMenagihSekali() throws Exception {
        JsonNode warga = daftar("Warga Balapan");
        JsonNode p = buatPenjemputan(warga.get("token").asText());
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch mulai = new CountDownLatch(1);
        List<Future<Integer>> hasil = new ArrayList<>();
        for (int i = 0; i < 8; i++) hasil.add(pool.submit(() -> {
            mulai.await();
            return kirim("POST", "/api/penjemputan/timbang", admin, timbang(p, "4")).status();
        }));
        mulai.countDown();
        int sukses = 0;
        for (Future<Integer> f : hasil) {
            int s = f.get();
            if (s == 200) sukses++; else assertEquals(409, s);
        }
        pool.shutdown();
        assertEquals(1, sukses);
        assertEquals(0, new BigDecimal("-10000").compareTo(
                kirim("GET", "/api/dompet/saldo", warga.get("token").asText(), null).body().get("saldo").decimalValue()));
    }

    @Test
    void penukaranVoucherBersamaanTidakMelebihiStokDanPoin() throws Exception {
        JsonNode warga = daftar("Warga Voucher");
        String tw = warga.get("token").asText();
        jdbc.update("UPDATE users SET poin_reward = 100 WHERE id = ?", warga.get("userId").asLong());
        long vid = kirim("POST", "/api/voucher", admin, "{\"nama\":\"Voucher Uji\",\"poin\":40,\"stok\":10}").body().get("id").asLong();
        ExecutorService pool = Executors.newFixedThreadPool(6);
        List<Future<Integer>> hasil = new ArrayList<>();
        for (int i = 0; i < 6; i++) hasil.add(pool.submit(() -> kirim("POST", "/api/voucher/" + vid + "/tukar", tw, null).status()));
        int sukses = 0;
        for (Future<Integer> f : hasil) if (f.get() == 200) sukses++;
        pool.shutdown();
        assertEquals(2, sukses);
        assertEquals(20, kirim("GET", "/api/dompet/saldo", tw, null).body().get("poinReward").asInt());
        assertEquals(2, kirim("GET", "/api/voucher/penukaran/saya", tw, null).body().size());
        assertEquals(403, kirim("POST", "/api/voucher", tw, "{\"nama\":\"X\",\"poin\":1,\"stok\":1}").status());
    }

    @Test
    void chatMemakaiIdentitasTokenBukanIsiPermintaan() throws Exception {
        JsonNode a = daftar("Warga A");
        JsonNode b = daftar("Warga B");
        Hasil h = kirim("POST", "/api/chat", a.get("token").asText(),
                "{\"userId\":" + b.get("userId") + ",\"pengirim\":\"ADMIN\",\"pesan\":\"palsu\"}");
        assertEquals(200, h.status());
        assertEquals("USER", h.body().get("pengirim").asText());
        assertEquals(0, kirim("GET", "/api/chat/" + b.get("userId"), b.get("token").asText(), null).body().size());
        assertEquals(403, kirim("GET", "/api/chat/" + a.get("userId"), b.get("token").asText(), null).status());
    }

    @Test
    void websocketMenolakTanpaTokenDanMengirimHanyaKePemilik() throws Exception {
        URI ws = URI.create("ws://localhost:" + port + "/ws/chat?role=admin&userId=1");
        assertThrows(ExecutionException.class, () -> http.newWebSocketBuilder().buildAsync(ws, new WebSocket.Listener() { }).get());

        JsonNode a = daftar("Warga WS A");
        JsonNode b = daftar("Warga WS B");
        BlockingQueue<String> untukA = new LinkedBlockingQueue<>();
        BlockingQueue<String> untukB = new LinkedBlockingQueue<>();
        WebSocket sa = sambung(ws, a.get("token").asText(), untukA);
        WebSocket sb = sambung(ws, b.get("token").asText(), untukB);
        kirim("POST", "/api/chat", admin, "{\"userId\":" + a.get("userId") + ",\"pesan\":\"halo A\"}");
        String diterima = untukA.poll(5, TimeUnit.SECONDS);
        assertNotNull(diterima);
        assertTrue(diterima.contains("halo A"));
        assertNull(untukB.poll(500, TimeUnit.MILLISECONDS), "role=admin di URL tidak boleh berpengaruh");
        sa.abort();
        sb.abort();
    }

    private WebSocket sambung(URI uri, String token, BlockingQueue<String> antrean) throws Exception {
        return http.newWebSocketBuilder().header("Authorization", "Bearer " + token).buildAsync(uri, new WebSocket.Listener() {
            @Override
            public CompletionStage<?> onText(WebSocket s, CharSequence data, boolean last) {
                antrean.add(data.toString());
                s.request(1);
                return null;
            }
        }).get();
    }

    @Test
    void akunNonaktifLangsungKehilanganAkses() throws Exception {
        JsonNode u = daftar("Warga Nonaktif");
        String t = u.get("token").asText();
        assertEquals(200, kirim("GET", "/api/user/me", t, null).status());
        assertEquals(200, kirim("PUT", "/api/admin/users/" + u.get("userId") + "/status", admin, "{\"aktif\":false}").status());
        assertEquals(401, kirim("GET", "/api/user/me", t, null).status());
        assertEquals(401, login(u.get("email").asText(), SANDI).status());
    }

    @Test
    void lupaPasswordDanResetOlehAdmin() throws Exception {
        JsonNode u = daftar("Warga Lupa");
        Hasil ada = kirim("POST", "/api/auth/lupa-password", null, "{\"email\":\"" + u.get("email").asText() + "\"}");
        Hasil tidakAda = kirim("POST", "/api/auth/lupa-password", null, "{\"email\":\"kosong@resik.test\"}");
        assertEquals(200, ada.status());
        assertEquals(ada.body(), tidakAda.body());
        String sementara = kirim("POST", "/api/admin/users/" + u.get("userId") + "/reset-password", admin, null)
                .body().get("passwordSementara").asText();
        assertEquals(401, kirim("GET", "/api/user/me", u.get("token").asText(), null).status());
        assertTrue(login(u.get("email").asText(), sementara).body().get("wajibGantiPassword").asBoolean());
    }

    @Test
    void stokBerasalDariTimbanganDanTidakBisaMinus() throws Exception {
        JsonNode p = buatPenjemputan(daftar("Warga Stok").get("token").asText());
        assertEquals(200, kirim("POST", "/api/penjemputan/timbang", admin, timbang(p, "7")).status());
        BigDecimal stok = BigDecimal.ZERO;
        for (JsonNode n : kirim("GET", "/api/stok", admin, null).body()) {
            if (n.get("kategori").asText().equals("ANORGANIK")) stok = n.get("stokKg").decimalValue();
        }
        assertTrue(stok.compareTo(new BigDecimal("7")) >= 0);
        String jual = "{\"kategori\":\"ANORGANIK\",\"hargaPerKg\":3000,\"pengepul\":\"CV Uji\",\"berat\":";
        assertEquals(409, kirim("POST", "/api/stok/jual", admin, jual + stok.add(BigDecimal.ONE) + "}").status());
        assertEquals(200, kirim("POST", "/api/stok/jual", admin, jual + "5}").status());
    }

    @Test
    void pengajuanUnitOlehPetugasHarusDisetujuiAdmin() throws Exception {
        String tp = petugas().get("token").asText();
        JsonNode unit = kirim("POST", "/api/lokasi", tp, "{\"nama\":\"Unit Ajuan\",\"alamat\":\"Jl. X\",\"rekening\":\"BCA 9\",\"status\":\"AKTIF\"}").body();
        assertEquals("MENUNGGU", unit.get("status").asText());
        assertFalse(kirim("GET", "/api/lokasi", null, null).body().toString().contains("Unit Ajuan"));
        assertEquals(403, kirim("PUT", "/api/lokasi/" + unit.get("id") + "/status", tp, "{\"status\":\"AKTIF\"}").status());
        assertEquals(200, kirim("PUT", "/api/lokasi/" + unit.get("id") + "/status", admin, "{\"status\":\"AKTIF\"}").status());
        String publik = kirim("GET", "/api/lokasi", null, null).body().toString();
        assertTrue(publik.contains("Unit Ajuan"));
        assertFalse(publik.contains("BCA 9"), "rekening tidak boleh tampil ke publik");
        assertEquals(200, kirim("PUT", "/api/lokasi/" + unit.get("id"), admin, "{\"nama\":\"Unit Ajuan\",\"alamat\":\"Jl. Y\"}").status());
        assertTrue(kirim("GET", "/api/lokasi/all", admin, null).body().toString().contains("BCA 9"), "field yang tidak dikirim tidak terhapus");
        assertEquals(200, kirim("GET", "/api/lokasi/performa?sejak=" + LocalDate.now(), admin, null).status());
    }

    @Test
    void unggahHanyaMenerimaGambarDanMengodekanUlang() throws Exception {
        JsonNode u = daftar("Warga Foto");
        String t = u.get("token").asText();
        assertEquals(400, unggah(t, "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)).statusCode());
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2000, 1000, BufferedImage.TYPE_INT_ARGB), "png", png);
        HttpResponse<String> ok = unggah(t, png.toByteArray());
        assertEquals(200, ok.statusCode(), ok.body());
        String id = mapper.readTree(ok.body()).get("id").asText();
        HttpResponse<byte[]> img = http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/berkas/" + id))
                .header("Authorization", "Bearer " + t).build(), HttpResponse.BodyHandlers.ofByteArray());
        assertEquals("image/jpeg", img.headers().firstValue("Content-Type").orElse(""));
        assertEquals(1280, ImageIO.read(new ByteArrayInputStream(img.body())).getWidth());
        assertEquals(200, kirim("PUT", "/api/profil", t, "{\"fotoId\":\"" + id + "\"}").status());
        assertEquals(400, kirim("PUT", "/api/profil", daftar("Pencuri").get("token").asText(), "{\"fotoId\":\"" + id + "\"}").status());
    }

    private HttpResponse<String> unggah(String token, byte[] isi) throws Exception {
        String batas = "----batas" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(("--" + batas + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.png\"\r\nContent-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(isi);
        body.write(("\r\n--" + batas + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/berkas"))
                .header("Authorization", "Bearer " + token).header("Content-Type", "multipart/form-data; boundary=" + batas)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void wargaMemeriksaTimbanganSekaliDanAdminMenanggapi() throws Exception {
        String tw = daftar("Warga Periksa").get("token").asText();
        String lain = daftar("Bukan Pemilik").get("token").asText();
        JsonNode p = buatPenjemputan(tw);
        String alamat = "/api/penjemputan/" + p.get("id") + "/konfirmasi";
        assertEquals(409, kirim("POST", alamat, tw, "{\"sesuai\":true}").status(), "belum ditimbang");
        assertEquals(200, kirim("POST", "/api/penjemputan/timbang", admin, timbang(p, "3")).status());
        assertEquals(400, kirim("POST", alamat, lain, "{\"sesuai\":true}").status());
        assertEquals(400, kirim("POST", alamat, tw, "{\"sesuai\":true,\"nilai\":6}").status());
        assertEquals(400, kirim("POST", alamat, tw, "{\"sesuai\":false}").status(), "keberatan perlu alasan");
        assertEquals("KEBERATAN", kirim("POST", alamat, tw, "{\"sesuai\":false,\"ulasan\":\"Beratnya 4 kg\"}").body().get("konfirmasi").asText());
        assertEquals(409, kirim("POST", alamat, tw, "{\"sesuai\":true,\"nilai\":5}").status());
        assertTrue(kirim("GET", "/api/notifikasi", admin, null).body().toString().contains("Beratnya 4 kg"));
        String tanggapan = "/api/penjemputan/" + p.get("id") + "/tanggapan";
        assertEquals(403, kirim("PUT", tanggapan, tw, "{\"tanggapan\":\"x\"}").status());
        assertEquals(200, kirim("PUT", tanggapan, admin, "{\"tanggapan\":\"Kami timbang ulang besok\"}").status());
        assertTrue(kirim("GET", "/api/penjemputan/ulasan", admin, null).body().toString().contains("Kami timbang ulang besok"));
        assertTrue(kirim("GET", "/api/notifikasi", tw, null).body().toString().contains("Kami timbang ulang besok"));
    }

    @Test
    void setoranLangsungYangDikirimUlangHanyaMenagihSekali() throws Exception {
        JsonNode warga = daftar("Warga Datang");
        String tw = warga.get("token").asText();
        String isi = "{\"userId\":" + warga.get("userId") + ",\"lokasiId\":1,\"kunci\":\"" + UUID.randomUUID() + "\",\"details\":[{\"sampahId\":3,\"berat\":2},{\"sampahId\":1,\"berat\":1.5}]}";
        assertEquals(403, kirim("POST", "/api/penjemputan/langsung", tw, isi).status());
        Hasil a = kirim("POST", "/api/penjemputan/langsung", admin, isi);
        assertEquals(200, a.status(), a.body().toString());
        assertEquals("SELESAI", a.body().get("status").asText());
        assertEquals("LANGSUNG", a.body().get("jenis").asText());
        assertEquals(a.body().get("id"), kirim("POST", "/api/penjemputan/langsung", admin, isi).body().get("id"));
        assertEquals(0, new BigDecimal("-6500").compareTo(kirim("GET", "/api/dompet/saldo", tw, null).body().get("saldo").decimalValue()));
        assertEquals(1, kirim("GET", "/api/penjemputan/my", tw, null).body().size());
        assertEquals(400, kirim("POST", "/api/penjemputan/langsung", admin, "{\"userId\":" + warga.get("userId") + ",\"details\":[{\"sampahId\":3,\"berat\":0}]}").status());
        assertEquals(1, kirim("GET", "/api/penjemputan/my", tw, null).body().size(), "setoran gagal tidak meninggalkan data setengah jadi");
    }

    @Test
    void jemputRutinTerbitSekaliLaluMajuDanDiingatkan() throws Exception {
        JsonNode warga = daftar("Warga Rutin");
        String tw = warga.get("token").asText();
        int hari = LocalDate.now(java.time.ZoneId.of("Asia/Jakarta")).plusDays(1).getDayOfWeek().getValue();
        String isi = "{\"hari\":" + hari + ",\"selangMinggu\":2,\"waktuJemput\":\"08:00-10:00\",\"alamat\":\"Jl. Rutin 1\",\"details\":[{\"sampahId\":3,\"estimasiBerat\":2}]}";
        JsonNode j = kirim("POST", "/api/jadwal-rutin", tw, isi).body();
        LocalDate pertama = LocalDate.parse(j.get("berikutnya").asText());
        rutin.terbitkan();
        rutin.terbitkan();
        JsonNode punya = kirim("GET", "/api/penjemputan/my", tw, null).body();
        assertEquals(1, punya.size());
        assertEquals(pertama.toString(), punya.get(0).get("tanggalJemput").asText());
        assertEquals(j.get("id"), punya.get(0).get("jadwalRutinId"));
        assertEquals(pertama.plusWeeks(2).toString(), kirim("GET", "/api/jadwal-rutin", tw, null).body().get(0).get("berikutnya").asText());

        jdbc.update("UPDATE penjemputan SET created_at = created_at - INTERVAL '1 day' WHERE id = ?", punya.get(0).get("id").asLong());
        rutin.ingatkan();
        rutin.ingatkan();
        int ingat = 0;
        for (JsonNode n : kirim("GET", "/api/notifikasi", tw, null).body()) if (n.get("judul").asText().equals("Besok sampah dijemput")) ingat++;
        assertEquals(1, ingat);

        JsonNode kedua = kirim("POST", "/api/jadwal-rutin", tw, isi.replace("\"hari\":" + hari, "\"mulai\":\"" + pertama.plusWeeks(1) + "\"")).body();
        assertEquals(pertama.plusWeeks(1).toString(), kedua.get("berikutnya").asText());
        assertEquals(hari, kedua.get("hari").asInt());
        assertEquals(400, kirim("POST", "/api/jadwal-rutin", tw, isi.replace("\"hari\":" + hari, "\"mulai\":\"2020-01-01\"")).status());

        String lain = daftar("Warga Usil").get("token").asText();
        assertEquals(400, kirim("DELETE", "/api/jadwal-rutin/" + j.get("id"), lain, null).status());
        assertEquals(403, kirim("GET", "/api/jadwal-rutin", admin, null).status());
        assertEquals(400, kirim("POST", "/api/jadwal-rutin", tw, isi.replace("\"hari\":" + hari, "\"hari\":9")).status());
        assertFalse(kirim("PUT", "/api/jadwal-rutin/" + j.get("id") + "/status", tw, "{\"aktif\":false}").body().get("aktif").asBoolean());
        assertEquals(200, kirim("DELETE", "/api/jadwal-rutin/" + j.get("id"), tw, null).status());
        assertEquals(1, kirim("GET", "/api/penjemputan/my", tw, null).body().size(), "penjemputan yang sudah terbit tetap ada");
    }

    @Test
    void kuisMemberiPoinPalingBanyakSekaliSehari() throws Exception {
        String tw = daftar("Warga Kuis").get("token").asText();
        JsonNode soal = kirim("GET", "/api/kuis", tw, null).body().get("soal");
        var benar = mapper.createObjectNode();
        for (int i = 0; i < 10; i++) benar.put(soal.get(i).get("benda").asText(), soal.get(i).get("kategori").asText());
        var kurang = benar.deepCopy();
        kurang.put(soal.get(0).get("benda").asText(), "SALAH");
        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Future<Hasil>> hasil = new ArrayList<>();
        assertEquals(1, kirim("POST", "/api/kuis/hasil", tw, "{\"jawaban\":" + kurang + "}").body().get("poin").asInt());
        for (int i = 0; i < 4; i++) hasil.add(pool.submit(() -> kirim("POST", "/api/kuis/hasil", tw, "{\"jawaban\":" + benar + "}")));
        for (Future<Hasil> f : hasil) assertEquals(200, f.get().status());
        pool.shutdown();
        assertEquals(2, kirim("GET", "/api/dompet/saldo", tw, null).body().get("poinReward").asInt());
        assertEquals(400, kirim("POST", "/api/kuis/hasil", tw, "{\"jawaban\":{\"Kulit pisang\":\"ORGANIK\"}}").status());
        assertEquals(403, kirim("POST", "/api/kuis/hasil", admin, "{\"jawaban\":" + benar + "}").status());
    }

    @Test
    void pengumumanHanyaSampaiKeSasaranYangAktif() throws Exception {
        JsonNode aktif = daftar("Warga Kabar");
        JsonNode mati = daftar("Warga Mati");
        kirim("PUT", "/api/admin/users/" + mati.get("userId") + "/status", admin, "{\"aktif\":false}");
        String judul = "Libur " + UUID.randomUUID();
        JsonNode p = kirim("POST", "/api/pengumuman", admin, "{\"judul\":\"" + judul + "\",\"isi\":\"Unit tutup hari Senin\",\"sasaran\":\"WARGA\"}").body();
        assertEquals(p.get("penerima").asInt(), jdbc.queryForObject("SELECT COUNT(*) FROM notifikasi WHERE judul = ?", Integer.class, judul));
        assertTrue(kirim("GET", "/api/notifikasi", aktif.get("token").asText(), null).body().toString().contains(judul));
        assertFalse(kirim("GET", "/api/notifikasi", admin, null).body().toString().contains(judul));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM notifikasi WHERE judul = ? AND user_id = ?", Integer.class, judul, mati.get("userId").asLong()));
        assertEquals(400, kirim("POST", "/api/pengumuman", admin, "{\"judul\":\"\",\"isi\":\"x\"}").status());
    }

    @Test
    void leaderboardPublikMenyamarkanNamaDanTanpaSaldo() throws Exception {
        JsonNode u = daftar("Budi Santoso");
        String publik = kirim("GET", "/api/leaderboard", null, null).body().toString();
        assertTrue(publik.contains("Budi S."));
        assertFalse(publik.contains("saldo"));
        for (String p : List.of("HARIAN", "MINGGUAN", "BULANAN", "TAHUNAN")) {
            assertEquals(200, kirim("GET", "/api/leaderboard?periode=" + p, u.get("token").asText(), null).status());
        }
        assertEquals(400, kirim("GET", "/api/leaderboard?periode=NGACO", null, null).status());
        assertEquals(200, kirim("GET", "/api/laporan/lingkungan", null, null).status());
    }

    private BigDecimal saldo(String token) throws Exception {
        return kirim("GET", "/api/dompet/saldo", token, null).body().get("saldo").decimalValue();
    }

    private void samaSaldo(String harap, String token) throws Exception {
        assertEquals(0, new BigDecimal(harap).compareTo(saldo(token)), "saldo " + saldo(token));
    }

    private static String notifikasi(String order, String kode, String jumlah, String kunci) {
        return "{\"order_id\":\"" + order + "\",\"status_code\":\"" + kode + "\",\"gross_amount\":\"" + jumlah + "\",\"transaction_status\":\"settlement\",\"signature_key\":\""
                + com.resik.api.service.Midtrans.sha512(order + kode + jumlah + kunci) + "\"}";
    }

    private static void statusBayar(String order, String status, String kode, String jumlah, String tambahan) {
        statusMidtrans.put(order, "{\"status_code\":\"" + kode + "\",\"transaction_status\":\"" + status + "\",\"order_id\":\"" + order
                + "\",\"gross_amount\":\"" + jumlah + "\",\"currency\":\"IDR\",\"payment_type\":\"qris\"" + tambahan + "}");
    }

    private String orderBaru(String token, int jumlah) throws Exception {
        Hasil h = kirim("POST", "/api/dompet/deposit", token, "{\"jumlah\":" + jumlah + ",\"metode\":\"ONLINE\"}");
        assertEquals(200, h.status(), h.body().toString());
        assertEquals("https://bayar.test/t", h.body().get("urlBayar").asText());
        return jdbc.queryForObject("SELECT order_id FROM dompet_transaksi WHERE id = ?", String.class, h.body().get("id").asLong());
    }

    private long nomor(String order) { return Long.parseLong(order.split("-")[1]); }

    @Test
    void pembayaranOnlineHanyaPercayaTandaTanganDanStatusMidtrans() throws Exception {
        String tw = daftar("Warga Online").get("token").asText();
        String order = orderBaru(tw, 50000);
        JsonNode kiriman = mapper.readTree(snapTerakhir);
        assertEquals(50000, kiriman.at("/transaction_details/gross_amount").asInt());
        assertFalse(kiriman.get("enabled_payments").toString().contains("credit_card"));
        assertEquals("Basic " + Base64.getEncoder().encodeToString("server-uji:".getBytes()), snapOtorisasi);
        String alamat = "/api/pembayaran/midtrans";

        assertEquals(403, kirim("POST", alamat, null, notifikasi(order, "200", "50000.00", "kunci-palsu")).status());
        assertEquals(403, kirim("POST", alamat, null, "{}").status());
        // Tanda tangan sah, tetapi Midtrans sendiri bilang belum dibayar.
        statusBayar(order, "pending", "201", "50000.00", "");
        assertEquals(200, kirim("POST", alamat, null, notifikasi(order, "200", "50000.00", "kunci-baru")).status());
        statusBayar(order, "capture", "200", "50000.00", ",\"fraud_status\":\"challenge\"");
        assertEquals(200, kirim("POST", alamat, null, notifikasi(order, "200", "50000.00", "kunci-baru")).status());
        statusBayar(order, "settlement", "200", "10000.00", "");
        assertEquals(200, kirim("POST", alamat, null, notifikasi(order, "200", "50000.00", "kunci-baru")).status());
        samaSaldo("0", tw);
        assertTrue(kirim("GET", "/api/notifikasi", admin, null).body().toString().contains(order), "jumlah berbeda dilaporkan ke admin");

        assertEquals(409, kirim("PUT", "/api/dompet/deposit/" + nomor(order) + "/terima", admin, null).status(), "admin tidak menerima online secara manual");
        statusBayar(order, "settlement", "200", "50000.00", "");
        ExecutorService pool = Executors.newFixedThreadPool(6);
        List<Future<Integer>> hasil = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            String kunci = i % 2 == 0 ? "kunci-baru" : "kunci-lama";
            hasil.add(pool.submit(() -> kirim("POST", alamat, null, notifikasi(order, "200", "50000.00", kunci)).status()));
        }
        for (Future<Integer> f : hasil) assertEquals(200, f.get());
        pool.shutdown();
        samaSaldo("50000", tw);

        // Refund tidak memotong saldo diam-diam; admin diberi tahu sekali.
        statusBayar(order, "refund", "200", "50000.00", "");
        for (int i = 0; i < 2; i++) kirim("POST", alamat, null, notifikasi(order, "200", "50000.00", "kunci-baru"));
        samaSaldo("50000", tw);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM notifikasi n JOIN users u ON u.id = n.user_id WHERE u.email = ? AND n.pesan LIKE ?", Integer.class,
                ADMIN_EMAIL, "%#" + nomor(order) + " %ditarik kembali%"));
        assertEquals(200, kirim("POST", alamat, null, notifikasi("payment_notif_test_1", "200", "1.00", "kunci-baru")).status(), "tombol uji dashboard");
    }

    @Test
    void pembayaranOnlineTetapMasukWalauNotifikasiHilangAtauTerlambat() throws Exception {
        String tw = daftar("Warga Telat").get("token").asText();
        String lain = daftar("Warga Intip").get("token").asText();
        String a = orderBaru(tw, 20000), b = orderBaru(tw, 30000), c = orderBaru(tw, 40000);
        assertEquals(400, kirim("POST", "/api/dompet/deposit/" + nomor(a) + "/periksa", lain, null).status());
        assertEquals("MENUNGGU", kirim("POST", "/api/dompet/deposit/" + nomor(a) + "/periksa", tw, null).body().get("statusPencairan").asText(), "belum memilih cara bayar");
        statusBayar(a, "settlement", "200", "20000.00", "");
        assertEquals("DITERIMA", kirim("POST", "/api/dompet/deposit/" + nomor(a) + "/periksa", tw, null).body().get("statusPencairan").asText());

        assertEquals(200, kirim("PUT", "/api/dompet/deposit/" + nomor(b) + "/batal", tw, null).status());
        statusBayar(b, "settlement", "200", "30000.00", "");
        statusBayar(c, "expire", "202", "40000.00", "");
        jdbc.update("UPDATE dompet_transaksi SET created_at = created_at - INTERVAL '5 minutes' WHERE order_id IN (?, ?)", b, c);
        pembayaran.periksaBerkala();
        pembayaran.periksaBerkala();
        samaSaldo("50000", tw);
        assertEquals("KEDALUWARSA", jdbc.queryForObject("SELECT status_pencairan FROM dompet_transaksi WHERE order_id = ?", String.class, c));

        snapRusak = true;
        try {
            assertEquals(502, kirim("POST", "/api/dompet/deposit", tw, "{\"jumlah\":50000,\"metode\":\"ONLINE\"}").status());
        } finally {
            snapRusak = false;
        }
        assertEquals("DIBATALKAN", jdbc.queryForObject("SELECT status_pencairan FROM dompet_transaksi ORDER BY id DESC LIMIT 1", String.class));
    }

    @Test
    void transferMemakaiKodeUnikDanBuktiHanyaTerlihatPemilikDanAdmin() throws Exception {
        kirim("PUT", "/api/dompet/rekening", admin, "{\"rekening\":\"Bank Uji 123 a.n. Resik\"}");
        String isi = "{\"jumlah\":70000,\"metode\":\"TRANSFER\"}";
        java.util.Set<BigDecimal> jumlah = new java.util.HashSet<>();
        String tw = null;
        JsonNode d = null;
        for (int i = 0; i < 4; i++) {
            tw = daftar("Warga Kode " + i).get("token").asText();
            d = kirim("POST", "/api/dompet/deposit", tw, isi).body();
            assertEquals(0, new BigDecimal(70000 + d.get("kodeUnik").asInt()).compareTo(d.get("jumlah").decimalValue()));
            assertTrue(d.get("kodeUnik").asInt() >= 1 && d.get("kodeUnik").asInt() <= 999);
            jumlah.add(d.get("jumlah").decimalValue());
        }
        assertEquals(4, jumlah.size(), "jumlah transfer tidak boleh kembar");

        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB), "png", png);
        String berkas = mapper.readTree(unggah(tw, png.toByteArray()).body()).get("id").asText();
        String lain = daftar("Warga Kepo").get("token").asText();
        String alamat = "/api/dompet/deposit/" + d.get("id") + "/bukti", kirimBukti = "{\"berkasId\":\"" + berkas + "\"}";
        assertEquals(400, kirim("PUT", alamat, lain, kirimBukti).status());
        assertEquals(200, kirim("PUT", alamat, tw, kirimBukti).status());
        assertEquals(200, ambilBerkas(berkas, tw));
        assertEquals(200, ambilBerkas(berkas, admin));
        assertEquals(404, ambilBerkas(berkas, lain));
        assertTrue(kirim("GET", "/api/dompet/deposit", admin, null).body().toString().contains(berkas));
        assertEquals(200, kirim("PUT", "/api/dompet/deposit/" + d.get("id") + "/terima", admin, null).status());
        samaSaldo(d.get("jumlah").asText(), tw);
        assertEquals(409, kirim("PUT", alamat, tw, kirimBukti).status(), "bukti tidak bisa diganti setelah diterima");
    }

    private int ambilBerkas(String id, String token) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/berkas/" + id)).header("Authorization", "Bearer " + token).build(),
                HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test
    void tunaiLewatPetugasMasukSekaliDanTercatatSampaiDisetor() throws Exception {
        JsonNode warga = daftar("Warga Tunai");
        String tw = warga.get("token").asText();
        JsonNode pt = petugas();
        String tp = pt.get("token").asText(), petugasLain = petugas().get("token").asText();
        JsonNode p = buatPenjemputan(tw);
        java.util.function.BiFunction<Object, String, String> isi = (j, k) -> "{\"penjemputanId\":" + p.get("id") + ",\"jumlah\":" + j + ",\"kunci\":\"" + k + "\"}";
        String kunci = UUID.randomUUID().toString();
        assertEquals(400, kirim("POST", "/api/dompet/tunai", tp, isi.apply(50000, kunci)).status(), "belum menjadi tugasnya");
        assertEquals(200, kirim("PUT", "/api/penjemputan/" + p.get("id") + "/status", tp, "{\"status\":\"DIPROSES\"}").status());
        assertEquals(403, kirim("POST", "/api/dompet/tunai", tw, isi.apply(50000, kunci)).status());
        assertEquals(403, kirim("POST", "/api/dompet/tunai", admin, isi.apply(50000, kunci)).status());
        assertEquals(400, kirim("POST", "/api/dompet/tunai", petugasLain, isi.apply(50000, kunci)).status());
        for (Object salah : new Object[]{0, -5000, 2000001, 1000.5}) assertEquals(400, kirim("POST", "/api/dompet/tunai", tp, isi.apply(salah, kunci)).status());
        assertEquals(400, kirim("POST", "/api/dompet/tunai", tp, isi.apply(50000, "bukan-uuid")).status());

        long diajukan = kirim("POST", "/api/dompet/deposit", tw, "{\"jumlah\":50000,\"metode\":\"TUNAI\"}").body().get("id").asLong();
        ExecutorService pool = Executors.newFixedThreadPool(5);
        List<Future<Hasil>> hasil = new ArrayList<>();
        for (int i = 0; i < 5; i++) hasil.add(pool.submit(() -> kirim("POST", "/api/dompet/tunai", tp, isi.apply(50000, kunci))));
        for (Future<Hasil> f : hasil) {
            assertEquals(200, f.get().status(), f.get().body().toString());
            assertEquals(diajukan, f.get().body().get("id").asLong(), "pengajuan warga yang sama dipakai, bukan dibuat kembar");
        }
        pool.shutdown();
        samaSaldo("50000", tw);
        assertEquals(409, kirim("PUT", "/api/dompet/deposit/" + diajukan + "/terima", admin, null).status());
        assertEquals(200, kirim("POST", "/api/dompet/tunai", tp, isi.apply(15000, UUID.randomUUID().toString())).status());
        samaSaldo("65000", tw);

        assertEquals(0, new BigDecimal("65000").compareTo(kirim("GET", "/api/dompet/kas/saya", tp, null).body().get("total").decimalValue()));
        assertEquals(403, kirim("GET", "/api/dompet/kas", tp, null).status());
        String setor = "/api/dompet/kas/" + pt.get("userId") + "/setor";
        assertEquals(403, kirim("PUT", setor, tp, "{\"jumlah\":65000}").status(), "petugas tidak bisa menandai setorannya sendiri");
        assertEquals(409, kirim("PUT", setor, admin, "{\"jumlah\":50000}").status());
        assertEquals(200, kirim("PUT", setor, admin, "{\"jumlah\":65000}").status());
        assertEquals(409, kirim("PUT", setor, admin, "{\"jumlah\":65000}").status());
        assertEquals(0, kirim("GET", "/api/dompet/kas/saya", tp, null).body().get("isi").size());
    }

    @Test
    void saldoDariBeberapaJalurBersamaanTidakAdaYangHilang() throws Exception {
        JsonNode warga = daftar("Warga Ramai");
        String tw = warga.get("token").asText(), tp = petugas().get("token").asText();
        JsonNode p = buatPenjemputan(tw);
        assertEquals(200, kirim("PUT", "/api/penjemputan/" + p.get("id") + "/status", tp, "{\"status\":\"DIPROSES\"}").status());
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<Hasil>> hasil = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            hasil.add(pool.submit(() -> kirim("POST", "/api/dompet/tunai", tp, "{\"penjemputanId\":" + p.get("id") + ",\"jumlah\":1000,\"kunci\":\"" + UUID.randomUUID() + "\"}")));
            hasil.add(pool.submit(() -> kirim("PUT", "/api/dompet/topup/" + warga.get("userId"), admin, "{\"jumlah\":1000}")));
        }
        for (Future<Hasil> h : hasil) assertEquals(200, h.get().status(), h.get().body().toString());
        pool.shutdown();
        samaSaldo("20000", tw);
        assertEquals(0, new BigDecimal("20000").compareTo(jdbc.queryForObject("SELECT saldo FROM dompet_digital WHERE user_id = ?", BigDecimal.class, warga.get("userId").asLong())));
    }

    @Test
    void masukDenganNomorWaAtauUsername() throws Exception {
        String ekor = String.valueOf(10_000_000 + (int) (Math.random() * 80_000_000));
        String email = UUID.randomUUID() + "@warga.test", nama = "warga" + ekor;
        String badan = "{\"nama\":\"Warga WA\",\"email\":\"" + email + "\",\"password\":\"" + SANDI + "\",\"noTelp\":\"0812-" + ekor + "\",\"username\":\"" + nama.toUpperCase() + "\"}";
        Hasil a = kirim("POST", "/api/auth/register", null, badan);
        assertEquals(200, a.status(), a.body().toString());
        for (String cara : List.of(email, email.toUpperCase(), "0812" + ekor, "+62 812 " + ekor, "62812" + ekor, "812" + ekor, nama, nama.toUpperCase())) {
            Hasil h = login(cara, SANDI);
            assertEquals(200, h.status(), cara);
            assertEquals(a.body().get("userId"), h.body().get("userId"));
        }
        String baru = badan.replace(email, UUID.randomUUID() + "@warga.test");
        assertEquals(409, kirim("POST", "/api/auth/register", null, baru).status(), "nomor kembar");
        assertEquals(409, kirim("POST", "/api/auth/register", null, baru.replace("0812-" + ekor, "")).status(), "username kembar");
        for (String salah : List.of("ab", "1abc", "a b c", "a@b.c", "drop'table")) {
            assertEquals(400, kirim("PUT", "/api/profil", a.body().get("token").asText(), "{\"username\":\"" + salah + "\"}").status(), salah);
        }
        // Menulis nomor dengan bentuk lain tidak memberi jatah tebakan baru.
        for (int i = 0; i < 5; i++) assertEquals(401, login(i % 2 == 0 ? "0812" + ekor : "+62812" + ekor, "salah-sekali").status());
        assertEquals(429, login("62812" + ekor, "salah-sekali").status());
        assertEquals(200, kirim("POST", "/api/auth/lupa-password", null, "{\"email\":\"" + nama + "\"}").status());
        assertTrue(jdbc.queryForObject("SELECT reset_diminta_at IS NOT NULL FROM users WHERE email = ?", Boolean.class, email));
    }

    private String tokenGoogle(String sub, String email, java.util.function.Consumer<io.jsonwebtoken.JwtBuilder> ubah) throws Exception {
        String nonce = kirim("GET", "/api/auth/google/nonce", null, null).body().get("nonce").asText();
        var b = Jwts.builder().header().keyId("k1").and().issuer("https://accounts.google.com").audience().add("klien-uji").and().subject(sub)
                .claim("email", email).claim("email_verified", true).claim("name", "Warga Google").claim("nonce", nonce)
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(KUNCI_GOOGLE.getPrivate());
        if (ubah != null) ubah.accept(b);
        return b.compact();
    }

    private Hasil masukGoogle(String token) throws Exception {
        return kirim("POST", "/api/auth/google", null, "{\"idToken\":\"" + token + "\"}");
    }

    @Test
    void loginGoogleMemeriksaTokenDanTidakMengambilAkunLama() throws Exception {
        String sub = UUID.randomUUID().toString(), email = sub + "@gmail.test";
        String sah = tokenGoogle(sub, email, null);
        Hasil a = masukGoogle(sah);
        assertEquals(200, a.status(), a.body().toString());
        assertEquals("MASYARAKAT", a.body().get("role").asText());
        assertEquals(401, masukGoogle(sah).status(), "token yang sama tidak bisa dipakai ulang");
        assertEquals(a.body().get("userId"), masukGoogle(tokenGoogle(sub, email, null)).body().get("userId"));
        KeyPair palsu = Jwts.SIG.RS256.keyPair().build();
        assertEquals(401, masukGoogle(tokenGoogle(sub, email, b -> b.signWith(palsu.getPrivate()))).status());
        assertEquals(401, masukGoogle(tokenGoogle(sub, email, b -> b.issuer("https://jahat.test"))).status());
        assertEquals(401, masukGoogle(tokenGoogle(sub, email, b -> b.audience().add("lain").and().audience().remove("klien-uji"))).status());
        assertEquals(401, masukGoogle(tokenGoogle(sub, email, b -> b.expiration(new Date(System.currentTimeMillis() - 120_000)))).status());
        assertEquals(401, masukGoogle(tokenGoogle(sub, email, b -> b.claim("nonce", "karangan"))).status());
        assertEquals(401, masukGoogle(tokenGoogle(sub, email, b -> b.claim("email_verified", false))).status());

        JsonNode lama = daftar("Warga Lama");
        String tl = lama.get("token").asText(), sub2 = UUID.randomUUID().toString();
        assertEquals(409, masukGoogle(tokenGoogle(sub2, lama.get("email").asText(), null)).status(), "akun lama tidak disambungkan diam-diam");
        assertEquals(400, kirim("POST", "/api/profil/google", tl, "{\"idToken\":\"" + tokenGoogle(sub2, "x@gmail.test", null) + "\",\"password\":\"salah-sekali\"}").status());
        assertEquals(200, kirim("POST", "/api/profil/google", tl, "{\"idToken\":\"" + tokenGoogle(sub2, "x@gmail.test", null) + "\",\"password\":\"" + SANDI + "\"}").status());
        assertEquals(lama.get("userId"), masukGoogle(tokenGoogle(sub2, "x@gmail.test", null)).body().get("userId"));

        // Akun Google belum punya password: tidak bisa diputus sebelum pemiliknya membuat password.
        String tg = a.body().get("token").asText();
        assertEquals(409, kirim("DELETE", "/api/profil/google", tg, null).status());
        Hasil ganti = kirim("PUT", "/api/profil/password", tg, "{\"passwordBaru\":\"" + SANDI + "\"}");
        assertEquals(200, ganti.status(), ganti.body().toString());
        assertEquals(200, login(email, SANDI).status());
        assertEquals(200, kirim("DELETE", "/api/profil/google", ganti.body().get("token").asText(), null).status());
    }

    @Test
    void hapusAkunMembersihkanDataDanMengembalikanSaldo() throws Exception {
        JsonNode u = daftar("Zulaikha Unik");
        String t = u.get("token").asText();
        long id = u.get("userId").asLong();
        String hapus = "{\"password\":\"" + SANDI + "\",\"rekening\":\"BCA 77\"}";
        JsonNode p = buatPenjemputan(t);
        assertEquals(409, kirim("POST", "/api/profil/hapus", t, hapus).status(), "masih ada penjemputan");
        assertEquals(200, kirim("POST", "/api/penjemputan/" + p.get("id") + "/batal", t, null).status());
        kirim("PUT", "/api/dompet/topup/" + id, admin, "{\"jumlah\":12000}");
        kirim("POST", "/api/chat", t, "{\"pesan\":\"rahasia saya\"}");
        assertEquals(400, kirim("POST", "/api/profil/hapus", t, "{\"password\":\"salah-sekali\",\"rekening\":\"BCA 77\"}").status());
        assertEquals(400, kirim("POST", "/api/profil/hapus", t, "{\"password\":\"" + SANDI + "\"}").status(), "saldo butuh rekening");
        assertEquals(409, kirim("POST", "/api/profil/hapus", admin, hapus).status());
        Hasil h = kirim("POST", "/api/profil/hapus", t, hapus);
        assertEquals(200, h.status(), h.body().toString());
        assertEquals(401, kirim("GET", "/api/user/me", t, null).status());
        assertEquals(401, login(u.get("email").asText(), SANDI).status());
        String sisa = kirim("GET", "/api/admin/users", admin, null).body().toString();
        assertFalse(sisa.contains("Zulaikha"));
        assertFalse(sisa.contains(u.get("email").asText()));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM chat WHERE user_id = ?", Integer.class, id));
        assertEquals("Dihapus", jdbc.queryForObject("SELECT alamat FROM penjemputan WHERE user_id = ?", String.class, id));
        long pid = jdbc.queryForObject("SELECT t.id FROM dompet_transaksi t JOIN dompet_digital d ON d.id = t.dompet_id WHERE d.user_id = ? AND t.jenis = 'DEBIT'", Long.class, id);
        assertEquals(409, kirim("PUT", "/api/dompet/pencairan/" + pid + "/tolak", admin, null).status());
        assertEquals(200, kirim("PUT", "/api/dompet/pencairan/" + pid + "/bayar", admin, null).status());
        assertEquals(200, kirim("POST", "/api/auth/register", null, "{\"nama\":\"Baru\",\"email\":\"" + u.get("email").asText() + "\",\"password\":\"" + SANDI + "\"}").status(), "email boleh dipakai lagi");
    }

    @Test
    void halamanUmumBisaDibukaTanpaLogin() throws Exception {
        for (String h : List.of("/privasi", "/hapus-akun", "/pembayaran/selesai")) {
            var r = http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + h)).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, r.statusCode(), h);
            assertTrue(r.headers().firstValue("Content-Type").orElse("").startsWith("text/html"));
        }
        JsonNode s = kirim("GET", "/api/pengaturan/publik", null, null).body();
        assertTrue(s.get("pembayaranOnline").asBoolean());
        assertEquals("klien-uji", s.get("googleClientId").asText());
        assertFalse(s.toString().contains("server-uji"));
    }
}
