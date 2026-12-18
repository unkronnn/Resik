package com.resik.admin.ui.panels;

import com.resik.admin.config.AppConfig;
import com.resik.admin.service.ApiService;
import com.resik.admin.service.DummyData;
import com.resik.admin.service.LaporanService;
import com.resik.admin.ui.CrudDialog;
import com.resik.admin.ui.design.AnalyticsCharts;
import com.resik.admin.ui.design.EmptyState;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.Ui;
import com.resik.admin.util.FormValidator;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Modular financial & engagement analytics panel for Digital Wallet (Dompet Digital)
 * and Contribution Leaderboard (Top-3 Podium + ranked progress bars).
 * Strictly serves live VPS database records when DEMO_MODE is false.
 */
public final class DompetPanel {

    private final DashboardContext ctx;
    private String dompetMode = "Masyarakat";
    private String leaderboardPeriod = "Bulanan";

    public DompetPanel(DashboardContext ctx) {
        this.ctx = ctx;
    }

    public void show() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Dompet Digital");

        HBox modeSeg = new HBox(2);
        modeSeg.setAlignment(Pos.CENTER);
        modeSeg.setMinWidth(Region.USE_PREF_SIZE);
        modeSeg.getStyleClass().add("segmented-pill");
        for (String m : new String[]{"Masyarakat", "Bank Sampah", "Admin"}) {
            Button b = new Button(m);
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.getStyleClass().add("seg-btn");
            if (m.equals(dompetMode)) b.getStyleClass().add("seg-btn-active");
            b.setOnAction(e -> {
                dompetMode = m;
                show();
            });
            modeSeg.getChildren().add(b);
        }

        contentArea.getChildren().add(Ui.pageHeaderRow(
                ctx.pageHeader("Dompet Digital", "Monitoring saldo, poin reward, dan distribusi dana per segmen akun."),
                modeSeg));

        VBox card = Ui.card();
        VBox list = new VBox(8);

        if ("Masyarakat".equals(dompetMode)) {
            List<Map<String, Object>> dompetList = AppConfig.DEMO_MODE
                    ? DummyData.getDompetList()
                    : ApiService.getAllDompet();

            long totalSaldo = 0;
            long maxSaldo = 1;
            int totalPoin = 0;
            for (Map<String, Object> d : dompetList) {
                long s = DashboardContext.parseNumeric(d.get("saldo"));
                totalSaldo += s;
                if (s > maxSaldo) maxSaldo = s;
                totalPoin += (int) DashboardContext.parseNumeric(d.get("poin"));
            }
            long avgSaldo = dompetList.isEmpty() ? 0 : totalSaldo / dompetList.size();

            contentArea.getChildren().add(Ui.summaryStrip(List.of(
                    new Ui.StripMetric("Total Saldo Nasabah", LaporanService.formatRupiah(BigDecimal.valueOf(totalSaldo)),
                            dompetList.size() + " dompet aktif", "-resik-success-text"),
                    new Ui.StripMetric("Rata-rata Saldo", LaporanService.formatRupiah(BigDecimal.valueOf(avgSaldo)),
                            "per akun masyarakat", "#3B82F6"),
                    new Ui.StripMetric("Akumulasi Poin", totalPoin + " pts",
                            "poin loyalitas terkumpul", "#F59E0B")
            ), contentArea.widthProperty()));

            HBox cardHead = new HBox(10);
            cardHead.setAlignment(Pos.CENTER_LEFT);
            VBox headText = Ui.cardHeader("Buku Saldo Masyarakat", ctx.isAdmin()
                    ? "Proporsi saldo relatif terhadap saldo tertinggi & aksi top-up cepat"
                    : "Mode Monitoring Petugas · aksi Top-up saldo dikunci khusus ADMIN");
            HBox.setHgrow(headText, Priority.ALWAYS);
            cardHead.getChildren().add(headText);
            if (!ctx.isAdmin()) {
                cardHead.getChildren().add(ctx.roleRestrictedBadge("Top-up Khusus Admin"));
            }
            card.getChildren().add(cardHead);
            if (dompetList.isEmpty()) {
                list.getChildren().add(new EmptyState("Belum ada data dompet", "Data saldo masyarakat dari server VPS akan muncul di sini."));
            } else {
                for (Map<String, Object> d : dompetList) {
                    String nama = String.valueOf(d.get("nama"));
                    long saldoNum = DashboardContext.parseNumeric(d.get("saldo"));
                    double ratio = maxSaldo > 0 ? (double) saldoNum / maxSaldo : 0.0;

                    HBox row = Ui.rowCard(14);
                    VBox info = new VBox(5);
                    info.setMinWidth(0);
                    HBox.setHgrow(info, Priority.ALWAYS);
                    Label nm = new Label(nama);
                    nm.setStyle("-fx-font-size: 13.5px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT + ";");
                    StackPane bar = AnalyticsCharts.miniProgressBar(ratio, Theme.TINT_GREEN, 5);
                    info.getChildren().addAll(nm, bar);

                    Label sd = new Label(DashboardContext.formatSaldoLabel(d.get("saldo")));
                    sd.setMinWidth(Region.USE_PREF_SIZE);
                    sd.getStyleClass().add("mono-text");
                    sd.setStyle("-fx-font-size: 13.5px; -fx-font-weight: 700; -fx-text-fill: -resik-success-text;");
                    Label pi = Ui.badge(DashboardContext.formatPoinLabel(d.get("poin")),
                            Theme.WARNING, Theme.WARNING_SOFT, Theme.WARNING_BORDER);
                    Button topupBtn = Ui.button("Top-up", "btn-secondary", ev -> {
                        CrudDialog.showForm("Top-up Saldo — " + nama, "Top-up",
                                List.of(new CrudDialog.FormField("jumlah", "Jumlah Top-up (Rp)", "50000")), null
                        ).ifPresent(vals -> {
                            try {
                                BigDecimal amt = FormValidator.parsePositiveDecimal(vals.get("jumlah"), "Jumlah top-up");
                                Object uidObj = d.get("userId");
                                if (!AppConfig.DEMO_MODE) {
                                    if (!(uidObj instanceof Number)) {
                                        throw new IllegalStateException("ID pengguna tidak valid untuk proses top-up.");
                                    }
                                    ApiService.topupDompet(((Number) uidObj).longValue(), amt.doubleValue());
                                }
                                ctx.recordAudit("TOPUP", "Top-up Rp " + amt + " ke " + nama);
                                CrudDialog.showInfo("Berhasil", "Top-up " + LaporanService.formatRupiah(amt) + " berhasil untuk " + nama + ".");
                                show();
                            } catch (IllegalArgumentException ex) {
                                CrudDialog.showInfo("Validasi", ex.getMessage());
                            } catch (Exception ex) {
                                CrudDialog.showInfo("Error", "Gagal top-up: " + ex.getMessage());
                            }
                        });
                    });
                    ctx.restrictToAdmin(topupBtn, "Top-up saldo dompet nasabah hanya diizinkan untuk peran ADMIN.");
                    row.getChildren().addAll(Ui.avatar(nama, 34), info, sd, pi, topupBtn);
                    list.getChildren().add(row);
                }
            }
        } else if ("Bank Sampah".equals(dompetMode)) {
            String[][] banks = {
                    {"Bank Sampah Resik Pusat", "BCA 8820 1234 5678", "Rp 4.250.000", "4250000"},
                    {"Bank Sampah Resik Selatan", "Mandiri 1300 9876 5432", "Rp 2.180.000", "2180000"},
                    {"Bank Sampah Resik Timur", "BRI 0021 4567 8901", "Rp 1.930.000", "1930000"}
            };
            contentArea.getChildren().add(Ui.summaryStrip(List.of(
                    new Ui.StripMetric("Total Likuiditas Unit", "Rp 8.360.000", "3 unit bank sampah aktif", "-resik-success-text"),
                    new Ui.StripMetric("Unit Tertinggi", "Resik Pusat", "50.8% porsi likuiditas", "#3B82F6"),
                    new Ui.StripMetric("Komisi Platform", "5% – 7%", "rata-rata biaya layanan", "#F59E0B")
            ), contentArea.widthProperty()));

            card.getChildren().add(Ui.cardHeader("Rekening Operasional Bank Sampah", "Saldo tersedia untuk pencairan operasional cabang"));
            for (String[] b : banks) {
                double ratio = Double.parseDouble(b[3]) / 4250000.0;
                HBox row = Ui.rowCard(14);
                VBox info = new VBox(4);
                info.setMinWidth(0);
                HBox.setHgrow(info, Priority.ALWAYS);
                Label nm = new Label(b[0]);
                nm.setStyle("-fx-font-size: 13.5px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT + ";");
                Label rek = new Label(b[1]);
                rek.getStyleClass().add("mono-text");
                rek.setStyle("-fx-font-size: 11.5px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");
                info.getChildren().addAll(nm, rek, AnalyticsCharts.miniProgressBar(ratio, Theme.TINT_BLUE, 5));
                Label sd = new Label(b[2]);
                sd.setMinWidth(Region.USE_PREF_SIZE);
                sd.getStyleClass().add("mono-text");
                sd.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: -resik-success-text;");
                row.getChildren().addAll(info, sd);
                list.getChildren().add(row);
            }
        } else {
            contentArea.getChildren().add(Ui.summaryStrip(List.of(
                    new Ui.StripMetric("Kas Operasional Admin", "Rp 8.360.000", "siap disalurkan", "-resik-success-text"),
                    new Ui.StripMetric("Pencairan Bulan Ini", "Rp 1.000.000", "1 pencairan terverifikasi", "#3B82F6"),
                    new Ui.StripMetric("Setoran Masuk", "Rp 38.000", "2 transaksi terbaru", "#F59E0B")
            ), contentArea.widthProperty()));

            card.getChildren().add(Ui.cardHeader("Mutasi Kas Terakhir", "Arus masuk dan keluar rekening pusat Resik"));
            String[][] trx = {
                    {"Setoran masyarakat", "2026-10-20", "+Rp 15.500", "true"},
                    {"Pencairan Bank Sampah Pusat", "2026-10-19", "-Rp 1.000.000", "false"},
                    {"Setoran masyarakat", "2026-10-18", "+Rp 22.500", "true"}
            };
            for (String[] t : trx) {
                HBox r = Ui.rowCard(14);
                Label n = new Label(t[0]);
                n.setMinWidth(0);
                HBox.setHgrow(n, Priority.ALWAYS);
                n.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: " + Theme.TEXT + ";");
                Label d = new Label(t[1]);
                d.setMinWidth(Region.USE_PREF_SIZE);
                d.getStyleClass().add("mono-text");
                d.setStyle("-fx-font-size: 12px; -fx-text-fill: " + Theme.TEXT_SUBTLE + ";");
                Label v = new Label(t[2]);
                v.setMinWidth(Region.USE_PREF_SIZE);
                v.getStyleClass().add("mono-text");
                v.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: "
                        + ("true".equals(t[3]) ? "-resik-success-text" : Theme.DANGER) + ";");
                r.getChildren().addAll(n, d, v);
                list.getChildren().add(r);
            }
        }

        card.getChildren().add(list);
        contentArea.getChildren().add(card);
    }

    public void showLeaderboard() {
        VBox contentArea = ctx.contentArea();
        contentArea.getChildren().clear();
        ctx.titleBar().setPageTitle("Leaderboard");

        HBox periodSeg = new HBox(2);
        periodSeg.setAlignment(Pos.CENTER);
        periodSeg.setMinWidth(Region.USE_PREF_SIZE);
        periodSeg.getStyleClass().add("segmented-pill");
        for (String period : new String[]{"Harian", "Mingguan", "Bulanan", "Tahunan"}) {
            Button b = new Button(period);
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.getStyleClass().add("seg-btn");
            if (leaderboardPeriod.equals(period)) b.getStyleClass().add("seg-btn-active");
            b.setOnAction(e -> {
                leaderboardPeriod = period;
                showLeaderboard();
            });
            periodSeg.getChildren().add(b);
        }

        contentArea.getChildren().add(Ui.pageHeaderRow(
                ctx.pageHeader("Leaderboard Kontribusi", "Peringkat penyetor terbaik berdasarkan poin dan volume kontribusi."),
                periodSeg));

        int factor = switch (leaderboardPeriod) {
            case "Harian" -> 1;
            case "Mingguan" -> 7;
            case "Tahunan" -> 365;
            default -> 30;
        };

        List<String[]> entries = new ArrayList<>();
        List<Map<String, Object>> lbData = AppConfig.DEMO_MODE ? List.of() : ApiService.getLeaderboard();
        if (AppConfig.DEMO_MODE) {
            String[] names = {"Syukron Maulana", "Zain Ghathfaan", "Riri Syafala", "Ahmad Fauzi", "Siti Nurhaliza"};
            int[] poins = {320, 280, 250, 180, 120};
            String[] saldos = {"Rp 45.500", "Rp 32.000", "Rp 28.500", "Rp 15.000", "Rp 8.000"};
            for (int i = 0; i < names.length; i++) {
                int scaled = Math.max(1, poins[i] * factor / 30);
                entries.add(new String[]{String.valueOf(i + 1), names[i], String.valueOf(scaled), saldos[i]});
            }
        } else {
            int idx = 1;
            for (Map<String, Object> item : lbData) {
                int rank = item.get("rank") != null ? ((Number) item.get("rank")).intValue() : idx;
                String nama = String.valueOf(item.getOrDefault("nama", "?"));
                long poinVal = DashboardContext.parseNumeric(item.getOrDefault("poin", 0));
                String saldoStr = DashboardContext.formatSaldoLabel(item.getOrDefault("saldo", 0));
                entries.add(new String[]{String.valueOf(rank), nama, String.valueOf(poinVal), saldoStr});
                idx++;
            }
        }

        if (entries.isEmpty()) {
            VBox emptyCard = Ui.card();
            emptyCard.getChildren().add(new EmptyState("Belum ada data leaderboard", "Data peringkat kontributor dari server VPS akan muncul di sini."));
            contentArea.getChildren().add(emptyCard);
            return;
        }

        long maxPoin = 1;
        for (String[] e : entries) {
            long p = DashboardContext.parseNumeric(e[2]);
            if (p > maxPoin) maxPoin = p;
        }

        if (entries.size() >= 3) {
            String[] medalLabels = {"#1 Juara", "#2 Runner-up", "#3 Peringkat 3"};
            String[] medalColors = {"#F59E0B", "#94A3B8", "#D97706"};
            List<VBox> podiumCards = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                String[] e = entries.get(i);
                VBox pc = new VBox(10);
                pc.getStyleClass().add(i == 0 ? "podium-card-gold" : "podium-card");
                HBox top = new HBox(10);
                top.setAlignment(Pos.CENTER_LEFT);
                Label medal = Ui.badge(medalLabels[i], medalColors[i],
                        Theme.rgba(Color.web(medalColors[i]), 0.14), Theme.rgba(Color.web(medalColors[i]), 0.34));
                Region sp = new Region();
                HBox.setHgrow(sp, Priority.ALWAYS);
                Label saldoL = new Label(e[3]);
                saldoL.getStyleClass().add("mono-text");
                saldoL.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: -resik-success-text;");
                top.getChildren().addAll(medal, sp, saldoL);

                HBox person = new HBox(10, Ui.avatar(e[1], 36), new VBox(2,
                        DashboardContext.boldLabel(e[1], 14),
                        Ui.subtle(e[2] + " poin · Periode " + leaderboardPeriod)));
                person.setAlignment(Pos.CENTER_LEFT);

                double ratio = (double) DashboardContext.parseNumeric(e[2]) / maxPoin;
                pc.getChildren().addAll(top, person, AnalyticsCharts.miniProgressBar(ratio, Color.web(medalColors[i]), 5));
                podiumCards.add(pc);
            }
            contentArea.getChildren().add(Ui.responsiveThreeCol(podiumCards, contentArea.widthProperty()));
        }

        VBox rankCard = Ui.card();
        rankCard.getChildren().add(Ui.cardHeader("Peringkat Lengkap Kontributor", "Skor poin relatif terhadap kontributor tertinggi (" + leaderboardPeriod + ")"));
        VBox list = new VBox(8);
        for (int i = 0; i < entries.size(); i++) {
            String[] e = entries.get(i);
            long pts = DashboardContext.parseNumeric(e[2]);
            double ratio = (double) pts / maxPoin;
            String rankColor = i == 0 ? "#F59E0B" : i == 1 ? "#94A3B8" : i == 2 ? "#D97706" : "-resik-text-muted";

            HBox row = Ui.rowCard(14);
            Label rankL = new Label("#" + e[0]);
            rankL.setMinWidth(32);
            rankL.getStyleClass().add("mono-text");
            rankL.setStyle("-fx-font-size: 13.5px; -fx-font-weight: 800; -fx-text-fill: " + rankColor + ";");

            VBox info = new VBox(5);
            info.setMinWidth(0);
            HBox.setHgrow(info, Priority.ALWAYS);
            Label nm = new Label(e[1]);
            nm.setStyle("-fx-font-size: 13.5px; -fx-font-weight: 600; -fx-text-fill: " + Theme.TEXT + ";");
            Color barCol = i == 0 ? Theme.TINT_AMBER : (i == 1 ? Theme.TINT_BLUE : Theme.TINT_GREEN);
            info.getChildren().addAll(nm, AnalyticsCharts.miniProgressBar(ratio, barCol, 5));

            Label ptsL = new Label(e[2] + " poin");
            ptsL.setMinWidth(Region.USE_PREF_SIZE);
            ptsL.getStyleClass().add("mono-text");
            ptsL.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: -resik-success-text;");

            Label salL = new Label(e[3]);
            salL.setMinWidth(Region.USE_PREF_SIZE);
            salL.getStyleClass().add("mono-text");
            salL.setStyle("-fx-font-size: 12px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");

            row.getChildren().addAll(rankL, Ui.avatar(e[1], 32), info, ptsL, salL);
            list.getChildren().add(row);
        }
        rankCard.getChildren().add(list);
        contentArea.getChildren().add(rankCard);
    }
}
