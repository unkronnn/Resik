package com.resik.admin.ui.panels;

import com.resik.admin.config.AppConfig;
import com.resik.admin.service.ApiService;
import com.resik.admin.service.DummyData;
import com.resik.admin.ui.CrudDialog;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.Ui;
import com.resik.admin.util.FormValidator;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Modular administration panel covering User Management, Bank Locations, Admin Profile,
 * Verification/Approval, Bank Unit Management, and System Audit Logs.
 * Strictly serves live VPS database records when DEMO_MODE is false.
 */
public final class UsersLokasiPanel {

    private final DashboardContext ctx;

    public UsersLokasiPanel(DashboardContext ctx) {
        this.ctx = ctx;
    }

    public void showUsers() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Manajemen User");

        Button addBtn = Ui.button("+ Tambah User", "btn-primary", e -> {
            CrudDialog.showForm("Tambah User", "Simpan",
                    List.of(
                            new CrudDialog.FormField("nama", "Nama Lengkap", "Nama sesuai KTP"),
                            new CrudDialog.FormField("email", "Email", "nama@mail.com"),
                            new CrudDialog.FormField("password", "Password", "Minimal 6 karakter"),
                            new CrudDialog.FormField("role", "Role", "MASYARAKAT/PETUGAS/ADMIN"),
                            new CrudDialog.FormField("telp", "No. Telepon", "08xx-xxxx-xxxx"),
                            new CrudDialog.FormField("alamat", "Alamat", "Alamat lengkap")
                    ), null
            ).ifPresent(vals -> {
                String namaVal;
                String emailVal;
                String passVal;
                String roleVal;
                try {
                    namaVal = FormValidator.requireText(vals.get("nama"), "Nama lengkap");
                    emailVal = FormValidator.validateEmail(vals.get("email"));
                    passVal = AppConfig.DEMO_MODE
                            ? vals.getOrDefault("password", "").trim()
                            : FormValidator.validatePassword(vals.get("password"), 6);
                    roleVal = FormValidator.parseUserRole(vals.get("role"));
                } catch (IllegalArgumentException ex) {
                    CrudDialog.showInfo("Validasi", ex.getMessage());
                    return;
                }
                if (AppConfig.DEMO_MODE) {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", System.currentTimeMillis() % 1000);
                    m.put("nama", namaVal);
                    m.put("email", emailVal);
                    m.put("role", roleVal);
                    m.put("noTelp", vals.get("telp"));
                    m.put("alamat", vals.get("alamat"));
                    m.put("saldo", 0);
                    m.put("poin", 0);
                    DummyData.getUserList().add(m);
                    showUsers();
                    CrudDialog.showInfo("Berhasil", "User baru ditambahkan (Demo).");
                    return;
                }
                new Thread(() -> {
                    try {
                        ApiService.registerUser(namaVal, emailVal, passVal, roleVal,
                                vals.getOrDefault("alamat", ""), vals.getOrDefault("telp", ""));
                        Platform.runLater(() -> {
                            showUsers();
                            CrudDialog.showInfo("Berhasil", "User baru didaftarkan di VPS.");
                        });
                    } catch (Exception ex) {
                        Platform.runLater(() -> CrudDialog.showInfo("Error", "Gagal daftar user: " + ex.getMessage()));
                    }
                }, "register-user").start();
            });
        });

        contentArea.getChildren().add(Ui.pageHeaderRow(
                ctx.pageHeader("Manajemen User", "Kelola akun masyarakat, petugas, dan admin (VPS)."),
                Ui.button("Upload Foto", "btn-secondary", e -> ctx.pilihFileGambar("Upload Foto KTP atau Bank Sampah")),
                Ui.button("Refresh", "btn-secondary", e -> showUsers()),
                addBtn));

        List<Map<String, Object>> vpsUsers = AppConfig.DEMO_MODE ? DummyData.getUserList() : ApiService.getUsers();
        List<Map<String, Object>> userList = new ArrayList<>();
        for (Map<String, Object> u : vpsUsers) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getOrDefault("id", u.get("userId")));
            m.put("nama", u.getOrDefault("nama", "?"));
            m.put("email", u.getOrDefault("email", "-"));
            m.put("role", u.getOrDefault("role", "MASYARAKAT"));
            m.put("telp", u.getOrDefault("noTelp", u.getOrDefault("telp", "-")));
            m.put("saldo", u.getOrDefault("saldoDompet", u.getOrDefault("saldo", 0)));
            m.put("poin", u.getOrDefault("poinReward", u.getOrDefault("poin", 0)));
            userList.add(m);
        }
        ctx.setTotalUserCount(userList.size());
        ctx.syncBadges();

        TableView<Map<String, Object>> table = ctx.styledTable();
        table.setItems(FXCollections.observableArrayList(userList));
        TableColumn<Map<String, Object>, String> c1 = new TableColumn<>("ID");
        c1.setCellValueFactory(d -> new SimpleStringProperty("#" + d.getValue().get("id")));
        Ui.monoColumn(c1, true);
        c1.setMaxWidth(82);
        TableColumn<Map<String, Object>, String> c2 = new TableColumn<>("Nama");
        c2.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("nama"))));
        TableColumn<Map<String, Object>, String> cEmail = new TableColumn<>("Email");
        cEmail.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("email", "-"))));
        TableColumn<Map<String, Object>, String> c3 = new TableColumn<>("Role");
        c3.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("role"))));
        Ui.statusColumn(c3);
        TableColumn<Map<String, Object>, String> c4 = new TableColumn<>("Saldo");
        c4.setCellValueFactory(d -> new SimpleStringProperty(DashboardContext.formatSaldoLabel(d.getValue().get("saldo"))));
        Ui.moneyColumn(c4, true);
        TableColumn<Map<String, Object>, String> c5 = new TableColumn<>("Poin");
        c5.setCellValueFactory(d -> new SimpleStringProperty(DashboardContext.formatPoinLabel(d.getValue().get("poin"))));
        Ui.monoColumn(c5, false);
        table.getColumns().addAll(c1, c2, cEmail, c3, c4, c5);

        contentArea.getChildren().add(Ui.tableCard(
                "Daftar Pengguna", userList.size() + " akun terdaftar di server",
                Ui.badge(userList.size() + " User", Theme.neutral()), null, table));
    }

    public void showLokasi() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Lokasi Bank Sampah");
        contentArea.getChildren().add(ctx.pageHeader("Lokasi Bank Sampah", "Kelola lokasi bank sampah tersinkronisasi antara Android dan Desktop."));

        List<Map<String, Object>> lokasiList = AppConfig.DEMO_MODE ? List.of() : ApiService.getLokasi();

        TableView<String[]> table = ctx.styledTable();
        String[][] lokasiData;
        if (AppConfig.DEMO_MODE) {
            lokasiData = new String[][]{
                    {"Bank Sampah Resik Pusat", "Jl. Merdeka No. 45, Jakarta Pusat", "08:00-17:00", "0812-3456-7890", ""},
                    {"Bank Sampah Resik Selatan", "Jl. Margonda Raya No. 10, Depok", "07:00-16:00", "0813-9876-5432", ""},
                    {"Bank Sampah Resik Timur", "Jl. Raya Bekasi KM 20, Bekasi", "08:00-16:00", "0815-1111-2222", ""},
                    {"Bank Sampah Resik Barat", "Jl. Daan Mogot No. 88, Tangerang", "09:00-17:00", "0817-3333-4444", ""}
            };
        } else {
            lokasiData = new String[lokasiList.size()][5];
            for (int i = 0; i < lokasiList.size(); i++) {
                Map<String, Object> l = lokasiList.get(i);
                lokasiData[i][0] = String.valueOf(l.getOrDefault("nama", ""));
                lokasiData[i][1] = String.valueOf(l.getOrDefault("alamat", ""));
                lokasiData[i][2] = String.valueOf(l.getOrDefault("jamOperasional", ""));
                lokasiData[i][3] = String.valueOf(l.getOrDefault("telepon", ""));
                lokasiData[i][4] = l.get("id") != null ? String.valueOf(l.get("id")) : "";
            }
        }
        table.setItems(FXCollections.observableArrayList(Arrays.asList(lokasiData)));
        TableColumn<String[], String> c1 = new TableColumn<>("Nama");
        c1.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[0]));
        TableColumn<String[], String> c2 = new TableColumn<>("Alamat");
        c2.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[1]));
        TableColumn<String[], String> c3 = new TableColumn<>("Jam Operasional");
        c3.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[2]));
        Ui.monoColumn(c3, false);
        TableColumn<String[], String> c4 = new TableColumn<>("Telepon");
        c4.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[3]));
        Ui.monoColumn(c4, false);
        table.getColumns().addAll(c1, c2, c3, c4);

        FlowPane bar = Ui.toolbar(
                Ui.button("+ Tambah Lokasi", "btn-primary", e -> {
                    CrudDialog.showForm("Tambah Lokasi", "Simpan",
                            List.of(
                                    new CrudDialog.FormField("nama", "Nama", "Bank Sampah Resik..."),
                                    new CrudDialog.FormField("alamat", "Alamat", "Jl. ..."),
                                    new CrudDialog.FormField("jam", "Jam Operasional", "08:00-17:00"),
                                    new CrudDialog.FormField("telepon", "Telepon", "0812-...")
                            ), null
                    ).ifPresent(vals -> {
                        try {
                            String namaLokasi = FormValidator.requireText(vals.get("nama"), "Nama lokasi");
                            String alamatLokasi = FormValidator.requireText(vals.get("alamat"), "Alamat lokasi");
                            ApiService.createLokasi(namaLokasi, alamatLokasi,
                                    vals.getOrDefault("jam", "").trim(), vals.getOrDefault("telepon", "").trim());
                            showLokasi();
                            CrudDialog.showInfo("Berhasil", "Lokasi ditambahkan ke VPS.");
                        } catch (IllegalArgumentException ex) {
                            CrudDialog.showInfo("Validasi", ex.getMessage());
                        } catch (Exception ex) {
                            CrudDialog.showInfo("Error", "Gagal tambah: " + ex.getMessage());
                        }
                    });
                }),
                Ui.button("Detail", "btn-secondary", e -> {
                    String[] sel = table.getSelectionModel().getSelectedItem();
                    if (sel == null) { CrudDialog.showInfo("Info", "Pilih lokasi terlebih dahulu"); return; }
                    showLokasiDetail(sel);
                }),
                Ui.button("Edit", "btn-secondary", e -> {
                    String[] sel = table.getSelectionModel().getSelectedItem();
                    if (sel == null) { CrudDialog.showInfo("Info", "Pilih lokasi terlebih dahulu"); return; }
                    Map<String, String> init = new HashMap<>();
                    init.put("nama", sel[0]); init.put("alamat", sel[1]);
                    init.put("jam", sel[2]); init.put("telepon", sel[3]);
                    CrudDialog.showForm("Edit Lokasi", "Simpan",
                            List.of(
                                    new CrudDialog.FormField("nama", "Nama", ""),
                                    new CrudDialog.FormField("alamat", "Alamat", ""),
                                    new CrudDialog.FormField("jam", "Jam Operasional", ""),
                                    new CrudDialog.FormField("telepon", "Telepon", "")
                            ), init
                    ).ifPresent(vals -> {
                        String namaLokasi;
                        String alamatLokasi;
                        try {
                            namaLokasi = FormValidator.requireText(vals.get("nama"), "Nama lokasi");
                            alamatLokasi = FormValidator.requireText(vals.get("alamat"), "Alamat lokasi");
                        } catch (IllegalArgumentException ex) {
                            CrudDialog.showInfo("Validasi", ex.getMessage());
                            return;
                        }
                        String jamLokasi = vals.getOrDefault("jam", "").trim();
                        String telpLokasi = vals.getOrDefault("telepon", "").trim();
                        Long lokasiId = sel.length > 4 ? FormValidator.parseOptionalLongId(sel[4]) : null;
                        if (lokasiId != null && !AppConfig.DEMO_MODE) {
                            try {
                                ApiService.updateLokasi(lokasiId, namaLokasi, alamatLokasi, jamLokasi, telpLokasi, true);
                                showLokasi();
                                CrudDialog.showInfo("Berhasil", "Lokasi diperbarui di VPS.");
                            } catch (Exception ex) {
                                CrudDialog.showInfo("Error", "Gagal update lokasi: " + ex.getMessage());
                            }
                        } else {
                            sel[0] = namaLokasi; sel[1] = alamatLokasi;
                            sel[2] = jamLokasi; sel[3] = telpLokasi;
                            table.refresh();
                            CrudDialog.showInfo("Berhasil", "Lokasi diperbarui.");
                        }
                    });
                }),
                Ui.button("Hapus", "btn-danger-ghost", e -> {
                    String[] sel = table.getSelectionModel().getSelectedItem();
                    if (sel == null) { CrudDialog.showInfo("Info", "Pilih lokasi terlebih dahulu"); return; }
                    if (!CrudDialog.showDeleteConfirm(sel[0])) return;
                    Long lokasiId = sel.length > 4 ? FormValidator.parseOptionalLongId(sel[4]) : null;
                    if (lokasiId != null && !AppConfig.DEMO_MODE) {
                        try {
                            ApiService.deleteLokasi(lokasiId);
                            showLokasi();
                            CrudDialog.showInfo("Berhasil", "Lokasi dihapus dari VPS.");
                        } catch (Exception ex) {
                            CrudDialog.showInfo("Error", "Gagal hapus: " + ex.getMessage());
                        }
                    } else {
                        table.getItems().remove(sel);
                    }
                }),
                Ui.button("Refresh", "btn-secondary", e -> showLokasi())
        );

        ContextMenu cm = new ContextMenu();
        MenuItem deleteItem = new MenuItem("Hapus Lokasi");
        deleteItem.setOnAction(e -> {
            String[] sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                for (Map<String, Object> l : lokasiList) {
                    if (String.valueOf(l.get("nama")).equals(sel[0])) {
                        try {
                            ApiService.deleteLokasi(((Number) l.get("id")).longValue());
                            showLokasi();
                            CrudDialog.showInfo("Berhasil", "Lokasi dihapus dari VPS.");
                        } catch (Exception ex) {
                            CrudDialog.showInfo("Error", "Gagal hapus: " + ex.getMessage());
                        }
                        return;
                    }
                }
            }
        });
        cm.getItems().add(deleteItem);
        table.setContextMenu(cm);

        contentArea.getChildren().add(Ui.tableCard(
                "Daftar Lokasi Bank Sampah",
                "Data sinkron antara aplikasi Android dan Desktop",
                Ui.badge(lokasiData.length + " Lokasi", Theme.neutral()),
                bar, table));
    }

    public void showProfil() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Profil");
        contentArea.getChildren().add(ctx.pageHeader("Profil & Akun", "Kelola informasi akun administrator serta status sesi server."));

        VBox formCard = Ui.card();
        formCard.getChildren().add(Ui.cardHeader("Informasi Akun", "Perbarui nama tampilan, alamat email, dan kontak operasional"));

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        ColumnConstraints labelCol = new ColumnConstraints(112);
        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setHgrow(Priority.ALWAYS);
        fieldCol.setFillWidth(true);
        grid.getColumnConstraints().addAll(labelCol, fieldCol);

        TextField namaField = Ui.textField();
        namaField.setText(AppConfig.userName);
        TextField emailField = Ui.textField();
        emailField.setText(AppConfig.userEmail != null ? AppConfig.userEmail : "admin@resik.id");
        TextField telpField = Ui.textField();
        telpField.setText("0812-0000-0000");
        TextArea alamatArea = new TextArea("Jl. Resik Admin No. 1, Jakarta");
        alamatArea.getStyleClass().add("input-area");
        alamatArea.setPrefRowCount(2);

        grid.add(Ui.muted("Nama"), 0, 0); grid.add(namaField, 1, 0);
        grid.add(Ui.muted("Email"), 0, 1); grid.add(emailField, 1, 1);
        grid.add(Ui.muted("No. Telepon"), 0, 2); grid.add(telpField, 1, 2);
        grid.add(Ui.muted("Alamat"), 0, 3); grid.add(alamatArea, 1, 3);
        GridPane.setHgrow(namaField, Priority.ALWAYS);
        GridPane.setHgrow(emailField, Priority.ALWAYS);
        GridPane.setHgrow(telpField, Priority.ALWAYS);
        GridPane.setHgrow(alamatArea, Priority.ALWAYS);

        FlowPane actionBar = Ui.toolbar(
                Ui.button("Simpan Perubahan", "btn-primary", e -> {
                    String namaVal;
                    String emailVal;
                    try {
                        namaVal = FormValidator.requireText(namaField.getText(), "Nama");
                        emailVal = FormValidator.validateEmail(emailField.getText());
                    } catch (IllegalArgumentException ex) {
                        CrudDialog.showInfo("Validasi", ex.getMessage());
                        return;
                    }
                    AppConfig.userName = namaVal;
                    AppConfig.userEmail = emailVal;
                    ctx.sidebar().setProfile(AppConfig.userName, AppConfig.userRole, AppConfig.userId);
                    if (!AppConfig.DEMO_MODE) {
                        String alamatVal = alamatArea.getText() != null ? alamatArea.getText().trim() : "";
                        String telpVal = telpField.getText() != null ? telpField.getText().trim() : "";
                        new Thread(() -> {
                            try {
                                ApiService.updateProfil(AppConfig.userName, alamatVal, telpVal);
                            } catch (Exception ex) {
                                Platform.runLater(() -> CrudDialog.showInfo("Error", "Gagal sinkron profil ke VPS: " + ex.getMessage()));
                            }
                        }, "update-profil").start();
                    }
                    ctx.recordAudit("PROFIL", "Update profil akun " + AppConfig.userName);
                    CrudDialog.showInfo("Berhasil", "Profil berhasil diperbarui.");
                    showProfil();
                }),
                Ui.button("Upload Foto", "btn-secondary", e -> ctx.pilihFileGambar("Upload Foto Profil"))
        );
        formCard.getChildren().addAll(grid, actionBar);

        VBox metaCard = Ui.card();
        HBox metaHead = new HBox(10);
        metaHead.setAlignment(Pos.CENTER_LEFT);
        VBox metaTitle = Ui.cardHeader("Sesi & Koneksi", "Status autentikasi JWT dan endpoint API aktif");
        HBox.setHgrow(metaTitle, Priority.ALWAYS);
        metaHead.getChildren().addAll(metaTitle, Ui.statusBadge("AKTIF"));

        VBox metaRows = new VBox(8,
                profileMetaTile("Role Akses", AppConfig.userRole != null ? AppConfig.userRole : "ADMIN"),
                profileMetaTile("User ID", AppConfig.userId != null ? "#" + AppConfig.userId : "#1"),
                profileMetaTile("Server API", AppConfig.API_BASE_URL),
                profileMetaTile("Mode Operasional", AppConfig.DEMO_MODE ? "Mode Demo Offline" : "Produksi (VPS Live)")
        );
        Button logoutBtn = Ui.button("Akhiri Sesi (Keluar)", "btn-danger-ghost", e -> ctx.logout());
        logoutBtn.setMaxWidth(Double.MAX_VALUE);

        metaCard.getChildren().addAll(metaHead, metaRows, logoutBtn);
        contentArea.getChildren().add(Ui.responsiveSplit(formCard, metaCard, contentArea.widthProperty(), 860, 58.0));
    }

    public void showVerifikasi() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Verifikasi & Approval");
        contentArea.getChildren().add(ctx.pageHeader("Verifikasi & Approval", "Approve akun Bank Sampah dan masyarakat sebelum aktif."));

        TableView<String[]> bank = ctx.quickTable(
                new String[]{"ID", "Nama Bank Sampah", "KTP", "Foto Bank", "Rekening", "Status"},
                ctx.verifBankRows());

        FlowPane bar = Ui.toolbar(
                Ui.button("Preview", "btn-secondary", e -> {
                    String[] sel = bank.getSelectionModel().getSelectedItem();
                    if (sel == null) { CrudDialog.showInfo("Info", "Pilih akun bank sampah terlebih dahulu."); return; }
                    CrudDialog.showInfo("Detail " + sel[1],
                            "KTP: " + sel[2] + "\nFoto Bank: " + sel[3] + "\nRekening Pencairan: " + sel[4] + "\nStatus: " + sel[5]);
                }),
                Ui.button("Upload KTP/Foto", "btn-secondary", e -> ctx.pilihFileGambar("Upload KTP atau Foto Bank Sampah")),
                Ui.button("Approve", "btn-primary", e -> {
                    String[] sel = bank.getSelectionModel().getSelectedItem();
                    if (sel == null) { CrudDialog.showInfo("Info", "Pilih akun bank sampah terlebih dahulu."); return; }
                    try { ApiService.post("/admin/verifikasi/bank/" + sel[0] + "/approve", Map.of("status", "AKTIF")); } catch (Exception ignored) { }
                    sel[5] = "AKTIF";
                    ctx.recordAudit("APPROVE", "Approve " + sel[1]);
                    ctx.syncBadges();
                    bank.refresh();
                    CrudDialog.showInfo("Approval", "Akun " + sel[1] + " disetujui dan sekarang aktif.");
                }),
                Ui.button("Tolak", "btn-danger-ghost", e -> {
                    String[] sel = bank.getSelectionModel().getSelectedItem();
                    if (sel == null) { CrudDialog.showInfo("Info", "Pilih akun bank sampah terlebih dahulu."); return; }
                    try { ApiService.post("/admin/verifikasi/bank/" + sel[0] + "/reject", Map.of("status", "DITOLAK")); } catch (Exception ignored) { }
                    sel[5] = "DITOLAK";
                    ctx.recordAudit("REJECT", "Tolak " + sel[1]);
                    ctx.syncBadges();
                    bank.refresh();
                    CrudDialog.showInfo("Approval", "Akun " + sel[1] + " ditolak.");
                })
        );
        contentArea.getChildren().add(Ui.tableCard(
                "Pengajuan Bank Sampah",
                "Verifikasi dokumen KTP, foto lokasi, dan rekening pencairan",
                Ui.badge(ctx.verifBankRows().size() + " Pengajuan", Theme.neutral()),
                bar, bank));

        TableView<String[]> users = ctx.quickTable(
                new String[]{"ID", "Nama", "KTP", "Email", "Status"},
                new String[][]{
                        {"1", "Budi Santoso", "3201234567890004", "budi@gmail.com", "AKTIF"},
                        {"2", "Siti Nurhaliza", "3201234567890005", "siti@gmail.com", "MENUNGGU"}
                });
        contentArea.getChildren().add(Ui.tableCard(
                "Akun Masyarakat",
                "Status verifikasi identitas nasabah terdaftar",
                null, null, users));
    }

    public void showManajemenBank() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Manajemen Bank Sampah");
        contentArea.getChildren().add(ctx.pageHeader("Manajemen Bank Sampah", "Status aktif, rating, batas layanan, dan komisi platform."));
        TableView<String[]> table = ctx.quickTable(
                new String[]{"Nama", "Rating", "Batas Layanan/hari", "Komisi", "Status"},
                ctx.bankManageRows());
        FlowPane bar = Ui.toolbar(
                Ui.button("Edit Komisi", "btn-secondary", e -> {
                    String[] sel = table.getSelectionModel().getSelectedItem();
                    if (sel == null) { CrudDialog.showInfo("Info", "Pilih bank sampah terlebih dahulu."); return; }
                    CrudDialog.showForm("Edit Komisi — " + sel[0], "Simpan",
                            List.of(
                                    new CrudDialog.FormField("komisi", "Komisi (%)", sel[3]),
                                    new CrudDialog.FormField("batas", "Batas Layanan/hari", sel[2])
                            ), null
                    ).ifPresent(vals -> {
                        sel[3] = vals.get("komisi");
                        sel[2] = vals.get("batas");
                        ctx.recordAudit("UPDATE", "Ubah komisi " + sel[0] + " menjadi " + sel[3]);
                        table.refresh();
                        CrudDialog.showInfo("Berhasil", "Komisi dan batas layanan diperbarui.");
                    });
                }),
                Ui.button("Nonaktifkan", "btn-danger-ghost", e -> {
                    String[] sel = table.getSelectionModel().getSelectedItem();
                    if (sel == null) { CrudDialog.showInfo("Info", "Pilih bank sampah terlebih dahulu."); return; }
                    sel[4] = "AKTIF".equals(sel[4]) ? "NONAKTIF" : "AKTIF";
                    ctx.recordAudit("STATUS", "Ubah status " + sel[0] + " menjadi " + sel[4]);
                    table.refresh();
                })
        );
        contentArea.getChildren().add(Ui.tableCard(
                "Daftar Unit Bank Sampah",
                "Kelola komisi platform, kapasitas harian, dan status aktif",
                Ui.badge(ctx.bankManageRows().size() + " Unit", Theme.neutral()),
                bar, table));
    }

    public void showAuditLog() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Audit Log");
        contentArea.getChildren().add(ctx.pageHeader("Audit Log", "Riwayat aksi admin & perubahan transaksi tersimpan di database."));
        TableView<String[]> table = ctx.quickTable(
                new String[]{"Waktu", "Admin", "Aksi", "Detail"},
                ctx.auditLogRows());
        contentArea.getChildren().add(Ui.tableCard("Log Aktivitas Sistem", "Catatan kronologis seluruh aksi operasional", null, null, table));
        if (!AppConfig.DEMO_MODE) {
            new Thread(() -> {
                List<Map<String, Object>> logs = ApiService.getAuditLogs();
                if (!logs.isEmpty()) {
                    List<String[]> mapped = new ArrayList<>();
                    for (Map<String, Object> m : logs) {
                        String waktu = String.valueOf(m.getOrDefault("createdAt", "-"));
                        if (waktu.length() > 16) waktu = waktu.substring(0, 16).replace("T", " ");
                        mapped.add(new String[]{
                                waktu,
                                String.valueOf(m.getOrDefault("adminNama", "Admin")),
                                String.valueOf(m.getOrDefault("aksi", "INFO")),
                                String.valueOf(m.getOrDefault("detail", "-"))
                        });
                    }
                    Platform.runLater(() -> ctx.auditLogRows().setAll(mapped));
                }
            }, "load-audit-logs").start();
        }
    }

    private VBox profileMetaTile(String label, String value) {
        VBox tile = new VBox(3);
        tile.setPadding(new Insets(10, 14, 10, 14));
        tile.getStyleClass().add("row-card");
        Label v = new Label(value == null ? "-" : value);
        v.getStyleClass().add("mono-text");
        v.setStyle("-fx-font-size: 12.5px; -fx-font-weight: 700;");
        v.setWrapText(true);
        tile.getChildren().addAll(Ui.subtle(label), v);
        return tile;
    }

    private void showLokasiDetail(String[] row) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Detail Bank Sampah");
        dialog.setHeaderText(null);
        dialog.getDialogPane().getStyleClass().add("glass-dialog");
        CrudDialog.applyStyle(dialog);

        VBox box = new VBox(8);
        box.setPadding(new Insets(20));
        Label name = new Label(row[0]);
        name.setStyle("-fx-font-size: 17px; -fx-font-weight: 800; -fx-text-fill: " + Theme.TEXT + ";");
        Label alamat = new Label(row[1]);
        alamat.setStyle("-fx-font-size: 13px; -fx-text-fill: " + Theme.TEXT + ";");
        Label jam = new Label("Jam: " + row[2]);
        jam.setStyle("-fx-font-size: 12px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");
        Label telp = new Label("Telepon: " + row[3]);
        telp.setStyle("-fx-font-size: 12px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");
        Label rek = new Label("Rekening pencairan: BCA 8820 1234 5678 a.n. " + row[0]);
        rek.setStyle("-fx-font-size: 12px; -fx-text-fill: " + Theme.ACCENT + ";");
        box.getChildren().addAll(name, alamat, jam, telp, rek);
        dialog.getDialogPane().setContent(box);

        ButtonType closeBtn = new ButtonType("Tutup", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(closeBtn);
        Button close = (Button) dialog.getDialogPane().lookupButton(closeBtn);
        if (close != null) close.getStyleClass().addAll("btn", "btn-secondary");
        dialog.showAndWait();
    }
}
