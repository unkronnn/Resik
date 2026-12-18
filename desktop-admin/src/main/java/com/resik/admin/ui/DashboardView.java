package com.resik.admin.ui;

import com.resik.admin.config.AppConfig;
import com.resik.admin.model.Penjemputan;
import com.resik.admin.service.ApiService;
import com.resik.admin.service.AuthService;
import com.resik.admin.service.DummyData;
import com.resik.admin.ui.design.AppTitleBar;
import com.resik.admin.ui.design.GlassCanvas;
import com.resik.admin.ui.design.Icon;
import com.resik.admin.ui.design.Sidebar;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.Ui;
import com.resik.admin.ui.design.WindowChrome;
import com.resik.admin.ui.panels.ChatPanel;
import com.resik.admin.ui.panels.DashboardContext;
import com.resik.admin.ui.panels.DashboardOverviewPanel;
import com.resik.admin.ui.panels.DompetPanel;
import com.resik.admin.ui.panels.LaporanPanel;
import com.resik.admin.ui.panels.PenjemputanPanel;
import com.resik.admin.ui.panels.SampahPanel;
import com.resik.admin.ui.panels.UsersLokasiPanel;
import javafx.animation.ScaleTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Slim desktop workspace coordinator assembling the unified frameless titlebar,
 * responsive collapsible sidebar rail, live VPS data loader, and modular feature panels
 * under {@code com.resik.admin.ui.panels}.
 */
public class DashboardView {

    private final VBox view;
    private final ScrollPane contentScroll;
    private final VBox contentArea;
    private final Sidebar sidebar;
    private final AppTitleBar titleBar;

    private final ObservableList<Penjemputan> penjemputanData = FXCollections.observableArrayList();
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
    private final ObservableList<String[]> auditLogRows = FXCollections.observableArrayList();

    private final DashboardContext ctx;
    private final DashboardOverviewPanel overviewPanel;
    private final PenjemputanPanel penjemputanPanel;
    private final LaporanPanel laporanPanel;
    private final SampahPanel sampahPanel;
    private final DompetPanel dompetPanel;
    private final ChatPanel chatPanel;
    private final UsersLokasiPanel usersLokasiPanel;

    private Label chatUnreadLabel;
    private StackPane chatBubbleWrap;

    public DashboardView() {
        this(null);
    }

    public DashboardView(Stage stage) {
        view = new VBox(0);
        view.getStyleClass().add("app-window");
        Theme.bindRoot(view);

        contentArea = new VBox(16);
        contentArea.setPadding(new Insets(22, 28, 28, 28));
        contentArea.setMinWidth(0);
        contentArea.setMaxWidth(Double.MAX_VALUE);

        contentScroll = Ui.scroll(contentArea);
        contentScroll.setFitToWidth(true);

        sidebar = new Sidebar();
        titleBar = createTitleBar(stage);

        ctx = new DashboardContext(
                view, contentScroll, contentArea, sidebar, titleBar,
                penjemputanData, verifBankRows, bankManageRows, auditLogRows);

        overviewPanel = new DashboardOverviewPanel(ctx);
        penjemputanPanel = new PenjemputanPanel(ctx);
        laporanPanel = new LaporanPanel(ctx);
        sampahPanel = new SampahPanel(ctx);
        dompetPanel = new DompetPanel(ctx);
        chatPanel = new ChatPanel(ctx, this::onChatUnreadUpdated, this::pulseChatBubble);
        usersLokasiPanel = new UsersLokasiPanel(ctx);

        ctx.setOnReloadData(this::loadInitialDataAsync);
        ctx.setOnSyncBadges(this::syncSidebarBadges);
        ctx.setOnLogout(this::logout);
        ctx.setOnNavigate(this::navigateTo);
        ctx.setOnShowPenjemputanDetail(penjemputanPanel::showDetail);

        configureSidebarItems();

        StackPane workspaceStack = new StackPane();
        VBox.setVgrow(workspaceStack, Priority.ALWAYS);
        workspaceStack.getChildren().add(new GlassCanvas());

        BorderPane shell = new BorderPane();
        shell.setStyle("-fx-background-color: transparent;");
        shell.setLeft(sidebar);
        shell.setCenter(contentScroll);
        workspaceStack.getChildren().add(shell);

        view.getChildren().addAll(titleBar, workspaceStack);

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

        sidebar.setStatus(AppConfig.DEMO_MODE ? "Mode Demo" : "Online · VPS", true);
        syncSidebarBadges();
        navigateTo("dashboard");
        loadInitialDataAsync();
        chatPanel.startGlobalSync();
    }

    private void configureSidebarItems() {
        String role = AppConfig.userRole == null ? "ADMIN" : AppConfig.userRole.toUpperCase();
        boolean isBankRole = "BANK_SAMPAH".equals(role) || "PETUGAS".equals(role);

        sidebar.addSection("Ringkasan");
        sidebar.addItem("dashboard", "Dashboard", Icon.DASHBOARD, overviewPanel::show);

        sidebar.addSection("Operasional");
        sidebar.addItem("penjemputan", "Penjemputan", Icon.PICKUP, penjemputanPanel::show);
        sidebar.addItem("jadwal", "Jadwal Penjemputan", Icon.RIWAYAT, penjemputanPanel::showJadwal);
        if (isBankRole) {
            sidebar.addItem("timbangan", "Input Timbangan", Icon.TIMBANG, penjemputanPanel::showTimbangan);
            sidebar.addItem("stok", "Stok Sampah", Icon.SAMPAH, sampahPanel::showStokSampah);
        } else {
            sidebar.addItem("verifikasi", "Verifikasi & Approval", Icon.USERS, usersLokasiPanel::showVerifikasi);
            sidebar.addItem("bankmanage", "Bank Sampah", Icon.LOKASI, usersLokasiPanel::showManajemenBank);
        }

        sidebar.addSection("Data");
        sidebar.addItem("sampah", "Data Sampah", Icon.SAMPAH, sampahPanel::show);
        sidebar.addItem("edukasi", "Edukasi Sampah", Icon.EDUKASI, sampahPanel::showEdukasi);
        sidebar.addItem("lokasi", "Lokasi Bank Sampah", Icon.LOKASI, usersLokasiPanel::showLokasi);

        sidebar.addSection("Komunikasi");
        sidebar.addItem("chat", "Chat Client", Icon.CHAT, chatPanel::show);

        sidebar.addSection("Keuangan");
        sidebar.addItem("dompet", "Dompet Digital", Icon.WALLET, dompetPanel::show);
        sidebar.addItem("leaderboard", "Leaderboard", Icon.LEADERBOARD, dompetPanel::showLeaderboard);
        sidebar.addItem("laporan", "Laporan Periode", Icon.LAPORAN, laporanPanel::show);
        sidebar.addItem("riwayat", "Riwayat Setoran", Icon.RIWAYAT, laporanPanel::showRiwayatSetoran);
        if (isBankRole) {
            sidebar.addItem("laporanbank", "Laporan Bank", Icon.LAPORAN, laporanPanel::showLaporanBank);
        }

        sidebar.addSection("Sistem");
        if (!isBankRole) {
            sidebar.addItem("users", "Manajemen User", Icon.USERS, usersLokasiPanel::showUsers);
            sidebar.addItem("audit", "Audit Log", Icon.RIWAYAT, usersLokasiPanel::showAuditLog);
        }
        sidebar.addItem("profil", "Profil", Icon.PROFIL, usersLokasiPanel::showProfil);

        sidebar.setProfile(AppConfig.userName, AppConfig.userRole, AppConfig.userId);
        sidebar.setOnProfileClick(() -> navigateTo("profil"));
        sidebar.setOnLogoutClick(this::logout);
        sidebar.select("dashboard");
    }

    private AppTitleBar createTitleBar(Stage stage) {
        AppTitleBar bar = new AppTitleBar();
        if (stage != null) {
            bar.bindStage(stage);
        }
        String role = AppConfig.userRole == null ? "ADMIN" : AppConfig.userRole.toUpperCase();
        bar.setWorkspaceContext("BANK_SAMPAH".equals(role) || "PETUGAS".equals(role) ? "Bank Sampah" : "Admin");
        bar.setPageTitle("Dashboard");
        bar.setStatus(AppConfig.DEMO_MODE ? "Mode Demo" : "Online · VPS", true);
        bar.addRightAction(titlebarChatPill());
        return bar;
    }

    private Node titlebarChatPill() {
        HBox pill = new HBox(6);
        pill.setAlignment(Pos.CENTER);
        pill.getStyleClass().add("titlebar-chat-pill");

        Label text = new Label("Pesan");
        text.getStyleClass().add("titlebar-chat-label");

        chatUnreadLabel = new Label("0");
        chatUnreadLabel.setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #FFFFFF;");
        Circle dot = new Circle(7.5, Color.web("#006FEE"));
        StackPane badge = new StackPane(dot, chatUnreadLabel);
        badge.setMinSize(16, 16);
        badge.setMaxSize(16, 16);

        pill.getChildren().addAll(Icon.CHAT.node(12.5, Color.web("#A1A1AA")), text, badge);
        pill.setOnMouseClicked(e -> chatPanel.showPopup());
        Tooltip.install(pill, new Tooltip("Buka jendela Chat Client"));

        chatBubbleWrap = new StackPane(pill);
        return chatBubbleWrap;
    }

    private void onChatUnreadUpdated(int count) {
        if (chatUnreadLabel != null) chatUnreadLabel.setText(String.valueOf(count));
        syncSidebarBadges();
    }

    private void pulseChatBubble() {
        if (chatBubbleWrap == null) return;
        ScaleTransition st = new ScaleTransition(Duration.millis(170), chatBubbleWrap);
        st.setFromX(1.0); st.setFromY(1.0);
        st.setToX(1.10); st.setToY(1.10);
        st.setAutoReverse(true);
        st.setCycleCount(2);
        st.play();
    }

    private void syncSidebarBadges() {
        int totalPickups = penjemputanData.size();
        int users = AppConfig.DEMO_MODE
                ? (ctx.totalUserCount() > 0 ? ctx.totalUserCount() : DummyData.getStats().getOrDefault("TOTAL_USER", 0))
                : ctx.totalUserCount();
        int pendingVerif = 0;
        for (String[] row : verifBankRows) {
            if (row.length > 5 && "MENUNGGU".equalsIgnoreCase(row[5])) pendingVerif++;
        }
        sidebar.setTelemetryCounts(totalPickups, users);
        sidebar.setBadge("penjemputan", totalPickups > 0 ? String.valueOf(totalPickups) : null, false);
        int unread = chatPanel != null ? chatPanel.unreadCount() : 0;
        sidebar.setBadge("chat", unread > 0 ? String.valueOf(unread) : null, unread > 0);
        sidebar.setBadge("verifikasi", pendingVerif > 0 ? String.valueOf(pendingVerif) : null, false);
    }

    /**
     * Loads live operational data from the VPS backend via {@link ApiService}.
     * Never silently replaces live server data with {@link DummyData} when {@code DEMO_MODE == false}.
     */
    private void loadInitialDataAsync() {
        Thread t = new Thread(() -> {
            List<Penjemputan> list;
            int userCount;
            boolean online = true;
            if (AppConfig.DEMO_MODE) {
                list = DummyData.getPenjemputanList();
                userCount = DummyData.getStats().getOrDefault("TOTAL_USER", 0);
            } else {
                list = ApiService.getPenjemputan();
                List<Map<String, Object>> users = ApiService.getUsers();
                userCount = users.size();
                if (list.isEmpty() && users.isEmpty()) {
                    online = false;
                }
            }
            final List<Penjemputan> finalList = list;
            final int finalUserCount = userCount;
            final boolean isOnline = online;
            Platform.runLater(() -> {
                penjemputanData.setAll(finalList);
                ctx.setTotalUserCount(finalUserCount);
                if (AppConfig.DEMO_MODE) {
                    sidebar.setStatus("Mode Demo", true);
                    titleBar.setStatus("Mode Demo", true);
                } else {
                    String statusTxt = isOnline ? "Online · VPS" : "Offline · VPS";
                    sidebar.setStatus(statusTxt, isOnline);
                    titleBar.setStatus(statusTxt, isOnline);
                }
                syncSidebarBadges();
                if ("dashboard".equals(sidebar.activeId())) {
                    overviewPanel.show();
                }
            });
        }, "desktop-init-load");
        t.setDaemon(true);
        t.start();
    }

    private void logout() {
        chatPanel.disconnect();
        AuthService.logout();

        Stage stage = (Stage) view.getScene().getWindow();
        WindowChrome chrome = WindowChrome.of(stage);
        LoginView loginView = new LoginView(stage);

        Rectangle2D vb = Screen.getPrimary().getVisualBounds();
        double w = Math.min(1120, Math.max(820, vb.getWidth() - 100));
        double h = Math.min(700, Math.max(580, vb.getHeight() - 100));

        Scene scene = new Scene(loginView.getView(), w, h,
                Color.web(Theme.isDarkMode() ? Theme.CANVAS_TOP : Theme.CANVAS_LIGHT));
        Theme.darkModeProperty().addListener((obs, o, dark) ->
                scene.setFill(Color.web(dark ? Theme.CANVAS_TOP : Theme.CANVAS_LIGHT)));
        var css = getClass().getResource("/style.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());

        chrome.setMinSize(680, 520);
        chrome.attachScene(scene, loginView.getView());
        stage.setScene(scene);
        stage.setTitle("Resik — Bank Sampah Digital");
        chrome.centerWithSize(w, h);
    }

    /** Routes navigation cleanly to the modular panel matching {@code id}, enforcing RBAC. */
    public void navigateTo(String id) {
        if (!AuthService.canAccessRoute(id)) {
            CrudDialog.showInfo("Akses Dibatasi", "Menu ini hanya tersedia untuk peran ADMIN.");
            sidebar.select("dashboard");
            overviewPanel.show();
            return;
        }
        sidebar.select(id);
        switch (id) {
            case "penjemputan" -> penjemputanPanel.show();
            case "jadwal" -> penjemputanPanel.showJadwal();
            case "timbangan" -> penjemputanPanel.showTimbangan();
            case "laporan" -> laporanPanel.show();
            case "riwayat" -> laporanPanel.showRiwayatSetoran();
            case "laporanbank" -> laporanPanel.showLaporanBank();
            case "sampah" -> sampahPanel.show();
            case "edukasi" -> sampahPanel.showEdukasi();
            case "stok" -> sampahPanel.showStokSampah();
            case "dompet" -> dompetPanel.show();
            case "leaderboard" -> dompetPanel.showLeaderboard();
            case "chat" -> chatPanel.show();
            case "users" -> usersLokasiPanel.showUsers();
            case "lokasi" -> usersLokasiPanel.showLokasi();
            case "profil" -> usersLokasiPanel.showProfil();
            case "verifikasi" -> usersLokasiPanel.showVerifikasi();
            case "bankmanage" -> usersLokasiPanel.showManajemenBank();
            case "audit" -> usersLokasiPanel.showAuditLog();
            default -> overviewPanel.show();
        }
    }

    /** Programmatically applies a period filter on {@link LaporanPanel}. */
    public void openLaporanFiltered(LocalDate mulai, LocalDate akhir) {
        sidebar.select("laporan");
        laporanPanel.applyPeriodFilter(mulai, akhir);
    }

    public VBox getView() {
        return view;
    }
}
