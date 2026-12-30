package com.resik.admin.ui.halaman;

import com.fasterxml.jackson.databind.JsonNode;
import com.resik.admin.config.AppConfig;
import com.resik.admin.model.Penjemputan;
import com.resik.admin.service.ApiService;
import com.resik.admin.ui.design.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class BerandaHalaman extends Halaman {

    private record Data(List<Penjemputan> jemput, JsonNode ringkasan, List<JsonNode> stok, int deposit, int unit, int reset, int keberatan) { }

    public BerandaHalaman(Konteks k) {
        super(k, sapaan(), DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", F.ID).format(LocalDate.now()),
                Ui.button("Pindai kode QR", "btn-secondary", e -> k.buka().accept("penjemputan#qr")),
                Ui.button("Tambah penjemputan", "btn-primary", e -> k.buka().accept("penjemputan#baru")));
    }

    private static String sapaan() {
        int j = LocalTime.now().getHour();
        String w = j < 11 ? "pagi" : j < 15 ? "siang" : j < 18 ? "sore" : "malam";
        String n = AppConfig.userName == null ? "" : ", " + AppConfig.userName.split(" ")[0];
        return "Selamat " + w + n;
    }

    @Override public void muat() {
        ambil(() -> {
            int deposit = 0, unit = 0, reset = 0, keberatan = 0;
            if (k.admin()) {
                for (JsonNode n : ApiService.daftar("/penjemputan/ulasan")) if (UlasanHalaman.perluDitanggapi(n)) keberatan++;
                for (JsonNode n : ApiService.daftar("/dompet/deposit")) if (F.s(n, "statusPencairan").equals("MENUNGGU")) deposit++;
                for (JsonNode n : ApiService.daftar("/lokasi/all")) if (F.s(n, "status").equals("MENUNGGU")) unit++;
                for (JsonNode n : ApiService.daftar("/admin/users")) if (!F.s(n, "resetDimintaAt").isEmpty()) reset++;
            }
            return new Data(ApiService.getPenjemputan(), ApiService.get("/laporan/ringkasan"), ApiService.daftar("/stok"), deposit, unit, reset, keberatan);
        }, this::tampil);
    }

    private void tampil(Data d) {
        LocalDate hariIni = LocalDate.now();
        long menunggu = d.jemput.stream().filter(p -> "MENUNGGU".equals(p.getStatus())).count();
        long jalan = d.jemput.stream().filter(p -> ("DIJADWALKAN".equals(p.getStatus()) || "DIPROSES".equals(p.getStatus()))
                && p.getTanggalJemput() != null && !p.getTanggalJemput().isAfter(hariIni)).count();

        VBox stok = Ui.card();
        stok.getChildren().addAll(Ui.cardHeader("Stok gudang", null),
                new TumpukanBal(d.stok.stream().map(n -> new TumpukanBal.Isi(F.s(n, "kategori"), n.path("stokKg").asDouble())).toList()));
        stok.getStyleClass().add("kartu-klik");
        stok.setOnMouseClicked(e -> k.buka().accept("stok"));

        VBox tugas = Ui.card();
        tugas.setSpacing(8);
        tugas.getChildren().add(Ui.cardHeader("Perlu ditindak", null));
        List<Node> t = new ArrayList<>();
        if (menunggu > 0) t.add(tugas((int) menunggu, "menunggu petugas", Icon.PICKUP, "penjemputan"));
        if (jalan > 0) t.add(tugas((int) jalan, "harus selesai hari ini", Icon.RIWAYAT, "jadwal"));
        if (d.keberatan > 0) t.add(tugas(d.keberatan, "warga keberatan", Icon.BINTANG, "ulasan"));
        if (d.deposit > 0) t.add(tugas(d.deposit, "isi saldo menunggu", Icon.WALLET, "dompet"));
        if (d.unit > 0) t.add(tugas(d.unit, "unit perlu disetujui", Icon.LOKASI, "unit"));
        if (d.reset > 0) t.add(tugas(d.reset, "warga lupa password", Icon.USERS, "users"));
        if (k.chat().belumDibaca.get() > 0) t.add(tugasPesan());
        if (t.isEmpty()) tugas.getChildren().add(new EmptyState("Semua beres", "Tidak ada yang menunggu tindakan Anda."));
        else { tugas.getChildren().addAll(t); Gerak.masuk(t); }
        List<StatCard> angka = List.of(
                new StatCard("Sampah terkumpul", d.ringkasan.path("totalSampahKg").asDouble(), F::kg,
                        "Mencegah sekitar " + F.kg(d.ringkasan.path("estimasiCO2Reduction").asDouble()) + " CO2").klik(() -> k.buka().accept("laporan")),
                new StatCard("Biaya diterima", d.ringkasan.path("totalPembayaran").asDouble(), F::rp,
                        "Dari " + F.bulat(d.ringkasan.path("totalTransaksi").asDouble()) + " setoran").klik(() -> k.buka().accept("dompet")),
                new StatCard("Pengguna terdaftar", d.ringkasan.path("totalUser").asDouble(), F::bulat,
                        F.bulat(d.ringkasan.path("totalPenjemputan").asDouble()) + " penjemputan sejak awal").klik(() -> k.buka().accept("peringkat")));

        List<String> label = new ArrayList<>();
        double[] kg = new double[14];
        for (int i = 0; i < 14; i++) {
            LocalDate tgl = hariIni.minusDays(13 - i);
            label.add(tgl.getDayOfMonth() + "/" + tgl.getMonthValue());
            kg[i] = d.jemput.stream().filter(p -> "SELESAI".equals(p.getStatus()) && tgl.equals(p.getTanggalJemput())).mapToDouble(F::berat).sum();
        }
        VBox grafik = new VBox(14, Ui.heading("Setoran 14 hari terakhir"), new GrafikLorek(label, kg, F::kg));
        VBox terbaru = new VBox(4, Ui.heading("Penjemputan terbaru"));
        d.jemput.stream().limit(5).forEach(p -> {
            Label n = Ui.heading(F.warga(p));
            VBox v = new VBox(1, n, Ui.subtle(F.tgl(p.getTanggalJemput()) + ", " + (p.diantar() ? "diantar" : p.getWaktuJemput() == null ? "jam bebas" : p.getWaktuJemput())));
            HBox r = new HBox(11, Ui.avatar(F.warga(p), 34), v, Ui.spacer(), Ui.statusBadge(p.getStatus()));
            r.setAlignment(Pos.CENTER_LEFT);
            r.getStyleClass().add("feed-row");
            r.setOnMouseClicked(e -> k.buka().accept("penjemputan#" + p.getId()));
            terbaru.getChildren().add(r);
        });
        VBox hitam = new VBox(Ui.responsiveSplit(grafik, terbaru, lebar(), 820, 60));
        hitam.getStyleClass().add("panel-hitam");
        isi(hariIni(d.jemput, hariIni), Ui.responsiveThreeCol(List.of(stok, tugas, capaian(d.jemput, hariIni)), lebar()),
                Ui.responsiveThreeCol(angka, lebar()), hitam);
    }

    private static Node capaian(List<Penjemputan> semua, LocalDate hariIni) {
        LocalDate senin = hariIni.with(java.time.DayOfWeek.MONDAY);
        List<Penjemputan> minggu = semua.stream().filter(p -> p.getTanggalJemput() != null && !p.diantar() && !"DIBATALKAN".equals(p.getStatus())
                && !p.getTanggalJemput().isBefore(senin) && p.getTanggalJemput().isBefore(senin.plusDays(7))).toList();
        long beres = minggu.stream().filter(p -> "SELESAI".equals(p.getStatus())).count();
        double kg = minggu.stream().filter(p -> "SELESAI".equals(p.getStatus())).mapToDouble(F::berat).sum();
        double bagian = minggu.isEmpty() ? 0 : beres / (double) minggu.size();
        Label persen = new Label();
        persen.getStyleClass().add("angka-besar");
        persen.setMinHeight(Region.USE_PREF_SIZE);
        Gerak.hitung(persen, bagian * 100, v -> Math.round(v) + "%");
        Label rinci = new Label(minggu.isEmpty() ? "Belum ada jadwal" : beres + " dari " + minggu.size() + " selesai, " + F.kg(kg) + " terkumpul");
        rinci.getStyleClass().add("redup");
        rinci.setWrapText(true);
        VBox v = new VBox(10, Ui.heading("Penjemputan minggu ini"), Ui.vSpacer(), persen, new Batang(bagian, Theme.LIME, 46).diHitam(), rinci);
        v.getStyleClass().add("panel-hitam");
        v.setMinWidth(0);
        return v;
    }

    private Node hariIni(List<Penjemputan> semua, LocalDate tgl) {
        List<Penjemputan> d = JadwalHalaman.padaHari(semua, tgl);
        VBox v = Ui.card();
        HBox atas = Ui.row(8);
        atas.getChildren().addAll(Ui.heading("Rute hari ini"), Ui.muted(d.isEmpty() ? "" : d.size() + " penjemputan"), Ui.spacer(),
                Ui.button(d.size() > 8 ? "Lihat " + d.size() + " penjemputan" : "Buka jadwal", "btn-ghost", e -> k.buka().accept("jadwal")));
        v.getChildren().addAll(atas, d.isEmpty() ? Ui.muted("Belum ada penjemputan untuk hari ini.")
                : JadwalHalaman.garisWaktu(d.stream().limit(8).toList(), tgl, id -> k.buka().accept("penjemputan#" + id)));
        return v;
    }
    /** Ikut berubah saat pesan dibaca lewat kartu pesan, tanpa memuat ulang Beranda. */
    private Node tugasPesan() {
        Label n = new Label();
        n.textProperty().bind(k.chat().belumDibaca.asString());
        Node h = tugas(n, "pesan belum dibaca", Icon.CHAT, "chat");
        h.visibleProperty().bind(k.chat().belumDibaca.greaterThan(0));
        h.managedProperty().bind(h.visibleProperty());
        return h;
    }

    private Node tugas(int jumlah, String teks, Icon ikon, String tujuan) {
        Label n = new Label();
        Gerak.hitung(n, jumlah, F::bulat);
        return tugas(n, teks, ikon, tujuan);
    }

    private Node tugas(Label n, String teks, Icon ikon, String tujuan) {
        StackPane kotak = new StackPane(ikon.node(16));
        kotak.getStyleClass().add("ikon-kotak");
        kotak.setMinSize(34, 34);
        kotak.setMaxSize(34, 34);
        n.setStyle("-fx-font-size: 18px;");
        n.setMinWidth(Region.USE_PREF_SIZE);
        Label l = new Label(teks);
        l.setMinWidth(0);
        HBox h = Ui.rowCard(10);
        h.getChildren().addAll(kotak, n, l, Ui.spacer(), Icon.ARROW_RIGHT.node(14));
        h.setAlignment(Pos.CENTER_LEFT);
        h.setStyle("-fx-cursor: hand; -fx-padding: 5 16 5 6; -fx-background-radius: 14; -fx-border-radius: 14;");
        h.setOnMouseClicked(e -> k.buka().accept(tujuan));
        return h;
    }
}