package com.resik.admin.ui.panels;

import com.resik.admin.config.AppConfig;
import com.resik.admin.model.Penjemputan;
import com.resik.admin.model.Sampah;
import com.resik.admin.service.ApiService;
import com.resik.admin.ui.CrudDialog;
import com.resik.admin.ui.design.EmptyState;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.Ui;
import com.resik.admin.util.FormValidator;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.awt.Desktop;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Modular panel managing pickup requests, pickup details, schedules, and weighing input.
 */
public final class PenjemputanPanel {

    private final DashboardContext ctx;
    private String penjemputanFilter = "Semua";

    public PenjemputanPanel(DashboardContext ctx) {
        this.ctx = ctx;
    }

    public void show() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Penjemputan");

        TableView<Penjemputan> table = ctx.styledTable();
        TextField searchField = Ui.searchField("Cari alamat, status, atau catatan...");

        Runnable applyFilter = () -> {
            String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
            ObservableList<Penjemputan> filtered = FXCollections.observableArrayList();
            for (Penjemputan p : ctx.penjemputanData()) {
                boolean statusMatch = "Semua".equalsIgnoreCase(penjemputanFilter)
                        || (p.getStatus() != null && p.getStatus().equalsIgnoreCase(penjemputanFilter));
                boolean queryMatch = q.isEmpty()
                        || (p.getAlamat() != null && p.getAlamat().toLowerCase().contains(q))
                        || (p.getStatus() != null && p.getStatus().toLowerCase().contains(q))
                        || (p.getCatatan() != null && p.getCatatan().toLowerCase().contains(q));
                if (statusMatch && queryMatch) filtered.add(p);
            }
            table.setItems(filtered);
        };
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilter.run());
        applyFilter.run();

        Button addBtn = Ui.button("+ Tambah Penjemputan", "btn-primary", e -> {
            CrudDialog.showForm("Tambah Penjemputan", "Simpan",
                    List.of(
                            new CrudDialog.FormField("kategori", "Kategori (ORGANIK/ANORGANIK/B3/RESIDU)", "ORGANIK"),
                            new CrudDialog.FormField("estimasiBerat", "Estimasi Berat (kg)", "5"),
                            new CrudDialog.FormField("alamat", "Alamat Penjemputan", "Jl. Contoh No. 1"),
                            new CrudDialog.FormField("tanggal", "Tanggal (YYYY-MM-DD)", LocalDate.now().toString()),
                            new CrudDialog.FormField("waktu", "Waktu", "09:00-11:00"),
                            new CrudDialog.FormField("catatan", "Catatan", "Jenis sampah dan estimasi")
                    ), null
            ).ifPresent(vals -> {
                String kat;
                String alamatVal;
                LocalDate tgl;
                BigDecimal estimasi;
                try {
                    kat = FormValidator.parseKategoriSampah(vals.get("kategori"));
                    alamatVal = FormValidator.requireText(vals.get("alamat"), "Alamat penjemputan");
                    tgl = FormValidator.parseIsoDate(vals.get("tanggal"), "Tanggal penjemputan");
                    estimasi = FormValidator.parseWeightKg(vals.get("estimasiBerat"), "Estimasi berat");
                } catch (IllegalArgumentException ex) {
                    CrudDialog.showInfo("Validasi", ex.getMessage());
                    return;
                }
                String waktuRaw = vals.getOrDefault("waktu", "09:00-11:00").trim();
                final String waktuVal = waktuRaw.isEmpty() ? "09:00-11:00" : waktuRaw;
                String catatanTambahan = vals.getOrDefault("catatan", "").trim();
                String catatanVal = kat + " - " + estimasi + "kg" + (catatanTambahan.isEmpty() ? "" : " | " + catatanTambahan);

                if (AppConfig.DEMO_MODE) {
                    Penjemputan p = new Penjemputan();
                    p.setId((long) (ctx.penjemputanData().size() + 1));
                    p.setAlamat(alamatVal);
                    p.setTanggalJemput(tgl);
                    p.setWaktuJemput(waktuVal);
                    p.setCatatan(catatanVal);
                    p.setStatus("MENUNGGU");
                    p.setQrCode("RESIK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                    ctx.penjemputanData().add(p);
                    show();
                    CrudDialog.showInfo("Berhasil", "Penjemputan baru ditambahkan (Demo).");
                    return;
                }

                final LocalDate finalTgl = tgl;
                final BigDecimal finalEst = estimasi;
                new Thread(() -> {
                    try {
                        List<Sampah> allSampah = ApiService.getSampah();
                        Long sampahId = allSampah.stream()
                                .filter(s -> kat.equalsIgnoreCase(s.getKategori()))
                                .map(Sampah::getId)
                                .findFirst()
                                .orElse(allSampah.isEmpty() ? 1L : allSampah.get(0).getId());
                        Map<String, Object> body = new HashMap<>();
                        body.put("tanggalJemput", finalTgl.toString());
                        body.put("waktuJemput", waktuVal);
                        body.put("alamat", alamatVal);
                        body.put("catatan", catatanVal);
                        body.put("details", List.of(Map.of("sampahId", sampahId, "estimasiBerat", finalEst)));
                        ApiService.createPenjemputan(body);
                        List<Penjemputan> refreshed = ApiService.getPenjemputan();
                        Platform.runLater(() -> {
                            ctx.penjemputanData().setAll(refreshed);
                            ctx.syncBadges();
                            show();
                            CrudDialog.showInfo("Berhasil", "Penjemputan baru disimpan ke server VPS.");
                        });
                    } catch (Exception ex) {
                        Platform.runLater(() ->
                                CrudDialog.showInfo("Error", "Gagal menyimpan ke VPS: " + ex.getMessage()));
                    }
                }, "create-penjemputan").start();
            });
        });

        Button refreshBtn = Ui.button("Refresh", "btn-secondary", e -> {
            if (AppConfig.DEMO_MODE) {
                show();
                return;
            }
            new Thread(() -> {
                List<Penjemputan> list = ApiService.getPenjemputan();
                Platform.runLater(() -> {
                    ctx.penjemputanData().setAll(list);
                    ctx.syncBadges();
                    show();
                });
            }, "refresh-penjemputan").start();
        });

        contentArea.getChildren().add(Ui.pageHeaderRow(
                ctx.pageHeader("Manajemen Penjemputan", "Pilih penjemputan, tugaskan petugas, dan perbarui status operasional."),
                refreshBtn, addBtn));

        FlowPane actionBar = Ui.toolbar();
        actionBar.getChildren().add(Ui.button("Tugaskan Petugas", "btn-secondary", e -> {
            Penjemputan sel = table.getSelectionModel().getSelectedItem();
            if (sel != null && ("MENUNGGU".equals(sel.getStatus()) || "DIJADWALKAN".equals(sel.getStatus()))) {
                if (AppConfig.DEMO_MODE) {
                    sel.setStatus("DIJADWALKAN");
                    table.refresh();
                    CrudDialog.showInfo("Berhasil", "Petugas ditugaskan untuk #" + sel.getId());
                    return;
                }
                new Thread(() -> {
                    try {
                        List<Map<String, Object>> users = ApiService.getUsers();
                        Long petugasId = AppConfig.userId != null ? AppConfig.userId : 1L;
                        for (Map<String, Object> u : users) {
                            String r = String.valueOf(u.getOrDefault("role", "")).toUpperCase();
                            if ("PETUGAS".equals(r) || "BANK_SAMPAH".equals(r)) {
                                Object idObj = u.get("id");
                                if (idObj instanceof Number) {
                                    petugasId = ((Number) idObj).longValue();
                                    break;
                                }
                            }
                        }
                        Penjemputan updated = ApiService.assignPetugas(sel.getId(), petugasId);
                        Platform.runLater(() -> {
                            sel.setStatus(updated.getStatus() != null ? updated.getStatus() : "DIJADWALKAN");
                            sel.setPetugas(updated.getPetugas());
                            table.refresh();
                            CrudDialog.showInfo("Berhasil", "Petugas ditugaskan untuk #" + sel.getId() + " di VPS.");
                        });
                    } catch (Exception ex) {
                        Platform.runLater(() ->
                                CrudDialog.showInfo("Error", "Gagal menugaskan petugas: " + ex.getMessage()));
                    }
                }, "assign-petugas").start();
            } else {
                CrudDialog.showInfo("Info", "Pilih penjemputan berstatus MENUNGGU/DIJADWALKAN");
            }
        }));
        actionBar.getChildren().add(Ui.button("Proses Penjemputan", "btn-secondary", e -> {
            Penjemputan sel = table.getSelectionModel().getSelectedItem();
            if (sel != null && "DIJADWALKAN".equals(sel.getStatus())) {
                if (AppConfig.DEMO_MODE) {
                    sel.setStatus("DIPROSES");
                    ctx.recordAudit("UPDATE", "Proses penjemputan #" + sel.getId());
                    table.refresh();
                    CrudDialog.showInfo("Berhasil", "Penjemputan #" + sel.getId() + " sedang diproses.");
                    return;
                }
                new Thread(() -> {
                    try {
                        Penjemputan updated = ApiService.updatePenjemputanStatus(sel.getId(), "DIPROSES");
                        Platform.runLater(() -> {
                            sel.setStatus(updated != null && updated.getStatus() != null ? updated.getStatus() : "DIPROSES");
                            ctx.recordAudit("UPDATE", "Proses penjemputan #" + sel.getId());
                            table.refresh();
                            CrudDialog.showInfo("Berhasil", "Status penjemputan #" + sel.getId() + " diperbarui menjadi DIPROSES.");
                        });
                    } catch (Exception ex) {
                        Platform.runLater(() ->
                                CrudDialog.showInfo("Error", "Gagal memproses penjemputan: " + ex.getMessage()));
                    }
                }, "proses-penjemputan").start();
            } else {
                CrudDialog.showInfo("Info", "Pilih penjemputan berstatus DIJADWALKAN");
            }
        }));
        actionBar.getChildren().add(Ui.button("Detail", "btn-secondary", e -> {
            Penjemputan sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                CrudDialog.showInfo("Info", "Pilih salah satu penjemputan terlebih dahulu");
                return;
            }
            showDetail(sel);
        }));
        Button voidBtn = Ui.button("Void / Batalkan", "btn-danger-ghost", e -> {
            Penjemputan sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                CrudDialog.showInfo("Info", "Pilih penjemputan yang akan di-void terlebih dahulu");
                return;
            }
            if ("DIBATALKAN".equals(sel.getStatus())) {
                CrudDialog.showInfo("Info", "Penjemputan #" + sel.getId() + " sudah berstatus DIBATALKAN.");
                return;
            }
            if (!CrudDialog.showDeleteConfirm("Void / batalkan penjemputan #" + sel.getId() + " (saldo & poin dikembalikan)?")) return;
            if (AppConfig.DEMO_MODE) {
                sel.setStatus("DIBATALKAN");
                ctx.recordAudit("VOID", "Void penjemputan #" + sel.getId());
                table.refresh();
                CrudDialog.showInfo("Berhasil", "Penjemputan #" + sel.getId() + " berhasil dibatalkan.");
                return;
            }
            new Thread(() -> {
                try {
                    Penjemputan updated = ApiService.voidPenjemputan(sel.getId());
                    Platform.runLater(() -> {
                        sel.setStatus(updated != null && updated.getStatus() != null ? updated.getStatus() : "DIBATALKAN");
                        ctx.recordAudit("VOID", "Void transaksi penjemputan #" + sel.getId());
                        table.refresh();
                        CrudDialog.showInfo("Berhasil", "Pembatalan transaksi #" + sel.getId() + " berhasil di server.");
                    });
                } catch (Exception ex) {
                    Platform.runLater(() ->
                            CrudDialog.showInfo("Error", "Gagal void transaksi: " + ex.getMessage()));
                }
            }, "void-penjemputan").start();
        });
        ctx.restrictToAdmin(voidBtn, "Void / pembatalan transaksi saldo hanya diizinkan untuk peran ADMIN.");
        actionBar.getChildren().add(voidBtn);
        if (!ctx.isAdmin()) {
            actionBar.getChildren().add(ctx.roleRestrictedBadge("Void Khusus Admin"));
        }

        HBox statusSeg = new HBox(2);
        statusSeg.setAlignment(Pos.CENTER_LEFT);
        statusSeg.setMinWidth(Region.USE_PREF_SIZE);
        statusSeg.getStyleClass().add("segmented-pill");
        for (String st : new String[]{"Semua", "MENUNGGU", "DIJADWALKAN", "DIPROSES", "SELESAI", "DIBATALKAN"}) {
            String label = "Semua".equals(st) ? "Semua"
                    : st.substring(0, 1) + st.substring(1).toLowerCase();
            Button b = new Button(label);
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.getStyleClass().add("seg-btn");
            if (st.equalsIgnoreCase(penjemputanFilter)) b.getStyleClass().add("seg-btn-active");
            b.setOnAction(ev -> {
                penjemputanFilter = st;
                show();
            });
            statusSeg.getChildren().add(b);
        }

        VBox subTools = new VBox(10, Ui.toolbar(searchField, statusSeg), actionBar);

        TableColumn<Penjemputan, String> c1 = new TableColumn<>("ID");
        c1.setCellValueFactory(d -> new SimpleStringProperty("#" + String.format("%03d", d.getValue().getId())));
        Ui.monoColumn(c1, true);
        c1.setMaxWidth(74);
        c1.setMinWidth(64);
        TableColumn<Penjemputan, String> c2 = new TableColumn<>("Alamat");
        c2.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getAlamat()));
        c2.setMinWidth(180);
        TableColumn<Penjemputan, String> c3 = new TableColumn<>("Tanggal");
        c3.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTanggalJemput() != null ? d.getValue().getTanggalJemput().toString() : "-"));
        Ui.monoColumn(c3, false);
        c3.setMaxWidth(116);
        TableColumn<Penjemputan, String> c4 = new TableColumn<>("Waktu");
        c4.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getWaktuJemput()));
        Ui.monoColumn(c4, false);
        c4.setMaxWidth(112);
        TableColumn<Penjemputan, String> c5 = new TableColumn<>("Status");
        c5.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));
        Ui.statusColumn(c5);
        c5.setMaxWidth(134);
        TableColumn<Penjemputan, String> cPetugas = new TableColumn<>("Petugas");
        cPetugas.setMaxWidth(120);
        cPetugas.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getPetugas() != null && d.getValue().getPetugas().getNama() != null
                        ? d.getValue().getPetugas().getNama() : "-"));
        TableColumn<Penjemputan, String> c6 = new TableColumn<>("Catatan");
        c6.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCatatan()));
        table.getColumns().addAll(c1, c2, c3, c4, c5, cPetugas, c6);

        int totalRows = ctx.penjemputanData().size();
        contentArea.getChildren().add(Ui.tableCard(
                "Daftar Penjemputan",
                totalRows + " permintaan tercatat · klik baris lalu pilih aksi di toolbar",
                Ui.badge(totalRows + " Total", Theme.neutral()),
                subTools,
                table));
    }

    public void showDetail(Penjemputan p) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Detail Penjemputan");
        dialog.setHeaderText(null);
        dialog.getDialogPane().getStyleClass().add("glass-dialog");
        CrudDialog.applyStyle(dialog);

        VBox root = new VBox(12);
        root.setPadding(new Insets(20));

        Label idLabel = new Label("#" + String.format("%03d", p.getId()) + " · " + p.getStatus());
        idLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: " + Theme.TEXT + ";");
        Label alamat = new Label(p.getAlamat());
        alamat.setStyle("-fx-font-size: 13px; -fx-text-fill: " + Theme.TEXT + ";");
        Label jadwal = new Label((p.getTanggalJemput() != null ? p.getTanggalJemput() : "-") + " · " + p.getWaktuJemput());
        jadwal.setStyle("-fx-font-size: 12px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");
        Label catatan = new Label(p.getCatatan());
        catatan.setWrapText(true);
        catatan.setStyle("-fx-font-size: 12px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");

        VBox mapCard = new VBox(8);
        mapCard.setPadding(new Insets(12));
        mapCard.setStyle("-fx-background-color: -resik-surface-2; -fx-background-radius: 16; -fx-border-color: " + Theme.BORDER + "; -fx-border-radius: 16;");
        Label mapTitle = new Label("Lokasi penjemputan");
        mapTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT + ";");
        Label mapHint = new Label("Lihat titik alamat di Google Maps");
        mapHint.setStyle("-fx-font-size: 11px; -fx-text-fill: " + Theme.TEXT_SUBTLE + ";");
        Button mapsBtn = Ui.button("Buka di Google Maps", "btn-secondary", e -> {
            try {
                String alamatQuery = p.getAlamat() != null && !p.getAlamat().isBlank() ? p.getAlamat() : "Bandung";
                String query = URLEncoder.encode(alamatQuery, StandardCharsets.UTF_8);
                Desktop.getDesktop().browse(new URI("https://www.google.com/maps/search/?api=1&query=" + query));
            } catch (Exception ex) {
                CrudDialog.showInfo("Info", "Tidak dapat membuka browser: " + ex.getMessage());
            }
        });
        mapCard.getChildren().addAll(mapTitle, mapHint, mapsBtn);

        VBox orderBox = new VBox(6);
        Label orderTitle = new Label("Orderan");
        orderTitle.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT + ";");
        orderBox.getChildren().add(orderTitle);
        if (p.getDetailList() == null || p.getDetailList().isEmpty()) {
            Label empty = new Label("Belum ada rincian sampah.");
            empty.setStyle("-fx-font-size: 12px; -fx-text-fill: " + Theme.TEXT_SUBTLE + ";");
            orderBox.getChildren().add(empty);
        } else {
            for (Penjemputan.DetailPenjemputan d : p.getDetailList()) {
                String sampahName = (d.getSampah() != null && d.getSampah().getNama() != null)
                        ? d.getSampah().getNama() : "Item #" + d.getId();
                Label row = new Label("• " + sampahName + " — estimasi " + d.getEstimasiBerat() + " kg"
                        + (d.getBeratAktual() != null ? ", aktual " + d.getBeratAktual() + " kg" : ""));
                row.setStyle("-fx-font-size: 12px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");
                orderBox.getChildren().add(row);
            }
        }

        if (p.getTransaksi() != null) {
            Label trx = new Label("Pembayaran: Rp " + p.getTransaksi().getTotalHarga() + " · " + p.getTransaksi().getStatus());
            trx.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: " + Theme.ACCENT + ";");
            root.getChildren().add(trx);
        }

        root.getChildren().addAll(idLabel, alamat, jadwal, catatan, mapCard, orderBox);
        dialog.getDialogPane().setContent(root);

        ButtonType closeBtn = new ButtonType("Tutup", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(closeBtn);
        Button close = (Button) dialog.getDialogPane().lookupButton(closeBtn);
        if (close != null) close.getStyleClass().addAll("btn", "btn-secondary");
        dialog.showAndWait();
    }

    public void showJadwal() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Jadwal Penjemputan");
        contentArea.getChildren().add(ctx.pageHeader("Jadwal Penjemputan", "Penjemputan terurut berdasarkan tanggal dan waktu."));

        Map<LocalDate, List<Penjemputan>> grouped = new TreeMap<>();
        for (Penjemputan p : ctx.penjemputanData()) {
            if (p.getTanggalJemput() == null) continue;
            grouped.computeIfAbsent(p.getTanggalJemput(), k -> new ArrayList<>()).add(p);
        }

        if (grouped.isEmpty()) {
            contentArea.getChildren().add(new EmptyState("Belum ada jadwal", "Tambahkan penjemputan terlebih dahulu."));
            return;
        }

        VBox list = new VBox(12);
        for (var entry : grouped.entrySet()) {
            VBox dayCard = Ui.card();
            String day = entry.getKey().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("id"));
            dayCard.getChildren().add(Ui.cardHeader(entry.getKey() + " · " + day, entry.getValue().size() + " penjemputan"));
            for (Penjemputan p : entry.getValue()) {
                HBox row = Ui.rowCard(14);
                Label waktu = new Label(p.getWaktuJemput() != null ? p.getWaktuJemput() : "-");
                waktu.setMinWidth(Region.USE_PREF_SIZE);
                waktu.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT_MUTED + ";");

                VBox main = new VBox(2);
                main.setMinWidth(0);
                HBox.setHgrow(main, Priority.ALWAYS);
                Label alamat = new Label(p.getAlamat());
                alamat.setMinWidth(0);
                alamat.setMaxWidth(Double.MAX_VALUE);
                alamat.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: " + Theme.TEXT + ";");
                Label catatan = new Label(p.getCatatan());
                catatan.setMinWidth(0);
                catatan.setMaxWidth(Double.MAX_VALUE);
                catatan.setStyle("-fx-font-size: 11px; -fx-text-fill: " + Theme.TEXT_SUBTLE + ";");
                main.getChildren().addAll(alamat, catatan);

                String petugasNama = (p.getPetugas() != null && p.getPetugas().getNama() != null)
                        ? "Petugas: " + p.getPetugas().getNama()
                        : ("DIJADWALKAN".equals(p.getStatus()) ? "Petugas: Ditugaskan" : "Petugas: belum ada");
                Label petugas = new Label(petugasNama);
                petugas.setMaxWidth(160);
                petugas.setStyle("-fx-font-size: 12px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");

                row.getChildren().addAll(waktu, main, petugas, Ui.statusBadge(p.getStatus()));
                dayCard.getChildren().add(row);
            }
            list.getChildren().add(dayCard);
        }
        contentArea.getChildren().add(list);
    }

    public void showTimbangan() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Input Timbangan");
        contentArea.getChildren().add(ctx.pageHeader("Input Timbangan", "Konfirmasi hasil timbang dan upload foto bukti."));

        ObservableList<String[]> timbangRows = FXCollections.observableArrayList();
        for (Penjemputan p : ctx.penjemputanData()) {
            String idStr = "#" + String.format("%03d", p.getId());
            String nama = DashboardContext.namaMasyarakat(p);
            String kat = "CAMPURAN";
            String est = "-";
            String act = "-";
            if (p.getDetailList() != null && !p.getDetailList().isEmpty()) {
                Penjemputan.DetailPenjemputan d = p.getDetailList().get(0);
                if (d.getSampah() != null && d.getSampah().getKategori() != null) kat = d.getSampah().getKategori();
                if (d.getEstimasiBerat() != null) est = d.getEstimasiBerat() + " kg";
                if (d.getBeratAktual() != null) act = d.getBeratAktual() + " kg";
            } else if (p.getCatatan() != null) {
                String c = p.getCatatan().toUpperCase();
                if (c.contains("ANORGANIK")) kat = "ANORGANIK";
                else if (c.contains("ORGANIK")) kat = "ORGANIK";
                else if (c.contains("B3")) kat = "B3";
                else if (c.contains("RESIDU")) kat = "RESIDU";
            }
            timbangRows.add(new String[]{idStr, nama, kat, est, act, p.getStatus() != null ? p.getStatus() : "MENUNGGU", String.valueOf(p.getId())});
        }
        if (AppConfig.DEMO_MODE && timbangRows.isEmpty()) {
            timbangRows.addAll(
                    new String[]{"#004", "Rina Marlina", "ORGANIK", "2 kg", "2.4 kg", "SELESAI", "4"},
                    new String[]{"#005", "Dewi Anggraini", "ANORGANIK", "3 kg", "2.8 kg", "DIPROSES", "5"},
                    new String[]{"#006", "Andi Saputra", "B3", "1 kg", "-", "MENUNGGU", "6"}
            );
        }

        TableView<String[]> table = ctx.quickTable(
                new String[]{"ID", "Nama Masyarakat", "Kategori", "Estimasi", "Hasil Timbang", "Status"},
                timbangRows);

        FlowPane bar = Ui.toolbar();
        bar.getChildren().add(Ui.button("Input Hasil", "btn-primary", e -> {
            String[] sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                CrudDialog.showInfo("Info", "Pilih data penjemputan terlebih dahulu.");
                return;
            }
            if (!FormValidator.canTimbangStatus(sel[5])) {
                CrudDialog.showInfo("Validasi",
                        "Penjemputan " + sel[0] + " berstatus " + sel[5] + " sehingga tidak dapat ditimbang ulang.");
                return;
            }
            String initWeight = "-".equals(sel[4]) ? "" : sel[4].replace(" kg", "").replace(",", ".");
            CrudDialog.showForm("Input Hasil Timbangan — " + sel[0], "Simpan",
                    List.of(
                            new CrudDialog.FormField("hasil", "Hasil Timbang (kg)", initWeight.isEmpty() ? "2.5" : initWeight),
                            new CrudDialog.FormField("foto", "Catatan / Bukti Timbang", "Terverifikasi timbangan digital")
                    ), null
            ).ifPresent(vals -> {
                BigDecimal beratVal;
                try {
                    beratVal = FormValidator.parseWeightKg(vals.get("hasil"), "Berat timbangan");
                } catch (IllegalArgumentException ex) {
                    CrudDialog.showInfo("Validasi", ex.getMessage());
                    return;
                }
                Long targetPid = FormValidator.parseOptionalLongId(sel.length > 6 ? sel[6] : sel[0].replace("#", ""));
                Penjemputan target = null;
                if (targetPid != null) {
                    for (Penjemputan p : ctx.penjemputanData()) {
                        if (p.getId() != null && p.getId().equals(targetPid)) {
                            target = p;
                            break;
                        }
                    }
                }
                if (AppConfig.DEMO_MODE || target == null) {
                    sel[4] = beratVal + " kg";
                    sel[5] = "SELESAI";
                    if (target != null) target.setStatus("SELESAI");
                    table.refresh();
                    ctx.recordAudit("TIMBANG", "Input hasil timbang " + sel[0] + " = " + sel[4]);
                    CrudDialog.showInfo("Berhasil", "Timbangan tersimpan (" + sel[4] + ") dan saldo masyarakat bertambah.");
                    return;
                }

                final Penjemputan pFinal = target;
                new Thread(() -> {
                    try {
                        List<Map<String, Object>> details = new ArrayList<>();
                        if (pFinal.getDetailList() != null) {
                            for (Penjemputan.DetailPenjemputan d : pFinal.getDetailList()) {
                                if (d != null && d.getId() != null) {
                                    details.add(Map.of("detailId", d.getId(), "beratAktual", beratVal));
                                }
                            }
                        }
                        if (details.isEmpty()) {
                            throw new IllegalStateException("Penjemputan " + sel[0] + " belum memiliki rincian sampah untuk ditimbang.");
                        }
                        ApiService.timbangSampah(Map.of("penjemputanId", pFinal.getId(), "details", details));
                        List<Penjemputan> refreshed = ApiService.getPenjemputan();
                        Platform.runLater(() -> {
                            sel[4] = beratVal + " kg";
                            sel[5] = "SELESAI";
                            ctx.penjemputanData().setAll(refreshed);
                            ctx.syncBadges();
                            table.refresh();
                            ctx.recordAudit("TIMBANG", "Input hasil timbang " + sel[0] + " = " + sel[4]);
                            CrudDialog.showInfo("Berhasil", "Timbangan tersimpan (" + sel[4] + ") dan saldo masyarakat bertambah.");
                        });
                    } catch (Exception ex) {
                        Platform.runLater(() -> CrudDialog.showInfo("Error", "Gagal menyimpan timbangan: " + ex.getMessage()));
                    }
                }, "timbang-sampah").start();
            });
        }));
        bar.getChildren().add(Ui.button("Upload Foto Bukti", "btn-secondary", e -> ctx.pilihFileGambar("Upload Foto Bukti Timbangan")));
        contentArea.getChildren().add(Ui.tableCard(
                "Antrean & Hasil Timbangan",
                "Pilih baris penjemputan untuk mencatat berat aktual dan mengkredit saldo",
                Ui.badge(timbangRows.size() + " Data", Theme.neutral()),
                bar, table));
    }
}
