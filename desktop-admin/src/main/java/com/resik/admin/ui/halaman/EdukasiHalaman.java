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
public final class EdukasiHalaman extends Halaman {

    public EdukasiHalaman(Konteks k) { super(k, "Edukasi", "Artikel yang dibaca warga di aplikasi Android."); }

    @Override public void muat() {
        ambil(() -> ApiService.daftar("/edukasi"), d -> {
            HBox atas = Ui.row();
            atas.getChildren().addAll(Ui.muted(d.size() + " artikel"), Ui.spacer());
            if (k.admin()) atas.getChildren().add(Ui.button("Tulis artikel", "btn-primary", e -> form(null)));
            if (d.isEmpty()) { isi(atas, new EmptyState("Belum ada artikel", "Tulis panduan memilah pertama untuk warga.")); return; }
            List<VBox> kartu = d.stream().map(this::kartu).toList();
            Gerak.masuk(kartu);
            isi(atas, Ui.responsiveThreeCol(kartu, lebar()));
        });
    }

    private VBox kartu(JsonNode n) {
        VBox v = Ui.card();
        v.setSpacing(9);
        Region pita = new Region();
        pita.setMinHeight(6);
        pita.setMaxWidth(52);
        pita.setStyle("-fx-background-radius: 3; -fx-background-color: " + Theme.hex(Theme.kategori(F.s(n, "kategori"))) + ";");
        Label j = Ui.heading(F.s(n, "judul"));
        j.setWrapText(true);
        Label i = Ui.muted(F.s(n, "konten"));
        i.setWrapText(true);
        i.setMaxHeight(78);
        HBox bawah = Ui.row(8);
        bawah.getChildren().addAll(Ui.subtle(F.rapi(F.s(n, "kategori")) + ", " + F.waktu(F.s(n, "createdAt"))), Ui.spacer());
        v.getChildren().addAll(pita, j, i, Ui.vSpacer(), bawah);
        if (k.admin()) {
            HBox aksi = Ui.row(8);
            aksi.getChildren().addAll(Ui.button("Ubah", "btn-secondary", e -> form(n)), Ui.button("Hapus", "btn-danger-ghost", e ->
                    Lembar.konfirmasi("Hapus artikel ini?", "\"" + F.s(n, "judul") + "\" hilang dari aplikasi warga dan tidak bisa dikembalikan.", "Hapus",
                            () -> kirim(() -> ApiService.delete("/edukasi/" + F.s(n, "id")), "Artikel dihapus."))));
            v.getChildren().add(aksi);
        }
        Gerak.angkat(v);
        return v;
    }

    private void form(JsonNode n) {
        JsonNode a = n == null ? com.fasterxml.jackson.databind.node.MissingNode.getInstance() : n;
        new Formulir(n == null ? "Tulis artikel" : "Ubah artikel", null, "Terbitkan")
                .teks("judul", "Judul", F.s(a, "judul")).wajib()
                .pilihan("kategori", "Kategori", Formulir.opsi("ORGANIK", "Organik", "ANORGANIK", "Anorganik", "B3", "B3", "RESIDU", "Residu", "UMUM", "Umum"), F.s(a, "kategori", "UMUM"))
                .area("konten", "Isi artikel", F.s(a, "konten"), 9).wajib()
                .teks("imageUrl", "Alamat gambar (opsional)", F.s(a, "imageUrl"))
                .buka(v -> {
                    if (!v.get("imageUrl").isEmpty() && !v.get("imageUrl").startsWith("https://")) throw new IllegalArgumentException("Alamat gambar harus diawali https://");
                    return n == null ? ApiService.post("/edukasi", v) : ApiService.put("/edukasi/" + F.s(n, "id"), v);
                }, x -> selesai("Artikel diterbitkan."));
    }
}
