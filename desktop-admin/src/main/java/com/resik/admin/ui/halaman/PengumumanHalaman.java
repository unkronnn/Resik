package com.resik.admin.ui.halaman;

import com.fasterxml.jackson.databind.JsonNode;
import com.resik.admin.service.ApiService;
import com.resik.admin.ui.design.*;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Map;

public final class PengumumanHalaman extends Halaman {

    private static final Map<String, String> SASARAN = Formulir.opsi("WARGA", "Semua warga", "PETUGAS", "Semua petugas", "SEMUA", "Warga, petugas, dan admin");

    public PengumumanHalaman(Konteks k) { super(k, "Pengumuman", "Satu pesan untuk banyak orang, masuk ke pemberitahuan mereka."); }

    @Override public void muat() {
        ambil(() -> ApiService.daftar("/pengumuman"), d -> {
            Tabel<JsonNode> t = new Tabel<JsonNode>("Belum ada pengumuman", "Misalnya hari libur unit atau perubahan harga.")
                    .kolom("Waktu", 1, n -> F.waktu(F.s(n, "createdAt"))).kolom("Judul", 1.8, n -> F.s(n, "judul")).kolom("Isi", 3, n -> F.s(n, "isi"))
                    .kolom("Sasaran", 1.5, n -> SASARAN.getOrDefault(F.s(n, "sasaran"), "")).angka("Penerima", 0.8, n -> F.s(n, "penerima"))
                    .klik(this::baca);
            t.isi(d);
            isi(t.kartu("Yang sudah dikirim", "Pengumuman yang terkirim tidak bisa ditarik", Ui.button("Tulis pengumuman", "btn-primary", e -> tulis()), null));
        });
    }

    private void baca(JsonNode n) {
        Label isi = new Label(F.s(n, "isi"));
        isi.setWrapText(true);
        new Lembar(F.s(n, "judul"), F.waktu(F.s(n, "createdAt")) + ", " + F.s(n, "penerima") + " penerima", new VBox(isi), 480).buka();
    }

    private void tulis() {
        new Formulir("Tulis pengumuman", "Periksa dulu isinya. Pesan langsung terkirim dan tidak bisa ditarik.", "Kirim pengumuman")
                .pilihan("sasaran", "Kirim ke", SASARAN, "WARGA").teks("judul", "Judul", "").wajib().area("isi", "Isi", "", 5).wajib()
                .buka(v -> ApiService.post("/pengumuman", v), n -> selesai("Terkirim ke " + F.s(n, "penerima") + " akun."));
    }
}
