package com.resik.admin.ui.halaman;

import com.fasterxml.jackson.databind.JsonNode;
import com.resik.admin.model.Penjemputan;
import com.resik.admin.service.ApiService;
import com.resik.admin.ui.design.*;
import com.resik.admin.util.FormValidator;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public final class PenjemputanHalaman extends Halaman {

    private static final Map<String, String> JAM = Formulir.opsi("08:00-10:00", "08.00 sampai 10.00", "10:00-12:00", "10.00 sampai 12.00",
            "13:00-15:00", "13.00 sampai 15.00", "15:00-17:00", "15.00 sampai 17.00");
    private String status = "SEMUA";
    private String perintah;
    private Tabel<Penjemputan> tabel;

    /** @param perintah "baru", "langsung", "qr", atau id penjemputan yang langsung dibuka; boleh null. */
    public PenjemputanHalaman(Konteks k, String perintah) {
        super(k, "Penjemputan", "Tugaskan petugas, timbang, lalu biayanya dipotong dari saldo warga.",
                Ui.button("Pindai kode QR", "btn-secondary", e -> k.buka().accept("penjemputan#qr")),
                Ui.button("Setoran langsung", "btn-secondary", e -> k.buka().accept("penjemputan#langsung")),
                Ui.button("Tambah penjemputan", "btn-primary", e -> k.buka().accept("penjemputan#baru")));
        this.perintah = perintah;
    }

    @Override public void muat() { ambil(ApiService::getPenjemputan, this::tampil); }

    private void tampil(List<Penjemputan> data) {
        Map<String, String> opsi = new LinkedHashMap<>();
        opsi.put("SEMUA", "Semua " + data.size());
        for (String s : List.of("MENUNGGU", "DIJADWALKAN", "DIPROSES", "SELESAI", "DIBATALKAN"))
            opsi.put(s, F.rapi(s) + " " + data.stream().filter(p -> s.equals(p.getStatus())).count());
        tabel = new Tabel<Penjemputan>("Belum ada penjemputan", "Tidak ada data yang cocok dengan saringan ini.")
                .angka("No.", 0.6, p -> String.valueOf(p.getId()))
                .kolom("Warga", 1.5, F::warga)
                .kolom("Alamat", 2.2, Penjemputan::getAlamat)
                .kolom("Jadwal", 1.7, PenjemputanHalaman::jadwal)
                .kolom("Petugas", 1.3, p -> p.getPetugas() == null ? "Belum ada" : p.getPetugas().getNama())
                .angka("Berat", 0.9, p -> F.kg(F.berat(p)))
                .status("Status", 1.2, Penjemputan::getStatus)
                .klik(this::detail);
        tabel.isi(data);
        TextField cari = tabel.pencarian("Cari nama, alamat, atau kode", p -> F.warga(p) + " " + p.getAlamat() + " " + p.getQrCode() + " " + p.getId());
        Runnable saring = () -> tabel.saring(p -> status.equals("SEMUA") || status.equals(p.getStatus()));
        saring.run();
        isi(tabel.kartu("Daftar penjemputan", "Klik baris untuk melihat rincian dan tindakan", cari,
                segmen(opsi, status, s -> { status = s; saring.run(); })));
        String c = perintah;
        perintah = null;
        if (c == null) return;
        switch (c) {
            case "baru" -> formBaru();
            case "langsung" -> setoranLangsung();
            case "qr" -> formQr();
            default -> data.stream().filter(p -> c.equals(String.valueOf(p.getId()))).findFirst().ifPresent(this::detail);
        }
    }

    private void formQr() {
        new Formulir("Pindai kode QR", "Arahkan alat pemindai ke layar warga, atau ketik kodenya.", "Cari")
                .teks("kode", "Kode penjemputan", "").wajib()
                .buka(v -> ApiService.penjemputanDariQr(v.get("kode").toUpperCase(Locale.ROOT)), this::detail);
    }

    private void formBaru() {
        Latar.jalankan(() -> List.of(ApiService.daftar("/user/all"), ApiService.daftar("/lokasi"), ApiService.daftar("/sampah")), d -> {
            List<JsonNode> warga = d.get(0).stream().filter(n -> F.s(n, "role").equals("MASYARAKAT")).toList();
            if (warga.isEmpty()) { Lembar.gagal("Belum ada warga terdaftar."); return; }
            Map<String, String> unit = Formulir.opsi("", "Belum ditentukan");
            unit.putAll(Formulir.opsi(d.get(1), n -> F.s(n, "id"), n -> F.s(n, "nama")));
            Map<String, String> sampah = Formulir.opsi(d.get(2), n -> F.s(n, "id"), n -> F.s(n, "nama"));
            new Formulir("Tambah penjemputan", "Untuk warga yang mendaftar lewat telepon atau datang langsung.", "Simpan penjemputan")
                    .pilihan("userId", "Warga", Formulir.opsi(warga, n -> F.s(n, "id"), n -> F.s(n, "nama")), F.s(warga.get(0), "id"))
                    .teks("alamat", "Alamat penjemputan", F.s(warga.get(0), "alamat")).wajib()
                    .tanggal("tanggal", "Tanggal", LocalDate.now().plusDays(1)).wajib()
                    .pilihan("jam", "Jam", JAM, "08:00-10:00")
                    .pilihan("lokasi", "Unit bank sampah", unit, "")
                    .pilihan("sampah", "Jenis sampah", sampah, sampah.keySet().iterator().next())
                    .teks("berat", "Perkiraan berat (kg)", "").wajib()
                    .teks("catatan", "Catatan untuk petugas", "")
                    .buka(v -> {
                        Map<String, Object> b = new HashMap<>();
                        b.put("userId", Long.valueOf(v.get("userId")));
                        b.put("alamat", v.get("alamat"));
                        b.put("tanggalJemput", v.get("tanggal"));
                        b.put("waktuJemput", v.get("jam"));
                        b.put("catatan", v.get("catatan"));
                        if (!v.get("lokasi").isEmpty()) b.put("lokasiId", Long.valueOf(v.get("lokasi")));
                        b.put("details", List.of(Map.of("sampahId", Long.valueOf(v.get("sampah")),
                                "estimasiBerat", FormValidator.parseWeightKg(v.get("berat"), "Perkiraan berat"))));
                        return ApiService.post("/penjemputan", b);
                    }, x -> selesai("Penjemputan tersimpan."));
        }, Lembar::gagal);
    }

    private void detail(Penjemputan p) {
        VBox v = new VBox(13);
        v.getChildren().addAll(langkah(p.getStatus()),
                baris("Warga", F.warga(p) + (p.getUser() != null && p.getUser().getNoTelp() != null ? "\n" + p.getUser().getNoTelp() : "")),
                baris("Alamat", p.getAlamat()),
                baris("Jadwal", jadwal(p)),
                baris("Petugas", p.getPetugas() == null ? "Belum ditugaskan" : p.getPetugas().getNama()),
                baris("Unit", p.getLokasi() == null ? "Belum ditentukan" : p.getLokasi().nama()),
                baris("Kode", p.getQrCode()));
        if (p.getCatatan() != null && !p.getCatatan().isBlank()) v.getChildren().add(baris("Catatan", p.getCatatan()));
        VBox rinci = new VBox(8);
        rinci.getStyleClass().add("feed-well");
        rinci.setPadding(new Insets(12, 14, 12, 14));
        if (p.getDetailList() != null) for (var d : p.getDetailList()) {
            Region titik = new Region();
            titik.setMinSize(10, 10); titik.setMaxSize(10, 10);
            titik.setStyle("-fx-background-radius: 3; -fx-background-color: " + Theme.hex(Theme.kategori(d.getSampah() == null ? null : d.getSampah().getKategori())) + ";");
            String berat = d.getBeratAktual() != null ? F.kg(d.getBeratAktual().doubleValue()) + "   " + F.rp(d.getSubtotal())
                    : "perkiraan " + F.kg(d.getEstimasiBerat() == null ? 0 : d.getEstimasiBerat().doubleValue());
            HBox h = new HBox(10, titik, new Label(d.getSampah() == null ? "Sampah" : d.getSampah().getNama()), Ui.spacer(), new Label(berat));
            h.setAlignment(Pos.CENTER_LEFT);
            rinci.getChildren().add(h);
        }
        if (rinci.getChildren().isEmpty()) rinci.getChildren().add(Ui.muted("Jenis sampah belum dirinci. Petugas mengisinya saat menimbang."));
        if (p.getTransaksi() != null) {
            Label total = new Label((p.getTransaksi().isDitagih() ? "Biaya " : "Dibayarkan ke warga ") + F.rp(p.getTransaksi().getTotalHarga()));
            total.getStyleClass().add("strip-value");
            rinci.getChildren().add(total);
        }
        v.getChildren().add(rinci);
        if (p.getKonfirmasi() != null) {
            v.getChildren().add(baris("Diperiksa warga", "KEBERATAN".equals(p.getKonfirmasi()) ? "Keberatan: " + p.getUlasan()
                    : "Sesuai" + (p.getNilai() == null ? "" : ", nilai " + p.getNilai() + " dari 5") + (p.getUlasan() == null ? "" : "\n" + p.getUlasan())));
            if (p.getTanggapan() != null) v.getChildren().add(baris("Tanggapan", p.getTanggapan()));
        }
        foto(v, "Foto dari warga", p.getFotoId());
        foto(v, "Bukti timbang", p.getFotoBuktiId());

        Lembar l = new Lembar("Penjemputan " + p.getId(), null, v, 560);
        boolean final_ = "SELESAI".equals(p.getStatus()) || "DIBATALKAN".equals(p.getStatus());
        if (k.admin() && !"DIBATALKAN".equals(p.getStatus())) l.tombol(Ui.button("Batalkan", "btn-danger-ghost", e -> {
            l.tutup();
            Lembar.konfirmasi("Batalkan penjemputan " + p.getId() + "?", "SELESAI".equals(p.getStatus())
                    ? (p.getTransaksi() == null || p.getTransaksi().isDitagih() ? "Biayanya dikembalikan ke saldo warga dan poinnya ditarik."
                        : "Uang yang dulu dibayarkan dan poinnya ditarik dari saldo warga.") : "Warga akan diberi tahu bahwa penjemputan ini batal.",
                    "Ya, batalkan", () -> kirim(() -> ApiService.post("/penjemputan/" + p.getId() + "/void", null), "Penjemputan dibatalkan."));
        }), Ui.spacer());
        if (!final_) {
            l.tombol(Ui.button(p.getPetugas() == null ? "Tugaskan petugas" : "Ganti petugas", "btn-secondary", e -> { l.tutup(); tugaskan(p); }));
            if ("DIJADWALKAN".equals(p.getStatus()))
                l.tombol(Ui.button("Mulai jemput", "btn-secondary", e -> { l.tutup(); kirim(() -> ApiService.put("/penjemputan/" + p.getId() + "/status", Map.of("status", "DIPROSES")), "Penjemputan sedang diproses."); }));
            l.tombol(Ui.button("Timbang", "btn-primary", e -> { l.tutup(); timbang(p); }));
        }
        l.buka();
    }

    private static String jadwal(Penjemputan p) {
        return F.tgl(p.getTanggalJemput()) + (p.diantar() ? ", diantar" : p.getWaktuJemput() == null ? "" : ", " + p.getWaktuJemput());
    }

    private static Node langkah(String status) {
        if ("DIBATALKAN".equals(status)) return Ui.statusBadge(status);
        List<String> urut = List.of("MENUNGGU", "DIJADWALKAN", "DIPROSES", "SELESAI");
        int di = urut.indexOf(status);
        HBox h = new HBox(8);
        for (int i = 0; i < urut.size(); i++) {
            Region garis = new com.resik.admin.ui.design.Batang(i <= di ? 1 : 0, null, 9);
            Label t = Ui.subtle(F.rapi(urut.get(i)));
            if (i == di) t.setStyle("-fx-text-fill: -resik-success-text; -fx-font-weight: 700;");
            VBox v = new VBox(5, garis, t);
            HBox.setHgrow(v, Priority.ALWAYS);
            v.setPrefWidth(100);
            h.getChildren().add(v);
        }
        Gerak.masuk(h.getChildren());
        return h;
    }

    private static void foto(VBox v, String label, String id) {
        if (id == null) return;
        ImageView iv = new ImageView();
        iv.setFitWidth(500);
        iv.setFitHeight(260);
        iv.setPreserveRatio(true);
        v.getChildren().addAll(Ui.muted(label), iv);
        Latar.jalankan(() -> new Image(new ByteArrayInputStream(ApiService.berkas(id))), img -> { iv.setImage(img); Gerak.masuk(iv, 0, 0); }, m -> { });
    }

    private void tugaskan(Penjemputan p) {
        Latar.jalankan(() -> ApiService.daftar("/user/all").stream()
                .filter(n -> F.s(n, "role").equals("PETUGAS") && n.path("aktif").asBoolean(true)).toList(), petugas -> {
            if (petugas.isEmpty()) { Lembar.gagal("Belum ada petugas aktif. Buat akunnya di menu Pengguna."); return; }
            String awal = p.getPetugas() != null ? String.valueOf(p.getPetugas().getId()) : F.s(petugas.get(0), "id");
            new Formulir("Tugaskan petugas", "Petugas dan warga langsung mendapat pemberitahuan.", "Tugaskan")
                    .pilihan("id", "Petugas", Formulir.opsi(petugas, n -> F.s(n, "id"), n -> F.s(n, "nama")), awal)
                    .buka(v -> ApiService.put("/penjemputan/" + p.getId() + "/assign/" + v.get("id"), null), x -> selesai("Petugas ditugaskan."));
        }, Lembar::gagal);
    }

    /** Tiap jenis sampah punya berat sendiri; petugas juga bisa menambah jenis yang ditemukan di lokasi. */
    private static final class IsianTimbang {
        private record Baris(Long detailId, ComboBox<String> pilih, TextField berat, double harga) { }

        private final Map<String, JsonNode> jenis = new LinkedHashMap<>();
        private final List<Baris> semua = new ArrayList<>();
        private final VBox daftar = new VBox(8);
        private final Label total = new Label();

        IsianTimbang(List<JsonNode> sampah, List<Penjemputan.DetailPenjemputan> awal) {
            sampah.forEach(n -> jenis.put(F.s(n, "id"), n));
            total.getStyleClass().add("strip-value");
            if (awal != null) for (var d : awal) {
                TextField f = isianBerat(this::hitung);
                f.setText(d.getEstimasiBerat() == null ? "" : d.getEstimasiBerat().stripTrailingZeros().toPlainString());
                double harga = d.getSampah() == null || d.getSampah().getHargaPerKg() == null ? 0 : d.getSampah().getHargaPerKg().doubleValue();
                semua.add(new Baris(d.getId(), null, f, harga));
                HBox h = Ui.rowCard(10);
                h.getChildren().addAll(new VBox(1, Ui.heading(d.getSampah() == null ? "Sampah" : d.getSampah().getNama()), Ui.subtle(F.rp(harga) + " per kg")),
                        Ui.spacer(), f, Ui.muted("kg"));
                daftar.getChildren().add(h);
            }
            if (semua.isEmpty()) tambah();
            hitung();
        }

        private void hitung() {
            double t = 0;
            for (Baris b : semua) {
                double h = b.pilih == null ? b.harga : b.pilih.getValue() == null ? 0 : jenis.get(b.pilih.getValue()).path("hargaPerKg").asDouble();
                try { t += h * Double.parseDouble(b.berat.getText().trim().replace(',', '.')); } catch (NumberFormatException ignored) { }
            }
            total.setText("Biaya dari saldo warga: " + F.rp(t));
        }

        private void tambah() {
            ComboBox<String> c = Ui.comboBox();
            c.setItems(FXCollections.observableArrayList(jenis.keySet()));
            c.setConverter(new javafx.util.StringConverter<>() {
                @Override public String toString(String s) { return s == null ? "" : F.s(jenis.get(s), "nama"); }
                @Override public String fromString(String s) { return s; }
            });
            c.setPromptText("Pilih jenis sampah");
            c.valueProperty().addListener((o, a, b) -> hitung());
            TextField f = isianBerat(this::hitung);
            semua.add(new Baris(null, c, f, 0));
            HBox h = Ui.rowCard(10);
            h.getChildren().addAll(c, Ui.spacer(), f, Ui.muted("kg"));
            daftar.getChildren().add(h);
            Gerak.masuk(h, 0, 10);
        }

        Formulir pasang(Formulir f) {
            return f.node(daftar).node(Ui.button("Tambah jenis sampah", "btn-secondary", e -> tambah())).node(total)
                    .nilai("rincian", () -> {
                        StringBuilder s = new StringBuilder();
                        for (Baris b : semua) s.append(b.detailId == null ? "s" + (b.pilih.getValue() == null ? "" : b.pilih.getValue()) : "d" + b.detailId)
                                .append('=').append(b.berat.getText().trim()).append(';');
                        return s.toString();
                    })
                    .gambar("foto", "Foto bukti timbang (opsional)");
        }

        /** @param kunciBerat nama field berat yang dipakai alamat API tujuan. */
        static List<Map<String, Object>> baca(String rincian, String kunciBerat) {
            List<Map<String, Object>> hasil = new ArrayList<>();
            for (String s : rincian.split(";")) {
                String[] a = s.split("=", 2);
                if (a.length < 2 || a[1].isBlank() || a[1].matches("0+([.,]0+)?")) continue;
                if (a[0].length() < 2) throw new IllegalArgumentException("Pilih jenis sampah untuk setiap berat yang diisi.");
                BigDecimal kg = FormValidator.parseWeightKg(a[1], "Berat");
                hasil.add(Map.of(a[0].charAt(0) == 'd' ? "detailId" : "sampahId", Long.valueOf(a[0].substring(1)), kunciBerat, kg));
            }
            if (hasil.isEmpty()) throw new IllegalArgumentException("Isi berat minimal satu jenis sampah.");
            return hasil;
        }
    }

    private void timbang(Penjemputan p) {
        Latar.jalankan(() -> ApiService.daftar("/sampah"), jenis -> new IsianTimbang(jenis, p.getDetailList())
                .pasang(new Formulir("Timbang penjemputan " + p.getId(), "Isi berat sebenarnya. Kosongkan atau isi 0 untuk jenis yang tidak ada.", "Simpan timbangan"))
                .buka(v -> {
                    Map<String, Object> b = new HashMap<>();
                    b.put("penjemputanId", p.getId());
                    b.put("details", IsianTimbang.baca(v.get("rincian"), "beratAktual"));
                    if (!v.get("foto").isEmpty()) b.put("fotoBuktiId", ApiService.unggah(new java.io.File(v.get("foto"))));
                    return ApiService.post("/penjemputan/timbang", b);
                }, x -> selesai("Timbangan tersimpan. Biayanya dipotong dari saldo " + F.warga(p) + ".")), Lembar::gagal);
    }

    /** Warga datang sendiri ke unit: pilih orangnya, timbang, selesai. */
    private void setoranLangsung() {
        Latar.jalankan(() -> List.of(ApiService.daftar("/user/all"), ApiService.daftar("/lokasi"), ApiService.daftar("/sampah")), d -> {
            List<JsonNode> warga = d.get(0).stream().filter(n -> F.s(n, "role").equals("MASYARAKAT") && n.path("aktif").asBoolean(true)).toList();
            if (warga.isEmpty()) { Lembar.gagal("Belum ada warga terdaftar."); return; }
            Map<String, String> unit = Formulir.opsi(d.get(1), n -> F.s(n, "id"), n -> F.s(n, "nama"));
            unit.put("", "Tidak dicatat");
            // Kunci tetap sama bila formulir dikirim ulang, jadi saldo tidak dipotong dua kali.
            String kunci = UUID.randomUUID().toString();
            new IsianTimbang(d.get(2), null).pasang(new Formulir("Setoran langsung", "Untuk warga yang mengantar sampahnya sendiri ke unit.", "Simpan setoran")
                            .pilihan("userId", "Warga", Formulir.opsi(warga, n -> F.s(n, "id"), n -> F.s(n, "nama") + " (" + F.s(n, "email") + ")"), "").wajib()
                            .pilihan("lokasi", "Unit bank sampah", unit, unit.keySet().iterator().next()))
                    .buka(v -> {
                        Map<String, Object> b = new HashMap<>();
                        b.put("userId", Long.valueOf(v.get("userId")));
                        b.put("kunci", kunci);
                        if (!v.get("lokasi").isEmpty()) b.put("lokasiId", Long.valueOf(v.get("lokasi")));
                        b.put("details", IsianTimbang.baca(v.get("rincian"), "berat"));
                        if (!v.get("foto").isEmpty()) b.put("fotoBuktiId", ApiService.unggah(new java.io.File(v.get("foto"))));
                        return ApiService.post("/penjemputan/langsung", b);
                    }, x -> selesai("Setoran tersimpan. Biayanya dipotong dari saldo " + F.s(x.path("user"), "nama", "warga") + "."));
        }, Lembar::gagal);
    }
    private static TextField isianBerat(Runnable berubah) {
        TextField f = Ui.textField("0");
        f.setPrefWidth(84);
        f.setAlignment(Pos.CENTER_RIGHT);
        f.textProperty().addListener((o, a, b) -> berubah.run());
        return f;
    }
}
