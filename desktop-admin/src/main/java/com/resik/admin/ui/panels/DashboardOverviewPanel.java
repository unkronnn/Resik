package com.resik.admin.ui.panels;

import com.resik.admin.config.AppConfig;
import com.resik.admin.model.Penjemputan;
import com.resik.admin.service.DummyData;
import com.resik.admin.ui.design.AnalyticsCharts;
import com.resik.admin.ui.design.EmptyState;
import com.resik.admin.ui.design.Icon;
import com.resik.admin.ui.design.PageHeader;
import com.resik.admin.ui.design.StatCard;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Executive Dashboard overview panel: 4 sparkline KPI cards, interactive smooth cubic
 * trend chart, live pickup activity feed, and 3-column active bank units overview.
 */
public final class DashboardOverviewPanel {

    private final DashboardContext ctx;
    private String chartRange = "Mingguan";

    public DashboardOverviewPanel(DashboardContext ctx) {
        this.ctx = ctx;
    }

    public void show() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Dashboard");

        PageHeader header = new PageHeader("Dashboard", "Ringkasan operasional bank sampah secara real-time", DashboardContext.todayLabel());
        contentArea.getChildren().add(Ui.pageHeaderRow(
                header,
                Ui.button("Muat Ulang", "btn-secondary", e -> ctx.reloadData()),
                Ui.button("Laporan", "btn-secondary", e -> ctx.navigateTo("laporan")),
                Ui.button("+ Penjemputan", "btn-primary", e -> ctx.navigateTo("penjemputan"))
        ));

        int countMenunggu = 0, countDijadwalkan = 0, countSelesai = 0, countDiproses = 0;
        for (Penjemputan p : ctx.penjemputanData()) {
            String st = p.getStatus() == null ? "" : p.getStatus().toUpperCase();
            if ("MENUNGGU".equals(st)) countMenunggu++;
            else if ("DIJADWALKAN".equals(st)) countDijadwalkan++;
            else if ("DIPROSES".equals(st)) countDiproses++;
            else if ("SELESAI".equals(st)) countSelesai++;
        }
        int totalPickups = ctx.penjemputanData().size();
        int completionPct = totalPickups > 0 ? (int) Math.round(countSelesai * 100.0 / totalPickups) : 0;
        int userDisplayCount = AppConfig.DEMO_MODE
                ? (ctx.totalUserCount() > 0 ? ctx.totalUserCount() : DummyData.getStats().getOrDefault("TOTAL_USER", 0))
                : ctx.totalUserCount();

        double[] sparkMenunggu = buildStatusSparkline("MENUNGGU");
        double[] sparkDijadwalkan = buildStatusSparkline("DIJADWALKAN");
        double[] sparkSelesai = buildStatusSparkline("SELESAI");
        double[] sparkUsers = {
                Math.max(1, userDisplayCount * 0.48),
                Math.max(1, userDisplayCount * 0.56),
                Math.max(1, userDisplayCount * 0.64),
                Math.max(1, userDisplayCount * 0.72),
                Math.max(1, userDisplayCount * 0.86),
                Math.max(1, userDisplayCount)
        };

        StatCard menunggu = new StatCard("Menunggu", String.valueOf(countMenunggu), Icon.PICKUP, Theme.TINT_AMBER);
        menunggu.setPill("Antrean", false);
        menunggu.setHint(countMenunggu > 0 ? "menunggu jadwal" : "antrean kosong");
        menunggu.setSparkline(sparkMenunggu, Theme.TINT_AMBER);

        StatCard dijadwalkan = new StatCard("Dijadwalkan", String.valueOf(countDijadwalkan), Icon.TIMBANG, Theme.TINT_BLUE);
        dijadwalkan.setPill(countDiproses > 0 ? countDiproses + " Diproses" : "Aktif", false);
        dijadwalkan.setHint("siap dijemput");
        dijadwalkan.setSparkline(sparkDijadwalkan, Theme.TINT_BLUE);

        StatCard selesai = new StatCard("Setoran Selesai", String.valueOf(countSelesai), Icon.SAMPAH, Theme.TINT_GREEN);
        selesai.setPill(completionPct + "% Selesai", true);
        selesai.setHint(countSelesai > 0 ? "+" + countSelesai + " terverifikasi" : "siap terima setoran", countSelesai > 0);
        selesai.setSparkline(sparkSelesai, Theme.TINT_GREEN);

        StatCard totalUser = new StatCard("Pengguna Terdaftar", String.valueOf(userDisplayCount), Icon.USERS, Theme.TINT_VIOLET);
        totalUser.setPill("Aktif", false);
        totalUser.setHint(AppConfig.DEMO_MODE ? "akun demo lokal" : "akun aktif VPS");
        totalUser.setSparkline(sparkUsers, Theme.TINT_VIOLET);

        GridPane statsGrid = Ui.responsiveGrid(
                List.of(menunggu, dijadwalkan, selesai, totalUser),
                contentArea.widthProperty(), 860, 480);
        contentArea.getChildren().add(statsGrid);

        // ===== Middle 60/40 Split: Smooth Spline AreaChart + Recessed Live Activity Feed =====
        VBox chartBox = Ui.card();
        HBox chartHead = new HBox(12);
        chartHead.setAlignment(Pos.CENTER_LEFT);
        VBox chartTitleBox = Ui.cardHeader("Analisis Tren Setoran", "Tren kategori sampah · klik legenda untuk filter");
        HBox.setHgrow(chartTitleBox, Priority.ALWAYS);

        HBox rangePill = new HBox(2);
        rangePill.setAlignment(Pos.CENTER);
        rangePill.setMinWidth(Region.USE_PREF_SIZE);
        rangePill.getStyleClass().add("segmented-pill");
        for (String range : new String[]{"Harian", "Mingguan", "Bulanan"}) {
            Button rangeBtn = new Button(range);
            rangeBtn.setMinWidth(Region.USE_PREF_SIZE);
            rangeBtn.getStyleClass().add("seg-btn");
            if (range.equals(chartRange)) rangeBtn.getStyleClass().add("seg-btn-active");
            rangeBtn.setOnAction(e -> {
                chartRange = range;
                show();
            });
            rangePill.getChildren().add(rangeBtn);
        }
        chartHead.getChildren().addAll(chartTitleBox, rangePill);
        chartBox.getChildren().add(chartHead);

        TrendChartBundle trend = buildCategoryTrendChart();

        VBox m1 = AnalyticsCharts.miniStat("Total Setoran", trend.totalSetoran + " transaksi", null);
        VBox m2 = AnalyticsCharts.miniStat("Rasio Selesai", completionPct + "%", "-resik-success-text");
        VBox m3 = AnalyticsCharts.miniStat("Dominan", trend.dominantCategory, trend.dominantColor);
        VBox m4 = AnalyticsCharts.miniStat("Puncak", trend.peakLabel, null);
        String divStyle = "-fx-border-color: -resik-border-subtle; -fx-border-width: 0 0 0 1; -fx-padding: 2 6 2 14;";
        m2.setStyle(divStyle);
        m3.setStyle(divStyle);
        m4.setStyle(divStyle);
        HBox miniStrip = new HBox(4, m1, m2, m3, m4);
        miniStrip.setAlignment(Pos.CENTER_LEFT);
        miniStrip.getStyleClass().add("analytics-mini-strip");
        chartBox.getChildren().add(miniStrip);

        AnalyticsCharts.SmoothAreaChart smoothChart = trend.chart;
        smoothChart.setPrefHeight(232);
        smoothChart.setMinHeight(200);
        VBox.setVgrow(smoothChart, Priority.ALWAYS);
        chartBox.getChildren().add(smoothChart);

        FlowPane legendRow = Ui.toolbar();
        String[][] catMeta = {
                {"Organik", "ORGANIK", "#17C964"},
                {"Anorganik", "ANORGANIK", "#3B82F6"},
                {"B3", "B3", "#F59E0B"},
                {"Residu", "RESIDU", "#8B5CF6"}
        };
        for (String[] cm : catMeta) {
            int cnt = trend.categoryTotals.getOrDefault(cm[1], 0);
            HBox chip = Ui.chartLegendChip(cm[0] + " · " + cnt, Color.web(cm[2]));
            chip.setOnMouseClicked(ev -> {
                boolean visible = smoothChart.toggleSeries(cm[0]);
                chip.getStyleClass().remove("chart-legend-chip-muted");
                if (!visible) chip.getStyleClass().add("chart-legend-chip-muted");
            });
            legendRow.getChildren().add(chip);
        }
        chartBox.getChildren().add(legendRow);

        VBox recentBox = Ui.card();
        HBox recentHead = new HBox(12);
        recentHead.setAlignment(Pos.CENTER_LEFT);
        VBox recentTitle = Ui.cardHeader("Aktivitas Penjemputan", "Permintaan terbaru & perubahan status operasional");
        HBox.setHgrow(recentTitle, Priority.ALWAYS);
        Button seeAllBtn = Ui.button("Semua", "btn-secondary", e -> ctx.navigateTo("penjemputan"));
        seeAllBtn.setStyle("-fx-padding: 5 13; -fx-font-size: 11.5px;");
        recentHead.getChildren().addAll(recentTitle, seeAllBtn);
        recentBox.getChildren().add(recentHead);

        VBox feedWell = new VBox(4);
        feedWell.setPadding(new Insets(10));
        feedWell.getStyleClass().add("feed-well");
        VBox.setVgrow(feedWell, Priority.ALWAYS);

        int limit = Math.min(ctx.penjemputanData().size(), 6);
        for (int i = 0; i < limit; i++) {
            Penjemputan p = ctx.penjemputanData().get(i);
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("feed-row");

            Label idL = new Label("#" + String.format("%03d", p.getId()));
            idL.setMinWidth(Region.USE_PREF_SIZE);
            idL.getStyleClass().addAll("mono-text", "label-subtle");

            Label statusBadge = Ui.statusBadge(p.getStatus());

            VBox ab = new VBox(2);
            ab.setMinWidth(0);
            HBox.setHgrow(ab, Priority.ALWAYS);
            Label al = new Label(p.getAlamat() != null ? p.getAlamat() : "-");
            al.setMinWidth(0);
            al.setMaxWidth(Double.MAX_VALUE);
            al.setStyle("-fx-font-size: 12.5px; -fx-font-weight: 600;");
            Label cl = new Label((p.getTanggalJemput() != null ? p.getTanggalJemput() + " · " : "")
                    + (p.getCatatan() != null ? p.getCatatan() : ""));
            cl.setMinWidth(0);
            cl.setMaxWidth(Double.MAX_VALUE);
            cl.getStyleClass().add("label-subtle");
            ab.getChildren().addAll(al, cl);

            row.getChildren().addAll(idL, statusBadge, ab);
            row.setOnMouseClicked(e -> ctx.showPenjemputanDetail(p));
            feedWell.getChildren().add(row);
        }
        if (feedWell.getChildren().isEmpty()) {
            feedWell.getChildren().add(new EmptyState("Belum ada aktivitas", "Permintaan penjemputan dari database VPS akan tampil di sini."));
        }
        recentBox.getChildren().add(feedWell);

        GridPane twoCol = Ui.responsiveSplit(chartBox, recentBox, contentArea.widthProperty(), 880, 58.0);
        contentArea.getChildren().add(twoCol);

        // ===== Lower 3-Column Bento Section: Active Bank Sampah Units =====
        VBox unitsCard = Ui.card();
        HBox unitsHead = new HBox(12);
        unitsHead.setAlignment(Pos.CENTER_LEFT);
        VBox unitsTitle = Ui.cardHeader("Unit Bank Sampah Aktif", "Status operasional, kapasitas harian, dan komisi cabang terdaftar");
        HBox.setHgrow(unitsTitle, Priority.ALWAYS);
        Button manageUnitsBtn = Ui.button("Kelola Unit", "btn-secondary", e -> ctx.navigateTo("bankmanage"));
        manageUnitsBtn.setStyle("-fx-padding: 5 13; -fx-font-size: 11.5px;");
        unitsHead.getChildren().addAll(unitsTitle, manageUnitsBtn);
        unitsCard.getChildren().add(unitsHead);

        List<VBox> unitCards = new ArrayList<>();
        for (String[] row : ctx.bankManageRows()) {
            VBox unit = new VBox(12);
            unit.setPadding(new Insets(14, 16, 14, 16));
            unit.getStyleClass().add("row-card");
            unit.setStyle("-fx-cursor: hand;");
            unit.setOnMouseClicked(e -> ctx.navigateTo("bankmanage"));

            HBox top = new HBox(8);
            top.setAlignment(Pos.CENTER_LEFT);
            Label nameL = new Label(row[0]);
            nameL.setMinWidth(0);
            HBox.setHgrow(nameL, Priority.ALWAYS);
            nameL.setStyle("-fx-font-size: 13.5px; -fx-font-weight: 700; -fx-text-fill: -resik-text;");
            Label stBadge = Ui.statusBadge(row[4]);
            top.getChildren().addAll(nameL, stBadge);

            HBox metaRow = new HBox(16);
            metaRow.setAlignment(Pos.CENTER_LEFT);
            VBox capCol = new VBox(2, Ui.subtle("Kapasitas / Hari"), DashboardContext.boldMono(row[2] + " pickup"));
            VBox ratCol = new VBox(2, Ui.subtle("Rating"), DashboardContext.boldMono("★ " + row[1]));
            VBox comCol = new VBox(2, Ui.subtle("Komisi"), DashboardContext.boldMono(row[3]));
            HBox.setHgrow(capCol, Priority.ALWAYS);
            HBox.setHgrow(ratCol, Priority.ALWAYS);
            metaRow.getChildren().addAll(capCol, ratCol, comCol);

            unit.getChildren().addAll(top, metaRow);
            unitCards.add(unit);
        }
        unitsCard.getChildren().add(Ui.responsiveThreeCol(unitCards, contentArea.widthProperty()));
        contentArea.getChildren().add(unitsCard);
    }

    private double[] buildStatusSparkline(String targetStatus) {
        TreeMap<LocalDate, Integer> byDate = new TreeMap<>();
        for (Penjemputan p : ctx.penjemputanData()) {
            if (p.getTanggalJemput() == null) continue;
            byDate.putIfAbsent(p.getTanggalJemput(), 0);
            if (p.getStatus() != null && targetStatus.equalsIgnoreCase(p.getStatus())) {
                byDate.put(p.getTanggalJemput(), byDate.get(p.getTanggalJemput()) + 1);
            }
        }
        if (byDate.size() < 2) {
            int total = (int) ctx.penjemputanData().stream()
                    .filter(p -> p.getStatus() != null && targetStatus.equalsIgnoreCase(p.getStatus())).count();
            return new double[]{0.2, 0.4, 0.35, 0.6, 0.75, Math.max(0.8, total)};
        }
        List<Integer> vals = new ArrayList<>(byDate.values());
        int start = Math.max(0, vals.size() - 6);
        int len = vals.size() - start;
        double[] pts = new double[len];
        double running = 0;
        for (int i = 0; i < len; i++) {
            running += vals.get(start + i);
            pts[i] = running;
        }
        return pts;
    }

    private TrendChartBundle buildCategoryTrendChart() {
        String[] categories = {"ORGANIK", "ANORGANIK", "B3", "RESIDU"};
        String[] displayNames = {"Organik", "Anorganik", "B3", "Residu"};
        Color[] colors = {Color.web("#17C964"), Color.web("#3B82F6"), Color.web("#F59E0B"), Color.web("#8B5CF6")};
        String[] hexColors = {"-resik-success-text", "#3B82F6", "#F59E0B", "#8B5CF6"};

        Map<String, Map<String, Integer>> buckets = new LinkedHashMap<>();

        if ("Harian".equals(chartRange)) {
            for (String slot : new String[]{"Pagi", "Siang", "Sore", "Malam"}) {
                Map<String, Integer> counts = new LinkedHashMap<>();
                for (String c : categories) counts.put(c, 0);
                buckets.put(slot, counts);
            }
            for (Penjemputan p : ctx.penjemputanData()) {
                String w = p.getWaktuJemput() != null ? p.getWaktuJemput() : "";
                String slot = "Pagi";
                if (w.startsWith("12") || w.startsWith("13") || w.startsWith("14")) slot = "Siang";
                else if (w.startsWith("15") || w.startsWith("16") || w.startsWith("17")) slot = "Sore";
                else if (w.startsWith("18") || w.startsWith("19") || w.startsWith("20")) slot = "Malam";
                incrementCategoryBucket(buckets.get(slot), p);
            }
        } else {
            TreeMap<LocalDate, Map<String, Integer>> byDate = new TreeMap<>();
            for (Penjemputan p : ctx.penjemputanData()) {
                if (p.getTanggalJemput() == null) continue;
                byDate.computeIfAbsent(p.getTanggalJemput(), k -> {
                    Map<String, Integer> counts = new LinkedHashMap<>();
                    for (String c : categories) counts.put(c, 0);
                    return counts;
                });
                incrementCategoryBucket(byDate.get(p.getTanggalJemput()), p);
            }
            if (byDate.isEmpty()) {
                for (int i = 6; i >= 0; i--) {
                    LocalDate d = LocalDate.now().minusDays(i);
                    Map<String, Integer> counts = new LinkedHashMap<>();
                    for (String c : categories) counts.put(c, 0);
                    buckets.put(String.format("%02d/%02d", d.getDayOfMonth(), d.getMonthValue()), counts);
                }
            } else {
                int limit = "Bulanan".equals(chartRange) ? 30 : 7;
                List<Map.Entry<LocalDate, Map<String, Integer>>> entries = new ArrayList<>(byDate.entrySet());
                int start = Math.max(0, entries.size() - limit);
                for (int i = start; i < entries.size(); i++) {
                    LocalDate d = entries.get(i).getKey();
                    buckets.put(String.format("%02d/%02d", d.getDayOfMonth(), d.getMonthValue()), entries.get(i).getValue());
                }
            }
        }

        List<String> xLabels = new ArrayList<>(buckets.keySet());
        int n = xLabels.size();
        Map<String, Integer> catTotals = new LinkedHashMap<>();
        List<AnalyticsCharts.SeriesData> seriesList = new ArrayList<>();

        for (int cIdx = 0; cIdx < categories.length; cIdx++) {
            String cat = categories[cIdx];
            double[] vals = new double[n];
            int catSum = 0;
            for (int i = 0; i < n; i++) {
                int v = buckets.get(xLabels.get(i)).getOrDefault(cat, 0);
                vals[i] = v;
                catSum += v;
            }
            catTotals.put(cat, catSum);
            seriesList.add(new AnalyticsCharts.SeriesData(displayNames[cIdx], colors[cIdx], vals));
        }

        int totalSetoran = catTotals.values().stream().mapToInt(Integer::intValue).sum();
        int domIdx = 0;
        int domVal = -1;
        for (int i = 0; i < categories.length; i++) {
            int v = catTotals.getOrDefault(categories[i], 0);
            if (v > domVal) { domVal = v; domIdx = i; }
        }
        String dominantCategory = domVal > 0 ? displayNames[domIdx] : "—";
        String dominantColor = domVal > 0 ? hexColors[domIdx] : null;

        String peakBucket = "—";
        int peakSum = 0;
        for (var e : buckets.entrySet()) {
            int s = e.getValue().values().stream().mapToInt(Integer::intValue).sum();
            if (s > peakSum) {
                peakSum = s;
                peakBucket = e.getKey() + " · " + s + "x";
            }
        }

        return new TrendChartBundle(
                new AnalyticsCharts.SmoothAreaChart(xLabels, seriesList),
                totalSetoran, dominantCategory, dominantColor, peakBucket, catTotals);
    }

    private void incrementCategoryBucket(Map<String, Integer> bucket, Penjemputan p) {
        if (bucket == null || p == null) return;
        boolean matched = false;
        if (p.getDetailList() != null) {
            for (var d : p.getDetailList()) {
                if (d.getSampah() != null && d.getSampah().getKategori() != null) {
                    String kat = d.getSampah().getKategori().toUpperCase();
                    if (bucket.containsKey(kat)) {
                        bucket.put(kat, bucket.get(kat) + 1);
                        matched = true;
                    }
                }
            }
        }
        if (!matched) {
            String catatan = p.getCatatan() != null ? p.getCatatan().toUpperCase() : "";
            for (String kat : bucket.keySet()) {
                if (catatan.contains(kat)) {
                    bucket.put(kat, bucket.get(kat) + 1);
                    return;
                }
            }
            bucket.put("ORGANIK", bucket.getOrDefault("ORGANIK", 0) + 1);
        }
    }

    private static final class TrendChartBundle {
        final AnalyticsCharts.SmoothAreaChart chart;
        final int totalSetoran;
        final String dominantCategory;
        final String dominantColor;
        final String peakLabel;
        final Map<String, Integer> categoryTotals;

        TrendChartBundle(AnalyticsCharts.SmoothAreaChart chart, int totalSetoran, String dominantCategory,
                         String dominantColor, String peakLabel, Map<String, Integer> categoryTotals) {
            this.chart = chart;
            this.totalSetoran = totalSetoran;
            this.dominantCategory = dominantCategory;
            this.dominantColor = dominantColor;
            this.peakLabel = peakLabel;
            this.categoryTotals = categoryTotals;
        }
    }
}
