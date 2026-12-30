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
public final class PenggunaHalaman extends Halaman {

    private String peran = "SEMUA";

    public PenggunaHalaman(Konteks k) { super(k, "Pengguna", "Buat akun petugas, atur akses, dan bantu warga yang lupa password."); }

    @Override public void muat() {
        // Akun yang dihapus pemiliknya hanya tersisa sebagai pengait pembukuan.
        ambil(() -> ApiService.daftar("/admin/users").stream().filter(n -> !F.s(n, "email").endsWith("@akun.invalid")).toList(), d -> {
            Tabel<JsonNode> t = new Tabel<JsonNode>("Tidak ada pengguna", "Ubah kata pencarian atau saringan.")
                    .kolom("Nama", 1.4, n -> F.s(n, "nama")).kolom("Email", 1.8, n -> F.s(n, "email")).kolom("Nomor WA", 1.1, n -> F.s(n, "noTelp")).status("Peran", 1, n -> F.s(n, "role").equals("MASYARAKAT") ? "WARGA" : F.s(n, "role"))
                    .status("Status", 1.2, n -> !n.path("aktif").asBoolean() ? "NONAKTIF" : F.s(n, "resetDimintaAt").isEmpty() ? "AKTIF" : "LUPA SANDI")
                    .aksi(300, n -> List.of(Ui.button("Ubah", "btn-secondary", e -> form(n)), Ui.button("Reset password", "btn-ghost", e -> reset(n)),
                            Ui.button(n.path("aktif").asBoolean() ? "Nonaktifkan" : "Aktifkan", n.path("aktif").asBoolean() ? "btn-danger-ghost" : "btn-ghost", e -> aktif(n))));
            t.isi(d);
            Runnable s = () -> t.saring(n -> peran.equals("SEMUA") || (peran.equals("LUPA") ? !F.s(n, "resetDimintaAt").isEmpty() : peran.equals(F.s(n, "role"))));
            s.run();
            HBox alat = Ui.row();
            alat.getChildren().addAll(segmen(Formulir.opsi("SEMUA", "Semua", "MASYARAKAT", "Warga", "PETUGAS", "Petugas", "ADMIN", "Admin", "LUPA", "Lupa password"), peran, x -> { peran = x; s.run(); }),
                    Ui.spacer(), t.pencarian("Cari nama, email, atau nomor", n -> F.s(n, "nama") + " " + F.s(n, "email") + " " + F.s(n, "username") + " " + F.s(n, "noTelp")));
            isi(t.kartu("Daftar pengguna", d.size() + " akun", Ui.button("Buat akun", "btn-primary", e -> form(null)), alat));
        });
    }

    private void aktif(JsonNode n) {
        boolean nonaktif = n.path("aktif").asBoolean();
        Runnable r = () -> kirim(() -> ApiService.put("/admin/users/" + F.s(n, "id") + "/status", Map.of("aktif", !nonaktif)), nonaktif ? "Akun dinonaktifkan." : "Akun aktif kembali.");
        if (nonaktif) Lembar.konfirmasi("Nonaktifkan " + F.s(n, "nama") + "?", "Orang ini langsung keluar dari semua perangkat dan tidak bisa masuk lagi. Datanya tetap ada.", "Nonaktifkan", r);
        else r.run();
    }

    private void reset(JsonNode n) {
        Lembar.konfirmasi("Reset password " + F.s(n, "nama") + "?", "Password lama tidak berlaku lagi. Anda mendapat password sementara untuk diberikan langsung ke orangnya.", "Reset password",
                () -> Latar.jalankan(() -> F.s(ApiService.post("/admin/users/" + F.s(n, "id") + "/reset-password", null), "passwordSementara"), s -> {
                    TextField f = Ui.textField();
                    f.setText(s);
                    f.setEditable(false);
                    f.setStyle("-fx-font-family: Consolas; -fx-font-size: 18px;");
                    Lembar l = new Lembar("Password sementara", "Hanya tampil sekali. Pastikan Anda memberikannya ke orang yang benar; ia wajib menggantinya saat masuk.", f, 440);
                    l.tombol(Ui.button("Salin", "btn-secondary", e -> {
                        var c = new javafx.scene.input.ClipboardContent();
                        c.putString(s);
                        javafx.scene.input.Clipboard.getSystemClipboard().setContent(c);
                        ((Button) e.getSource()).setText("Tersalin");
                    }), Ui.button("Selesai", "btn-primary", e -> l.tutup())).buka();
                    muat();
                    k.segarkanLencana().run();
                }, Lembar::gagal));
    }

    private void form(JsonNode n) {
        JsonNode a = n == null ? com.fasterxml.jackson.databind.node.MissingNode.getInstance() : n;
        Formulir f = new Formulir(n == null ? "Buat akun" : "Ubah akun", n == null ? "Pemilik akun wajib mengganti password saat pertama masuk." : null, n == null ? "Buat akun" : "Simpan")
                .teks("nama", "Nama", F.s(a, "nama")).wajib().teks("email", "Email", F.s(a, "email")).wajib();
        if (n == null) f.sandi("password", "Password awal (minimal 8 karakter)").wajib().pilihan("role", "Peran", Formulir.opsi("PETUGAS", "Petugas", "MASYARAKAT", "Warga", "ADMIN", "Admin"), "PETUGAS");
        f.teks("username", "Username (boleh kosong)", F.s(a, "username")).teks("noTelp", "Nomor WA", F.s(a, "noTelp")).teks("alamat", "Alamat", F.s(a, "alamat"));
        if (n == null || !F.s(a, "role").equals("MASYARAKAT")) f.teks("nip", "NIP", F.s(a, "nip")).teks("shift", "Shift", F.s(a, "shift")).teks("areaTugas", "Area tugas", F.s(a, "areaTugas"));
        f.buka(v -> n == null ? ApiService.post("/admin/users", v) : ApiService.put("/admin/users/" + F.s(n, "id"), v), x -> selesai("Akun tersimpan."));
    }
}
