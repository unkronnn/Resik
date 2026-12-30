package com.resik.api.lokal;

import com.resik.api.ResikApiApplication;
import com.resik.api.dto.AuthDtos.RegisterRequest;
import com.resik.api.dto.PenjemputanDtos.*;
import com.resik.api.entity.Penjemputan;
import com.resik.api.repository.UserRepository;
import com.resik.api.service.*;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Backend lokal untuk pengembangan, tanpa Docker maupun PostgreSQL terpasang:
 * mvn test-compile exec:java (lihat README). Database sementara dan hilang saat proses dimatikan.
 * Akun di bawah hanya ada di database sementara ini.
 */
public final class ServerLokal {

    public static final String SANDI = "ResikLokal-2026";

    private ServerLokal() { }

    public static void main(String[] args) throws Exception {
        EmbeddedPostgres pg = EmbeddedPostgres.start();
        String tiruan = MidtransTiruan.jalankan(8082, "http://127.0.0.1:" + System.getProperty("port", "8081"), "lokal");
        ConfigurableApplicationContext ctx = new SpringApplication(ResikApiApplication.class).run(
                "--server.port=" + System.getProperty("port", "8081"),
                "--server.address=127.0.0.1",
                "--spring.datasource.url=" + pg.getJdbcUrl("postgres", "postgres"),
                "--jwt.secret=" + UUID.randomUUID() + UUID.randomUUID(),
                "--resik.admin.email=admin@lokal.test",
                "--resik.admin.password=" + SANDI,
                "--resik.midtrans.server-key=lokal", "--resik.midtrans.snap-url=" + tiruan, "--resik.midtrans.api-url=" + tiruan);
        isiContoh(ctx);
        System.out.println("SERVER LOKAL SIAP");
        Thread.currentThread().join();
    }

    private static void isiContoh(ConfigurableApplicationContext ctx) {
        JdbcTemplate db = ctx.getBean(JdbcTemplate.class);
        AuthService auth = ctx.getBean(AuthService.class);
        PenjemputanService jemput = ctx.getBean(PenjemputanService.class);
        DompetService dompet = ctx.getBean(DompetService.class);
        VoucherService voucher = ctx.getBean(VoucherService.class);
        UserRepository users = ctx.getBean(UserRepository.class);

        String[] nama = {"Rina Marlina", "Budi Santoso", "Dewi Anggraini", "Andi Saputra", "Siti Nurhaliza", "Joko Prasetyo"};
        List<Long> warga = new ArrayList<>();
        for (String n : nama) {
            String email = n.split(" ")[0].toLowerCase() + "@lokal.test";
            warga.add(auth.register(new RegisterRequest(n, email, SANDI, "Jl. Merdeka No. " + (10 + warga.size()), "0812000000" + warga.size(), null)).userId());
        }
        String hash = users.findById(warga.get(0)).orElseThrow().getPassword();
        db.update("UPDATE users SET email = 'petugas@lokal.test', password = ?, wajib_ganti_password = FALSE WHERE email = 'petugas@resik.id'", hash);
        Long petugas = users.findByEmail("petugas@lokal.test").orElseThrow().getId();
        db.update("UPDATE lokasi_bank_sampah SET komisi_persen = 5, kapasitas_harian = 40, rekening = 'Rekening contoh', pengelola = 'Pengelola contoh'");
        db.update("INSERT INTO lokasi_bank_sampah (nama, alamat, is_active, status, pengelola) VALUES ('Bank Sampah Mekar Jaya', 'Jl. Kenanga No. 7, Bogor', FALSE, 'MENUNGGU', 'Ibu Ratna')");

        dompet.setRekening("Bank Contoh 000-000-000 a.n. Bank Sampah Resik");
        int[] isiSaldo = {250_000, 300_000, 200_000, 250_000, 150_000, 300_000};
        for (int i = 0; i < isiSaldo.length; i++) dompet.topup(warga.get(i), new BigDecimal(isiSaldo[i]), "Isi saldo");

        String[] jam = {"08:00-10:00", "10:00-12:00", "13:00-15:00"};
        for (int i = 0; i < 34; i++) {
            Long u = warga.get((i * 7 + i / 4) % warga.size());
            Penjemputan p = jemput.createPenjemputan(u, new CreateRequest(LocalDate.now().plusDays(i % 3), jam[i % 3],
                    "Jl. Merdeka No. " + (10 + i) + ", Jakarta", "Pagar hijau", new BigDecimal("-6.2" + (i % 9)), new BigDecimal("106.8" + (i % 9)),
                    List.of(new DetailRequest(1L + i % 10, new BigDecimal(2 + i % 5)), new DetailRequest(1L + (i * 3 + 2) % 10, new BigDecimal("1.5")))));
            if (i >= 30) continue;
            jemput.assignPetugas(p.getId(), petugas);
            if (i >= 27) continue;
            jemput.updateStatus(p.getId(), Penjemputan.PenjemputanStatus.DIPROSES);
            if (i >= 25) continue;
            List<Long> detail = db.queryForList("SELECT id FROM detail_penjemputan WHERE penjemputan_id = ? ORDER BY id", Long.class, p.getId());
            jemput.timbangSampah(new TimbangRequest(p.getId(), List.of(
                    new TimbangDetail(detail.get(0), new BigDecimal(3 + (i * 7) % 11)), new TimbangDetail(detail.get(1), new BigDecimal("2.4")))));
            int mundur = 25 - i;
            db.update("UPDATE penjemputan SET tanggal_jemput = CURRENT_DATE - ?, created_at = created_at - make_interval(days => ?) WHERE id = ?", mundur, mundur, p.getId());
            db.update("UPDATE transaksi SET tanggal = tanggal - make_interval(days => ?) WHERE penjemputan_id = ?", mundur, p.getId());
        }
        db.update("UPDATE users SET username = split_part(email, '@', 1) WHERE email LIKE '%@lokal.test'");
        Object transfer = dompet.ajukanDeposit(warga.get(0), new BigDecimal("50000"), "TRANSFER").get("id");
        dompet.pasangBukti((Long) transfer, warga.get(0), ctx.getBean(BerkasService.class).simpan(warga.get(0), contohBukti()));
        List<java.util.Map<String, Object>> jalan = db.queryForList("SELECT id FROM penjemputan WHERE status = 'DIPROSES' AND petugas_id = ? ORDER BY id LIMIT 2", petugas);
        int[] tunai = {35_000, 60_000};
        for (int i = 0; i < jalan.size(); i++) ctx.getBean(KasPetugasService.class).terimaTunai(petugas, (Long) jalan.get(i).get("id"), new BigDecimal(tunai[i]), UUID.randomUUID().toString());
        dompet.ajukanDeposit(warga.get(1), new BigDecimal("100000"), "TUNAI");
        voucher.simpan(null, new VoucherService.VoucherRequest("Tas Belanja Kain", "Ambil di unit bank sampah terdekat.", 40, 25, true));
        voucher.simpan(null, new VoucherService.VoucherRequest("Bibit Tanaman", "Pilih cabai, tomat, atau terong.", 25, 60, true));
        voucher.simpan(null, new VoucherService.VoucherRequest("Komposter Mini 10 L", "Untuk sisa dapur sehari-hari.", 250, 8, true));
        ctx.getBean(ChatService.class).sendMessage(warga.get(1), "USER", "Selamat pagi, apakah botol kaca pecah bisa disetor?");
        ctx.getBean(ChatService.class).sendMessage(warga.get(0), "USER", "Petugas sudah berangkat, ya?");
        ctx.getBean(ChatService.class).sendMessage(warga.get(0), "ADMIN", "Sudah, perkiraan tiba 20 menit lagi.");
        ctx.getBean(AkunService.class).mintaReset("joko@lokal.test");

        SetoranService setoran = ctx.getBean(SetoranService.class);
        Object[][] ulasan = {{true, 5, "Petugasnya ramah dan timbangannya diperlihatkan."}, {true, 4, null}, {false, null, "Di rumah saya timbang 6 kg, tetapi tercatat kurang."}, {true, 5, "Datang tepat waktu."}};
        List<java.util.Map<String, Object>> selesai = db.queryForList("SELECT id, user_id FROM penjemputan WHERE status = 'SELESAI' ORDER BY id LIMIT 4");
        for (int i = 0; i < selesai.size(); i++) setoran.konfirmasi((Long) selesai.get(i).get("id"), (Long) selesai.get(i).get("user_id"),
                new SetoranService.KonfirmasiRequest((Boolean) ulasan[i][0], (Integer) ulasan[i][1], (String) ulasan[i][2]));
        ctx.getBean(JadwalRutinService.class).buat(warga.get(0), new JadwalRutinService.Permintaan(6, null, 1, "08:00-10:00", "Jl. Merdeka No. 10, Jakarta", null, null, null,
                List.of(new DetailRequest(3L, new BigDecimal("2")), new DetailRequest(5L, new BigDecimal("1.5")))));
        ctx.getBean(PengumumanService.class).kirim(new PengumumanService.Permintaan("Unit pusat libur 1 Januari", "Penjemputan berjalan lagi 2 Januari.", "WARGA"), "admin@lokal.test");
    }

    private static byte[] contohBukti() {
        var g = new java.awt.image.BufferedImage(540, 760, java.awt.image.BufferedImage.TYPE_INT_RGB);
        var p = g.createGraphics();
        p.setColor(java.awt.Color.WHITE);
        p.fillRect(0, 0, 540, 760);
        p.setColor(java.awt.Color.DARK_GRAY);
        p.setFont(p.getFont().deriveFont(30f));
        p.drawString("CONTOH BUKTI TRANSFER", 60, 120);
        p.drawString("Bukan transaksi asli", 60, 180);
        p.dispose();
        var o = new java.io.ByteArrayOutputStream();
        try { javax.imageio.ImageIO.write(g, "png", o); } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
        return o.toByteArray();
    }
}
