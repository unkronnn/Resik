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

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
public final class DompetHalaman extends Halaman {

    private String tab;

    public DompetHalaman(Konteks k) {
        super(k, "Dompet warga", "Warga mengisi saldo dulu, lalu biaya setoran dipotong dari sana.");
        tab = k.admin() ? "DEPOSIT" : "SALDO";
    }

    private record Data(List<JsonNode> warga, List<JsonNode> mutasi, List<JsonNode> deposit, List<JsonNode> pencairan, List<JsonNode> kas, String rekening) { }

    @Override public void muat() {
        ambil(() -> {
            List<JsonNode> warga = ApiService.daftar("/dompet/all").stream().filter(n -> F.s(n, "role").equals("MASYARAKAT")).toList();
            List<JsonNode> mutasi = ApiService.daftar("/dompet/mutasi");
            if (!k.admin()) return new Data(warga, mutasi, List.of(), List.of(), List.of(), "");
            return new Data(warga, mutasi, ApiService.daftar("/dompet/deposit"), ApiService.daftar("/dompet/pencairan"), ApiService.daftar("/dompet/kas"), F.s(ApiService.get("/dompet/rekening"), "rekening"));
        }, d -> {
            List<JsonNode> tunggu = d.deposit.stream().filter(DompetHalaman::perluDiperiksa).toList();
            List<JsonNode> kurang = d.warga.stream().filter(n -> n.path("saldo").asDouble() < 0).toList();
            List<StatCard> kartu = new ArrayList<>(List.of(
                    new StatCard("Saldo titipan warga", d.warga.stream().mapToDouble(n -> Math.max(0, n.path("saldo").asDouble())).sum(), F::rp, "Belum dipakai membayar setoran"),
                    new StatCard("Belum dilunasi", -kurang.stream().mapToDouble(n -> n.path("saldo").asDouble()).sum(), F::rp, kurang.size() + " warga saldonya kurang")));
            if (k.admin()) kartu.add(new StatCard("Isi saldo menunggu", jumlah(tunggu), F::rp, tunggu.size() + " perlu Anda periksa"));
            StackPane wadah = new StackPane();
            Map<String, String> opsi = new LinkedHashMap<>();
            if (k.admin()) opsi.put("DEPOSIT", "Isi saldo");
            if (k.admin()) opsi.put("KAS", "Kas petugas");
            opsi.put("SALDO", "Saldo warga");
            opsi.put("MUTASI", "Mutasi");
            // Penarikan sudah ditutup di aplikasi warga; tab ini hanya untuk membereskan permintaan lama.
            if (d.pencairan.stream().anyMatch(DompetHalaman::menunggu)) opsi.put("PENCAIRAN", "Penarikan lama");
            if (!opsi.containsKey(tab)) tab = opsi.keySet().iterator().next();
            Runnable ganti = () -> {
                Node n = switch (tab) { case "DEPOSIT" -> deposit(d); case "KAS" -> kas(d.kas); case "PENCAIRAN" -> pencairan(d.pencairan); case "MUTASI" -> mutasi(d.mutasi); default -> saldo(d.warga); };
                wadah.getChildren().setAll(n);
                Gerak.masuk(n, 0, 10);
            };
            ganti.run();
            isi(k.admin() ? Ui.responsiveThreeCol(kartu, lebar()) : Ui.responsiveGrid(kartu, lebar(), 9999, 560), segmen(opsi, tab, t -> { tab = t; ganti.run(); }), wadah);
        });
    }

    private static boolean menunggu(JsonNode n) { return F.s(n, "statusPencairan").equals("MENUNGGU"); }

    /** Pembayaran online diperiksa server, jadi tidak menunggu admin. */
    private static boolean perluDiperiksa(JsonNode n) { return menunggu(n) && !F.s(n, "metode").equals("ONLINE"); }

    private static String cara(JsonNode n) {
        return switch (F.s(n, "metode")) {
            case "ONLINE" -> "Online lewat Midtrans";
            case "TRANSFER" -> "Transfer bank" + (F.s(n, "buktiId").isEmpty() ? "" : ", ada bukti");
            default -> F.s(n, "penerima").isEmpty() ? "Tunai" : "Tunai lewat " + F.s(n, "penerima");
        };
    }

    private void terima(JsonNode n) {
        Lembar.konfirmasi("Uangnya sudah diterima?", "Pastikan " + F.rp(n.path("jumlah").asDouble()) + " dari " + F.s(n, "nama")
                        + (F.s(n, "metode").equals("TRANSFER") ? " sudah masuk ke " + F.s(n, "rekening") + ", tepat sampai angka terakhir." : " sudah Anda terima.") + " Saldo warga langsung bertambah.",
                "Ya, sudah diterima", () -> kirim(() -> ApiService.put("/dompet/deposit/" + F.s(n, "id") + "/terima", null), "Saldo " + F.s(n, "nama") + " bertambah."));
    }

    private void tolak(JsonNode n) {
        Lembar.konfirmasi("Tolak isi saldo?", F.s(n, "nama") + " diberi tahu bahwa uangnya belum ditemukan.",
                "Tolak", () -> kirim(() -> ApiService.put("/dompet/deposit/" + F.s(n, "id") + "/tolak", null), "Isi saldo ditolak."));
    }

    private void bukti(JsonNode n) {
        ImageView iv = new ImageView();
        iv.setPreserveRatio(true);
        iv.setFitWidth(420);
        iv.setFitHeight(460);
        Label tunggu = Ui.muted("Memuat bukti...");
        StackPane wadah = new StackPane(tunggu, iv);
        wadah.setMinHeight(240);
        Lembar l = new Lembar(F.rp(n.path("jumlah").asDouble()) + " dari " + F.s(n, "nama"), "Cocokkan dengan mutasi rekening Anda. Foto saja bisa dipalsukan.", wadah, 500);
        if (perluDiperiksa(n)) l.tombol(Ui.button("Tolak", "btn-danger-ghost", e -> { l.tutup(); tolak(n); }), Ui.button("Terima", "btn-primary", e -> { l.tutup(); terima(n); }));
        l.buka();
        Latar.jalankan(() -> new Image(new ByteArrayInputStream(ApiService.berkas(F.s(n, "buktiId")))), img -> { tunggu.setVisible(false); iv.setImage(img); }, tunggu::setText);
    }

    private Node kas(List<JsonNode> d) {
        Tabel<JsonNode> t = new Tabel<JsonNode>("Tidak ada uang di petugas", "Uang tunai yang diterima petugas saat menjemput muncul di sini.")
                .kolom("Petugas", 1.6, n -> F.s(n, "nama")).kolom("Sejak", 1.2, n -> F.waktu(F.s(n, "sejak"))).angka("Transaksi", 0.9, n -> F.s(n, "transaksi"))
                .angka("Uang dipegang", 1.3, n -> F.rp(n.path("total").asDouble()))
                .aksi(150, n -> List.of(Ui.button("Sudah disetor", "btn-primary", e -> Lembar.konfirmasi("Uangnya sudah Anda terima?",
                        "Hitung dulu: " + F.rp(n.path("total").asDouble()) + " dari " + F.s(n, "nama") + ". Saldo warga sudah bertambah sejak petugas menerimanya.",
                        "Ya, sudah disetor", () -> kirim(() -> ApiService.put("/dompet/kas/" + F.s(n, "petugasId") + "/setor", Map.of("jumlah", n.path("total").decimalValue())), "Setoran " + F.s(n, "nama") + " tercatat.")))));
        t.isi(d);
        return t.kartu("Kas petugas", "Uang tunai warga yang belum disetor ke Anda", t.pencarian("Cari petugas", n -> F.s(n, "nama")), null);
    }

    private static double jumlah(List<JsonNode> d) { return d.stream().mapToDouble(n -> n.path("jumlah").asDouble()).sum(); }

    private Node deposit(Data d) {
        Tabel<JsonNode> t = new Tabel<JsonNode>("Belum ada isi saldo", "Permintaan warga muncul di sini.")
                .kolom("Waktu", 1.1, n -> F.waktu(F.s(n, "createdAt"))).kolom("Warga", 1.4, n -> F.s(n, "nama"))
                .kolom("Cara bayar", 2.3, DompetHalaman::cara)
                .angka("Jumlah", 1.1, n -> F.rp(n.path("jumlah").asDouble())).status("Status", 1, n -> F.s(n, "statusPencairan"))
                .aksi(270, n -> {
                    List<Button> b = new ArrayList<>();
                    if (!F.s(n, "buktiId").isEmpty()) b.add(Ui.button("Lihat bukti", "btn-secondary", e -> bukti(n)));
                    if (perluDiperiksa(n)) {
                        b.add(Ui.button("Terima", "btn-primary", e -> terima(n)));
                        b.add(Ui.button("Tolak", "btn-danger-ghost", e -> tolak(n)));
                    }
                    return b;
                });
        t.isi(d.deposit);
        return t.kartu("Permintaan isi saldo", d.rekening.isEmpty() ? "Rekening belum diisi, jadi warga hanya bisa membayar tunai" : "Tujuan transfer: " + d.rekening,
                Ui.button(d.rekening.isEmpty() ? "Isi rekening" : "Ubah rekening", "btn-secondary", e ->
                        new Formulir("Rekening tujuan isi saldo", "Warga melihatnya saat memilih transfer. Kosongkan untuk hanya menerima tunai.", "Simpan rekening")
                                .teks("rekening", "Bank, nomor, dan atas nama", d.rekening)
                                .buka(v -> ApiService.put("/dompet/rekening", Map.of("rekening", v.get("rekening"))), x -> selesai("Rekening tersimpan."))),
                t.pencarian("Cari warga atau jumlah", n -> F.s(n, "nama") + " " + F.rp(n.path("jumlah").asDouble())));
    }

    private Node pencairan(List<JsonNode> d) {
        Tabel<JsonNode> t = new Tabel<JsonNode>("Belum ada pencairan", "Permintaan warga muncul di sini.")
                .kolom("Waktu", 1.1, n -> F.waktu(F.s(n, "createdAt"))).kolom("Warga", 1.4, n -> F.s(n, "nama")).kolom("Tujuan", 1.9, n -> F.s(n, "rekening"))
                .angka("Jumlah", 1.1, n -> F.rp(n.path("jumlah").asDouble())).status("Status", 1, n -> F.s(n, "statusPencairan"))
                .aksi(190, n -> !F.s(n, "statusPencairan").equals("MENUNGGU") ? List.of() : List.of(
                        Ui.button("Sudah dibayar", "btn-primary", e -> Lembar.konfirmasi("Tandai sudah dibayar?", "Pastikan " + F.rp(n.path("jumlah").asDouble()) + " sudah Anda transfer ke " + F.s(n, "rekening") + ". Aplikasi ini hanya mencatat, tidak mengirim uang.",
                                "Ya, sudah ditransfer", () -> kirim(() -> ApiService.put("/dompet/pencairan/" + F.s(n, "id") + "/bayar", null), "Pencairan ditandai dibayar."))),
                        Ui.button("Tolak", "btn-danger-ghost", e -> Lembar.konfirmasi("Tolak pencairan?", F.rp(n.path("jumlah").asDouble()) + " dikembalikan ke saldo " + F.s(n, "nama") + ".",
                                "Tolak pencairan", () -> kirim(() -> ApiService.put("/dompet/pencairan/" + F.s(n, "id") + "/tolak", null), "Pencairan ditolak, saldo dikembalikan.")))));
        t.isi(d);
        return t.kartu("Penarikan lama", "Transfer dulu lewat bank Anda, lalu tandai di sini", t.pencarian("Cari warga", n -> F.s(n, "nama")), null);
    }

    private Node saldo(List<JsonNode> d) {
        Tabel<JsonNode> t = new Tabel<JsonNode>("Belum ada warga", "Saldo muncul setelah warga mendaftar.")
                .kolom("Warga", 2, n -> F.s(n, "nama")).angka("Saldo", 1.2, n -> F.rp(n.path("saldo").asDouble())).angka("Poin", 0.8, n -> F.bulat(n.path("poin").asDouble()));
        if (k.admin()) t.aksi(130, n -> List.of(Ui.button("Tambah saldo", "btn-secondary", e ->
                new Formulir("Tambah saldo " + F.s(n, "nama"), "Tercatat di audit atas nama Anda.", "Tambah saldo").teks("jumlah", "Jumlah (Rp)", "").wajib()
                        .buka(v -> ApiService.put("/dompet/topup/" + F.s(n, "userId"), Map.of("jumlah", FormValidator.parsePositiveDecimal(v.get("jumlah"), "Jumlah"))), x -> selesai("Saldo bertambah.")))));
        t.isi(d);
        return t.kartu("Saldo warga", null, t.pencarian("Cari warga", n -> F.s(n, "nama")), null);
    }

    private Node mutasi(List<JsonNode> d) {
        Tabel<JsonNode> t = new Tabel<JsonNode>("Belum ada mutasi", "Isi saldo dan biaya setoran tercatat di sini.")
                .kolom("Waktu", 1.1, n -> F.waktu(F.s(n, "createdAt"))).kolom("Warga", 1.4, n -> F.s(n, "nama")).kolom("Keterangan", 2.4, n -> F.s(n, "keterangan"))
                .angka("Jumlah", 1.2, n -> (List.of("DEBIT", "REVERSAL").contains(F.s(n, "jenis")) ? "-" : "+") + F.rp(n.path("jumlah").asDouble()))
                .kolom("Status", 1, n -> F.rapi(F.s(n, "statusPencairan", "Selesai")));
        t.isi(d);
        return t.kartu("Mutasi terbaru", null, t.pencarian("Cari warga atau keterangan", n -> F.s(n, "nama") + F.s(n, "keterangan")), null);
    }
}
