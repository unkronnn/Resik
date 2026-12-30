package com.resik.admin.ui;

import com.fasterxml.jackson.databind.JsonNode;
import com.resik.admin.config.AppConfig;
import com.resik.admin.service.ApiService;
import com.resik.admin.service.AuthService;
import com.resik.admin.ui.design.*;
import com.resik.admin.ui.halaman.*;
import javafx.application.Platform;
import javafx.scene.layout.*;
import javafx.stage.Stage;

/** Ruang kerja setelah masuk: bilah judul, navigasi, dan halaman yang sedang dibuka. */
public final class DashboardView {

    private final VBox view = new VBox();
    private final StackPane wadah = new StackPane();
    private final Stage stage;
    private final Sidebar sidebar;
    private final AppTitleBar judul = new AppTitleBar();
    private final PusatChat chat = new PusatChat();
    private final KartuPesan kartuPesan = new KartuPesan(chat);
    private final Konteks konteks;
    private boolean ditutup;

    public DashboardView(Stage stage) {
        this.stage = stage;
        view.getStyleClass().add("app-window");
        Theme.bindRoot(view);
        sidebar = new Sidebar(AppConfig.userName, AuthService.isAdmin() ? "Admin" : "Petugas", this::navigateTo, () -> keluar(null));
        konteks = new Konteks(this::navigateTo, this::segarkanLencana, chat, sidebar::setNama, () -> gantiSandi(false));
        menu();

        judul.bindStage(stage);
        judul.setWorkspaceContext(AuthService.isAdmin() ? "Admin" : "Petugas");
        chat.terhubung.addListener((o, a, b) -> judul.setStatus(b ? "Tersambung" : "Menyambungkan", b));
        judul.setStatus("Menyambungkan", false);

        BorderPane badan = new BorderPane(new StackPane(wadah, kartuPesan, new Pemuat()));
        badan.setLeft(sidebar);
        StackPane lapisan = new StackPane(badan);
        VBox.setVgrow(lapisan, Priority.ALWAYS);
        view.getChildren().addAll(judul, lapisan);
        view.widthProperty().addListener((o, a, w) -> { sidebar.sesuaikan(w.doubleValue()); judul.setCompact(w.doubleValue() < 880); });

        Lembar.pasang(lapisan);
        ApiService.saatSesiBerakhir(() -> Platform.runLater(() -> keluar("Sesi Anda berakhir. Silakan masuk lagi.")));
        chat.mulai();
        segarkanLencana();
        navigateTo("beranda");
    }

    private void menu() {
        sidebar.tambah("beranda", "Beranda", Icon.DASHBOARD);
        sidebar.tambah("penjemputan", "Penjemputan", Icon.PICKUP);
        sidebar.tambah("jadwal", "Jadwal", Icon.RIWAYAT);
        sidebar.tambahBagian("Gudang dan unit");
        sidebar.tambah("stok", "Stok gudang", Icon.TIMBANG);
        sidebar.tambah("sampah", "Jenis sampah", Icon.SAMPAH);
        sidebar.tambah("unit", "Unit bank sampah", Icon.LOKASI);
        sidebar.tambahBagian("Warga");
        sidebar.tambah("dompet", "Dompet", Icon.WALLET);
        sidebar.tambah("voucher", "Voucher", Icon.MAIL);
        sidebar.tambah("peringkat", "Peringkat", Icon.LEADERBOARD);
        sidebar.tambah("ulasan", "Ulasan warga", Icon.BINTANG);
        sidebar.tambah("edukasi", "Edukasi", Icon.EDUKASI);
        sidebar.tambahBagian("Pengelolaan");
        sidebar.tambah("laporan", "Laporan", Icon.LAPORAN);
        if (AuthService.isAdmin()) {
            sidebar.tambah("pengumuman", "Pengumuman", Icon.PENGUMUMAN);
            sidebar.tambah("users", "Pengguna", Icon.USERS);
            sidebar.tambah("audit", "Catatan aktivitas", Icon.LOCK);
        }
        sidebar.tambah("profil", "Profil saya", Icon.PROFIL);
    }

    /** Membuka halaman. Bagian setelah tanda pagar adalah perintah, misalnya "penjemputan#baru". */
    public void navigateTo(String alamat) {
        String[] a = alamat.split("#", 2);
        if (a[0].equals("chat")) { kartuPesan.buka(); return; }
        String id = AuthService.canAccessRoute(a[0]) ? a[0] : "beranda";
        Halaman h = switch (id) {
            case "penjemputan" -> new PenjemputanHalaman(konteks, a.length > 1 ? a[1] : null);
            case "jadwal" -> new JadwalHalaman(konteks);
            case "stok" -> new StokHalaman(konteks);
            case "sampah" -> new SampahHalaman(konteks);
            case "unit" -> new UnitHalaman(konteks);
            case "dompet" -> new DompetHalaman(konteks);
            case "voucher" -> new VoucherHalaman(konteks);
            case "peringkat" -> new PeringkatHalaman(konteks);
            case "ulasan" -> new UlasanHalaman(konteks);
            case "pengumuman" -> new PengumumanHalaman(konteks);
            case "edukasi" -> new EdukasiHalaman(konteks);
            case "laporan" -> new LaporanHalaman(konteks);
            case "users" -> new PenggunaHalaman(konteks);
            case "audit" -> new AuditHalaman(konteks);
            case "profil" -> new ProfilHalaman(konteks);
            default -> new BerandaHalaman(konteks);
        };
        Lembar.tutupSemua();
        sidebar.pilih(id);
        Region t = h.tampilan();
        wadah.getChildren().setAll(t);
        Gerak.masuk(t, 0, 12);
        h.muat();
    }

    private void segarkanLencana() {
        Latar.jalankan(() -> {
            int menunggu = 0, deposit = 0, unit = 0, reset = 0, keberatan = 0;
            for (JsonNode n : ApiService.daftar("/penjemputan/status/MENUNGGU")) menunggu++;
            if (AuthService.isAdmin()) {
                for (JsonNode n : ApiService.daftar("/penjemputan/ulasan")) if (UlasanHalaman.perluDitanggapi(n)) keberatan++;
                for (JsonNode n : ApiService.daftar("/dompet/deposit")) if (n.path("statusPencairan").asText().equals("MENUNGGU")) deposit++;
                for (JsonNode n : ApiService.daftar("/dompet/pencairan")) if (n.path("statusPencairan").asText().equals("MENUNGGU")) deposit++;
                for (JsonNode n : ApiService.daftar("/lokasi/all")) if (n.path("status").asText().equals("MENUNGGU")) unit++;
                for (JsonNode n : ApiService.daftar("/admin/users")) if (n.hasNonNull("resetDimintaAt")) reset++;
            }
            return new int[]{menunggu, deposit, unit, reset, keberatan};
        }, x -> {
            sidebar.setLencana("penjemputan", x[0]);
            sidebar.setLencana("dompet", x[1]);
            sidebar.setLencana("unit", x[2]);
            sidebar.setLencana("users", x[3]);
            sidebar.setLencana("ulasan", x[4]);
        }, m -> { });
    }

    /** @param wajib lembar tidak bisa ditutup sampai password diganti. */
    static void gantiSandi(boolean wajib) { gantiSandi(wajib, () -> Lembar.sukses("Password berhasil diganti.")); }

    static void gantiSandi(boolean wajib, Runnable berhasil) {
        Formulir f = new Formulir("Ganti password", wajib ? "Password akun ini masih password awal. Buat yang baru sebelum melanjutkan." : null, "Ganti password")
                .sandi("lama", "Password sekarang").wajib().sandi("baru", "Password baru (minimal 8 karakter)").wajib().sandi("ulang", "Ulangi password baru").wajib();
        if (wajib) f.harusDiisi();
        f.buka(v -> {
            if (!v.get("baru").equals(v.get("ulang"))) throw new IllegalArgumentException("Password baru dan pengulangannya tidak sama.");
            JsonNode n = ApiService.put("/profil/password", java.util.Map.of("passwordLama", v.get("lama"), "passwordBaru", v.get("baru")));
            AppConfig.authToken = n.path("token").asText();
            return n;
        }, n -> berhasil.run());
    }

    private void keluar(String pesan) {
        if (ditutup) return;
        ditutup = true;
        chat.berhenti();
        ApiService.saatSesiBerakhir(() -> { });
        AuthService.logout();
        Jendela.tampilkan(stage, new LoginView(stage, pesan).getView(), "Resik", false);
    }

    public VBox getView() { return view; }
}
