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
public final class StokHalaman extends Halaman {

    public StokHalaman(Konteks k) { super(k, "Stok gudang", "Stok bertambah dari timbangan dan berkurang saat dijual ke pengepul."); }

    @Override public void muat() {
        ambil(() -> List.of(ApiService.daftar("/stok"), ApiService.daftar("/stok/penjualan")), d -> {
            List<JsonNode> stok = d.get(0);
            VBox bal = Ui.card();
            bal.getChildren().addAll(Ui.cardHeader("Isi gudang sekarang", null),
                    new TumpukanBal(stok.stream().map(n -> new TumpukanBal.Isi(F.s(n, "kategori"), n.path("stokKg").asDouble())).toList()));
            Tabel<JsonNode> t = new Tabel<JsonNode>("Belum ada stok", "Stok muncul setelah penimbangan pertama.")
                    .status("Kategori", 1.2, n -> F.s(n, "kategori")).angka("Masuk", 1, n -> F.kg(n.path("masukKg").asDouble()))
                    .angka("Terjual", 1, n -> F.kg(n.path("terjualKg").asDouble())).angka("Tersisa", 1, n -> F.kg(n.path("stokKg").asDouble()))
                    .angka("Hasil jual", 1.1, n -> F.rp(n.path("nilaiJual").asDouble()));
            if (k.admin()) t.aksi(84, n -> n.path("stokKg").asDouble() > 0 ? List.of(Ui.button("Jual", "btn-primary", e -> jual(n))) : List.of());
            t.isi(stok);
            Tabel<JsonNode> r = new Tabel<JsonNode>("Belum ada penjualan", "Penjualan ke pengepul tercatat di sini.")
                    .kolom("Waktu", 1.2, n -> F.waktu(F.s(n, "createdAt"))).kolom("Pengepul", 1.6, n -> F.s(n, "pengepul"))
                    .status("Kategori", 1.1, n -> F.s(n, "kategori")).angka("Berat", 1, n -> F.kg(n.path("berat").asDouble()))
                    .angka("Total", 1.2, n -> F.rp(n.path("berat").asDouble() * n.path("hargaPerKg").asDouble()));
            r.isi(d.get(1));
            isi(bal, t.kartu("Rincian per kategori", null, null, null), r.kartu("Penjualan terakhir", null, null, null));
        });
    }

    private void jual(JsonNode n) {
        new Formulir("Jual stok " + F.rapi(F.s(n, "kategori")), "Tersedia " + F.kg(n.path("stokKg").asDouble()), "Catat penjualan")
                .teks("pengepul", "Nama pengepul", "").wajib().teks("berat", "Berat (kg)", "").wajib().teks("harga", "Harga jual per kg (Rp)", "").wajib()
                .buka(v -> ApiService.post("/stok/jual", Map.of("kategori", F.s(n, "kategori"), "pengepul", v.get("pengepul"),
                        "berat", FormValidator.parseWeightKg(v.get("berat"), "Berat"), "hargaPerKg", FormValidator.parsePositiveDecimal(v.get("harga"), "Harga jual"))),
                        x -> selesai("Penjualan tercatat."));
    }
}
