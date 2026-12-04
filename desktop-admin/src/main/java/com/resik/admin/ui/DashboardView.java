package com.resik.admin.ui;

import com.resik.admin.config.AppConfig;
import com.resik.admin.dao.TransaksiDAO;
import com.resik.admin.model.Penjemputan;
import com.resik.admin.model.Sampah;
import com.resik.admin.service.ApiClient;
import com.resik.admin.service.ApiService;
import com.resik.admin.service.DummyData;
import com.resik.admin.service.LaporanService;
import com.resik.admin.ui.design.AnalyticsCharts;
import com.resik.admin.ui.design.AppTitleBar;
import com.resik.admin.ui.design.EmptyState;
import com.resik.admin.ui.design.GlassCanvas;
import com.resik.admin.ui.design.Icon;
import com.resik.admin.ui.design.PageHeader;
import com.resik.admin.ui.design.Sidebar;
import com.resik.admin.ui.design.StatCard;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.Ui;
import com.resik.admin.ui.design.WindowChrome;
import javafx.geometry.Rectangle2D;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.stage.Screen;
import javafx.stage.StageStyle;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/** Desktop admin dashboard with unified frameless titlebar and responsive collapsible sidebar. */
public class DashboardView {

    private final VBox view;
    private final ScrollPane contentScroll;
    private final VBox contentArea;
    private final Sidebar sidebar;
    private final AppTitleBar titleBar;
    private final ObservableList<Penjemputan> penjemputanData = FXCollections.observableArrayList();
    private String leaderboardPeriod = "Bulanan";
    private String penjemputanFilter = "Semua";
    private String sampahFilter = "Semua";
    private String eduFilter = "Semua";
    private String dompetMode = "Masyarakat";
    private String laporanBank = "Semua Bank Sampah";
    private LocalDate laporanTglMulai = LocalDate.now().minusDays(30);
    private LocalDate laporanTglAkhir = LocalDate.now();
    private boolean laporanFilterAktif = false;
    private final TransaksiDAO transaksiDAO = new TransaksiDAO();
    private final LaporanService laporanService = new LaporanService();
    private int unreadChat = 0;
    private int totalUserCount = 0;
    private Label chatUnreadLabel;
    private StackPane chatBubbleWrap;
    private String chartRange = "Mingguan";
    private final ObservableList<EdukasiArticle> articles = FXCollections.observableArrayList();
    private Stage chatPopupStage;
    private volatile boolean isUpdatingClientList = false;
    private final ObservableList<String[]> verifBankRows = FXCollections.observableArrayList(
            new String[]{"1", "Bank Sampah Resik Pusat", "3201234567890001", "Ada", "BCA 8820 1234 5678", "MENUNGGU"},
            new String[]{"2", "Bank Sampah Resik Selatan", "3201234567890002", "Ada", "Mandiri 1300 9876 5432", "MENUNGGU"},
            new String[]{"3", "Bank Sampah Resik Timur", "3201234567890003", "Belum", "BRI 0021 4567 8901", "DITOLAK"}
    );
    private final ObservableList<String[]> bankManageRows = FXCollections.observableArrayList(
            new String[]{"Bank Sampah Resik Pusat", "4.8", "20", "5%", "AKTIF"},
            new String[]{"Bank Sampah Resik Selatan", "4.5", "15", "5%", "AKTIF"},
            new String[]{"Bank Sampah Resik Timur", "3.9", "10", "7%", "NONAKTIF"}
    );
    private final ObservableList<String[]> auditLogRows = FXCollections.observableArrayList(
            new String[]{"20 Okt 2026 09:12", "Administrator", "APPROVE", "Approve Bank Sampah Resik Pusat"},
            new String[]{"20 Okt 2026 08:47", "Administrator", "UPDATE", "Ubah harga ORGANIK menjadi Rp 1.000"},
            new String[]{"19 Okt 2026 16:03", "Administrator", "LOGIN", "Login berhasil dari 192.168.1.10"},
            new String[]{"19 Okt 2026 15:21", "Administrator", "REJECT", "Tolak Bank Sampah Resik Timur"}
    );

    private void recordAudit(String aksi, String detail) {
        String admin = AppConfig.userName != null ? AppConfig.userName : "Administrator";
        auditLogRows.add(0, new String[]{LocalDate.now().toString(), admin, aksi, detail});
    }

    public DashboardView() {
        this(null);
    }

    public DashboardView(Stage stage) {
        view = new VBox(0);
        view.getStyleClass().add("app-window");
        Theme.bindRoot(view);

        titleBar = createTitleBar(stage);

        StackPane workspaceStack = new StackPane();
        VBox.setVgrow(workspaceStack, Priority.ALWAYS);
        workspaceStack.getChildren().add(new GlassCanvas());

        BorderPane shell = new BorderPane();
        shell.setStyle("-fx-background-color: transparent;");

        sidebar = createSidebar();
        shell.setLeft(sidebar);

        contentArea = new VBox(16);
        contentArea.setPadding(new Insets(22, 28, 28, 28));
        contentArea.setMinWidth(0);
        contentArea.setMaxWidth(Double.MAX_VALUE);

        contentScroll = Ui.scroll(contentArea);
        contentScroll.setFitToWidth(true);
        shell.setCenter(contentScroll);

        workspaceStack.getChildren().add(shell);
        view.getChildren().addAll(titleBar, workspaceStack);

        // Responsive window adaptation: auto-collapse rail < 1040px & tighten padding < 1080px
        view.widthProperty().addListener((obs, oldW, newW) -> {
            double w = newW.doubleValue();
            if (!sidebar.isUserCollapsedPreference()) {
                sidebar.setCollapsed(w < 1040);
            }
            titleBar.setCompact(w < 880);
            contentArea.setPadding(w < 1080
                    ? new Insets(16, 18, 22, 18)
                    : new Insets(22, 28, 28, 28));
        });

        String initStatus = AppConfig.DEMO_MODE ? "Mode Demo" : "Online · VPS";
        sidebar.setStatus(initStatus, true);
        syncSidebarBadges();
        showDashboard();
        loadInitialDataAsync();
        startGlobalChatSync();
    }

    private void syncSidebarBadges() {
        int totalPickups = penjemputanData.size();
        int users = totalUserCount > 0 ? totalUserCount : DummyData.getStats().getOrDefault("TOTAL_USER", 0);
        int pendingVerif = 0;
        for (String[] row : verifBankRows) {
            if (row.length > 5 && "MENUNGGU".equalsIgnoreCase(row[5])) pendingVerif++;
        }
        sidebar.setTelemetryCounts(totalPickups, users);
        sidebar.setBadge("penjemputan", totalPickups > 0 ? String.valueOf(totalPickups) : null, false);
        sidebar.setBadge("chat", unreadChat > 0 ? String.valueOf(unreadChat) : null, unreadChat > 0);
        sidebar.setBadge("verifikasi", pendingVerif > 0 ? String.valueOf(pendingVerif) : null, false);
    }

    private void loadInitialDataAsync() {
        Thread t = new Thread(() -> {
            List<Penjemputan> list;
            boolean online = true;
            if (AppConfig.DEMO_MODE) {
                list = DummyData.getPenjemputanList();
            } else {
                list = ApiService.getPenjemputan();
                if (list.isEmpty()) {
                    // Check if user list is reachable before falling back
                    List<Map<String, Object>> users = ApiService.getUsers();
                    if (users.isEmpty()) {
                        online = false;
                        list = DummyData.getPenjemputanList();
                    } else {
                        totalUserCount = users.size();
                    }
                }
                if (totalUserCount == 0) {
                    List<Map<String, Object>> users = ApiService.getUsers();
                    totalUserCount = users.isEmpty() ? DummyData.getStats().getOrDefault("TOTAL_USER", 0) : users.size();
                }
            }
            final List<Penjemputan> finalList = list;
            final boolean isOnline = online;
            javafx.application.Platform.runLater(() -> {
                penjemputanData.setAll(finalList);
                if (AppConfig.DEMO_MODE) {
                    sidebar.setStatus("Mode Demo", true);
                } else {
                    String st = isOnline ? "Online · VPS" : "Offline · Fallback";
                    sidebar.setStatus(st, isOnline);
                }
                syncSidebarBadges();
                if ("dashboard".equals(sidebar.activeId())) {
                    showDashboard();
                }
            });
        }, "desktop-init-load");
        t.setDaemon(true);
        t.start();
    }

    private void startGlobalChatSync() {
        if (AppConfig.DEMO_MODE) return;
        Label dummyDot = new Label();
        Label dummyStatus = new Label();
        connectChatWebSocket(dummyDot, dummyStatus);
    }

    /* ---------------- shell ---------------- */

    private Sidebar createSidebar() {
        String role = AppConfig.userRole == null ? "ADMIN" : AppConfig.userRole.toUpperCase();
        boolean isBankRole = "BANK_SAMPAH".equals(role) || "PETUGAS".equals(role);
        Sidebar sb = new Sidebar();
        sb.addSection("Ringkasan");
        sb.addItem("dashboard", "Dashboard", Icon.DASHBOARD, this::showDashboard);

        sb.addSection("Operasional");
        if (isBankRole) {
            sb.addItem("penjemputan", "Penjemputan", Icon.PICKUP, this::showPenjemputan);
            sb.addItem("jadwal", "Jadwal Penjemputan", Icon.RIWAYAT, this::showJadwal);
            sb.addItem("timbangan", "Input Timbangan", Icon.TIMBANG, this::showTimbangan);
            sb.addItem("stok", "Stok Sampah", Icon.SAMPAH, this::showStokSampah);
        } else {
            sb.addItem("penjemputan", "Penjemputan", Icon.PICKUP, this::showPenjemputan);
            sb.addItem("jadwal", "Jadwal Penjemputan", Icon.RIWAYAT, this::showJadwal);
            sb.addItem("verifikasi", "Verifikasi & Approval", Icon.USERS, this::showVerifikasi);
            sb.addItem("bankmanage", "Bank Sampah", Icon.LOKASI, this::showManajemenBank);
        }

        sb.addSection("Data");
        sb.addItem("sampah", "Data Sampah", Icon.SAMPAH, this::showSampah);
        sb.addItem("edukasi", "Edukasi Sampah", Icon.EDUKASI, this::showEdukasi);
        sb.addItem("lokasi", "Lokasi Bank Sampah", Icon.LOKASI, this::showLokasi);

        sb.addSection("Komunikasi");
        sb.addItem("chat", "Chat Client", Icon.CHAT, this::showChat);

        sb.addSection("Keuangan");
        sb.addItem("dompet", "Dompet Digital", Icon.WALLET, this::showDompet);
        sb.addItem("leaderboard", "Leaderboard", Icon.LEADERBOARD, this::showLeaderboard);
        if (!isBankRole) {
            sb.addItem("laporan", "Laporan Harian", Icon.LAPORAN, this::showLaporanHarian);
        } else {
            sb.addItem("laporanbank", "Laporan Bank", Icon.LAPORAN, this::showLaporanBank);
        }
        sb.addItem("riwayat", "Riwayat Setoran", Icon.RIWAYAT, this::showRiwayatSetoran);

        sb.addSection("Sistem");
        if (!isBankRole) {
            sb.addItem("users", "Manajemen User", Icon.USERS, this::showUsers);
            sb.addItem("audit", "Audit Log", Icon.RIWAYAT, this::showAuditLog);
        }
        sb.addItem("profil", "Profil", Icon.PROFIL, this::showProfil);

        sb.setProfile(AppConfig.userName, AppConfig.userRole, AppConfig.userId);
        sb.setOnProfileClick(() -> { sb.select("profil"); showProfil(); });
        sb.setOnLogoutClick(this::logout);
        sb.select("dashboard");
        return sb;
    }

    private AppTitleBar createTitleBar(Stage stage) {
        AppTitleBar bar = new AppTitleBar();
        String role = AppConfig.userRole == null ? "ADMIN" : AppConfig.userRole.toUpperCase();
        String roleLabel = ("BANK_SAMPAH".equals(role) || "PETUGAS".equals(role)) ? "Bank Sampah" : "Admin";
        bar.setWorkspaceContext(roleLabel);
        bar.addRightAction(titlebarChatPill());

        if (stage != null) {
            bar.bindStage(stage);
        } else {
            view.sceneProperty().addListener((obs, oldScene, newScene) -> {
                if (newScene != null) {
                    newScene.windowProperty().addListener((wObs, oldW, newW) -> {
                        if (newW instanceof Stage s) bar.bindStage(s);
                    });
                    if (newScene.getWindow() instanceof Stage s) bar.bindStage(s);
                }
            });
        }
        return bar;
    }

    private javafx.scene.Node titlebarChatPill() {
        HBox pill = new HBox(6);
        pill.setAlignment(Pos.CENTER);
        pill.setMinHeight(26);
        pill.setPrefHeight(26);
        pill.setMaxHeight(26);
        pill.getStyleClass().add("titlebar-chat-pill");
        pill.setOnMouseClicked(e -> showChatPopup());

        Label text = new Label("Pesan");
        text.getStyleClass().add("titlebar-chat-label");

        Circle dot = new Circle(7.5, Color.web("#006FEE"));
        chatUnreadLabel = new Label(String.valueOf(unreadChat));
        chatUnreadLabel.setStyle("-fx-text-fill: white; -fx-font-size: 9px; -fx-font-weight: 800;");
        StackPane badge = new StackPane(dot, chatUnreadLabel);

        pill.getChildren().addAll(Icon.CHAT.node(12.5, Color.web("#A1A1AA")), text, badge);
        chatBubbleWrap = new StackPane(pill);
        chatBubbleWrap.setMaxHeight(26);
        javafx.scene.control.Tooltip.install(chatBubbleWrap, new javafx.scene.control.Tooltip("Buka jendela Chat Client"));
        return chatBubbleWrap;
    }

    private void pulseChatBubble() {
        if (chatBubbleWrap == null) return;
        javafx.animation.ScaleTransition st = new javafx.animation.ScaleTransition(javafx.util.Duration.millis(180), chatBubbleWrap);
        st.setFromX(1.0);
        st.setFromY(1.0);
        st.setToX(1.10);
        st.setToY(1.10);
        st.setAutoReverse(true);
        st.setCycleCount(2);
        st.play();
    }

    private void logout() {
        if (chatTimeline != null) {
            chatTimeline.stop();
            chatTimeline = null;
        }
        if (chatWsClient != null) {
            chatWsClient.disconnect();
            chatWsClient = null;
        }
        if (chatPopupStage != null) {
            chatPopupStage.close();
            chatPopupStage = null;
        }
        popupClientList = null;
        popupChatList = null;
        popupMsgField = null;
        currentChatUserId = null;

        AppConfig.authToken = null;
        AppConfig.userId = null;
        AppConfig.userRole = null;
        AppConfig.userName = null;
        AppConfig.userEmail = null;

        Stage stage = (Stage) view.getScene().getWindow();
        LoginView loginView = new LoginView(stage);
        Rectangle2D vb = Screen.getPrimary().getVisualBounds();
        double w = Math.min(1080, Math.max(820, vb.getWidth() - 100));
        double h = Math.min(680, Math.max(580, vb.getHeight() - 100));

        Scene scene = new Scene(loginView.getView(), w, h,
                Color.web(Theme.isDarkMode() ? Theme.CANVAS_TOP : Theme.CANVAS_LIGHT));
        Theme.darkModeProperty().addListener((obs, o, dark) ->
                scene.setFill(Color.web(dark ? Theme.CANVAS_TOP : Theme.CANVAS_LIGHT)));
        var css = getClass().getResource("/style.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());

        WindowChrome chrome = WindowChrome.of(stage);
        chrome.setMinSize(680, 520);
        chrome.attachScene(scene, loginView.getView());
        stage.setScene(scene);
        stage.setTitle("Resik — Bank Sampah Digital");
        chrome.centerWithSize(w, h);
    }

    private PageHeader pageHeader(String title, String description) {
        return new PageHeader(title, description);
    }

    private <T> TableView<T> styledTable() {
        return Ui.table();
    }

    private static String todayLabel() {
        LocalDate today = LocalDate.now();
        String day = today.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("id"));
        String month = today.getMonth().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("id"));
        return day + ", " + today.getDayOfMonth() + " " + month + " " + today.getYear();
    }

    /* ---------------- DASHBOARD ---------------- */

    private void showDashboard() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Dashboard");

        PageHeader header = new PageHeader("Dashboard", "Ringkasan operasional bank sampah secara real-time", todayLabel());
        contentArea.getChildren().add(Ui.pageHeaderRow(
                header,
                Ui.button("Muat Ulang", "btn-secondary", e -> loadInitialDataAsync()),
                Ui.button("Laporan", "btn-secondary", e -> { sidebar.select("laporan"); showLaporanHarian(); }),
                Ui.button("+ Penjemputan", "btn-primary", e -> { sidebar.select("penjemputan"); showPenjemputan(); })
        ));

        int countMenunggu = 0, countDijadwalkan = 0, countSelesai = 0, countDiproses = 0;
        for (Penjemputan p : penjemputanData) {
            String st = p.getStatus() == null ? "" : p.getStatus().toUpperCase();
            if ("MENUNGGU".equals(st)) countMenunggu++;
            else if ("DIJADWALKAN".equals(st)) countDijadwalkan++;
            else if ("DIPROSES".equals(st)) countDiproses++;
            else if ("SELESAI".equals(st)) countSelesai++;
        }
        int totalPickups = penjemputanData.size();
        int completionPct = totalPickups > 0 ? (int) Math.round(countSelesai * 100.0 / totalPickups) : 0;
        int userDisplayCount = totalUserCount > 0 ? totalUserCount : DummyData.getStats().getOrDefault("TOTAL_USER", 0);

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
        totalUser.setHint("akun aktif VPS");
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
                showDashboard();
            });
            rangePill.getChildren().add(rangeBtn);
        }
        chartHead.getChildren().addAll(chartTitleBox, rangePill);
        chartBox.getChildren().add(chartHead);

        TrendChartBundle trend = buildCategoryTrendChart();

        // Compact inline analytics summary strip above spline chart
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

        // Interactive legend toggle chips with live per-category totals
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
        Button seeAllBtn = Ui.button("Semua", "btn-secondary", e -> { sidebar.select("penjemputan"); showPenjemputan(); });
        seeAllBtn.setStyle("-fx-padding: 5 13; -fx-font-size: 11.5px;");
        recentHead.getChildren().addAll(recentTitle, seeAllBtn);
        recentBox.getChildren().add(recentHead);

        VBox feedWell = new VBox(4);
        feedWell.setPadding(new Insets(10));
        feedWell.getStyleClass().add("feed-well");
        VBox.setVgrow(feedWell, Priority.ALWAYS);

        int limit = Math.min(penjemputanData.size(), 6);
        for (int i = 0; i < limit; i++) {
            Penjemputan p = penjemputanData.get(i);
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
            row.setOnMouseClicked(e -> showPenjemputanDetail(p));
            feedWell.getChildren().add(row);
        }
        if (feedWell.getChildren().isEmpty()) {
            feedWell.getChildren().add(new EmptyState("Belum ada aktivitas", "Permintaan penjemputan terbaru akan muncul di sini."));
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
        Button manageUnitsBtn = Ui.button("Kelola Unit", "btn-secondary", e -> { sidebar.select("bankmanage"); showManajemenBank(); });
        manageUnitsBtn.setStyle("-fx-padding: 5 13; -fx-font-size: 11.5px;");
        unitsHead.getChildren().addAll(unitsTitle, manageUnitsBtn);
        unitsCard.getChildren().add(unitsHead);

        List<VBox> unitCards = new ArrayList<>();
        for (String[] row : bankManageRows) {
            VBox unit = new VBox(12);
            unit.setPadding(new Insets(14, 16, 14, 16));
            unit.getStyleClass().add("row-card");
            unit.setStyle("-fx-cursor: hand;");
            unit.setOnMouseClicked(e -> { sidebar.select("bankmanage"); showManajemenBank(); });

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
            VBox capCol = new VBox(2, Ui.subtle("Kapasitas / Hari"), boldMono(row[2] + " pickup"));
            VBox ratCol = new VBox(2, Ui.subtle("Rating"), boldMono("★ " + row[1]));
            VBox comCol = new VBox(2, Ui.subtle("Komisi"), boldMono(row[3]));
            HBox.setHgrow(capCol, Priority.ALWAYS);
            HBox.setHgrow(ratCol, Priority.ALWAYS);
            metaRow.getChildren().addAll(capCol, ratCol, comCol);

            unit.getChildren().addAll(top, metaRow);
            unitCards.add(unit);
        }
        unitsCard.getChildren().add(Ui.responsiveThreeCol(unitCards, contentArea.widthProperty()));
        contentArea.getChildren().add(unitsCard);
    }

    private static Label boldMono(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("mono-text");
        l.setStyle("-fx-font-size: 12.5px; -fx-font-weight: 700; -fx-text-fill: -resik-text;");
        return l;
    }

    /* ---------------- PENJEMPUTAN ---------------- */

    private void showPenjemputan() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Penjemputan");

        TableView<Penjemputan> table = styledTable();

        TextField searchField = Ui.searchField("Cari alamat, status, atau catatan...");

        Runnable applyFilter = () -> {
            String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
            ObservableList<Penjemputan> filtered = FXCollections.observableArrayList();
            for (Penjemputan p : penjemputanData) {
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
                String kat = vals.getOrDefault("kategori", "ORGANIK").trim().toUpperCase();
                String alamatVal = vals.getOrDefault("alamat", "").trim();
                if (alamatVal.isEmpty()) {
                    CrudDialog.showInfo("Validasi", "Alamat penjemputan wajib diisi.");
                    return;
                }
                LocalDate tgl;
                try { tgl = LocalDate.parse(vals.get("tanggal").trim()); } catch (Exception ex) { tgl = LocalDate.now(); }
                BigDecimal estimasi;
                try { estimasi = new BigDecimal(vals.get("estimasiBerat").trim()); } catch (Exception ex) { estimasi = new BigDecimal("1"); }
                String waktuVal = vals.getOrDefault("waktu", "09:00-11:00");
                String catatanVal = kat + " - " + estimasi + "kg | " + vals.getOrDefault("catatan", "");

                if (AppConfig.DEMO_MODE) {
                    Penjemputan p = new Penjemputan();
                    p.setId((long) (penjemputanData.size() + 1));
                    p.setAlamat(alamatVal);
                    p.setTanggalJemput(tgl);
                    p.setWaktuJemput(waktuVal);
                    p.setCatatan(catatanVal);
                    p.setStatus("MENUNGGU");
                    p.setQrCode("RESIK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                    penjemputanData.add(p);
                    showPenjemputan();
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
                        javafx.application.Platform.runLater(() -> {
                            if (!refreshed.isEmpty()) penjemputanData.setAll(refreshed);
                            showPenjemputan();
                            CrudDialog.showInfo("Berhasil", "Penjemputan baru disimpan ke server VPS.");
                        });
                    } catch (Exception ex) {
                        javafx.application.Platform.runLater(() ->
                                CrudDialog.showInfo("Error", "Gagal menyimpan ke VPS: " + ex.getMessage()));
                    }
                }, "create-penjemputan").start();
            });
        });

        Button refreshBtn = Ui.button("Refresh", "btn-secondary", e -> {
            if (AppConfig.DEMO_MODE) {
                showPenjemputan();
                return;
            }
            new Thread(() -> {
                List<Penjemputan> list = ApiService.getPenjemputan();
                javafx.application.Platform.runLater(() -> {
                    if (!list.isEmpty()) penjemputanData.setAll(list);
                    syncSidebarBadges();
                    showPenjemputan();
                });
            }, "refresh-penjemputan").start();
        });

        contentArea.getChildren().add(Ui.pageHeaderRow(
                pageHeader("Manajemen Penjemputan", "Pilih penjemputan, tugaskan petugas, dan perbarui status operasional."),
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
                        javafx.application.Platform.runLater(() -> {
                            sel.setStatus(updated.getStatus() != null ? updated.getStatus() : "DIJADWALKAN");
                            sel.setPetugas(updated.getPetugas());
                            table.refresh();
                            CrudDialog.showInfo("Berhasil", "Petugas ditugaskan untuk #" + sel.getId() + " di VPS.");
                        });
                    } catch (Exception ex) {
                        javafx.application.Platform.runLater(() ->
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
                    recordAudit("UPDATE", "Proses penjemputan #" + sel.getId());
                    table.refresh();
                    CrudDialog.showInfo("Berhasil", "Penjemputan #" + sel.getId() + " sedang diproses.");
                    return;
                }
                new Thread(() -> {
                    try {
                        Penjemputan updated = ApiService.updatePenjemputanStatus(sel.getId(), "DIPROSES");
                        javafx.application.Platform.runLater(() -> {
                            sel.setStatus(updated != null && updated.getStatus() != null ? updated.getStatus() : "DIPROSES");
                            recordAudit("UPDATE", "Proses penjemputan #" + sel.getId());
                            table.refresh();
                            CrudDialog.showInfo("Berhasil", "Status penjemputan #" + sel.getId() + " diperbarui menjadi DIPROSES.");
                        });
                    } catch (Exception ex) {
                        javafx.application.Platform.runLater(() ->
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
            showPenjemputanDetail(sel);
        }));
        actionBar.getChildren().add(Ui.button("Void / Batalkan", "btn-danger-ghost", e -> {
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
                recordAudit("VOID", "Void penjemputan #" + sel.getId());
                table.refresh();
                CrudDialog.showInfo("Berhasil", "Penjemputan #" + sel.getId() + " berhasil dibatalkan.");
                return;
            }
            new Thread(() -> {
                try {
                    Penjemputan updated = ApiService.voidPenjemputan(sel.getId());
                    javafx.application.Platform.runLater(() -> {
                        sel.setStatus(updated != null && updated.getStatus() != null ? updated.getStatus() : "DIBATALKAN");
                        recordAudit("VOID", "Void transaksi penjemputan #" + sel.getId());
                        table.refresh();
                        CrudDialog.showInfo("Berhasil", "Pembatalan transaksi #" + sel.getId() + " berhasil di server.");
                    });
                } catch (Exception ex) {
                    javafx.application.Platform.runLater(() ->
                            CrudDialog.showInfo("Error", "Gagal void transaksi: " + ex.getMessage()));
                }
            }, "void-penjemputan").start();
        }));

        // Segmented status filter bar inside table card
        HBox statusSeg = new HBox(2);
        statusSeg.setAlignment(Pos.CENTER_LEFT);
        statusSeg.getStyleClass().add("segmented-pill");
        for (String st : new String[]{"Semua", "MENUNGGU", "DIJADWALKAN", "DIPROSES", "SELESAI", "DIBATALKAN"}) {
            String label = "Semua".equals(st) ? "Semua"
                    : st.substring(0, 1) + st.substring(1).toLowerCase();
            Button b = new Button(label);
            b.getStyleClass().add("seg-btn");
            if (st.equalsIgnoreCase(penjemputanFilter)) b.getStyleClass().add("seg-btn-active");
            b.setOnAction(ev -> {
                penjemputanFilter = st;
                showPenjemputan();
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

        int totalRows = penjemputanData.size();
        contentArea.getChildren().add(Ui.tableCard(
                "Daftar Penjemputan",
                totalRows + " permintaan tercatat · klik baris lalu pilih aksi di toolbar",
                Ui.badge(totalRows + " Total", Theme.neutral()),
                subTools,
                table));
    }

    /** Opens a glass dialog with the full pickup detail, order list and a Google Maps action. */
    private void showPenjemputanDetail(Penjemputan p) {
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
                String query = java.net.URLEncoder.encode(p.getAlamat(), java.nio.charset.StandardCharsets.UTF_8);
                java.awt.Desktop.getDesktop().browse(new java.net.URI("https://www.google.com/maps/search/?api=1&query=" + query));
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
                        ? d.getSampah().getNama()
                        : "Item #" + d.getId();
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

    /* ---------------- JADWAL PENJEMPUTAN ---------------- */

    private void showJadwal() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Jadwal Penjemputan");
        contentArea.getChildren().add(pageHeader("Jadwal Penjemputan", "Penjemputan terurut berdasarkan tanggal dan waktu."));

        Map<LocalDate, List<Penjemputan>> grouped = new TreeMap<>();
        for (Penjemputan p : penjemputanData) {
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
            dayCard.getChildren().add(Ui.cardHeader(entry.getKey().toString() + " · " + dayName(entry.getKey()),
                    entry.getValue().size() + " penjemputan"));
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

                Label status = Ui.statusBadge(p.getStatus());
                row.getChildren().addAll(waktu, main, petugas, status);
                dayCard.getChildren().add(row);
            }
            list.getChildren().add(dayCard);
        }
        contentArea.getChildren().add(list);
    }

    private String dayName(LocalDate date) {
        return date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("id"));
    }

    private void updateTotal(Map<Long, TextField> fields, Map<Long, BigDecimal> harga, Label totalLabel) {
        totalLabel.setText("Total: Rp " + calculateTotal(fields, harga));
    }

    private BigDecimal calculateTotal(Map<Long, TextField> fields, Map<Long, BigDecimal> harga) {
        BigDecimal total = BigDecimal.ZERO;
        for (var entry : fields.entrySet()) {
            try {
                BigDecimal b = new BigDecimal(entry.getValue().getText());
                BigDecimal h = harga.get(entry.getKey());
                if (h != null) total = total.add(b.multiply(h));
            } catch (Exception ex) { }
        }
        return total;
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

    /** Derives a 6-point chronological mini trend curve for a status KPI card. */
    private double[] buildStatusSparkline(String targetStatus) {
        TreeMap<LocalDate, Integer> byDate = new TreeMap<>();
        for (Penjemputan p : penjemputanData) {
            if (p.getTanggalJemput() == null) continue;
            byDate.putIfAbsent(p.getTanggalJemput(), 0);
            if (p.getStatus() != null && targetStatus.equalsIgnoreCase(p.getStatus())) {
                byDate.put(p.getTanggalJemput(), byDate.get(p.getTanggalJemput()) + 1);
            }
        }
        if (byDate.size() < 2) {
            int total = (int) penjemputanData.stream()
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

    /** Builds a smooth spline TrendChartBundle with computed analytics summary metrics. */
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
            for (Penjemputan p : penjemputanData) {
                String w = p.getWaktuJemput() != null ? p.getWaktuJemput() : "";
                String slot = "Pagi";
                if (w.startsWith("12") || w.startsWith("13") || w.startsWith("14")) slot = "Siang";
                else if (w.startsWith("15") || w.startsWith("16") || w.startsWith("17")) slot = "Sore";
                else if (w.startsWith("18") || w.startsWith("19") || w.startsWith("20")) slot = "Malam";
                incrementCategoryBucket(buckets.get(slot), p);
            }
        } else {
            TreeMap<LocalDate, Map<String, Integer>> byDate = new TreeMap<>();
            for (Penjemputan p : penjemputanData) {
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

        AnalyticsCharts.SmoothAreaChart chart = new AnalyticsCharts.SmoothAreaChart(xLabels, seriesList);
        return new TrendChartBundle(chart, totalSetoran, dominantCategory, dominantColor, peakBucket, catTotals);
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

    /* ---------------- DATA SAMPAH ---------------- */

    private void showSampah() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Data Sampah");

        List<Sampah> all = ApiService.getSampah();
        if (all.isEmpty()) all = DummyData.getSampahList();
        List<Sampah> filtered = "Semua".equals(sampahFilter) ? new ArrayList<>(all)
                : all.stream().filter(s -> sampahFilter.equals(s.getKategori())).toList();

        TableView<Sampah> table = styledTable();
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
                    Sampah s = new Sampah();
                    s.setNama(vals.get("nama"));
                    s.setKategori(vals.get("kategori"));
                    s.setHargaPerKg(new BigDecimal(vals.get("harga")));
                    s.setDeskripsi(vals.get("deskripsi"));
                    s.setIsActive(true);
                    ApiService.createSampah(s);
                    showSampah();
                    CrudDialog.showInfo("Berhasil", "Jenis sampah ditambahkan ke VPS.");
                } catch (Exception ex) {
                    CrudDialog.showInfo("Error", "Gagal tambah: " + ex.getMessage());
                }
            });
        });

        contentArea.getChildren().add(Ui.pageHeaderRow(
                pageHeader("Data Sampah", "Kelola jenis sampah, kategori, dan tarif pembelian per kilogram."),
                Ui.button("Refresh", "btn-secondary", e -> showSampah()),
                addBtn));

        HBox catSeg = new HBox(2);
        catSeg.setAlignment(Pos.CENTER_LEFT);
        catSeg.getStyleClass().add("segmented-pill");
        for (String category : new String[]{"Semua", "ORGANIK", "ANORGANIK", "B3", "RESIDU"}) {
            Button b = new Button(category);
            b.getStyleClass().add("seg-btn");
            if (category.equals(sampahFilter)) b.getStyleClass().add("seg-btn-active");
            b.setOnAction(e -> {
                sampahFilter = category;
                showSampah();
            });
            catSeg.getChildren().add(b);
        }

        FlowPane rowActions = Ui.toolbar(
                catSeg,
                Ui.button("Edit", "btn-secondary", e -> {
                    Sampah sel = table.getSelectionModel().getSelectedItem();
                    if (sel == null) {
                        CrudDialog.showInfo("Info", "Pilih data sampah terlebih dahulu");
                        return;
                    }
                    editSampah(sel);
                }),
                Ui.button("Hapus", "btn-danger-ghost", e -> {
                    Sampah sel = table.getSelectionModel().getSelectedItem();
                    if (sel == null) {
                        CrudDialog.showInfo("Info", "Pilih data sampah terlebih dahulu");
                        return;
                    }
                    if (!CrudDialog.showDeleteConfirm(sel.getNama())) return;
                    try {
                        ApiService.deleteSampah(sel.getId());
                        showSampah();
                        CrudDialog.showInfo("Berhasil", "Sampah dihapus dari VPS.");
                    } catch (Exception ex) {
                        CrudDialog.showInfo("Error", "Gagal hapus: " + ex.getMessage());
                    }
                })
        );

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
                    editSampah(row.getItem());
                }
            });
            return row;
        });

        contentArea.getChildren().add(Ui.tableCard(
                "Katalog Jenis Sampah",
                filtered.size() + " item ditampilkan · klik ganda baris untuk mengedit",
                Ui.badge(all.size() + " Jenis", Theme.neutral()),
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
                sel.setNama(vals.get("nama"));
                sel.setKategori(vals.get("kategori"));
                sel.setHargaPerKg(new BigDecimal(vals.get("harga")));
                sel.setDeskripsi(vals.get("deskripsi"));
                ApiService.updateSampah(sel.getId(), sel);
                showSampah();
                CrudDialog.showInfo("Berhasil", "Data sampah diupdate di VPS.");
            } catch (Exception ex) {
                CrudDialog.showInfo("Error", "Gagal update: " + ex.getMessage());
            }
        });
    }

    /* ---------------- EDUKASI SAMPAH ---------------- */

    private void showEdukasi() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Edukasi Sampah");
        contentArea.getChildren().add(pageHeader("Edukasi Sampah", "Artikel dan panduan pemilahan sampah."));

        if (articles.isEmpty()) {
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
            }
            if (articles.isEmpty()) {
                articles.add(new EdukasiArticle(null, "Cara Memilah Sampah Organik", "ORGANIK", "https://placehold.co/600x300/141416/17C964?text=Organik",
                        "Pisahkan sisa makanan, daun, dan kulit buah dari sampah lainnya. Simpan di wadah tertutup agar tidak berbau."));
                articles.add(new EdukasiArticle(null, "Botol Plastik Jadi Cuan", "ANORGANIK", "https://placehold.co/600x300/141416/006FEE?text=Anorganik",
                        "Cuci dan keringkan botol plastik sebelum disetor. Harga lebih tinggi untuk plastik bersih dan terpilah."));
                articles.add(new EdukasiArticle(null, "Cara Aman Membuang Baterai Bekas", "B3", "https://placehold.co/600x300/141416/F31260?text=B3",
                        "Baterai bekas jangan dibuang ke saluran air. Kumpulkan dalam wadah kering dan serahkan ke bank sampah."));
            }
        }

        FlowPane bar = Ui.toolbar(Ui.button("Upload Artikel", "btn-primary", e -> showArticleForm(null)));
        contentArea.getChildren().add(bar);

        FlowPane filterBar = Ui.toolbar();
        String[] filters = {"Semua", "ORGANIK", "ANORGANIK", "B3", "RESIDU"};
        for (String f : filters) {
            String variant = f.equals(eduFilter) ? "btn-primary" : "btn-secondary";
            filterBar.getChildren().add(Ui.button(f, variant, e -> {
                eduFilter = f;
                showEdukasi();
            }));
        }
        contentArea.getChildren().add(filterBar);

        VBox list = new VBox(12);
        for (EdukasiArticle a : articles) {
            if (!"Semua".equals(eduFilter) && !eduFilter.equals(a.category)) continue;
            VBox card = Ui.card();

            HBox head = new HBox(10);
            head.setAlignment(Pos.CENTER_LEFT);
            Label title = new Label(a.title);
            title.setStyle("-fx-font-size: 15px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT + ";");
            Label badge = Ui.badge(a.category, new Theme.StatusStyle(Theme.ACCENT, Theme.ACCENT_SOFT, Theme.ACCENT_BORDER));
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            head.getChildren().addAll(title, spacer, badge);

            Label image = new Label(a.image);
            image.setStyle("-fx-font-size: 11px; -fx-text-fill: " + Theme.TEXT_SUBTLE + ";");
            Label excerpt = new Label(a.content);
            excerpt.setWrapText(true);
            excerpt.setStyle("-fx-font-size: 13px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");

            HBox actions = new HBox(8);
            actions.getChildren().add(Ui.button("Edit", "btn-secondary", ev -> showArticleForm(a)));
            actions.getChildren().add(Ui.button("Hapus", "btn-danger-ghost", ev -> {
                if (!AppConfig.DEMO_MODE && a.id != null) {
                    new Thread(() -> {
                        try { ApiService.deleteEdukasi(a.id); } catch (Exception ignored) { }
                    }, "delete-edukasi").start();
                }
                articles.remove(a);
                showEdukasi();
            }));

            card.getChildren().addAll(head, image, excerpt, actions);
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
                        if (saved != null && saved.get("id") instanceof Number) {
                            createdId = ((Number) saved.get("id")).longValue();
                        }
                    } catch (Exception ignored) { }
                }
                articles.add(new EdukasiArticle(createdId, title, category, imageField.getText(), contentAreaField.getText()));
            } else {
                articles.set(articles.indexOf(existing), new EdukasiArticle(existing.id, title, category, imageField.getText(), contentAreaField.getText()));
            }
            showEdukasi();
        });
    }

    /* ---------------- DOMPET DIGITAL ---------------- */

    private void showDompet() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Dompet Digital");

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
                showDompet();
            });
            modeSeg.getChildren().add(b);
        }

        contentArea.getChildren().add(Ui.pageHeaderRow(
                pageHeader("Dompet Digital", "Monitoring saldo, poin reward, dan distribusi dana per segmen akun."),
                modeSeg));

        VBox card = Ui.card();
        VBox list = new VBox(8);

        if ("Masyarakat".equals(dompetMode)) {
            List<Map<String, Object>> dompetList = ApiService.getAllDompet();
            if (dompetList.isEmpty()) dompetList = DummyData.getDompetList();

            long totalSaldo = 0;
            long maxSaldo = 1;
            int totalPoin = 0;
            for (Map<String, Object> d : dompetList) {
                long s = parseNumeric(d.get("saldo"));
                totalSaldo += s;
                if (s > maxSaldo) maxSaldo = s;
                totalPoin += (int) parseNumeric(d.get("poin"));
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

            card.getChildren().add(Ui.cardHeader("Buku Saldo Masyarakat", "Proporsi saldo relatif terhadap saldo tertinggi & aksi top-up cepat"));
            for (Map<String, Object> d : dompetList) {
                String nama = String.valueOf(d.get("nama"));
                long saldoNum = parseNumeric(d.get("saldo"));
                double ratio = maxSaldo > 0 ? (double) saldoNum / maxSaldo : 0.0;

                HBox row = Ui.rowCard(14);
                VBox info = new VBox(5);
                info.setMinWidth(0);
                HBox.setHgrow(info, Priority.ALWAYS);
                Label nm = new Label(nama);
                nm.setStyle("-fx-font-size: 13.5px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT + ";");
                StackPane bar = AnalyticsCharts.miniProgressBar(ratio, Theme.TINT_GREEN, 5);
                info.getChildren().addAll(nm, bar);

                Label sd = new Label(formatSaldoLabel(d.get("saldo")));
                sd.setMinWidth(Region.USE_PREF_SIZE);
                sd.getStyleClass().add("mono-text");
                sd.setStyle("-fx-font-size: 13.5px; -fx-font-weight: 700; -fx-text-fill: -resik-success-text;");
                Label pi = Ui.badge(formatPoinLabel(d.get("poin")), Theme.WARNING, Theme.WARNING_SOFT, Theme.WARNING_BORDER);
                Button topupBtn = Ui.button("Top-up", "btn-secondary", ev -> {
                    CrudDialog.showForm("Top-up Saldo — " + nama, "Top-up",
                            List.of(new CrudDialog.FormField("jumlah", "Jumlah Top-up (Rp)", "50000")), null
                    ).ifPresent(vals -> {
                        try {
                            BigDecimal amt = new BigDecimal(vals.getOrDefault("jumlah", "0").trim());
                            Object uidObj = d.get("userId");
                            if (!AppConfig.DEMO_MODE && uidObj instanceof Number) {
                                ApiService.topupDompet(((Number) uidObj).longValue(), amt.doubleValue());
                            }
                            recordAudit("TOPUP", "Top-up Rp " + amt + " ke " + nama);
                            CrudDialog.showInfo("Berhasil", "Top-up Rp " + amt + " berhasil untuk " + nama + ".");
                            showDompet();
                        } catch (Exception ex) {
                            CrudDialog.showInfo("Error", "Gagal top-up: " + ex.getMessage());
                        }
                    });
                });
                row.getChildren().addAll(Ui.avatar(nama, 34), info, sd, pi, topupBtn);
                list.getChildren().add(row);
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

    private static long parseNumeric(Object raw) {
        if (raw == null) return 0;
        if (raw instanceof Number n) return Math.round(n.doubleValue());
        String s = String.valueOf(raw).trim();
        if (s.isEmpty()) return 0;
        if (s.matches("^[0-9]+\\.[0-9]+$")) {
            try { return Math.round(Double.parseDouble(s)); } catch (Exception ignored) { }
        }
        String digits = s.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 0;
        try { return Long.parseLong(digits); } catch (Exception ex) { return 0; }
    }

    private static String formatSaldoLabel(Object raw) {
        return LaporanService.formatRupiah(BigDecimal.valueOf(parseNumeric(raw)));
    }

    private static String formatPoinLabel(Object raw) {
        return parseNumeric(raw) + " poin";
    }

    /* ---------------- LEADERBOARD ---------------- */

    private void showLeaderboard() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Leaderboard");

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
                pageHeader("Leaderboard Kontribusi", "Peringkat penyetor terbaik berdasarkan poin dan volume kontribusi."),
                periodSeg));

        int factor = switch (leaderboardPeriod) {
            case "Harian" -> 1;
            case "Mingguan" -> 7;
            case "Tahunan" -> 365;
            default -> 30;
        };

        List<String[]> entries = new ArrayList<>(); // [rank, nama, poinNum, saldoLabel]
        List<Map<String, Object>> lbData = ApiService.getLeaderboard();
        if (lbData.isEmpty()) {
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
                long poinVal = parseNumeric(item.getOrDefault("poin", 0));
                Object saldoObj = item.getOrDefault("saldo", 0);
                String saldoStr = saldoObj instanceof Number n
                        ? LaporanService.formatRupiah(BigDecimal.valueOf(n.doubleValue())) : "Rp 0";
                entries.add(new String[]{String.valueOf(rank), nama, String.valueOf(poinVal), saldoStr});
                idx++;
            }
        }

        long maxPoin = 1;
        for (String[] e : entries) {
            long p = parseNumeric(e[2]);
            if (p > maxPoin) maxPoin = p;
        }

        // Top-3 Podium Highlight Cards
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
                        boldLabel(e[1], 14),
                        Ui.subtle(e[2] + " poin · Periode " + leaderboardPeriod)));
                person.setAlignment(Pos.CENTER_LEFT);

                double ratio = (double) parseNumeric(e[2]) / maxPoin;
                pc.getChildren().addAll(top, person, AnalyticsCharts.miniProgressBar(ratio, Color.web(medalColors[i]), 5));
                podiumCards.add(pc);
            }
            contentArea.getChildren().add(Ui.responsiveThreeCol(podiumCards, contentArea.widthProperty()));
        }

        // Full Ranked Contribution Breakdown Card
        VBox rankCard = Ui.card();
        rankCard.getChildren().add(Ui.cardHeader("Peringkat Lengkap Kontributor", "Skor poin relatif terhadap kontributor tertinggi (" + leaderboardPeriod + ")"));
        VBox list = new VBox(8);
        for (int i = 0; i < entries.size(); i++) {
            String[] e = entries.get(i);
            long pts = parseNumeric(e[2]);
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

    private static Label boldLabel(String text, double size) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: " + size + "px; -fx-font-weight: 700; -fx-text-fill: -resik-text;");
        return l;
    }

    /* ---------------- LAPORAN PERIODE & EKSPOR ---------------- */

    private void showLaporanHarian() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Laporan Periode");

        ComboBox<String> bankCombo = Ui.comboBox();
        bankCombo.setItems(FXCollections.observableArrayList(
                "Semua Bank Sampah", "Resik Pusat", "Resik Selatan", "Resik Timur", "Resik Barat"));
        bankCombo.setValue(laporanBank);
        bankCombo.setPrefWidth(202);

        DatePicker txtTglMulai = Ui.datePicker();
        txtTglMulai.setValue(laporanTglMulai);
        txtTglMulai.setPrefWidth(124);

        DatePicker txtTglAkhir = Ui.datePicker();
        txtTglAkhir.setValue(laporanTglAkhir);
        txtTglAkhir.setPrefWidth(124);

        Label lblMulai = Ui.muted("Mulai:");
        Label lblAkhir = Ui.muted("Akhir:");

        Label periodeBadge = Ui.badge(
                laporanFilterAktif ? "Periode: " + LaporanService.formatPeriode(laporanTglMulai, laporanTglAkhir) : "Periode: Semua Data",
                Theme.ACCENT, Theme.ACCENT_SOFT, Theme.ACCENT_BORDER);

        StackPane stripHost = new StackPane();
        stripHost.setMinWidth(0);
        stripHost.setMaxWidth(Double.MAX_VALUE);

        TableView<Penjemputan> table = styledTable();
        TableColumn<Penjemputan, String> tc1 = new TableColumn<>("ID");
        tc1.setCellValueFactory(d -> new SimpleStringProperty(String.format("#%03d", d.getValue().getId())));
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

        final List<Penjemputan>[] currentFilteredRef = new List[]{List.of()};
        final TransaksiDAO.RingkasanPeriode[] currentSummaryRef = new TransaksiDAO.RingkasanPeriode[]{null};

        Runnable refreshLaporan = () -> {
            LocalDate mulai = laporanFilterAktif ? laporanTglMulai : null;
            LocalDate akhir = laporanFilterAktif ? laporanTglAkhir : null;

            List<Penjemputan> filtered = transaksiDAO.getByPeriode(penjemputanData, mulai, akhir, this::matchesBank);
            TransaksiDAO.RingkasanPeriode ringkasan = transaksiDAO.getRingkasanPeriode(filtered);
            currentFilteredRef[0] = filtered;
            currentSummaryRef[0] = ringkasan;

            periodeBadge.setText(laporanFilterAktif
                    ? "Periode: " + LaporanService.formatPeriode(mulai, akhir)
                    : "Semua Data (" + ringkasan.totalTransaksi() + " transaksi)");

            int doneRate = ringkasan.totalTransaksi() > 0
                    ? (int) Math.round(ringkasan.totalSelesai() * 100.0 / ringkasan.totalTransaksi()) : 0;
            BigDecimal avgPay = ringkasan.totalSelesai() > 0 && ringkasan.totalPembayaran() != null
                    ? ringkasan.totalPembayaran().divide(BigDecimal.valueOf(ringkasan.totalSelesai()), 0, java.math.RoundingMode.HALF_UP)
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
            LocalDate mulai = txtTglMulai.getValue();
            LocalDate akhir = txtTglAkhir.getValue();
            try {
                laporanService.validasiPeriode(mulai, akhir);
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
            java.io.File file = chooseExportFile("Ekspor Laporan CSV", "Laporan-Resik-" + suffix + ".csv", "CSV Files (*.csv)", "*.csv");
            if (file == null) return;
            try {
                laporanService.eksporLaporanCsv(currentFilteredRef[0], currentSummaryRef[0], mulai, akhir, laporanBank, file);
                recordAudit("EXPORT_CSV", "Ekspor laporan CSV (" + LaporanService.formatPeriode(mulai, akhir) + ")");
                CrudDialog.showInfo("Berhasil", "Laporan CSV berhasil diekspor ke:\n" + file.getAbsolutePath());
            } catch (Exception ex) {
                CrudDialog.showInfo("Error", "Gagal ekspor CSV: " + ex.getMessage());
            }
        });

        Button btnPdf = Ui.button("Ekspor PDF", "btn-primary", e -> {
            LocalDate mulai = laporanFilterAktif ? laporanTglMulai : null;
            LocalDate akhir = laporanFilterAktif ? laporanTglAkhir : null;
            String suffix = laporanFilterAktif ? (mulai + "_sd_" + akhir) : "Semua-Periode";
            java.io.File file = chooseExportFile("Ekspor Laporan PDF", "Laporan-Resik-" + suffix + ".pdf", "PDF Files (*.pdf)", "*.pdf");
            if (file == null) return;
            try {
                laporanService.eksporLaporanPdf(currentFilteredRef[0], currentSummaryRef[0], mulai, akhir, laporanBank, file);
                recordAudit("EXPORT_PDF", "Ekspor laporan PDF (" + LaporanService.formatPeriode(mulai, akhir) + ")");
                CrudDialog.showInfo("Berhasil", "Laporan PDF berhasil diekspor ke:\n" + file.getAbsolutePath());
            } catch (Exception ex) {
                CrudDialog.showInfo("Error", "Gagal ekspor PDF: " + ex.getMessage());
            }
        });

        contentArea.getChildren().add(Ui.pageHeaderRow(
                pageHeader("Laporan Periode & Ekspor", "Analitik agregasi periode bank sampah serta ekspor CSV dan PDF."),
                bankCombo, btnCsv, btnPdf));

        contentArea.getChildren().add(stripHost);

        FlowPane filterBar = Ui.toolbar(lblMulai, txtTglMulai, lblAkhir, txtTglAkhir, btnFilter, btnSemua);
        VBox tableCard = Ui.tableCard("Buku Besar Transaksi Periode", "Rincian penjemputan & pembayaran sesuai rentang tanggal",
                periodeBadge, filterBar, table);

        refreshLaporan.run();

        GridPane reportCols = Ui.responsiveSplit(tableCard, chartBox, contentArea.widthProperty(), 940, 58.0);
        contentArea.getChildren().add(reportCols);
    }

    private HBox countChip(String color, String text) {
        Label dot = new Label("●");
        dot.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 9px;");
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 12px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");
        HBox chip = new HBox(6, dot, label);
        chip.setAlignment(Pos.CENTER_LEFT);
        return chip;
    }

    private String namaMasyarakat(Penjemputan p) {
        if (p.getUser() != null && p.getUser().getNama() != null && !p.getUser().getNama().isBlank()) {
            return p.getUser().getNama();
        }
        return "Masyarakat #" + p.getId();
    }

    private boolean matchesBank(Penjemputan p) {
        if ("Semua Bank Sampah".equals(laporanBank)) return true;
        String[] banks = {"Resik Pusat", "Resik Selatan", "Resik Timur", "Resik Barat"};
        int idx = (int) ((p.getId() - 1) % banks.length);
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
                String catatan = p.getCatatan() != null ? p.getCatatan().toUpperCase() : "";
                for (String kat : kategoriCount.keySet()) {
                    if (catatan.contains(kat)) {
                        kategoriCount.put(kat, kategoriCount.get(kat) + 1);
                        break;
                    }
                }
            }
        }

        // Top section header: Analisis Setoran per Kategori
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

        // Lower section: Vector Donut Ring + Aligned Status Progress Breakdown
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

    /* ---------------- RIWAYAT SETORAN ---------------- */

    private void showRiwayatSetoran() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Riwayat Setoran");
        contentArea.getChildren().add(pageHeader("Riwayat Setoran & Pembayaran", "Seluruh transaksi setoran yang telah selesai dan terbayar."));

        TableView<Penjemputan> table = styledTable();
        List<Penjemputan> selesai = penjemputanData.stream().filter(p -> "SELESAI".equals(p.getStatus())).toList();
        table.setItems(FXCollections.observableArrayList(selesai));

        TableColumn<Penjemputan, String> c1 = new TableColumn<>("ID");
        c1.setCellValueFactory(d -> new SimpleStringProperty("#" + String.format("%03d", d.getValue().getId())));
        Ui.monoColumn(c1, true);
        c1.setMaxWidth(84);
        TableColumn<Penjemputan, String> cNama = new TableColumn<>("Nama Masyarakat");
        cNama.setCellValueFactory(d -> new SimpleStringProperty(namaMasyarakat(d.getValue())));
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
                new Ui.StripMetric("Total Pembayaran", LaporanService.formatRupiah(grandTotal), "terkredit ke dompet digital", "#17C964")
        ), contentArea.widthProperty()));

        contentArea.getChildren().add(Ui.tableCard(
                "Daftar Transaksi Selesai",
                selesai.size() + " transaksi tercatat",
                Ui.badge("LUNAS", Theme.statusOf("SELESAI")),
                null, table));
    }

    /* ---------------- MANAJEMEN USER ---------------- */

    private void showUsers() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Manajemen User");
        contentArea.getChildren().add(pageHeader("Manajemen User", "Kelola akun masyarakat, petugas, dan admin (VPS)."));

        FlowPane bar = Ui.toolbar();
        bar.getChildren().add(Ui.button("Tambah User", "btn-primary", e -> {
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
                String namaVal = vals.getOrDefault("nama", "").trim();
                String emailVal = vals.getOrDefault("email", "").trim();
                String passVal = vals.getOrDefault("password", "").trim();
                String roleVal = vals.getOrDefault("role", "MASYARAKAT").trim().toUpperCase();
                if (namaVal.isEmpty() || emailVal.isEmpty() || (passVal.isEmpty() && !AppConfig.DEMO_MODE)) {
                    CrudDialog.showInfo("Validasi", "Nama, email, dan password wajib diisi.");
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
                        javafx.application.Platform.runLater(() -> {
                            showUsers();
                            CrudDialog.showInfo("Berhasil", "User baru didaftarkan di VPS.");
                        });
                    } catch (Exception ex) {
                        javafx.application.Platform.runLater(() ->
                                CrudDialog.showInfo("Error", "Gagal daftar user: " + ex.getMessage()));
                    }
                }, "register-user").start();
            });
        }));
        bar.getChildren().add(Ui.button("Upload Foto", "btn-secondary", e -> pilihFileGambar("Upload Foto KTP atau Bank Sampah")));
        bar.getChildren().add(Ui.button("Refresh", "btn-secondary", e -> showUsers()));
        contentArea.getChildren().addAll(bar, new Separator());

        List<Map<String, Object>> vpsUsers = AppConfig.DEMO_MODE ? List.of() : ApiService.getUsers();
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
        totalUserCount = userList.size();
        if (userList.isEmpty()) userList = DummyData.getUserList();

        TableView<Map<String, Object>> table = styledTable();
        table.setItems(FXCollections.observableArrayList(userList));
        TableColumn<Map<String, Object>, String> c1 = new TableColumn<>("ID");
        c1.setCellValueFactory(d -> new SimpleStringProperty("#" + String.valueOf(d.getValue().get("id"))));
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
        c4.setCellValueFactory(d -> {
            Object s = d.getValue().get("saldo");
            return new SimpleStringProperty(s instanceof Number ? LaporanService.formatRupiah(BigDecimal.valueOf(((Number) s).doubleValue())) : String.valueOf(s));
        });
        Ui.moneyColumn(c4, true);
        TableColumn<Map<String, Object>, String> c5 = new TableColumn<>("Poin");
        c5.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("poin"))));
        Ui.monoColumn(c5, false);
        table.getColumns().addAll(c1, c2, cEmail, c3, c4, c5);
        syncSidebarBadges();
        contentArea.getChildren().add(Ui.tableCard(
                "Daftar Pengguna", userList.size() + " akun terdaftar di server",
                Ui.badge(userList.size() + " User", Theme.neutral()), null, table));
    }

    /* ---------------- CHAT CLIENT ---------------- */

    /** Opens the chat as a two-pane popup in the bottom-right corner. */
    private void showChatPopup() {
        if (chatPopupStage != null && chatPopupStage.isShowing()) {
            chatPopupStage.toFront();
            return;
        }
        Stage stage = new Stage();
        chatPopupStage = stage;
        stage.initStyle(StageStyle.UTILITY);
        stage.setTitle("Pesan");
        stage.setOnHidden(ev -> {
            popupClientList = null;
            popupChatList = null;
            popupMsgField = null;
            chatPopupStage = null;
        });

        HBox chatRoot = new HBox();
        chatRoot.setMinSize(780, 500);
        chatRoot.setPrefSize(780, 500);
        chatRoot.setStyle("-fx-background-color: #141416; -fx-background-radius: 20; -fx-border-color: rgba(255,255,255,0.08); -fx-border-width: 1; -fx-border-radius: 20;");

        VBox leftPanel = new VBox();
        leftPanel.setPrefWidth(310);
        leftPanel.setMinWidth(310);
        leftPanel.setStyle("-fx-background-color: #141416; -fx-background-radius: 20 0 0 20; -fx-border-color: rgba(255,255,255,0.08); -fx-border-width: 0 1 0 0;");

        HBox leftHeader = new HBox(10);
        leftHeader.setPadding(new Insets(14, 16, 12, 16));
        leftHeader.setStyle("-fx-background-color: #1C1C1F; -fx-background-radius: 20 0 0 0; -fx-border-color: rgba(255,255,255,0.06); -fx-border-width: 0 0 1 0;");
        leftHeader.setAlignment(Pos.CENTER_LEFT);
        Label statusDot = new Label("●");
        statusDot.setStyle("-fx-text-fill: #FBBF24; -fx-font-size: 12px;");
        Label headerTitle = new Label("Pesan");
        headerTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: white;");
        Region hs = new Region();
        HBox.setHgrow(hs, Priority.ALWAYS);
        leftHeader.getChildren().addAll(statusDot, headerTitle, hs);

        popupClientList = new ListView<>();
        popupClientList.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
        VBox.setVgrow(popupClientList, Priority.ALWAYS);
        popupClientList.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    setStyle("-fx-background-color: transparent;");
                    return;
                }
                String[] parts = item.split("\\|", -1);
                String uid = parts.length > 0 ? parts[0] : "?";
                String nama = parts.length > 1 ? parts[1] : "User #" + uid;
                String preview = parts.length > 2 ? parts[2] : "";
                String time = parts.length > 3 ? parts[3] : "";
                boolean unread = parts.length > 4 && "1".equals(parts[4]);

                HBox row = new HBox(10);
                row.setPadding(new Insets(10, 14, 10, 14));
                row.setAlignment(Pos.CENTER_LEFT);

                Circle avatar = new Circle(22);
                avatar.setFill(Color.web(Theme.ACCENT_LIGHT));
                Label initial = new Label(nama.substring(0, 1).toUpperCase());
                initial.setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: white;");
                StackPane avatarPane = new StackPane(avatar, initial);

                VBox textCol = new VBox(3);
                HBox.setHgrow(textCol, Priority.ALWAYS);
                Label nameLbl = new Label(nama);
                nameLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT + ";");
                Label previewLbl = new Label(preview);
                previewLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");
                textCol.getChildren().addAll(nameLbl, previewLbl);

                VBox rightCol = new VBox(5);
                rightCol.setAlignment(Pos.CENTER_RIGHT);
                Label timeLbl = new Label(time);
                timeLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: " + Theme.TEXT_SUBTLE + ";");
                if (unread) {
                    Circle badge = new Circle(9);
                    badge.setFill(Color.web("#22C55E"));
                    Label badgeLbl = new Label("•");
                    badgeLbl.setStyle("-fx-font-size: 9px; -fx-text-fill: white;");
                    StackPane badgePane = new StackPane(badge, badgeLbl);
                    rightCol.getChildren().addAll(timeLbl, badgePane);
                } else {
                    rightCol.getChildren().add(timeLbl);
                }

                row.getChildren().addAll(avatarPane, textCol, rightCol);
                setGraphic(row);
                setText(null);
                setStyle("-fx-background-color: " + (isSelected() ? "#242428" : "#141416") + "; -fx-border-color: rgba(255,255,255,0.06); -fx-border-width: 0 0 1px 0;");
            }
        });
        leftPanel.getChildren().addAll(leftHeader, popupClientList);

        VBox rightPanel = new VBox();
        rightPanel.setStyle("-fx-background-color: #0C0C0E; -fx-background-radius: 0 20 20 0;");
        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        HBox chatHeader = new HBox(10);
        chatHeader.setPadding(new Insets(12, 18, 12, 18));
        chatHeader.setStyle("-fx-background-color: #1C1C1F; -fx-background-radius: 0 20 0 0; -fx-border-color: rgba(255,255,255,0.06); -fx-border-width: 0 0 1 0;");
        chatHeader.setAlignment(Pos.CENTER_LEFT);

        Circle chatAvatar = new Circle(18);
        chatAvatar.setFill(Color.web(Theme.ACCENT_LIGHT));
        Label chatAvatarInit = new Label("?");
        chatAvatarInit.setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: white;");
        StackPane chatAvatarPane = new StackPane(chatAvatar, chatAvatarInit);

        VBox chatTitleBox = new VBox(2);
        Label chatName = new Label("Pilih percakapan");
        chatName.setStyle("-fx-font-size: 15px; -fx-font-weight: 800; -fx-text-fill: white;");
        Label chatStatus = new Label("");
        chatStatus.setStyle("-fx-font-size: 11px; -fx-text-fill: #E2E8F0;");
        chatTitleBox.getChildren().addAll(chatName, chatStatus);

        Region hs2 = new Region();
        HBox.setHgrow(hs2, Priority.ALWAYS);
        chatHeader.getChildren().addAll(chatAvatarPane, chatTitleBox, hs2);

        popupChatList = new ListView<>();
        popupChatList.setStyle("-fx-background-color: #0C0C0E; -fx-border-color: transparent;");
        VBox.setVgrow(popupChatList, Priority.ALWAYS);
        popupChatList.setCellFactory(lv -> new ListCell<HBox>() {
            @Override
            protected void updateItem(HBox item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setStyle("-fx-background-color: #0C0C0E; -fx-padding: 2 8;");
                } else {
                    setGraphic(item);
                    setStyle("-fx-background-color: #0C0C0E; -fx-padding: 2 8;");
                }
            }
        });

        HBox inputRow = new HBox(8);
        inputRow.setPadding(new Insets(10, 16, 10, 16));
        inputRow.setStyle("-fx-background-color: #141416; -fx-border-color: rgba(255,255,255,0.08); -fx-border-width: 1 0 0 0;");
        inputRow.setAlignment(Pos.CENTER);

        popupMsgField = Ui.textField("Ketik pesan...");
        popupMsgField.setDisable(true);
        HBox.setHgrow(popupMsgField, Priority.ALWAYS);
        popupMsgField.setOnAction(e -> doAdminSend(popupMsgField));
        Button sendBtn = Ui.button("Kirim", "btn-primary", e -> doAdminSend(popupMsgField));
        inputRow.getChildren().addAll(popupMsgField, sendBtn);

        rightPanel.getChildren().addAll(chatHeader, popupChatList, inputRow);
        chatRoot.getChildren().addAll(leftPanel, rightPanel);

        Scene scene = new Scene(chatRoot);
        var css = getClass().getResource("/style.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        stage.setScene(scene);
        javafx.geometry.Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        stage.setX(Math.max(bounds.getMinX() + 16, bounds.getMaxX() - 780 - 24));
        stage.setY(Math.max(bounds.getMinY() + 16, bounds.getMaxY() - 572));
        stage.show();

        popupClientList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (isUpdatingClientList || newVal == null) return;
            String[] parts = newVal.split("\\|", -1);
            String uid = parts[0];
            String nama = clientNames.getOrDefault(uid, "User #" + uid);
            currentChatUserId = uid;
            popupMsgField.setDisable(false);
            popupMsgField.setPromptText("Ketik balasan...");
            chatName.setText(nama);
            chatStatus.setText("Online");
            chatAvatarInit.setText(nama.substring(0, 1).toUpperCase());
            clientHasUnread.put(uid, false);
            new Thread(() -> {
                loadChatMessagesAsync(uid);
                markMessagesRead(uid);
            }).start();
        });

        new Thread(() -> {
            loadClientListAsync(popupClientList);
            javafx.application.Platform.runLater(() -> {
                if (popupClientList.getItems() != null && !popupClientList.getItems().isEmpty()) {
                    popupClientList.getSelectionModel().select(0);
                }
            });
        }).start();

        connectChatWebSocket(statusDot, chatStatus);
    }

    private javafx.animation.Timeline chatTimeline = null;
    private com.resik.admin.service.ChatWebSocketClient chatWsClient = null;
    private String currentChatUserId = null;
    private ListView<String> popupClientList;
    private ListView<HBox> popupChatList;
    private TextField popupMsgField;
    private final AtomicBoolean chatPollingInProgress = new AtomicBoolean(false);
    private final Map<String, String> clientNames = new ConcurrentHashMap<>();
    private final Map<String, String> clientPreviews = new ConcurrentHashMap<>();
    private final Map<String, String> clientTimes = new ConcurrentHashMap<>();
    private final Map<String, Boolean> clientHasUnread = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    private void showChat() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Chat Client");

        HBox chatRoot = new HBox();
        chatRoot.setStyle("-fx-background-radius: 18;");
        chatRoot.setMinWidth(0);
        chatRoot.setMinHeight(460);
        HBox.setHgrow(chatRoot, Priority.ALWAYS);
        VBox.setVgrow(chatRoot, Priority.ALWAYS);

        // Bind Chat panel height to viewport so it fills vertical space cleanly
        Runnable syncChatHeight = () -> {
            if (contentScroll.getViewportBounds() != null) {
                double avail = contentScroll.getViewportBounds().getHeight() - 48;
                chatRoot.setPrefHeight(Math.max(460, avail));
            }
        };
        syncChatHeight.run();
        contentScroll.viewportBoundsProperty().addListener((obs, oldB, newB) -> syncChatHeight.run());

        VBox leftPanel = new VBox();
        leftPanel.setPrefWidth(280);
        leftPanel.setMinWidth(220);
        leftPanel.setMaxWidth(320);
        leftPanel.setStyle("-fx-background-color: #141416; -fx-background-radius: 20 0 0 20; -fx-border-color: rgba(255,255,255,0.08); -fx-border-width: 1 1 1 1;");

        HBox leftHeader = new HBox(10);
        leftHeader.setPadding(new Insets(16, 16, 12, 16));
        leftHeader.setStyle("-fx-background-color: #1C1C1F; -fx-background-radius: 22 0 0 0; -fx-border-color: rgba(255,255,255,0.06); -fx-border-width: 0 0 1 0;");
        leftHeader.setAlignment(Pos.CENTER_LEFT);

        Label statusDot = new Label("●");
        statusDot.setStyle("-fx-font-size: 16px; -fx-text-fill: #FBBF24;");
        Label headerTitle = new Label("Percakapan");
        headerTitle.setStyle("-fx-font-size: 18px; -fx-font-weight: 800; -fx-text-fill: white;");
        Region hdrSpacer = new Region();
        HBox.setHgrow(hdrSpacer, Priority.ALWAYS);
        Button refreshChatBtn = Ui.button("⟳", "btn-secondary", e -> new Thread(() -> loadClientListAsync(findClientList())).start());
        refreshChatBtn.setFont(Theme.fontBold(14));
        leftHeader.getChildren().addAll(statusDot, headerTitle, hdrSpacer, refreshChatBtn);

        ListView<String> clientList = new ListView<>();
        clientList.setId("clientList");
        clientList.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
        VBox.setVgrow(clientList, Priority.ALWAYS);

        clientList.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    setStyle("-fx-background-color: transparent;");
                    return;
                }
                String[] parts = item.split("\\|", -1);
                String uid = parts.length > 0 ? parts[0] : "?";
                String nama = parts.length > 1 ? parts[1] : "User #" + uid;
                String preview = parts.length > 2 ? parts[2] : "";
                String time = parts.length > 3 ? parts[3] : "";
                boolean unread = parts.length > 4 && "1".equals(parts[4]);

                HBox row = new HBox(12);
                row.setPadding(new Insets(10, 14, 10, 14));
                row.setAlignment(Pos.CENTER_LEFT);

                Circle avatar = new Circle(24);
                avatar.setFill(Color.web(Theme.ACCENT_LIGHT));
                Label initial = new Label(nama.substring(0, 1).toUpperCase());
                initial.setStyle("-fx-font-size: 18px; -fx-font-weight: 800; -fx-text-fill: white;");
                StackPane avatarPane = new StackPane(avatar, initial);

                VBox textCol = new VBox(4);
                HBox.setHgrow(textCol, Priority.ALWAYS);
                Label nameLbl = new Label(nama);
                nameLbl.setStyle("-fx-font-size: 15px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT + ";");
                Label previewLbl = new Label(preview);
                previewLbl.setStyle("-fx-font-size: 13px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");
                textCol.getChildren().addAll(nameLbl, previewLbl);

                VBox rightCol = new VBox(6);
                rightCol.setAlignment(Pos.CENTER_RIGHT);
                Label timeLbl = new Label(time);
                timeLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: " + Theme.TEXT_SUBTLE + ";");
                if (unread) {
                    Circle badge = new Circle(9);
                    badge.setFill(Color.web("#22C55E"));
                    Label badgeDot = new Label("•");
                    badgeDot.setStyle("-fx-font-size: 10px; -fx-text-fill: white;");
                    StackPane badgePane = new StackPane(badge, badgeDot);
                    rightCol.getChildren().addAll(timeLbl, badgePane);
                } else {
                    rightCol.getChildren().add(timeLbl);
                }

                row.getChildren().addAll(avatarPane, textCol, rightCol);
                setGraphic(row);
                setText(null);
                setStyle("-fx-background-color: " + (isSelected() ? "#242428" : (getIndex() % 2 == 0 ? "#141416" : "#161619")) + "; -fx-border-color: rgba(255,255,255,0.05); -fx-border-width: 0 0 1px 0;");
            }
        });

        leftPanel.getChildren().addAll(leftHeader, clientList);

        VBox rightPanel = new VBox();
        HBox.setHgrow(rightPanel, Priority.ALWAYS);
        rightPanel.setStyle("-fx-background-color: #0C0C0E; -fx-background-radius: 0 22 22 0; -fx-border-color: rgba(255,255,255,0.08); -fx-border-width: 1 1 1 0;");

        HBox chatHeaderBar = new HBox(12);
        chatHeaderBar.setId("chatHeaderBar");
        chatHeaderBar.setPadding(new Insets(12, 20, 12, 20));
        chatHeaderBar.setStyle("-fx-background-color: #1C1C1F; -fx-background-radius: 0 22 0 0; -fx-border-color: rgba(255,255,255,0.06); -fx-border-width: 0 0 1 0;");
        chatHeaderBar.setAlignment(Pos.CENTER_LEFT);

        Circle chatAvatar = new Circle(20);
        chatAvatar.setFill(Color.web(Theme.ACCENT_LIGHT));
        Label chatAvatarInit = new Label("?");
        chatAvatarInit.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: white;");
        StackPane chatAvatarPane = new StackPane(chatAvatar, chatAvatarInit);

        VBox chatTitleBox = new VBox(2);
        Label chatName = new Label("Pilih percakapan");
        chatName.setId("chatName");
        chatName.setStyle("-fx-font-size: 17px; -fx-font-weight: 800; -fx-text-fill: white;");
        Label chatStatus = new Label("");
        chatStatus.setId("chatStatus");
        chatStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #E2E8F0;");
        chatTitleBox.getChildren().addAll(chatName, chatStatus);

        Region hdrSpacer2 = new Region();
        HBox.setHgrow(hdrSpacer2, Priority.ALWAYS);
        chatHeaderBar.getChildren().addAll(chatAvatarPane, chatTitleBox, hdrSpacer2);

        ListView<HBox> chatList = new ListView<>();
        chatList.setId("chatList");
        chatList.setStyle("-fx-background-color: #0C0C0E; -fx-border-color: transparent;");
        VBox.setVgrow(chatList, Priority.ALWAYS);
        chatList.setCellFactory(lv -> new ListCell<HBox>() {
            @Override
            protected void updateItem(HBox item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setStyle("-fx-background-color: #0C0C0E; -fx-padding: 2 8;");
                } else {
                    setGraphic(item);
                    setStyle("-fx-background-color: #0C0C0E; -fx-padding: 2 8;");
                }
            }
        });

        HBox inputRow = new HBox(8);
        inputRow.setId("inputRow");
        inputRow.setPadding(new Insets(10, 20, 10, 20));
        inputRow.setStyle("-fx-background-color: #141416; -fx-border-color: rgba(255,255,255,0.08); -fx-border-width: 1 0 0 0;");
        inputRow.setAlignment(Pos.CENTER);

        TextField msgField = Ui.textField("Pilih percakapan dulu...");
        msgField.setId("msgField");
        msgField.setDisable(true);
        msgField.setStyle("-fx-background-color: #1F1F22; -fx-text-fill: #FFFFFF; -fx-prompt-text-fill: #6B6B70; -fx-background-radius: 999; -fx-border-radius: 999; -fx-padding: 11 18; -fx-border-color: rgba(255,255,255,0.08); -fx-font-size: 14px;");
        HBox.setHgrow(msgField, Priority.ALWAYS);
        msgField.setOnAction(e -> doAdminSend(msgField));

        Button sendBtn = Ui.button("Kirim", "btn-primary", e -> doAdminSend(msgField));
        sendBtn.setStyle("-fx-background-color: #006FEE; -fx-text-fill: white; -fx-background-radius: 999; -fx-padding: 11 22; -fx-font-size: 14px; -fx-font-weight: 700; -fx-cursor: hand;");

        inputRow.getChildren().addAll(msgField, sendBtn);
        rightPanel.getChildren().addAll(chatHeaderBar, chatList, inputRow);

        chatRoot.getChildren().addAll(leftPanel, rightPanel);
        contentArea.getChildren().add(chatRoot);

        clientList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (isUpdatingClientList || newVal == null) return;
            String[] parts = newVal.split("\\|", -1);
            String uid = parts[0];
            String nama = clientNames.getOrDefault(uid, "User #" + uid);

            currentChatUserId = uid;
            msgField.setDisable(false);
            msgField.setPromptText("Ketik balasan...");
            chatName.setText(nama);
            chatStatus.setText("Online");
            chatAvatarInit.setText(nama.substring(0, 1).toUpperCase());

            clientHasUnread.put(uid, false);
            final String finalUid = uid;
            new Thread(() -> {
                loadChatMessagesAsync(finalUid);
                markMessagesRead(finalUid);
            }).start();
        });

        new Thread(() -> {
            loadClientListAsync(clientList);
            javafx.application.Platform.runLater(() -> {
                if (clientList.getItems() != null && !clientList.getItems().isEmpty()) {
                    clientList.getSelectionModel().select(0);
                }
            });
        }).start();

        connectChatWebSocket(statusDot, chatStatus);
    }

    private void connectChatWebSocket(Label statusDot, Label chatStatus) {
        if (chatWsClient != null) { chatWsClient.disconnect(); chatWsClient = null; }

        chatWsClient = new com.resik.admin.service.ChatWebSocketClient(
                AppConfig.API_BASE_URL,
                msg -> javafx.application.Platform.runLater(() -> {
                    String type = String.valueOf(msg.getOrDefault("type", ""));
                    if ("NEW_MESSAGE".equals(type)) {
                        String msgUserId = msg.get("userId") != null ? String.valueOf(msg.get("userId")) : "";
                        String sender = String.valueOf(msg.getOrDefault("pengirim", ""));
                        String pesan = String.valueOf(msg.getOrDefault("pesan", ""));
                        String createdAt = msg.get("createdAt") != null ? String.valueOf(msg.get("createdAt")) : "";
                        String time = createdAt.length() > 16 ? createdAt.substring(11, 16) : createdAt;
                        clientPreviews.put(msgUserId, pesan.length() > 30 ? pesan.substring(0, 27) + "..." : pesan);
                        clientTimes.put(msgUserId, time);
                        if (!"ADMIN".equals(sender) && !msgUserId.equals(currentChatUserId)) clientHasUnread.put(msgUserId, true);
                        java.awt.Toolkit.getDefaultToolkit().beep();
                        pulseChatBubble();
                        new Thread(() -> loadClientListAsync(findClientList())).start();
                        if (msgUserId.equals(currentChatUserId)) {
                            ListView<HBox> chatList = findChatBubbleList();
                            if (chatList != null) {
                                HBox bubble = createChatBubble(pesan, time, "ADMIN".equals(sender));
                                chatList.getItems().add(bubble);
                                chatList.scrollTo(chatList.getItems().size() - 1);
                            }
                            if (!"ADMIN".equals(sender)) new Thread(() -> markMessagesRead(msgUserId)).start();
                        } else {
                            chatStatus.setText("Pesan baru dari " + clientNames.getOrDefault(msgUserId, "User #" + msgUserId));
                        }
                    }
                }),
                () -> javafx.application.Platform.runLater(() -> { statusDot.setStyle("-fx-font-size: 16px; -fx-text-fill: #22C55E;"); if (currentChatUserId != null) chatStatus.setText("Online"); }),
                () -> javafx.application.Platform.runLater(() -> { statusDot.setStyle("-fx-font-size: 16px; -fx-text-fill: #EF4444;"); chatStatus.setText("Menghubungkan..."); })
        );
        Thread wsThread = new Thread(() -> chatWsClient.connect());
        wsThread.setDaemon(true);
        wsThread.setName("ws-chat");
        wsThread.start();

        if (chatTimeline != null) chatTimeline.stop();
        chatTimeline = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(15), e -> {
                    if (chatPollingInProgress.compareAndSet(false, true)) {
                        new Thread(() -> {
                            try {
                                loadClientListAsync(findClientList());
                                if (currentChatUserId != null) loadChatMessagesAsync(currentChatUserId);
                            } finally {
                                chatPollingInProgress.set(false);
                            }
                        }).start();
                    }
                })
        );
        chatTimeline.setCycleCount(javafx.animation.Timeline.INDEFINITE);
        chatTimeline.play();
    }

    @SuppressWarnings("unchecked")
    private ListView<String> findClientList() {
        if (popupClientList != null) return popupClientList;
        return contentArea.getChildren().stream()
                .filter(n -> n instanceof HBox).map(n -> (HBox) n)
                .flatMap(hb -> hb.getChildren().stream())
                .filter(n -> n instanceof VBox).map(n -> (VBox) n)
                .flatMap(vb -> vb.getChildren().stream())
                .filter(n -> n instanceof ListView && "clientList".equals(n.getId()))
                .findFirst().map(n -> (ListView<String>) n).orElse(null);
    }

    @SuppressWarnings("unchecked")
    private void loadClientListAsync(ListView<String> clientList) {
        try {
            List<Map<String, Object>> latestChats = ApiClient.getList("/chat/latest");
            ObservableList<String> items = FXCollections.observableArrayList();
            for (Map<String, Object> m : latestChats) {
                String userId;
                String userDisplay;
                Object userObj = m.get("user");
                if (userObj instanceof Map) {
                    Map<String, Object> um = (Map<String, Object>) userObj;
                    userId = String.valueOf(um.getOrDefault("id", m.get("userId")));
                    userDisplay = String.valueOf(um.getOrDefault("nama", "User #" + userId));
                } else {
                    userId = m.get("userId") != null ? String.valueOf(m.get("userId")) : "?";
                    userDisplay = "User #" + userId;
                }
                clientNames.put(userId, userDisplay);
                String sender = String.valueOf(m.getOrDefault("pengirim", "?"));
                String preview = String.valueOf(m.getOrDefault("pesan", ""));
                if (preview.length() > 30) preview = preview.substring(0, 27) + "...";
                String time = String.valueOf(m.getOrDefault("createdAt", ""));
                if (time.length() > 16) time = time.substring(11, 16);
                clientPreviews.put(userId, preview);
                clientTimes.put(userId, time);
                Boolean isRead = (Boolean) m.get("isRead");
                boolean unread = "USER".equals(sender) && (isRead == null || !isRead);
                if (unread) clientHasUnread.put(userId, true);
                items.add(userId + "|" + userDisplay + "|" + preview + "|" + time + "|" + (clientHasUnread.getOrDefault(userId, false) ? "1" : "0"));
            }
            final ObservableList<String> finalItems = items;
            javafx.application.Platform.runLater(() -> {
                if (clientList != null) {
                    isUpdatingClientList = true;
                    try {
                        int selIdx = clientList.getSelectionModel().getSelectedIndex();
                        clientList.getItems().setAll(finalItems);
                        if (selIdx >= 0 && selIdx < finalItems.size()) {
                            clientList.getSelectionModel().select(selIdx);
                        }
                    } finally {
                        isUpdatingClientList = false;
                    }
                }
                long unreadCount = clientHasUnread.values().stream().filter(Boolean::booleanValue).count();
                unreadChat = (int) unreadCount;
                if (chatUnreadLabel != null) {
                    chatUnreadLabel.setText(String.valueOf(unreadCount));
                }
                syncSidebarBadges();
            });
        } catch (Exception e) {
            System.err.println("[Chat] loadClientListAsync error: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void loadChatMessagesAsync(String userId) {
        ListView<HBox> chatList = findChatBubbleList();
        if (chatList == null) return;
        try {
            List<Map<String, Object>> messages = ApiClient.getList("/chat/" + userId);
            ObservableList<HBox> items = FXCollections.observableArrayList();
            for (Map<String, Object> m : messages) {
                String sender = String.valueOf(m.getOrDefault("pengirim", "?"));
                String pesan = String.valueOf(m.getOrDefault("pesan", ""));
                String time = String.valueOf(m.getOrDefault("createdAt", ""));
                if (time.length() > 16) time = time.substring(11, 16);
                items.add(createChatBubble(pesan, time, "ADMIN".equals(sender)));
            }
            javafx.application.Platform.runLater(() -> {
                chatList.setItems(items);
                if (!items.isEmpty()) chatList.scrollTo(items.size() - 1);
            });
        } catch (Exception e) {
            javafx.application.Platform.runLater(() -> {
                if (chatList.getItems() == null || chatList.getItems().isEmpty())
                    chatList.setItems(FXCollections.observableArrayList(createChatBubble("Gagal memuat pesan: " + e.getMessage(), "", false)));
            });
        }
    }

    @SuppressWarnings("unchecked")
    private ListView<HBox> findChatBubbleList() {
        if (popupChatList != null) return popupChatList;
        return contentArea.getChildren().stream()
                .filter(n -> n instanceof HBox)
                .map(n -> (HBox) n)
                .flatMap(hb -> hb.getChildren().stream())
                .filter(n -> n instanceof VBox)
                .map(n -> (VBox) n)
                .flatMap(vb -> vb.getChildren().stream())
                .filter(n -> n instanceof ListView && "chatList".equals(n.getId()))
                .findFirst()
                .map(n -> (ListView<HBox>) n)
                .orElse(null);
    }

    private HBox createChatBubble(String pesan, String time, boolean fromAdmin) {
        HBox row = new HBox();
        row.setPadding(new Insets(6, 16, 6, 16));

        VBox bubble = new VBox(2);
        bubble.setMaxWidth(420);
        bubble.setPadding(new Insets(10, 14, 8, 14));

        Label msgLbl = new Label(pesan);
        msgLbl.setFont(Theme.font(15));
        msgLbl.setWrapText(true);
        msgLbl.setMaxWidth(380);

        HBox metaRow = new HBox();
        metaRow.setAlignment(Pos.CENTER_RIGHT);
        Label timeLbl = new Label(time);
        timeLbl.setFont(Theme.font(11));

        if (fromAdmin) {
            row.setAlignment(Pos.CENTER_RIGHT);
            bubble.setStyle("-fx-background-color: #006FEE; -fx-background-radius: 16 16 4 16;");
            msgLbl.setTextFill(Color.WHITE);
            timeLbl.setTextFill(Color.web("rgba(255,255,255,0.78)"));
            Label tick = new Label(" ✓✓");
            tick.setFont(Theme.font(11));
            tick.setTextFill(Color.web("#93C5FD"));
            metaRow.getChildren().addAll(timeLbl, tick);
        } else {
            row.setAlignment(Pos.CENTER_LEFT);
            bubble.setStyle("-fx-background-color: -resik-surface-2; -fx-border-color: -resik-border-default; -fx-border-width: 1; -fx-border-radius: 16 16 16 4; -fx-background-radius: 16 16 16 4;");
            msgLbl.setStyle("-fx-text-fill: -resik-text;");
            timeLbl.setStyle("-fx-text-fill: -resik-text-muted;");
            metaRow.getChildren().add(timeLbl);
        }

        bubble.getChildren().addAll(msgLbl, metaRow);
        row.getChildren().add(bubble);
        return row;
    }

    private void doAdminSend(TextField msgField) {
        String uid = currentChatUserId;
        String msg = msgField.getText().trim();
        if (uid == null || uid.isEmpty() || msg.isEmpty()) {
            CrudDialog.showInfo("Info", "Pilih percakapan dan ketik pesan.");
            return;
        }
        final String finalUid = uid;
        final String finalMsg = msg;
        msgField.clear();
        new Thread(() -> {
            try {
                Map<String, Object> body = new HashMap<>();
                body.put("userId", Long.parseLong(finalUid));
                body.put("pengirim", "ADMIN");
                body.put("pesan", finalMsg);
                ApiClient.post("/chat", body, Map.class);
                loadChatMessagesAsync(finalUid);
            } catch (Exception ex) {
                javafx.application.Platform.runLater(() ->
                        CrudDialog.showInfo("Error", "Gagal kirim: " + ex.getMessage()));
            }
        }).start();
    }

    private void markMessagesRead(String userId) {
        try {
            ApiClient.put("/chat/" + userId + "/read", null, Void.class);
        } catch (Exception ignored) { }
    }

    /* ---------------- LOKASI BANK SAMPAH ---------------- */

    private void showLokasi() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Lokasi Bank Sampah");
        contentArea.getChildren().add(pageHeader("Lokasi Bank Sampah", "Kelola lokasi bank sampah (VPS)."));

        List<Map<String, Object>> lokasiList = AppConfig.DEMO_MODE ? List.of() : ApiService.getLokasi();

        TableView<String[]> table = styledTable();
        String[][] lokasiData;
        if (lokasiList.isEmpty()) {
            lokasiData = new String[][] {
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
                            ApiService.createLokasi(vals.get("nama"), vals.get("alamat"), vals.get("jam"), vals.get("telepon"));
                            showLokasi();
                            CrudDialog.showInfo("Berhasil", "Lokasi ditambahkan ke VPS.");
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
                        Long lokasiId = sel.length > 4 && sel[4] != null && !sel[4].isEmpty() ? Long.parseLong(sel[4]) : null;
                        if (lokasiId != null && !AppConfig.DEMO_MODE) {
                            try {
                                ApiService.updateLokasi(lokasiId, vals.get("nama"), vals.get("alamat"), vals.get("jam"), vals.get("telepon"), true);
                                showLokasi();
                                CrudDialog.showInfo("Berhasil", "Lokasi diperbarui di VPS.");
                            } catch (Exception ex) {
                                CrudDialog.showInfo("Error", "Gagal update lokasi: " + ex.getMessage());
                            }
                        } else {
                            sel[0] = vals.get("nama"); sel[1] = vals.get("alamat");
                            sel[2] = vals.get("jam"); sel[3] = vals.get("telepon");
                            table.refresh();
                            CrudDialog.showInfo("Berhasil", "Lokasi diperbarui (lokal).");
                        }
                    });
                }),
                Ui.button("Hapus", "btn-danger-ghost", e -> {
                    String[] sel = table.getSelectionModel().getSelectedItem();
                    if (sel == null) { CrudDialog.showInfo("Info", "Pilih lokasi terlebih dahulu"); return; }
                    if (!CrudDialog.showDeleteConfirm(sel[0])) return;
                    Long lokasiId = sel.length > 4 && sel[4] != null && !sel[4].isEmpty() ? Long.parseLong(sel[4]) : null;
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

    /* ---------------- PROFIL ---------------- */

    private void showProfil() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Profil");
        contentArea.getChildren().add(pageHeader("Profil & Akun", "Kelola informasi akun administrator serta status sesi server."));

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
                    AppConfig.userName = namaField.getText().trim();
                    AppConfig.userEmail = emailField.getText().trim();
                    sidebar.setProfile(AppConfig.userName, AppConfig.userRole, AppConfig.userId);
                    if (!AppConfig.DEMO_MODE) {
                        String alamatVal = alamatArea.getText().trim();
                        String telpVal = telpField.getText().trim();
                        new Thread(() -> {
                            try {
                                ApiService.updateProfil(AppConfig.userName, alamatVal, telpVal);
                            } catch (Exception ignored) {
                            }
                        }, "update-profil").start();
                    }
                    recordAudit("PROFIL", "Update profil akun " + AppConfig.userName);
                    CrudDialog.showInfo("Berhasil", "Profil berhasil diperbarui.");
                    showProfil();
                }),
                Ui.button("Upload Foto", "btn-secondary", e ->
                        CrudDialog.showInfo("Info", "Fitur upload foto akan tersedia di versi mendatang."))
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
        Button logoutBtn = Ui.button("Akhiri Sesi (Keluar)", "btn-danger-ghost", e -> logout());
        logoutBtn.setMaxWidth(Double.MAX_VALUE);

        metaCard.getChildren().addAll(metaHead, metaRows, logoutBtn);

        contentArea.getChildren().add(Ui.responsiveSplit(formCard, metaCard, contentArea.widthProperty(), 860, 58.0));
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

    /** Opens complete bank sampah information including payout account. */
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
        Label foto = new Label("Foto: https://placehold.co/600x300/1A5D3A/FFF?text=Bank%20Sampah");
        foto.setStyle("-fx-font-size: 11px; -fx-text-fill: " + Theme.TEXT_SUBTLE + ";");

        box.getChildren().addAll(name, alamat, jam, telp, rek, foto);
        dialog.getDialogPane().setContent(box);

        ButtonType closeBtn = new ButtonType("Tutup", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(closeBtn);
        Button close = (Button) dialog.getDialogPane().lookupButton(closeBtn);
        if (close != null) close.getStyleClass().addAll("btn", "btn-secondary");
        dialog.showAndWait();
    }

    private java.io.File chooseExportFile(String title, String defaultFileName, String extDesc, String extPattern) {
        javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
        fc.setTitle(title);
        fc.setInitialFileName(defaultFileName);
        java.io.File desktopDir = new java.io.File(System.getProperty("user.home"), "Desktop");
        fc.setInitialDirectory(desktopDir.isDirectory() ? desktopDir : new java.io.File(System.getProperty("user.home")));
        fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter(extDesc, extPattern));
        return fc.showSaveDialog(view.getScene().getWindow());
    }

    private void pilihFileGambar(String judul) {
        javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
        fc.setTitle(judul);
        fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("Gambar (PNG, JPG, JPEG)", "*.png", "*.jpg", "*.jpeg"));
        java.io.File file = fc.showOpenDialog(view.getScene().getWindow());
        if (file == null) return;
        try {
            java.nio.file.Path dir = java.nio.file.Paths.get("uploads");
            java.nio.file.Files.createDirectories(dir);
            java.nio.file.Path target = dir.resolve(System.currentTimeMillis() + "-" + file.getName());
            java.nio.file.Files.copy(file.toPath(), target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            CrudDialog.showInfo("Upload berhasil", "File tersimpan di:\n" + target.toAbsolutePath());
        } catch (Exception ex) {
            CrudDialog.showInfo("Error", "Gagal menyimpan file: " + ex.getMessage());
        }
    }

    private TableView<String[]> quickTable(String[] headers, String[][] rows) {
        return quickTable(headers, FXCollections.observableArrayList(Arrays.asList(rows)));
    }

    private TableView<String[]> quickTable(String[] headers, ObservableList<String[]> items) {
        TableView<String[]> table = styledTable();
        for (int i = 0; i < headers.length; i++) {
            final int idx = i;
            String h = headers[i];
            TableColumn<String[], String> col = new TableColumn<>(h);
            col.setCellValueFactory(data -> new SimpleStringProperty(
                    idx < data.getValue().length ? data.getValue()[idx] : ""));
            String lower = h.toLowerCase(Locale.ROOT);
            if ("status".equals(lower) || "aksi".equals(lower) || "kategori".equals(lower)) {
                Ui.statusColumn(col);
            } else if ("id".equals(lower)) {
                Ui.monoColumn(col, true);
                col.setMaxWidth(84);
            } else if (lower.contains("harga") || lower.contains("margin") || lower.contains("pendapatan") || lower.contains("pencairan")) {
                Ui.moneyColumn(col, true);
            }
            table.getColumns().add(col);
        }
        table.setItems(items);
        return table;
    }

    private void showVerifikasi() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Verifikasi & Approval");
        contentArea.getChildren().add(pageHeader("Verifikasi & Approval", "Approve akun Bank Sampah dan masyarakat sebelum aktif."));

        TableView<String[]> bank = quickTable(
                new String[]{"ID", "Nama Bank Sampah", "KTP", "Foto Bank", "Rekening", "Status"},
                verifBankRows);

        FlowPane bar = Ui.toolbar();
        bar.getChildren().add(Ui.button("Preview", "btn-secondary", e -> {
            String[] sel = bank.getSelectionModel().getSelectedItem();
            if (sel == null) {
                CrudDialog.showInfo("Info", "Pilih akun bank sampah terlebih dahulu.");
                return;
            }
            CrudDialog.showInfo("Detail " + sel[1],
                    "KTP: " + sel[2] + "\nFoto Bank: " + sel[3] + "\nRekening Pencairan: " + sel[4] + "\nStatus: " + sel[5]);
        }));
        bar.getChildren().add(Ui.button("Upload KTP/Foto", "btn-secondary", e -> pilihFileGambar("Upload KTP atau Foto Bank Sampah")));
        bar.getChildren().add(Ui.button("Approve", "btn-primary", e -> {
            String[] sel = bank.getSelectionModel().getSelectedItem();
            if (sel == null) {
                CrudDialog.showInfo("Info", "Pilih akun bank sampah terlebih dahulu.");
                return;
            }
            try {
                ApiService.post("/admin/verifikasi/bank/" + sel[0] + "/approve", Map.of("status", "AKTIF"));
            } catch (Exception ignored) {
                // offline demo — tetap update lokal
            }
            sel[5] = "AKTIF";
            recordAudit("APPROVE", "Approve " + sel[1]);
            bank.refresh();
            CrudDialog.showInfo("Approval", "Akun " + sel[1] + " disetujui dan sekarang aktif.");
        }));
        bar.getChildren().add(Ui.button("Tolak", "btn-danger-ghost", e -> {
            String[] sel = bank.getSelectionModel().getSelectedItem();
            if (sel == null) {
                CrudDialog.showInfo("Info", "Pilih akun bank sampah terlebih dahulu.");
                return;
            }
            try {
                ApiService.post("/admin/verifikasi/bank/" + sel[0] + "/reject", Map.of("status", "DITOLAK"));
            } catch (Exception ignored) {
                // offline demo — tetap update lokal
            }
            sel[5] = "DITOLAK";
            recordAudit("REJECT", "Tolak " + sel[1]);
            bank.refresh();
            CrudDialog.showInfo("Approval", "Akun " + sel[1] + " ditolak.");
        }));
        contentArea.getChildren().add(Ui.tableCard(
                "Pengajuan Bank Sampah",
                "Verifikasi dokumen KTP, foto lokasi, dan rekening pencairan",
                Ui.badge(verifBankRows.size() + " Pengajuan", Theme.neutral()),
                bar, bank));

        TableView<String[]> users = quickTable(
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

    private void showManajemenBank() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Manajemen Bank Sampah");
        contentArea.getChildren().add(pageHeader("Manajemen Bank Sampah", "Status aktif, rating, batas layanan, dan komisi platform."));
        TableView<String[]> table = quickTable(
                new String[]{"Nama", "Rating", "Batas Layanan/hari", "Komisi", "Status"},
                bankManageRows);
        FlowPane bar = Ui.toolbar();
        bar.getChildren().add(Ui.button("Edit Komisi", "btn-secondary", e -> {
            String[] sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                CrudDialog.showInfo("Info", "Pilih bank sampah terlebih dahulu.");
                return;
            }
            CrudDialog.showForm("Edit Komisi — " + sel[0], "Simpan",
                    List.of(
                            new CrudDialog.FormField("komisi", "Komisi (%)", sel[3]),
                            new CrudDialog.FormField("batas", "Batas Layanan/hari", sel[2])
                    ), null
            ).ifPresent(vals -> {
                sel[3] = vals.get("komisi");
                sel[2] = vals.get("batas");
                recordAudit("UPDATE", "Ubah komisi " + sel[0] + " menjadi " + sel[3]);
                table.refresh();
                CrudDialog.showInfo("Berhasil", "Komisi dan batas layanan diperbarui.");
            });
        }));
        bar.getChildren().add(Ui.button("Nonaktifkan", "btn-danger-ghost", e -> {
            String[] sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                CrudDialog.showInfo("Info", "Pilih bank sampah terlebih dahulu.");
                return;
            }
            sel[4] = "AKTIF".equals(sel[4]) ? "NONAKTIF" : "AKTIF";
            recordAudit("STATUS", "Ubah status " + sel[0] + " menjadi " + sel[4]);
            table.refresh();
        }));
        contentArea.getChildren().add(Ui.tableCard(
                "Daftar Unit Bank Sampah",
                "Kelola komisi platform, kapasitas harian, dan status aktif",
                Ui.badge(bankManageRows.size() + " Unit", Theme.neutral()),
                bar, table));
    }

    private void showAuditLog() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Audit Log");
        contentArea.getChildren().add(pageHeader("Audit Log", "Riwayat aksi admin & perubahan transaksi tersimpan di database."));
        TableView<String[]> table = quickTable(
                new String[]{"Waktu", "Admin", "Aksi", "Detail"},
                auditLogRows);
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
                    javafx.application.Platform.runLater(() -> auditLogRows.setAll(mapped));
                }
            }, "load-audit-logs").start();
        }
    }

    private void showTimbangan() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Input Timbangan");
        contentArea.getChildren().add(pageHeader("Input Timbangan", "Konfirmasi hasil timbang dan upload foto bukti."));

        ObservableList<String[]> timbangRows = FXCollections.observableArrayList();
        for (Penjemputan p : penjemputanData) {
            String idStr = "#" + String.format("%03d", p.getId());
            String nama = namaMasyarakat(p);
            String kat = "CAMPURAN";
            String est = "-";
            String act = "-";
            if (p.getDetailList() != null && !p.getDetailList().isEmpty()) {
                Penjemputan.DetailPenjemputan d = p.getDetailList().get(0);
                if (d.getSampah() != null && d.getSampah().getKategori() != null) {
                    kat = d.getSampah().getKategori();
                }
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
        if (timbangRows.isEmpty()) {
            timbangRows.addAll(
                    new String[]{"#004", "Rina Marlina", "ORGANIK", "2 kg", "2.4 kg", "SELESAI", "4"},
                    new String[]{"#005", "Dewi Anggraini", "ANORGANIK", "3 kg", "2.8 kg", "DIPROSES", "5"},
                    new String[]{"#006", "Andi Saputra", "B3", "1 kg", "-", "MENUNGGU", "6"}
            );
        }

        TableView<String[]> table = quickTable(
                new String[]{"ID", "Nama Masyarakat", "Kategori", "Estimasi", "Hasil Timbang", "Status"},
                timbangRows);
        FlowPane bar = Ui.toolbar();
        bar.getChildren().add(Ui.button("Input Hasil", "btn-primary", e -> {
            String[] sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) {
                CrudDialog.showInfo("Info", "Pilih data penjemputan terlebih dahulu.");
                return;
            }
            String initWeight = "-".equals(sel[4]) ? "" : sel[4].replace(" kg", "").replace(",", ".");
            CrudDialog.showForm("Input Hasil Timbangan — " + sel[0], "Simpan",
                    List.of(
                            new CrudDialog.FormField("hasil", "Hasil Timbang (kg)", initWeight.isEmpty() ? "2.5" : initWeight),
                            new CrudDialog.FormField("foto", "Catatan / Bukti Timbang", "Terverifikasi timbangan digital")
                    ), null
            ).ifPresent(vals -> {
                String rawWeight = vals.getOrDefault("hasil", "0").replace("kg", "").replace(",", ".").trim();
                BigDecimal beratVal;
                try {
                    beratVal = new BigDecimal(rawWeight);
                } catch (Exception ex) {
                    CrudDialog.showInfo("Error", "Masukkan angka berat timbangan yang valid.");
                    return;
                }
                sel[4] = beratVal + " kg";
                sel[5] = "SELESAI";
                table.refresh();
                long pid = 0L;
                try {
                    pid = Long.parseLong(sel.length > 6 ? sel[6] : sel[0].replace("#", ""));
                } catch (Exception ignored) {
                }
                final long targetPid = pid;
                for (Penjemputan p : penjemputanData) {
                    if (p.getId() != null && p.getId() == targetPid) {
                        p.setStatus("SELESAI");
                        if (!AppConfig.DEMO_MODE) {
                            new Thread(() -> {
                                try {
                                    if (p.getDetailList() != null && !p.getDetailList().isEmpty() && p.getDetailList().get(0).getId() != null) {
                                        List<Map<String, Object>> details = new ArrayList<>();
                                        for (Penjemputan.DetailPenjemputan d : p.getDetailList()) {
                                            if (d.getId() != null) {
                                                details.add(Map.of("detailId", d.getId(), "beratAktual", beratVal));
                                            }
                                        }
                                        if (!details.isEmpty()) {
                                            ApiService.timbangSampah(Map.of("penjemputanId", p.getId(), "details", details));
                                        } else {
                                            ApiService.updatePenjemputanStatus(p.getId(), "SELESAI");
                                        }
                                    } else {
                                        ApiService.updatePenjemputanStatus(p.getId(), "SELESAI");
                                    }
                                    List<Penjemputan> refreshed = ApiService.getPenjemputan();
                                    javafx.application.Platform.runLater(() -> {
                                        if (!refreshed.isEmpty()) penjemputanData.setAll(refreshed);
                                    });
                                } catch (Exception ignored) {
                                }
                            }, "timbang-sampah").start();
                        }
                        break;
                    }
                }
                recordAudit("TIMBANG", "Input hasil timbang " + sel[0] + " = " + sel[4]);
                CrudDialog.showInfo("Berhasil", "Timbangan tersimpan (" + sel[4] + ") dan saldo masyarakat bertambah.");
            });
        }));
        bar.getChildren().add(Ui.button("Upload Foto Bukti", "btn-secondary", e -> pilihFileGambar("Upload Foto Bukti Timbangan")));
        contentArea.getChildren().add(Ui.tableCard(
                "Antrean & Hasil Timbangan",
                "Pilih baris penjemputan untuk mencatat berat aktual dan mengkredit saldo",
                Ui.badge(timbangRows.size() + " Data", Theme.neutral()),
                bar, table));
    }

    private void showStokSampah() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Stok Sampah");
        contentArea.getChildren().add(pageHeader("Stok Sampah", "Akumulasi kg per kategori, siap jual ke pengepul."));
        contentArea.getChildren().add(Ui.summaryStrip(List.of(
                new Ui.StripMetric("Total Stok Tersimpan", "2.450 kg", "siap dijual ke mitra pengepul", null),
                new Ui.StripMetric("Estimasi Total Margin", "Rp 1.172.000", "akumulasi 4 kategori", "-resik-success-text"),
                new Ui.StripMetric("Kategori Terbesar", "Organik (50.6%)", "1.240 kg stok aktif", "#3B82F6")
        ), contentArea.widthProperty()));

        TableView<String[]> table = quickTable(
                new String[]{"Kategori", "Total kg", "Harga beli/kg", "Harga jual/kg", "Margin"},
                new String[][]{
                        {"ORGANIK", "1.240", "Rp 1.000", "Rp 1.400", "Rp 496.000"},
                        {"ANORGANIK", "860", "Rp 2.500", "Rp 3.200", "Rp 602.000"},
                        {"B3", "40", "Rp 500", "Rp 800", "Rp 12.000"},
                        {"RESIDU", "310", "Rp 300", "Rp 500", "Rp 62.000"}
                });
        FlowPane bar = Ui.toolbar();
        bar.getChildren().add(Ui.button("Jual ke Pengepul", "btn-primary", e -> CrudDialog.showInfo("Info", "Pilih pengepul dan buat nota penjualan.")));
        contentArea.getChildren().add(Ui.tableCard(
                "Inventaris Stok Sampah",
                "Estimasi margin penjualan ke mitra pengepul per kategori",
                Ui.badge("4 Kategori", Theme.neutral()), bar, table));
    }

    private void showLaporanBank() {
        contentArea.getChildren().clear();
        titleBar.setPageTitle("Laporan Bank");
        contentArea.getChildren().add(pageHeader("Laporan Bank", "Performa bank sampah per periode."));
        contentArea.getChildren().add(Ui.summaryStrip(List.of(
                new Ui.StripMetric("Setoran Bulan Ini", "87", "+22 minggu ini", null),
                new Ui.StripMetric("Total Volume", "410 kg", "96 kg minggu ini", "#F59E0B"),
                new Ui.StripMetric("Pendapatan Bulan Ini", "Rp 1.102.000", "Rp 1.000.000 telah dicairkan", "-resik-success-text")
        ), contentArea.widthProperty()));
        TableView<String[]> table = quickTable(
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

    /** Navigates programmatically to a section id (used for deep links and verification). */
    public void navigateTo(String id) {
        sidebar.select(id);
        switch (id) {
            case "penjemputan" -> showPenjemputan();
            case "laporan" -> showLaporanHarian();
            case "dompet" -> showDompet();
            case "leaderboard" -> showLeaderboard();
            case "sampah" -> showSampah();
            case "profil" -> showProfil();
            case "riwayat" -> showRiwayatSetoran();
            case "users" -> showUsers();
            default -> showDashboard();
        }
    }

    public VBox getView() {
        return view;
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
