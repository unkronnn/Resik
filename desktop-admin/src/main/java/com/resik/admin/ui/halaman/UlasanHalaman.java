package com.resik.admin.ui.halaman;

import com.fasterxml.jackson.databind.JsonNode;
import com.resik.admin.service.ApiService;
import com.resik.admin.ui.design.*;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Map;

/** Hasil timbang yang sudah diperiksa warga: nilai pelayanan dan keberatan. */
public final class UlasanHalaman extends Halaman {

    private String saring = "SEMUA";

    public UlasanHalaman(Konteks k) { super(k, "Ulasan warga", "Warga memeriksa hasil timbang, lalu memberi nilai atau menyampaikan keberatan."); }

    public static boolean perluDitanggapi(JsonNode n) { return F.s(n, "konfirmasi").equals("KEBERATAN") && F.s(n, "tanggapan").isEmpty(); }

    @Override public void muat() {
        ambil(() -> ApiService.daftar("/penjemputan/ulasan"), d -> {
            List<JsonNode> bernilai = d.stream().filter(n -> n.hasNonNull("nilai")).toList();
            double rata = bernilai.stream().mapToInt(n -> n.path("nilai").asInt()).average().orElse(0);
            long terbuka = d.stream().filter(UlasanHalaman::perluDitanggapi).count();
            Tabel<JsonNode> t = new Tabel<JsonNode>("Belum ada ulasan", "Ulasan muncul setelah warga memeriksa hasil timbang di aplikasinya.")
                    .angka("No.", 0.6, n -> F.s(n, "id")).kolom("Warga", 1.4, n -> F.s(n, "warga")).kolom("Petugas", 1.3, n -> F.s(n, "petugas", "Tidak ada"))
                    .angka("Nilai", 0.7, n -> n.hasNonNull("nilai") ? F.s(n, "nilai") + " / 5" : "")
                    .kolom("Ulasan", 2.8, n -> F.s(n, "ulasan", "Tanpa komentar"))
                    .kolom("Waktu", 1.1, n -> F.waktu(F.s(n, "konfirmasiAt"))).status("Hasil", 1.1, n -> F.s(n, "konfirmasi"))
                    .klik(this::rincian);
            t.isi(d);
            Runnable terapkan = () -> t.saring(n -> saring.equals("SEMUA") || (saring.equals("PERLU") ? perluDitanggapi(n) : saring.equals(F.s(n, "konfirmasi"))));
            terapkan.run();
            isi(Ui.responsiveGrid(List.of(
                            new StatCard("Nilai rata-rata", rata, v -> bernilai.isEmpty() ? "Belum ada" : String.format(F.ID, "%.1f dari 5", v), "Dari " + bernilai.size() + " penilaian"),
                            new StatCard("Perlu ditanggapi", terbuka, F::bulat, "Keberatan yang belum dijawab")), lebar(), 9999, 560),
                    t.kartu("Hasil pemeriksaan", "Klik baris untuk membaca lengkap", t.pencarian("Cari warga, petugas, atau ulasan", n -> F.s(n, "warga") + " " + F.s(n, "petugas") + " " + F.s(n, "ulasan")),
                            segmen(Formulir.opsi("SEMUA", "Semua", "PERLU", "Perlu ditanggapi", "SESUAI", "Sesuai", "KEBERATAN", "Keberatan"), saring, s -> { saring = s; terapkan.run(); })));
        });
    }

    private void rincian(JsonNode n) {
        VBox v = new VBox(13, baris("Warga", F.s(n, "warga")), baris("Petugas", F.s(n, "petugas", "Tidak ada")),
                baris("Total", F.rp(n.path("total").asDouble())), baris("Hasil", Ui.statusBadge(F.s(n, "konfirmasi"))));
        if (n.hasNonNull("nilai")) v.getChildren().add(baris("Nilai", F.s(n, "nilai") + " dari 5"));
        v.getChildren().add(baris("Ulasan", F.s(n, "ulasan", "Tanpa komentar")));
        if (!F.s(n, "tanggapan").isEmpty()) v.getChildren().add(baris("Tanggapan", F.s(n, "tanggapan")));
        if (perluDitanggapi(n)) {
            Label cara = Ui.muted("Bila timbangannya memang salah: batalkan penjemputan ini supaya saldonya dikembalikan, lalu catat ulang lewat Setoran langsung.");
            cara.setWrapText(true);
            cara.setMinHeight(42);
            v.getChildren().add(cara);
        }
        Lembar l = new Lembar("Setoran " + F.s(n, "id"), null, v, 520);
        l.tombol(Ui.button("Buka setoran", "btn-secondary", e -> { l.tutup(); k.buka().accept("penjemputan#" + F.s(n, "id")); }));
        if (k.admin()) l.tombol(Ui.button(F.s(n, "tanggapan").isEmpty() ? "Tanggapi" : "Ubah tanggapan", "btn-primary", e -> { l.tutup(); tanggapi(n); }));
        l.buka();
    }

    private void tanggapi(JsonNode n) {
        new Formulir("Tanggapi " + F.s(n, "warga"), "Tanggapan dikirim ke pemberitahuan warga.", "Kirim tanggapan")
                .area("tanggapan", "Tanggapan", F.s(n, "tanggapan"), 4).wajib()
                .buka(v -> ApiService.put("/penjemputan/" + F.s(n, "id") + "/tanggapan", Map.of("tanggapan", v.get("tanggapan"))), x -> selesai("Tanggapan terkirim."));
    }
}
