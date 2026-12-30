package com.resik.admin.ui.halaman;

import com.fasterxml.jackson.databind.JsonNode;
import com.resik.admin.config.AppConfig;
import com.resik.admin.dao.TransaksiDAO;
import com.resik.admin.model.Penjemputan;
import com.resik.admin.service.*;
import com.resik.admin.ui.design.*;
import com.resik.admin.util.FormValidator;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
public final class LaporanHalaman extends Halaman {

    private final TransaksiDAO dao = new TransaksiDAO();
    private final LaporanService layanan = new LaporanService();
    private LocalDate mulai = LocalDate.now().minusDays(29);
    private LocalDate akhir = LocalDate.now();
    private String unit = "";

    public LaporanHalaman(Konteks k) { super(k, "Laporan", "Ringkasan setoran per periode, siap diekspor ke CSV atau PDF."); }

    private record Data(List<Penjemputan> jemput, List<JsonNode> performa) { }

    @Override public void muat() { ambil(() -> new Data(ApiService.getPenjemputan(), ApiService.daftar("/lokasi/performa?sejak=" + mulai)), this::tampil); }

    private void tampil(Data d) {
        List<Penjemputan> saring = dao.getByPeriode(d.jemput, mulai, akhir, p -> unit.isEmpty() || p.getLokasi() != null && unit.equals(String.valueOf(p.getLokasi().id())));
        var r = dao.getRingkasanPeriode(saring);
        Map<String, String> opsi = Formulir.opsi("", "Semua unit");
        opsi.putAll(Formulir.opsi(d.performa, n -> F.s(n, "lokasiId"), n -> F.s(n, "nama")));
        ComboBox<String> pilihUnit = Ui.comboBox();
        pilihUnit.getItems().setAll(opsi.keySet());
        pilihUnit.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(String s) { return opsi.getOrDefault(s, ""); }
            @Override public String fromString(String s) { return s; }
        });
        pilihUnit.setValue(unit);
        pilihUnit.setOnAction(e -> { unit = pilihUnit.getValue(); tampil(d); });
        DatePicker a = Ui.datePicker(), b = Ui.datePicker();
        a.setValue(mulai); b.setValue(akhir);
        a.setPrefWidth(138); b.setPrefWidth(138);
        a.setEditable(false); b.setEditable(false);
        Runnable terapkan = () -> {
            try { layanan.validasiPeriode(a.getValue(), b.getValue()); } catch (IllegalArgumentException ex) { Lembar.gagal(ex.getMessage()); return; }
            mulai = a.getValue(); akhir = b.getValue();
            muat();
        };
        FlowPane alat = Ui.toolbar(Ui.muted("Dari"), a, Ui.muted("sampai"), b, Ui.button("Terapkan", "btn-primary", e -> terapkan.run()), pilihUnit,
                Ui.button("Ekspor CSV", "btn-secondary", e -> ekspor(saring, r, opsi.get(unit), "csv")), Ui.button("Ekspor PDF", "btn-secondary", e -> ekspor(saring, r, opsi.get(unit), "pdf")));

        List<StatCard> angka = List.of(new StatCard("Penjemputan selesai", r.totalSelesai(), F::bulat, "Dari " + r.totalTransaksi() + " permintaan"),
                new StatCard("Berat setoran", r.totalKg(), F::kg, "Mencegah sekitar " + F.kg(r.estimasiCo2Kg()) + " CO2"),
                new StatCard("Biaya diterima", r.totalPembayaran().doubleValue(), F::rp, "Dipotong dari saldo warga"));

        Map<String, Double> kg = new LinkedHashMap<>();
        for (String s : List.of("ORGANIK", "ANORGANIK", "B3", "RESIDU")) kg.put(s, 0.0);
        for (Penjemputan p : saring) if ("SELESAI".equals(p.getStatus()) && p.getDetailList() != null) for (var x : p.getDetailList())
            if (x.getSampah() != null && x.getBeratAktual() != null) kg.merge(x.getSampah().getKategori(), x.getBeratAktual().doubleValue(), Double::sum);
        VBox grafik = Ui.card();
        grafik.getChildren().add(Ui.cardHeader("Berat per kategori", "Hanya setoran yang sudah ditimbang, dalam kg"));
        if (r.totalSelesai() == 0) grafik.getChildren().add(new EmptyState("Belum ada setoran selesai", "Pilih rentang tanggal lain."));
        else {
            var kolom = new AnalyticsCharts.CategoryColumnChart(kg.entrySet().stream().map(e -> new AnalyticsCharts.CategoryBar(F.rapi(e.getKey()), Math.round(e.getValue() * 10) / 10.0, Theme.kategori(e.getKey()), F.kg(e.getValue()))).toList());
            kolom.setPrefHeight(230);
            Gerak.sapu(kolom);
            grafik.getChildren().add(kolom);
        }
        Tabel<JsonNode> u = new Tabel<JsonNode>("Belum ada unit", "").kolom("Unit", 2, n -> F.s(n, "nama")).angka("Setoran", 0.8, n -> F.s(n, "setoran"))
                .angka("Berat", 0.9, n -> F.kg(n.path("totalKg").asDouble())).angka("Komisi", 1, n -> F.rp(n.path("komisi").asDouble()));
        u.isi(d.performa);
        Tabel<Penjemputan> t = new Tabel<Penjemputan>("Tidak ada data", "Tidak ada penjemputan pada periode ini.")
                .kolom("Tanggal", 1, p -> F.tgl(p.getTanggalJemput())).kolom("Warga", 1.4, F::warga).kolom("Unit", 1.6, p -> p.getLokasi() == null ? "Belum ditentukan" : p.getLokasi().nama())
                .angka("Berat", 0.9, p -> F.kg(F.berat(p))).angka("Biaya", 1.1, p -> F.rp(p.biaya())).status("Status", 1.1, Penjemputan::getStatus);
        t.isi(saring);
        isi(alat, Ui.responsiveThreeCol(angka, lebar()), Ui.responsiveSplit(grafik, u.kartu("Kinerja unit", "Sejak " + F.tgl(mulai) + " sampai sekarang", null, null), lebar(), 860, 50),
                t.kartu("Rincian", saring.size() + " penjemputan", t.pencarian("Cari warga", F::warga), null));
    }

    private void ekspor(List<Penjemputan> d, TransaksiDAO.RingkasanPeriode r, String namaUnit, String jenis) {
        javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
        fc.setInitialFileName("Laporan-Resik-" + mulai + "-sampai-" + akhir + "." + jenis);
        fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter(jenis.toUpperCase(), "*." + jenis));
        File f = fc.showSaveDialog(akar().getScene().getWindow());
        if (f == null) return;
        LocalDate a = mulai, b = akhir;
        Latar.jalankan(() -> {
            if (jenis.equals("csv")) layanan.eksporLaporanCsv(d, r, a, b, namaUnit, f); else layanan.eksporLaporanPdf(d, r, a, b, namaUnit, f);
            return f;
        }, x -> Lembar.sukses("Laporan tersimpan di " + f.getAbsolutePath()), Lembar::gagal);
    }
}
