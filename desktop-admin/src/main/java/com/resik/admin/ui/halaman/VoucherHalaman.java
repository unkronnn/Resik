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
public final class VoucherHalaman extends Halaman {

    public VoucherHalaman(Konteks k) { super(k, "Voucher", "Hadiah yang bisa ditukar warga dengan poin."); }

    @Override public void muat() {
        ambil(() -> List.of(k.admin() ? ApiService.daftar("/voucher/semua") : List.<JsonNode>of(), ApiService.daftar("/voucher/penukaran")), d -> {
            Tabel<JsonNode> p = new Tabel<JsonNode>("Belum ada penukaran", "Kode voucher warga muncul di sini.")
                    .kolom("Kode", 1.5, n -> F.s(n, "kode")).kolom("Warga", 1.4, n -> F.s(n.path("user"), "nama")).kolom("Voucher", 1.6, n -> F.s(n.path("voucher"), "nama"))
                    .kolom("Waktu", 1.1, n -> F.waktu(F.s(n, "createdAt"))).status("Status", 0.9, n -> F.s(n, "status"))
                    .aksi(130, n -> F.s(n, "status").equals("AKTIF") ? List.of(Ui.button("Tandai dipakai", "btn-secondary", e ->
                            kirim(() -> ApiService.put("/voucher/penukaran/" + F.s(n, "id") + "/pakai", null), "Voucher ditandai dipakai."))) : List.of());
            p.isi(d.get(1));
            Node penukaran = p.kartu("Penukaran warga", "Cocokkan kodenya sebelum menyerahkan hadiah", p.pencarian("Cari kode atau warga", n -> F.s(n, "kode") + F.s(n.path("user"), "nama")), null);
            if (!k.admin()) { isi(penukaran); return; }
            Tabel<JsonNode> t = new Tabel<JsonNode>("Belum ada voucher", "Buat hadiah pertama untuk warga yang rajin memilah.")
                    .kolom("Nama", 1.6, n -> F.s(n, "nama")).kolom("Keterangan", 2.2, n -> F.s(n, "deskripsi", "Tidak ada")).angka("Poin", 0.7, n -> F.s(n, "poin"))
                    .angka("Stok", 0.7, n -> F.s(n, "stok")).status("Status", 0.9, n -> n.path("aktif").asBoolean() ? "AKTIF" : "NONAKTIF")
                    .aksi(150, n -> List.of(Ui.button("Ubah", "btn-secondary", e -> form(n)), Ui.button("Hapus", "btn-danger-ghost", e -> Lembar.konfirmasi("Hapus " + F.s(n, "nama") + "?",
                            "Voucher yang pernah ditukar hanya disembunyikan, jadi kode milik warga tetap berlaku.", "Hapus", () -> kirim(() -> ApiService.delete("/voucher/" + F.s(n, "id")), "Voucher dihapus.")))));
            t.isi(d.get(0));
            isi(t.kartu("Katalog", null, Ui.button("Buat voucher", "btn-primary", e -> form(null)), null), penukaran);
        });
    }

    private void form(JsonNode n) {
        JsonNode a = n == null ? com.fasterxml.jackson.databind.node.MissingNode.getInstance() : n;
        new Formulir(n == null ? "Buat voucher" : "Ubah voucher", null, "Simpan").teks("nama", "Nama hadiah", F.s(a, "nama")).wajib().area("deskripsi", "Keterangan", F.s(a, "deskripsi"), 3)
                .teks("poin", "Harga (poin)", F.s(a, "poin")).wajib().teks("stok", "Stok", F.s(a, "stok")).wajib()
                .pilihan("aktif", "Tampil ke warga", Formulir.opsi("true", "Ya", "false", "Tidak"), n == null ? "true" : F.s(a, "aktif"))
                .buka(v -> {
                    Map<String, Object> b = Map.of("nama", v.get("nama"), "deskripsi", v.get("deskripsi"), "poin", FormValidator.parsePositiveDecimal(v.get("poin"), "Harga poin").intValue(),
                            "stok", FormValidator.parseNonNegativeDecimal(v.get("stok"), "Stok").intValue(), "aktif", Boolean.valueOf(v.get("aktif")));
                    return n == null ? ApiService.post("/voucher", b) : ApiService.put("/voucher/" + F.s(n, "id"), b);
                }, x -> selesai("Voucher tersimpan."));
    }
}
