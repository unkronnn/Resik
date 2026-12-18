package com.resik.admin.ui.panels;

import com.resik.admin.config.AppConfig;
import com.resik.admin.dao.TransaksiDAO;
import com.resik.admin.model.Penjemputan;
import com.resik.admin.service.LaporanService;
import com.resik.admin.ui.CrudDialog;
import com.resik.admin.ui.design.AnalyticsCharts;
import com.resik.admin.ui.design.EmptyState;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.Ui;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.StringConverter;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Modular reporting & analytics panel: period filtering, CSV/OpenPDF 1.3.30 exports
 * (delegated to TransaksiDAO + LaporanService), category column chart, donut breakdown,
 * completed deposit ledger, and bank performance summary.
 */
public final class LaporanPanel {

    private final DashboardContext ctx;
    private final TransaksiDAO transaksiDAO = new TransaksiDAO();
    private final LaporanService laporanService = new LaporanService();

    private String laporanBank = "Semua Bank Sampah";
    private LocalDate laporanTglMulai = LocalDate.now().minusDays(30);
    private LocalDate laporanTglAkhir = LocalDate.now();
    private boolean laporanFilterAktif = false;

    public LaporanPanel(DashboardContext ctx) {
        this.ctx = ctx;
    }

    private static StringConverter<LocalDate> isoDateConverter() {
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date != null ? fmt.format(date) : "";
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.isBlank()) return null;
                try {
                    return LocalDate.parse(text.trim(), fmt);
                } catch (DateTimeParseException ex) {
                    return null;
                }
            }
        };
    }

    /** Programmatically sets an active date-range filter and refreshes the report view. */
    public void applyPeriodFilter(LocalDate mulai, LocalDate akhir) {
        laporanService.validasiPeriode(mulai, akhir);
        this.laporanTglMulai = mulai;
        this.laporanTglAkhir = akhir;
        this.laporanFilterAktif = true;
        show();
    }

    public void show() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Laporan Periode");

        ComboBox<String> bankCombo = Ui.comboBox();
        bankCombo.setItems(FXCollections.observableArrayList(
                "Semua Bank Sampah", "Resik Pusat", "Resik Selatan", "Resik Timur", "Resik Barat"));
        bankCombo.setValue(laporanBank);
        bankCombo.setPrefWidth(202);

        DatePicker txtTglMulai = Ui.datePicker();
        txtTglMulai.setConverter(isoDateConverter());
        txtTglMulai.setPromptText("YYYY-MM-DD");
        txtTglMulai.setValue(laporanTglMulai);
        txtTglMulai.setPrefWidth(144);

        DatePicker txtTglAkhir = Ui.datePicker();
        txtTglAkhir.setConverter(isoDateConverter());
        txtTglAkhir.setPromptText("YYYY-MM-DD");
        txtTglAkhir.setValue(laporanTglAkhir);
        txtTglAkhir.setPrefWidth(144);

        Label lblMulai = Ui.muted("Mulai:");
        Label lblAkhir = Ui.muted("Akhir:");

        Label periodeBadge = Ui.badge(
                laporanFilterAktif ? "Periode: " + LaporanService.formatPeriode(laporanTglMulai, laporanTglAkhir) : "Periode: Semua Data",
                Theme.ACCENT, Theme.ACCENT_SOFT, Theme.ACCENT_BORDER);

        StackPane stripHost = new StackPane();
        stripHost.setMinWidth(0);
        stripHost.setMaxWidth(Double.MAX_VALUE);

        TableView<Penjemputan> table = ctx.styledTable();
        TableColumn<Penjemputan, String> tc1 = new TableColumn<>("ID");
        tc1.setCellValueFactory(d -> new SimpleStringProperty(
                String.format("#%03d", d.getValue() != null && d.getValue().getId() != null ? d.getValue().getId() : 0L)));
        Ui.monoColumn(tc1, true);
        tc1.setMaxWidth(82);
        TableColumn<Penjemputan, String> tcTgl = new TableColumn<>("Tanggal");
        tcTgl.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getTanggalJemput() != null ? d.getValue().getTanggalJemput().toString() : "-"));
        Ui.monoColumn(tcTgl, false);
        TableColumn<Penjemputan, String> tc2 = new TableColumn<>("Alamat");
        tc2.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getAlamat()));
        TableColumn<Penjemputan, String> tc3 = new TableColumn<>("Status");
        tc3.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));
        Ui.statusColumn(tc3);
        TableColumn<Penjemputan, String> tc4 = new TableColumn<>("Total Bayar");
        tc4.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getTransaksi() != null && d.getValue().getTransaksi().getTotalHarga() != null
                        ? LaporanService.formatRupiah(d.getValue().getTransaksi().getTotalHarga()) : "-"));
        Ui.moneyColumn(tc4, true);
        table.getColumns().addAll(tc1, tcTgl, tc2, tc3, tc4);

        VBox chartBox = Ui.card();

        @SuppressWarnings("unchecked")
        final List<Penjemputan>[] currentFilteredRef = new List[]{List.of()};
        final TransaksiDAO.RingkasanPeriode[] currentSummaryRef = new TransaksiDAO.RingkasanPeriode[]{null};

        Runnable refreshLaporan = () -> {
            LocalDate mulai = laporanFilterAktif ? laporanTglMulai : null;
            LocalDate akhir = laporanFilterAktif ? laporanTglAkhir : null;

            List<Penjemputan> filtered = transaksiDAO.getByPeriode(ctx.penjemputanData(), mulai, akhir, this::matchesBank);
            TransaksiDAO.RingkasanPeriode ringkasan = transaksiDAO.getRingkasanPeriode(filtered);
            currentFilteredRef[0] = filtered;
            currentSummaryRef[0] = ringkasan;

            periodeBadge.setText(laporanFilterAktif
                    ? "Periode: " + LaporanService.formatPeriode(mulai, akhir)
                    : "Semua Data (" + ringkasan.totalTransaksi() + " transaksi)");

            int doneRate = ringkasan.totalTransaksi() > 0
                    ? (int) Math.round(ringkasan.totalSelesai() * 100.0 / ringkasan.totalTransaksi()) : 0;
            BigDecimal avgPay = ringkasan.totalSelesai() > 0 && ringkasan.totalPembayaran() != null
                    ? ringkasan.totalPembayaran().divide(BigDecimal.valueOf(ringkasan.totalSelesai()), 0, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            double avgKg = ringkasan.totalSelesai() > 0 ? ringkasan.totalKg() / ringkasan.totalSelesai() : 0.0;
            long estTrees = ringkasan.estimasiCo2Kg() > 0 ? Math.max(1, Math.round(ringkasan.estimasiCo2Kg() / 12.0)) : 0;

            stripHost.getChildren().setAll(Ui.summaryStrip(List.of(
                    new Ui.StripMetric("Transaksi / Selesai",
                            ringkasan.totalTransaksi() + " / " + ringkasan.totalSelesai(),
                            doneRate + "% tingkat penyelesaian", null),
                    new Ui.StripMetric("Total Pembayaran",
                            LaporanService.formatRupiah(ringkasan.totalPembayaran()),
                            ringkasan.totalSelesai() > 0 ? "rata-rata " + LaporanService.formatRupiah(avgPay) + " / selesai" : "belum ada pembayaran",
                            "-resik-success-text"),
                    new Ui.StripMetric("Total Sampah",
                            String.format(Locale.US, "%.1f kg", ringkasan.totalKg()),
                            ringkasan.totalSelesai() > 0 ? String.format(Locale.US, "rata-rata %.1f kg / setoran", avgKg) : "berat aktual ditimbang",
                            "#F59E0B"),
                    new Ui.StripMetric("Reduksi CO2",
                            String.format(Locale.US, "%.1f kg", ringkasan.estimasiCo2Kg()),
                            estTrees > 0 ? "setara ~" + estTrees + " pohon terselamatkan" : "estimasi dampak lingkungan",
                            "#3B82F6")
            ), contentArea.widthProperty()));

            table.setItems(FXCollections.observableArrayList(filtered));
            updateCharts(filtered, chartBox);
        };

        bankCombo.setOnAction(e -> {
            laporanBank = bankCombo.getValue();
            refreshLaporan.run();
        });

        Button btnFilter = Ui.button("Filter", "btn-primary", e -> {
            String mulaiText = txtTglMulai.getEditor().getText();
            String akhirText = txtTglAkhir.getEditor().getText();
            try {
                LocalDate[] range = laporanService.validasiPeriode(mulaiText, akhirText);
                LocalDate mulai = range[0];
                LocalDate akhir = range[1];
                txtTglMulai.setValue(mulai);
                txtTglAkhir.setValue(akhir);
                laporanTglMulai = mulai;
                laporanTglAkhir = akhir;
                laporanFilterAktif = true;
                refreshLaporan.run();
                if (!AppConfig.DEMO_MODE) {
                    new Thread(() -> transaksiDAO.fetchServerRingkasanPeriode(mulai, akhir), "fetch-ringkasan-periode").start();
                }
            } catch (IllegalArgumentException ex) {
                CrudDialog.showInfo("Validasi Periode", ex.getMessage());
            }
        });

        Button btnSemua = Ui.button("Reset", "btn-secondary", e -> {
            laporanFilterAktif = false;
            refreshLaporan.run();
        });

        Button btnCsv = Ui.button("Ekspor CSV", "btn-secondary", e -> {
            LocalDate mulai = laporanFilterAktif ? laporanTglMulai : null;
            LocalDate akhir = laporanFilterAktif ? laporanTglAkhir : null;
            String suffix = laporanFilterAktif ? (mulai + "_sd_" + akhir) : "Semua-Periode";
            File file = ctx.chooseExportFile("Ekspor Laporan CSV", "Laporan-Resik-" + suffix + ".csv", "CSV Files (*.csv)", "*.csv");
            if (file == null) return;
            try {
                laporanService.eksporLaporanCsv(currentFilteredRef[0], currentSummaryRef[0], mulai, akhir, laporanBank, file);
                ctx.recordAudit("EXPORT_CSV", "Ekspor laporan CSV (" + LaporanService.formatPeriode(mulai, akhir) + ")");
                CrudDialog.showInfo("Berhasil", "Laporan CSV berhasil diekspor ke:\n" + file.getAbsolutePath());
            } catch (Exception ex) {
                CrudDialog.showInfo("Error", "Gagal ekspor CSV: " + ex.getMessage());
            }
        });

        Button btnPdf = Ui.button("Ekspor PDF", "btn-primary", e -> {
            LocalDate mulai = laporanFilterAktif ? laporanTglMulai : null;
            LocalDate akhir = laporanFilterAktif ? laporanTglAkhir : null;
            String suffix = laporanFilterAktif ? (mulai + "_sd_" + akhir) : "Semua-Periode";
            File file = ctx.chooseExportFile("Ekspor Laporan PDF", "Laporan-Resik-" + suffix + ".pdf", "PDF Files (*.pdf)", "*.pdf");
            if (file == null) return;
            try {
                laporanService.eksporLaporanPdf(currentFilteredRef[0], currentSummaryRef[0], mulai, akhir, laporanBank, file);
                ctx.recordAudit("EXPORT_PDF", "Ekspor laporan PDF (" + LaporanService.formatPeriode(mulai, akhir) + ")");
                CrudDialog.showInfo("Berhasil", "Laporan PDF berhasil diekspor ke:\n" + file.getAbsolutePath());
            } catch (Exception ex) {
                CrudDialog.showInfo("Error", "Gagal ekspor PDF: " + ex.getMessage());
            }
        });

        contentArea.getChildren().add(Ui.pageHeaderRow(
                ctx.pageHeader("Laporan Periode & Ekspor", "Analitik agregasi periode bank sampah serta ekspor CSV dan PDF."),
                bankCombo, btnCsv, btnPdf));
        contentArea.getChildren().add(stripHost);

        FlowPane filterBar = Ui.toolbar(lblMulai, txtTglMulai, lblAkhir, txtTglAkhir, btnFilter, btnSemua);
        VBox tableCard = Ui.tableCard("Buku Besar Transaksi Periode", "Rincian penjemputan & pembayaran sesuai rentang tanggal",
                periodeBadge, filterBar, table);

        refreshLaporan.run();

        GridPane reportCols = Ui.responsiveSplit(tableCard, chartBox, contentArea.widthProperty(), 940, 58.0);
        contentArea.getChildren().add(reportCols);
    }

    public void showRiwayatSetoran() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Riwayat Setoran");
        contentArea.getChildren().add(ctx.pageHeader("Riwayat Setoran & Pembayaran", "Seluruh transaksi setoran yang telah selesai dan terbayar."));

        TableView<Penjemputan> table = ctx.styledTable();
        List<Penjemputan> selesai = ctx.penjemputanData().stream().filter(p -> "SELESAI".equals(p.getStatus())).toList();
        table.setItems(FXCollections.observableArrayList(selesai));

        TableColumn<Penjemputan, String> c1 = new TableColumn<>("ID");
        c1.setCellValueFactory(d -> new SimpleStringProperty("#" + String.format("%03d", d.getValue().getId())));
        Ui.monoColumn(c1, true);
        c1.setMaxWidth(84);
        TableColumn<Penjemputan, String> cNama = new TableColumn<>("Nama Masyarakat");
        cNama.setCellValueFactory(d -> new SimpleStringProperty(DashboardContext.namaMasyarakat(d.getValue())));
        TableColumn<Penjemputan, String> c2 = new TableColumn<>("Alamat");
        c2.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getAlamat()));
        TableColumn<Penjemputan, String> c3 = new TableColumn<>("Tanggal");
        c3.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTanggalJemput() != null ? d.getValue().getTanggalJemput().toString() : "-"));
        Ui.monoColumn(c3, false);
        TableColumn<Penjemputan, String> c4 = new TableColumn<>("Total Bayar");
        c4.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTransaksi() != null ? LaporanService.formatRupiah(d.getValue().getTransaksi().getTotalHarga()) : "-"));
        Ui.moneyColumn(c4, true);
        TableColumn<Penjemputan, String> c5 = new TableColumn<>("Status");
        c5.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTransaksi() != null ? d.getValue().getTransaksi().getStatus() : "SELESAI"));
        Ui.statusColumn(c5);
        table.getColumns().addAll(c1, cNama, c2, c3, c4, c5);

        BigDecimal grandTotal = BigDecimal.ZERO;
        for (Penjemputan p : selesai) {
            if (p.getTransaksi() != null && p.getTransaksi().getTotalHarga() != null) {
                grandTotal = grandTotal.add(p.getTransaksi().getTotalHarga());
            }
        }
        contentArea.getChildren().add(Ui.summaryStrip(List.of(
                new Ui.StripMetric("Total Setoran Selesai", String.valueOf(selesai.size()), "terverifikasi di sistem", null),
                new Ui.StripMetric("Total Pembayaran", LaporanService.formatRupiah(grandTotal), "terkredit ke dompet digital", "-resik-success-text")
        ), contentArea.widthProperty()));

        contentArea.getChildren().add(Ui.tableCard(
                "Daftar Transaksi Selesai",
                selesai.size() + " transaksi tercatat",
                Ui.badge("LUNAS", Theme.statusOf("SELESAI")),
                null, table));
    }

    public void showLaporanBank() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Laporan Bank");
        contentArea.getChildren().add(ctx.pageHeader("Laporan Bank", "Performa bank sampah per periode."));
        contentArea.getChildren().add(Ui.summaryStrip(List.of(
                new Ui.StripMetric("Setoran Bulan Ini", "87", "+22 minggu ini", null),
                new Ui.StripMetric("Total Volume", "410 kg", "96 kg minggu ini", "#F59E0B"),
                new Ui.StripMetric("Pendapatan Bulan Ini", "Rp 1.102.000", "Rp 1.000.000 telah dicairkan", "-resik-success-text")
        ), contentArea.widthProperty()));
        TableView<String[]> table = ctx.quickTable(
                new String[]{"Periode", "Setoran", "Total kg", "Pendapatan", "Pencairan"},
                new String[][]{
                        {"Hari ini", "4", "18 kg", "Rp 42.500", "-"},
                        {"Minggu ini", "22", "96 kg", "Rp 231.000", "Rp 200.000"},
                        {"Bulan ini", "87", "410 kg", "Rp 1.102.000", "Rp 1.000.000"}
                });
        contentArea.getChildren().add(Ui.tableCard(
                "Ringkasan Performa Bank",
                "Volume setoran, pendapatan operasional, dan pencairan",
                null, null, table));
    }

    private boolean matchesBank(Penjemputan p) {
        if ("Semua Bank Sampah".equals(laporanBank)) return true;
        if (p == null || p.getId() == null) return false;
        String[] banks = {"Resik Pusat", "Resik Selatan", "Resik Timur", "Resik Barat"};
        int idx = Math.floorMod(p.getId() - 1, banks.length);
        return laporanBank.equals(banks[idx]);
    }

    private void updateCharts(List<Penjemputan> dayItems, VBox chartBox) {
        chartBox.getChildren().clear();

        Map<String, Integer> kategoriCount = new LinkedHashMap<>();
        kategoriCount.put("ORGANIK", 0);
        kategoriCount.put("ANORGANIK", 0);
        kategoriCount.put("B3", 0);
        kategoriCount.put("RESIDU", 0);

        Map<String, Double> kategoriKg = new LinkedHashMap<>();
        kategoriKg.put("ORGANIK", 0.0);
        kategoriKg.put("ANORGANIK", 0.0);
        kategoriKg.put("B3", 0.0);
        kategoriKg.put("RESIDU", 0.0);

        for (Penjemputan p : dayItems) {
            boolean matched = false;
            if (p.getDetailList() != null) {
                for (var d : p.getDetailList()) {
                    if (d.getSampah() != null && d.getSampah().getKategori() != null) {
                        String kat = d.getSampah().getKategori().toUpperCase();
                        if (kategoriCount.containsKey(kat)) {
                            kategoriCount.put(kat, kategoriCount.get(kat) + 1);
                            double w = d.getBeratAktual() != null ? d.getBeratAktual().doubleValue()
                                    : (d.getEstimasiBerat() != null ? d.getEstimasiBerat().doubleValue() : 0.0);
                            kategoriKg.put(kat, kategoriKg.get(kat) + w);
                            matched = true;
                        }
                    }
                }
            }
            if (!matched) {
                String resolved = TransaksiDAO.resolveKategoriFromCatatan(p.getCatatan());
                if (resolved != null && kategoriCount.containsKey(resolved)) {
                    kategoriCount.put(resolved, kategoriCount.get(resolved) + 1);
                }
            }
        }

        HBox catHead = new HBox(10);
        catHead.setAlignment(Pos.CENTER_LEFT);
        VBox catTitleBox = Ui.cardHeader("Analisis Setoran per Kategori", "Jumlah, porsi persentase, dan berat per kategori");
        HBox.setHgrow(catTitleBox, Priority.ALWAYS);
        catHead.getChildren().addAll(catTitleBox, Ui.badge(dayItems.size() + " Setoran", Theme.neutral()));
        chartBox.getChildren().add(catHead);

        if (dayItems.isEmpty()) {
            chartBox.getChildren().add(new EmptyState("Belum ada data periode", "Ubah rentang tanggal atau pilih Semua Bank Sampah."));
            return;
        }

        List<AnalyticsCharts.CategoryBar> bars = List.of(
                new AnalyticsCharts.CategoryBar("Organik", kategoriCount.get("ORGANIK"), Color.web("#17C964"),
                        String.format(Locale.US, "Volume: %.1f kg", kategoriKg.get("ORGANIK"))),
                new AnalyticsCharts.CategoryBar("Anorganik", kategoriCount.get("ANORGANIK"), Color.web("#3B82F6"),
                        String.format(Locale.US, "Volume: %.1f kg", kategoriKg.get("ANORGANIK"))),
                new AnalyticsCharts.CategoryBar("B3", kategoriCount.get("B3"), Color.web("#F59E0B"),
                        String.format(Locale.US, "Volume: %.1f kg", kategoriKg.get("B3"))),
                new AnalyticsCharts.CategoryBar("Residu", kategoriCount.get("RESIDU"), Color.web("#8B5CF6"),
                        String.format(Locale.US, "Volume: %.1f kg", kategoriKg.get("RESIDU")))
        );

        AnalyticsCharts.CategoryColumnChart colChart = new AnalyticsCharts.CategoryColumnChart(bars);
        colChart.setPrefHeight(196);
        chartBox.getChildren().addAll(colChart, AnalyticsCharts.stackedRatioBar(bars));

        Separator sep = new Separator();
        sep.setPadding(new Insets(6, 0, 4, 0));
        chartBox.getChildren().add(sep);

        Map<String, Integer> statusCount = new LinkedHashMap<>();
        statusCount.put("SELESAI", 0);
        statusCount.put("DIPROSES", 0);
        statusCount.put("DIJADWALKAN", 0);
        statusCount.put("MENUNGGU", 0);
        statusCount.put("DIBATALKAN", 0);
        for (Penjemputan p : dayItems) {
            String st = p.getStatus() != null ? p.getStatus().toUpperCase(Locale.ROOT) : "MENUNGGU";
            statusCount.put(st, statusCount.getOrDefault(st, 0) + 1);
        }

        int selesaiCount = statusCount.getOrDefault("SELESAI", 0);
        int selesaiPct = !dayItems.isEmpty() ? (int) Math.round(selesaiCount * 100.0 / dayItems.size()) : 0;

        HBox statusHead = new HBox(10);
        statusHead.setAlignment(Pos.CENTER_LEFT);
        VBox statusTitleBox = Ui.cardHeader("Distribusi Status Penjemputan", "Rasio penyelesaian & antrean pada periode terpilih");
        HBox.setHgrow(statusTitleBox, Priority.ALWAYS);
        statusHead.getChildren().addAll(statusTitleBox, Ui.badge(selesaiPct + "% Selesai", Theme.statusOf("SELESAI")));
        chartBox.getChildren().add(statusHead);

        List<AnalyticsCharts.DonutSlice> slices = new ArrayList<>();
        Color[] statusColors = {
                Color.web("#17C964"), Color.web("#8B5CF6"), Color.web("#3B82F6"), Color.web("#F59E0B"), Color.web("#F31260")
        };
        String[] order = {"SELESAI", "DIPROSES", "DIJADWALKAN", "MENUNGGU", "DIBATALKAN"};
        for (int i = 0; i < order.length; i++) {
            int c = statusCount.getOrDefault(order[i], 0);
            if (c > 0) slices.add(new AnalyticsCharts.DonutSlice(order[i], c, statusColors[i]));
        }

        chartBox.getChildren().add(AnalyticsCharts.statusDonutBreakdown(slices, "Setoran"));
    }
}
