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
public final class ProfilHalaman extends Halaman {

    public ProfilHalaman(Konteks k) { super(k, "Profil saya", "Data akun, keamanan, dan tampilan aplikasi."); }

    @Override public void muat() {
        ambil(() -> ApiService.get("/profil"), n -> {
            HBox kepala = new HBox(16, Ui.avatar(F.s(n, "nama"), 60), new VBox(3, Ui.heading(F.s(n, "nama")), Ui.muted(F.s(n, "email")), Ui.statusBadge(F.s(n, "role"))));
            kepala.setAlignment(Pos.CENTER_LEFT);
            VBox data = Ui.card();
            data.getChildren().addAll(kepala, baris("Username", F.s(n, "username")), baris("Telepon", F.s(n, "noTelp")), baris("Alamat", F.s(n, "alamat")), baris("NIP", F.s(n, "nip")), baris("Shift", F.s(n, "shift")), baris("Area tugas", F.s(n, "areaTugas")),
                    Ui.button("Ubah profil", "btn-secondary", e -> new Formulir("Ubah profil", null, "Simpan").teks("nama", "Nama", F.s(n, "nama")).wajib().teks("username", "Username (boleh kosong)", F.s(n, "username")).teks("noTelp", "Nomor WA", F.s(n, "noTelp")).teks("alamat", "Alamat", F.s(n, "alamat"))
                            .buka(v -> ApiService.put("/profil", v), x -> { AppConfig.userName = F.s(x, "nama"); k.gantiNama().accept(F.s(x, "nama")); selesai("Profil tersimpan."); })));
            CheckBox gelap = new CheckBox("Tema gelap");
            gelap.setSelected(Theme.isDarkMode());
            gelap.setOnAction(e -> Theme.setDarkMode(gelap.isSelected()));
            CheckBox kurangi = new CheckBox("Kurangi animasi");
            kurangi.setSelected(Gerak.dikurangi());
            kurangi.setOnAction(e -> Gerak.setKurangi(kurangi.isSelected()));
            VBox atur = Ui.card();
            atur.getChildren().addAll(Ui.cardHeader("Keamanan", "Mengganti password mengeluarkan akun ini dari perangkat lain."), Ui.button("Ganti password", "btn-primary", e -> k.gantiSandi().run()),
                    new Separator(), Ui.cardHeader("Tampilan", null), gelap, kurangi, new Separator(), Ui.cardHeader("Server", AppConfig.API_BASE_URL));
            isi(Ui.responsiveSplit(data, atur, lebar(), 760, 56));
        });
    }
}
