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
/** Jenis sampah beserta harga belinya. */
public final class SampahHalaman extends Halaman {

    private static final Map<String, String> KATEGORI = Formulir.opsi("ORGANIK", "Organik", "ANORGANIK", "Anorganik", "B3", "B3 (berbahaya)", "RESIDU", "Residu");

    public SampahHalaman(Konteks k) { super(k, "Jenis sampah", "Biaya di sini langsung dipakai aplikasi warga dan saat menimbang."); }

    @Override public void muat() {
        ambil(() -> ApiService.daftar("/sampah"), d -> {
            Tabel<JsonNode> t = new Tabel<JsonNode>("Belum ada jenis sampah", "Tambahkan jenis sampah yang diterima.")
                    .kolom("Nama", 1.8, n -> F.s(n, "nama")).status("Kategori", 1.1, n -> F.s(n, "kategori"))
                    .angka("Biaya per kg", 1.1, n -> F.rp(n.path("hargaPerKg").asDouble())).kolom("Keterangan", 2.6, n -> F.s(n, "deskripsi", "Tidak ada"));
            Node aksi = null;
            if (k.admin()) {
                t.aksi(150, n -> List.of(Ui.button("Ubah", "btn-secondary", e -> form(n)), Ui.button("Hapus", "btn-danger-ghost", e ->
                        Lembar.konfirmasi("Hapus " + F.s(n, "nama") + "?", "Warga tidak bisa memilihnya lagi. Riwayat setoran lama tetap ada.", "Hapus",
                                () -> kirim(() -> ApiService.delete("/sampah/" + F.s(n, "id")), "Jenis sampah dihapus.")))));
                aksi = Ui.button("Tambah jenis", "btn-primary", e -> form(null));
            }
            t.isi(d);
            isi(t.kartu("Daftar biaya", d.size() + " jenis diterima", aksi, t.pencarian("Cari jenis sampah", n -> F.s(n, "nama") + F.s(n, "kategori"))));
        });
    }

    private void form(JsonNode n) {
        JsonNode a = n == null ? com.fasterxml.jackson.databind.node.MissingNode.getInstance() : n;
        new Formulir(n == null ? "Tambah jenis sampah" : "Ubah jenis sampah", null, "Simpan")
                .teks("nama", "Nama", F.s(a, "nama")).wajib()
                .pilihan("kategori", "Kategori", KATEGORI, F.s(a, "kategori", "ANORGANIK"))
                .teks("harga", "Biaya per kg (Rp)", n == null ? "" : a.path("hargaPerKg").decimalValue().stripTrailingZeros().toPlainString()).wajib()
                .area("deskripsi", "Keterangan", F.s(a, "deskripsi"), 3)
                .buka(v -> {
                    Map<String, Object> b = new HashMap<>(Map.of("nama", v.get("nama"), "kategori", v.get("kategori"), "isActive", true,
                            "hargaPerKg", FormValidator.parseNonNegativeDecimal(v.get("harga"), "Biaya"), "deskripsi", v.get("deskripsi")));
                    return n == null ? ApiService.post("/sampah", b) : ApiService.put("/sampah/" + F.s(n, "id"), b);
                }, x -> selesai("Jenis sampah tersimpan."));
    }
}
