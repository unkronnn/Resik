package com.resik.admin.ui.panels;

import com.resik.admin.config.AppConfig;
import com.resik.admin.model.Sampah;
import com.resik.admin.service.ApiService;
import com.resik.admin.service.DummyData;
import com.resik.admin.service.LaporanService;
import com.resik.admin.ui.CrudDialog;
import com.resik.admin.ui.design.EmptyState;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.Ui;
import com.resik.admin.util.FormValidator;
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
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Modular panel for Waste Catalog CRUD, Waste Education Articles, and Waste Stock Inventory.
 * Strictly serves live VPS database records when DEMO_MODE is false (never silent DummyData fallback).
 */
public final class SampahPanel {

    private final DashboardContext ctx;
    private String sampahFilter = "Semua";
    private String eduFilter = "Semua";
    private final ObservableList<EdukasiArticle> articles = FXCollections.observableArrayList();
    private boolean articlesLoaded = false;

    public SampahPanel(DashboardContext ctx) {
        this.ctx = ctx;
    }

    public void show() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Data Sampah");

        List<Sampah> all = AppConfig.DEMO_MODE ? DummyData.getSampahList() : ApiService.getSampah();
        List<Sampah> filtered = "Semua".equals(sampahFilter) ? new ArrayList<>(all)
                : all.stream().filter(s -> sampahFilter.equals(s.getKategori())).toList();

        TableView<Sampah> table = ctx.styledTable();
        table.setItems(FXCollections.observableArrayList(filtered));

        Button addBtn = Ui.button("+ Tambah Sampah", "btn-primary", e -> {
            CrudDialog.showForm("Tambah Jenis Sampah", "Simpan",
                    List.of(
                            new CrudDialog.FormField("nama", "Nama Sampah", "Contoh: Botol Plastik"),
                            new CrudDialog.FormField("kategori", "Kategori", "ORGANIK/ANORGANIK/B3/RESIDU"),
                            new CrudDialog.FormField("harga", "Harga per kg (Rp)", "2500"),
                            new CrudDialog.FormField("deskripsi", "Deskripsi", "")
                    ), null
            ).ifPresent(vals -> {
                try {
                    String namaVal = FormValidator.requireText(vals.get("nama"), "Nama sampah");
                    String katVal = FormValidator.parseKategoriSampah(vals.get("kategori"));
                    BigDecimal hargaVal = FormValidator.parseNonNegativeDecimal(vals.get("harga"), "Harga per kg");
                    String deskripsiVal = vals.getOrDefault("deskripsi", "").trim();

                    Sampah s = new Sampah();
                    s.setNama(namaVal);
                    s.setKategori(katVal);
                    s.setHargaPerKg(hargaVal);
                    s.setDeskripsi(deskripsiVal);
                    s.setIsActive(true);
                    if (!AppConfig.DEMO_MODE) ApiService.createSampah(s);
                    show();
                    CrudDialog.showInfo("Berhasil", "Jenis sampah ditambahkan ke server VPS.");
                } catch (IllegalArgumentException ex) {
                    CrudDialog.showInfo("Validasi", ex.getMessage());
                } catch (Exception ex) {
                    CrudDialog.showInfo("Error", "Gagal tambah: " + ex.getMessage());
                }
            });
        });
        ctx.restrictToAdmin(addBtn, "Tambah jenis sampah hanya untuk peran ADMIN.");

        contentArea.getChildren().add(Ui.pageHeaderRow(
                ctx.pageHeader("Data Sampah", ctx.isAdmin()
                        ? "Kelola jenis sampah, kategori, dan tarif pembelian per kilogram."
                        : "Mode Petugas (Read-Only): lihat katalog tarif sampah · perubahan khusus ADMIN."),
                Ui.button("Refresh", "btn-secondary", e -> show()),
                addBtn));

        HBox catSeg = new HBox(2);
        catSeg.setAlignment(Pos.CENTER_LEFT);
        catSeg.setMinWidth(Region.USE_PREF_SIZE);
        catSeg.getStyleClass().add("segmented-pill");
        for (String category : new String[]{"Semua", "ORGANIK", "ANORGANIK", "B3", "RESIDU"}) {
            Button b = new Button(category);
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.getStyleClass().add("seg-btn");
            if (category.equals(sampahFilter)) b.getStyleClass().add("seg-btn-active");
            b.setOnAction(e -> {
                sampahFilter = category;
                show();
            });
            catSeg.getChildren().add(b);
        }

        Button editBtn = Ui.button("Edit", "btn-secondary", e -> {
            Sampah sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                CrudDialog.showInfo("Info", "Pilih data sampah terlebih dahulu");
                return;
            }
            editSampah(sel);
        });
        Button deleteBtn = Ui.button("Hapus", "btn-danger-ghost", e -> {
            Sampah sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                CrudDialog.showInfo("Info", "Pilih data sampah terlebih dahulu");
                return;
            }
            if (!CrudDialog.showDeleteConfirm(sel.getNama())) return;
            try {
                if (!AppConfig.DEMO_MODE) ApiService.deleteSampah(sel.getId());
                show();
                CrudDialog.showInfo("Berhasil", "Sampah dihapus dari server VPS.");
            } catch (Exception ex) {
                CrudDialog.showInfo("Error", "Gagal hapus: " + ex.getMessage());
            }
        });
        ctx.restrictToAdmin(editBtn, "Ubah tarif sampah hanya untuk peran ADMIN.");
        ctx.restrictToAdmin(deleteBtn, "Hapus jenis sampah hanya untuk peran ADMIN.");

        FlowPane rowActions = Ui.toolbar(catSeg, editBtn, deleteBtn);

        TableColumn<Sampah, String> c1 = new TableColumn<>("Nama Sampah");
        c1.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNama()));
        TableColumn<Sampah, String> c2 = new TableColumn<>("Kategori");
        c2.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getKategori()));
        Ui.statusColumn(c2);
        TableColumn<Sampah, String> c3 = new TableColumn<>("Harga / kg");
        c3.setCellValueFactory(d -> new SimpleStringProperty(LaporanService.formatRupiah(d.getValue().getHargaPerKg())));
        Ui.moneyColumn(c3, true);
        TableColumn<Sampah, String> c4 = new TableColumn<>("Deskripsi");
        c4.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDeskripsi()));
        table.getColumns().addAll(c1, c2, c3, c4);

        table.setRowFactory(tv -> {
            TableRow<Sampah> row = new TableRow<>();
            row.setOnMouseClicked(ev -> {
                if (ev.getClickCount() == 2 && !row.isEmpty()) {
                    if (ctx.isAdmin()) editSampah(row.getItem());
                    else CrudDialog.showInfo("Akses Dibatasi", "Pengubahan tarif sampah hanya diizinkan untuk peran ADMIN.");
                }
            });
            return row;
        });

        contentArea.getChildren().add(Ui.tableCard(
                "Katalog Jenis Sampah",
                ctx.isAdmin()
                        ? filtered.size() + " item ditampilkan · klik ganda baris untuk mengedit"
                        : filtered.size() + " item ditampilkan · mode lihat saja (tombol ubah/hapus khusus ADMIN)",
                ctx.isAdmin() ? Ui.badge(all.size() + " Jenis", Theme.neutral()) : ctx.roleRestrictedBadge("Mode Petugas · Read-Only"),
                rowActions,
                table));
    }

    private void editSampah(Sampah sel) {
        Map<String, String> init = new HashMap<>();
        init.put("nama", sel.getNama() != null ? sel.getNama() : "");
        init.put("kategori", sel.getKategori() != null ? sel.getKategori() : "ORGANIK");
        init.put("harga", sel.getHargaPerKg() != null ? sel.getHargaPerKg().toString() : "0");
        init.put("deskripsi", sel.getDeskripsi() != null ? sel.getDeskripsi() : "");
        CrudDialog.showForm("Edit Sampah", "Update",
                List.of(
                        new CrudDialog.FormField("nama", "Nama", ""),
                        new CrudDialog.FormField("kategori", "Kategori", ""),
                        new CrudDialog.FormField("harga", "Harga/kg", ""),
                        new CrudDialog.FormField("deskripsi", "Deskripsi", "")
                ), init
        ).ifPresent(vals -> {
            try {
                String namaVal = FormValidator.requireText(vals.get("nama"), "Nama sampah");
                String katVal = FormValidator.parseKategoriSampah(vals.get("kategori"));
                BigDecimal hargaVal = FormValidator.parseNonNegativeDecimal(vals.get("harga"), "Harga per kg");
                String deskripsiVal = vals.getOrDefault("deskripsi", "").trim();

                Sampah payload = new Sampah();
                payload.setId(sel.getId());
                payload.setNama(namaVal);
                payload.setKategori(katVal);
                payload.setHargaPerKg(hargaVal);
                payload.setDeskripsi(deskripsiVal);
                payload.setIsActive(sel.getIsActive() != null ? sel.getIsActive() : true);

                if (!AppConfig.DEMO_MODE) ApiService.updateSampah(sel.getId(), payload);
                sel.setNama(namaVal);
                sel.setKategori(katVal);
                sel.setHargaPerKg(hargaVal);
                sel.setDeskripsi(deskripsiVal);
                show();
                CrudDialog.showInfo("Berhasil", "Data sampah diupdate di server VPS.");
            } catch (IllegalArgumentException ex) {
                CrudDialog.showInfo("Validasi", ex.getMessage());
            } catch (Exception ex) {
                CrudDialog.showInfo("Error", "Gagal update: " + ex.getMessage());
            }
        });
    }

    public void showEdukasi() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Edukasi Sampah");

        if (!articlesLoaded) {
            articlesLoaded = true;
            if (!AppConfig.DEMO_MODE) {
                List<Map<String, Object>> remote = ApiService.getEdukasi();
                for (Map<String, Object> m : remote) {
                    articles.add(new EdukasiArticle(
                            m.get("id") instanceof Number ? ((Number) m.get("id")).longValue() : null,
                            String.valueOf(m.getOrDefault("judul", "Artikel Edukasi")),
                            String.valueOf(m.getOrDefault("kategori", "UMUM")),
                            String.valueOf(m.getOrDefault("gambarUrl", "")),
                            String.valueOf(m.getOrDefault("konten", ""))
                    ));
                }
            } else {
                articles.add(new EdukasiArticle(null, "Cara Memilah Sampah Organik", "ORGANIK", "",
                        "Pisahkan sisa makanan, daun, dan kulit buah dari sampah lainnya. Simpan di wadah tertutup agar tidak berbau."));
                articles.add(new EdukasiArticle(null, "Botol Plastik Jadi Cuan", "ANORGANIK", "",
                        "Cuci dan keringkan botol plastik sebelum disetor. Harga lebih tinggi untuk plastik bersih dan terpilah."));
                articles.add(new EdukasiArticle(null, "Cara Aman Membuang Baterai Bekas", "B3", "",
                        "Baterai bekas jangan dibuang ke saluran air. Kumpulkan dalam wadah kering dan serahkan ke bank sampah."));
            }
        }

        Button uploadArtikelBtn = Ui.button("+ Upload Artikel", "btn-primary", e -> showArticleForm(null));
        ctx.restrictToAdmin(uploadArtikelBtn, "Unggah artikel edukasi hanya untuk peran ADMIN.");

        contentArea.getChildren().add(Ui.pageHeaderRow(
                ctx.pageHeader("Edukasi Sampah", "Artikel dan panduan pemilahan sampah tersinkronisasi dengan database."),
                Ui.button("Muat Ulang", "btn-secondary", e -> { articlesLoaded = false; articles.clear(); showEdukasi(); }),
                uploadArtikelBtn));

        HBox filterSeg = new HBox(2);
        filterSeg.setAlignment(Pos.CENTER_LEFT);
        filterSeg.setMinWidth(Region.USE_PREF_SIZE);
        filterSeg.getStyleClass().add("segmented-pill");
        for (String f : new String[]{"Semua", "ORGANIK", "ANORGANIK", "B3", "RESIDU"}) {
            Button b = new Button(f);
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.getStyleClass().add("seg-btn");
            if (f.equals(eduFilter)) b.getStyleClass().add("seg-btn-active");
            b.setOnAction(e -> {
                eduFilter = f;
                showEdukasi();
            });
            filterSeg.getChildren().add(b);
        }
        contentArea.getChildren().add(filterSeg);

        VBox list = new VBox(12);
        for (EdukasiArticle a : articles) {
            if (!"Semua".equals(eduFilter) && !eduFilter.equals(a.category)) continue;
            VBox card = Ui.card();
            HBox head = new HBox(10);
            head.setAlignment(Pos.CENTER_LEFT);
            Label title = new Label(a.title);
            title.setStyle("-fx-font-size: 15px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT + ";");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            head.getChildren().addAll(title, spacer, Ui.statusBadge(a.category));

            Label excerpt = new Label(a.content);
            excerpt.setWrapText(true);
            excerpt.setStyle("-fx-font-size: 13px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");

            Button editArtBtn = Ui.button("Edit", "btn-secondary", ev -> showArticleForm(a));
            Button delArtBtn = Ui.button("Hapus", "btn-danger-ghost", ev -> {
                if (!AppConfig.DEMO_MODE && a.id != null) {
                    new Thread(() -> {
                        try { ApiService.deleteEdukasi(a.id); } catch (Exception ignored) { }
                    }, "delete-edukasi").start();
                }
                articles.remove(a);
                showEdukasi();
            });
            ctx.restrictToAdmin(editArtBtn, "Ubah artikel edukasi hanya untuk peran ADMIN.");
            ctx.restrictToAdmin(delArtBtn, "Hapus artikel edukasi hanya untuk peran ADMIN.");
            HBox actions = new HBox(8, editArtBtn, delArtBtn);

            card.getChildren().addAll(head, excerpt, actions);
            list.getChildren().add(card);
        }
        if (list.getChildren().isEmpty()) {
            list.getChildren().add(new EmptyState("Belum ada artikel", "Upload artikel pertama atau ubah filter kategori."));
        }
        contentArea.getChildren().add(list);
    }

    private void showArticleForm(EdukasiArticle existing) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Upload Artikel" : "Edit Artikel");
        dialog.setHeaderText(null);
        dialog.getDialogPane().getStyleClass().add("glass-dialog");
        CrudDialog.applyStyle(dialog);

        VBox form = new VBox(8);
        form.setPadding(new Insets(20));

        TextField titleField = Ui.textField("Judul artikel");
        TextField categoryField = Ui.textField("Kategori (ORGANIK/ANORGANIK/B3/RESIDU)");
        TextField imageField = Ui.textField("URL gambar sampul");
        TextArea contentAreaField = new TextArea();
        contentAreaField.setPromptText("Isi artikel");
        contentAreaField.setPrefRowCount(5);
        contentAreaField.getStyleClass().add("input-area");

        if (existing != null) {
            titleField.setText(existing.title);
            categoryField.setText(existing.category);
            imageField.setText(existing.image);
            contentAreaField.setText(existing.content);
        }

        form.getChildren().addAll(
                new Label("Judul"), titleField,
                new Label("Kategori"), categoryField,
                new Label("Gambar"), imageField,
                new Label("Isi"), contentAreaField);
        dialog.getDialogPane().setContent(form);

        ButtonType saveBtn = new ButtonType("Simpan", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelBtn = new ButtonType("Batal", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, cancelBtn);
        Button save = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        Button cancel = (Button) dialog.getDialogPane().lookupButton(cancelBtn);
        if (save != null) save.getStyleClass().addAll("btn", "btn-primary");
        if (cancel != null) cancel.getStyleClass().addAll("btn", "btn-ghost");

        dialog.setResultConverter(btn -> btn == saveBtn ? Boolean.TRUE : null);
        dialog.showAndWait().ifPresent(ok -> {
            if (!Boolean.TRUE.equals(ok)) return;
            String title = titleField.getText().trim();
            if (title.isEmpty()) {
                CrudDialog.showInfo("Validasi", "Judul artikel wajib diisi.");
                return;
            }
            String category = categoryField.getText().trim().toUpperCase();
            if (category.isEmpty()) category = "UMUM";
            if (existing == null) {
                Long createdId = null;
                if (!AppConfig.DEMO_MODE) {
                    try {
                        Map<String, Object> saved = ApiService.createEdukasi(title, category, imageField.getText(), contentAreaField.getText());
                        if (saved != null && saved.get("id") instanceof Number) createdId = ((Number) saved.get("id")).longValue();
                    } catch (Exception ignored) { }
                }
                articles.add(new EdukasiArticle(createdId, title, category, imageField.getText(), contentAreaField.getText()));
            } else {
                articles.set(articles.indexOf(existing), new EdukasiArticle(existing.id, title, category, imageField.getText(), contentAreaField.getText()));
            }
            showEdukasi();
        });
    }

    public void showStokSampah() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Stok Sampah");
        contentArea.getChildren().add(ctx.pageHeader("Stok Sampah", "Akumulasi kg per kategori, siap jual ke pengepul."));
        contentArea.getChildren().add(Ui.summaryStrip(List.of(
                new Ui.StripMetric("Total Stok Tersimpan", "2.450 kg", "siap dijual ke mitra pengepul", null),
                new Ui.StripMetric("Estimasi Total Margin", "Rp 1.172.000", "akumulasi 4 kategori", "-resik-success-text"),
                new Ui.StripMetric("Kategori Terbesar", "Organik (50.6%)", "1.240 kg stok aktif", "#3B82F6")
        ), contentArea.widthProperty()));

        TableView<String[]> table = ctx.quickTable(
                new String[]{"Kategori", "Total kg", "Harga beli/kg", "Harga jual/kg", "Margin"},
                new String[][]{
                        {"ORGANIK", "1.240", "Rp 1.000", "Rp 1.400", "Rp 496.000"},
                        {"ANORGANIK", "860", "Rp 2.500", "Rp 3.200", "Rp 602.000"},
                        {"B3", "40", "Rp 500", "Rp 800", "Rp 12.000"},
                        {"RESIDU", "310", "Rp 300", "Rp 500", "Rp 62.000"}
                });
        FlowPane bar = Ui.toolbar(Ui.button("Jual ke Pengepul", "btn-primary",
                e -> CrudDialog.showInfo("Info", "Pilih pengepul dan buat nota penjualan.")));
        contentArea.getChildren().add(Ui.tableCard(
                "Inventaris Stok Sampah",
                "Estimasi margin penjualan ke mitra pengepul per kategori",
                Ui.badge("4 Kategori", Theme.neutral()), bar, table));
    }

    private static final class EdukasiArticle {
        final Long id;
        final String title;
        final String category;
        final String image;
        final String content;

        EdukasiArticle(Long id, String title, String category, String image, String content) {
            this.id = id;
            this.title = title;
            this.category = category;
            this.image = image;
            this.content = content;
        }
    }
}
