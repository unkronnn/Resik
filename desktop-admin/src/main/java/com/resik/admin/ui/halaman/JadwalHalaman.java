package com.resik.admin.ui.halaman;

import com.resik.admin.model.Penjemputan;
import com.resik.admin.service.ApiService;
import com.resik.admin.ui.design.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.LongConsumer;

/** Jadwal satu hari pada garis waktu, atau satu minggu dalam tujuh kolom. */
public final class JadwalHalaman extends Halaman {

    private LocalDate pilih = LocalDate.now();
    private String mode = "hari";

    public JadwalHalaman(Konteks k) { super(k, "Jadwal", null); }

    @Override public void muat() { ambil(ApiService::getPenjemputan, this::tampil); }

    static List<Penjemputan> padaHari(List<Penjemputan> data, LocalDate h) {
        return data.stream().filter(p -> h.equals(p.getTanggalJemput()) && !p.diantar() && !"DIBATALKAN".equals(p.getStatus()))
                .sorted(Comparator.comparing(p -> p.getWaktuJemput() == null ? "" : p.getWaktuJemput())).toList();
    }

    static GarisWaktu garisWaktu(List<Penjemputan> d, LocalDate h, LongConsumer buka) {
        return new GarisWaktu(d.stream().map(p -> new GarisWaktu.Isi(p.getId(), F.warga(p), p.getAlamat() == null ? "" : p.getAlamat(), p.getWaktuJemput(), p.getStatus())).toList(),
                h.equals(LocalDate.now()), buka);
    }

    private void tampil(List<Penjemputan> data) {
        LocalDate senin = pilih.with(DayOfWeek.MONDAY);
        Map<String, String> opsi = new LinkedHashMap<>();
        opsi.put("hari", "Hari");
        opsi.put("minggu", "Minggu");
        HBox atas = Ui.row(8);
        atas.getChildren().addAll(segmen(opsi, mode, m -> { mode = m; tampil(data); }), Ui.spacer(),
                Ui.muted(F.tgl(senin) + " sampai " + F.tgl(senin.plusDays(6))), Ui.button("Minggu sebelumnya", "btn-ghost", e -> pindah(data, pilih.minusWeeks(1))),
                Ui.button("Hari ini", "btn-secondary", e -> pindah(data, LocalDate.now())), Ui.button("Minggu berikutnya", "btn-ghost", e -> pindah(data, pilih.plusWeeks(1))));
        if (mode.equals("hari")) isi(atas, strip(data, senin), hari(data)); else isi(atas, minggu(data, senin));
    }

    private Node strip(List<Penjemputan> data, LocalDate senin) {
        HBox s = new HBox(8);
        for (int i = 0; i < 7; i++) {
            LocalDate h = senin.plusDays(i);
            int n = padaHari(data, h).size();
            Label tgl = new Label(String.valueOf(h.getDayOfMonth()));
            tgl.setStyle("-fx-font-size: 24px;");
            HBox bawah = new HBox(6, tgl, Ui.spacer(), Ui.muted(n == 0 ? "" : n + " jemput"));
            bawah.setAlignment(Pos.BASELINE_LEFT);
            VBox v = new VBox(1, Ui.muted(DateTimeFormatter.ofPattern("EEEE", F.ID).format(h)), bawah);
            v.getStyleClass().add("hari");
            if (h.equals(pilih)) v.getStyleClass().add("hari-aktif");
            v.setMinWidth(0);
            v.setPrefWidth(120);
            HBox.setHgrow(v, Priority.ALWAYS);
            v.setOnMouseClicked(e -> pindah(data, h));
            s.getChildren().add(v);
        }
        return s;
    }

    private Node hari(List<Penjemputan> data) {
        List<Penjemputan> d = padaHari(data, pilih);
        VBox v = Ui.card();
        v.setMinHeight(360);
        v.getChildren().add(d.isEmpty() ? new EmptyState("Tidak ada penjemputan", "Belum ada yang dijadwalkan untuk " + F.tgl(pilih) + ".")
                : garisWaktu(d, pilih, id -> k.buka().accept("penjemputan#" + id)));
        return v;
    }

    private Node minggu(List<Penjemputan> data, LocalDate senin) {
        HBox papan = new HBox(10);
        for (int i = 0; i < 7; i++) {
            LocalDate h = senin.plusDays(i);
            List<Penjemputan> isi = padaHari(data, h);
            Label hari = Ui.heading(DateTimeFormatter.ofPattern("EEEE", F.ID).format(h));
            VBox kolom = new VBox(8, new HBox(8, hari, Ui.spacer(), Ui.muted(String.valueOf(h.getDayOfMonth()))));
            kolom.getStyleClass().add("jadwal-hari");
            kolom.setMinWidth(168);
            kolom.setPrefWidth(190);
            kolom.setMinHeight(380);
            HBox.setHgrow(kolom, Priority.ALWAYS);
            if (isi.isEmpty()) kolom.getChildren().add(Ui.subtle("Tidak ada jadwal"));
            for (Penjemputan p : isi) kolom.getChildren().add(kartu(p));
            papan.getChildren().add(kolom);
        }
        ScrollPane gulir = Ui.scroll(papan);
        gulir.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        return gulir;
    }

    private void pindah(List<Penjemputan> d, LocalDate h) { pilih = h; tampil(d); }
    private Node kartu(Penjemputan p) {
        Label n = new Label(F.warga(p));
        n.setStyle("-fx-font-weight: 700;");
        Label a = Ui.subtle(p.getAlamat());
        a.setWrapText(true);
        a.setMaxHeight(34);
        VBox v = new VBox(5, Ui.muted(p.getWaktuJemput() == null ? "Jam bebas" : p.getWaktuJemput()), n, a, Ui.statusBadge(p.getStatus()));
        v.setAlignment(Pos.TOP_LEFT);
        v.getStyleClass().addAll("row-card", "kartu-klik");
        v.setStyle("-fx-padding: 10 12;");
        v.setOnMouseClicked(e -> k.buka().accept("penjemputan#" + p.getId()));
        Gerak.angkat(v);
        return v;
    }
}
