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
/** Unit bank sampah: pengajuan petugas, persetujuan admin, dan data tiap unit. */
public final class UnitHalaman extends Halaman {

    public UnitHalaman(Konteks k) { super(k, "Unit bank sampah", k.admin() ? "Setujui pengajuan dan kelola unit yang melayani warga." : "Ajukan unit baru. Admin akan memeriksanya."); }

    @Override public void muat() {
        ambil(() -> ApiService.daftar("/lokasi/all"), d -> {
            Tabel<JsonNode> t = new Tabel<JsonNode>("Belum ada unit", "Tambahkan unit bank sampah pertama.")
                    .kolom("Nama", 1.7, n -> F.s(n, "nama")).kolom("Alamat", 2.1, n -> F.s(n, "alamat"))
                    .kolom("Pengelola", 1.2, n -> F.s(n, "pengelola", "Belum diisi")).angka("Komisi", 0.7, n -> F.bulat(n.path("komisiPersen").asDouble()) + "%")
                    .angka("Kuota harian", 0.9, n -> n.path("kapasitasHarian").asInt() == 0 ? "Bebas" : F.s(n, "kapasitasHarian"))
                    .status("Status", 1.1, n -> F.s(n, "status"));
            if (k.admin()) t.aksi(196, this::aksi);
            t.isi(d);
            isi(t.kartu("Daftar unit", d.stream().filter(n -> F.s(n, "status").equals("MENUNGGU")).count() + " menunggu persetujuan",
                    Ui.button(k.admin() ? "Tambah unit" : "Ajukan unit", "btn-primary", e -> form(null)), t.pencarian("Cari unit", n -> F.s(n, "nama") + F.s(n, "alamat"))));
        });
    }

    private List<Button> aksi(JsonNode n) {
        if (F.s(n, "status").equals("MENUNGGU")) return List.of(Ui.button("Setujui", "btn-primary", e -> status(n, "AKTIF", "Unit disetujui dan tampil ke warga.")),
                Ui.button("Tolak", "btn-danger-ghost", e -> status(n, "DITOLAK", "Pengajuan ditolak.")));
        boolean aktif = F.s(n, "status").equals("AKTIF");
        return List.of(Ui.button("Ubah", "btn-secondary", e -> form(n)), aktif
                ? Ui.button("Nonaktifkan", "btn-ghost", e -> status(n, "NONAKTIF", "Unit dinonaktifkan."))
                : Ui.button("Aktifkan", "btn-ghost", e -> status(n, "AKTIF", "Unit aktif kembali.")));
    }

    private void status(JsonNode n, String s, String pesan) { kirim(() -> ApiService.put("/lokasi/" + F.s(n, "id") + "/status", Map.of("status", s)), pesan); }

    private void form(JsonNode n) {
        JsonNode a = n == null ? com.fasterxml.jackson.databind.node.MissingNode.getInstance() : n;
        Formulir f = new Formulir(n == null ? (k.admin() ? "Tambah unit" : "Ajukan unit") : "Ubah unit", null, n == null && !k.admin() ? "Kirim pengajuan" : "Simpan")
                .teks("nama", "Nama unit", F.s(a, "nama")).wajib().teks("alamat", "Alamat", F.s(a, "alamat")).wajib()
                .teks("jamOperasional", "Jam buka", F.s(a, "jamOperasional", "08:00-16:00")).teks("telepon", "Telepon", F.s(a, "telepon"))
                .teks("latitude", "Lintang (latitude)", F.s(a, "latitude")).teks("longitude", "Bujur (longitude)", F.s(a, "longitude"))
                .teks("pengelola", "Pengelola", F.s(a, "pengelola")).teks("rekening", "Rekening unit", F.s(a, "rekening"));
        if (k.admin()) f.teks("komisiPersen", "Komisi unit (%)", F.s(a, "komisiPersen", "0"));
        f.teks("kapasitasHarian", "Kuota penjemputan per hari (0 berarti bebas)", F.s(a, "kapasitasHarian", "0"))
                .buka(v -> {
                    Map<String, Object> b = new HashMap<>(v);
                    for (String s : List.of("latitude", "longitude")) {
                        if (v.get(s).isEmpty()) b.remove(s);
                        else try { b.put(s, Double.valueOf(v.get(s).replace(',', '.'))); } catch (NumberFormatException e) { throw new IllegalArgumentException("Koordinat harus berupa angka, misalnya -6.195"); }
                    }
                    if (v.containsKey("komisiPersen")) b.put("komisiPersen", FormValidator.parseNonNegativeDecimal(v.get("komisiPersen"), "Komisi"));
                    b.put("kapasitasHarian", FormValidator.parseNonNegativeDecimal(v.get("kapasitasHarian"), "Kuota").intValue());
                    return n == null ? ApiService.post("/lokasi", b) : ApiService.put("/lokasi/" + F.s(n, "id"), b);
                }, x -> selesai(n == null && !k.admin() ? "Pengajuan terkirim ke admin." : "Unit tersimpan."));
    }
}
