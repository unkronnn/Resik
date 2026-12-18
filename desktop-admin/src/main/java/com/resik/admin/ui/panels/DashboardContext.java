package com.resik.admin.ui.panels;

import com.resik.admin.config.AppConfig;
import com.resik.admin.model.Penjemputan;
import com.resik.admin.service.AuthService;
import com.resik.admin.service.LaporanService;
import com.resik.admin.ui.CrudDialog;
import com.resik.admin.ui.design.AppTitleBar;
import com.resik.admin.ui.design.Icon;
import com.resik.admin.ui.design.PageHeader;
import com.resik.admin.ui.design.Sidebar;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.Ui;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Arrays;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Shared state, navigation callbacks, and UI helpers injected into every modular panel.
 * Eliminates God-Class coupling by giving each panel explicit access only to what it needs.
 */
public final class DashboardContext {

    private final VBox rootView;
    private final ScrollPane contentScroll;
    private final VBox contentArea;
    private final Sidebar sidebar;
    private final AppTitleBar titleBar;
    private final ObservableList<Penjemputan> penjemputanData;
    private final ObservableList<String[]> verifBankRows;
    private final ObservableList<String[]> bankManageRows;
    private final ObservableList<String[]> auditLogRows;

    private int totalUserCount = 0;
    private Runnable onReloadData = () -> {};
    private Runnable onSyncBadges = () -> {};
    private Runnable onLogout = () -> {};
    private Consumer<String> onNavigate = id -> {};
    private Consumer<Penjemputan> onShowPenjemputanDetail = p -> {};

    public DashboardContext(
            VBox rootView,
            ScrollPane contentScroll,
            VBox contentArea,
            Sidebar sidebar,
            AppTitleBar titleBar,
            ObservableList<Penjemputan> penjemputanData,
            ObservableList<String[]> verifBankRows,
            ObservableList<String[]> bankManageRows,
            ObservableList<String[]> auditLogRows) {
        this.rootView = rootView;
        this.contentScroll = contentScroll;
        this.contentArea = contentArea;
        this.sidebar = sidebar;
        this.titleBar = titleBar;
        this.penjemputanData = penjemputanData;
        this.verifBankRows = verifBankRows;
        this.bankManageRows = bankManageRows;
        this.auditLogRows = auditLogRows;
    }

    public VBox rootView() { return rootView; }
    public ScrollPane contentScroll() { return contentScroll; }
    public VBox contentArea() { return contentArea; }
    public Sidebar sidebar() { return sidebar; }
    public AppTitleBar titleBar() { return titleBar; }
    public ObservableList<Penjemputan> penjemputanData() { return penjemputanData; }
    public ObservableList<String[]> verifBankRows() { return verifBankRows; }
    public ObservableList<String[]> bankManageRows() { return bankManageRows; }
    public ObservableList<String[]> auditLogRows() { return auditLogRows; }

    public int totalUserCount() { return totalUserCount; }
    public void setTotalUserCount(int count) { this.totalUserCount = Math.max(0, count); }

    public void setOnReloadData(Runnable r) { this.onReloadData = r; }
    public void setOnSyncBadges(Runnable r) { this.onSyncBadges = r; }
    public void setOnLogout(Runnable r) { this.onLogout = r; }
    public void setOnNavigate(Consumer<String> c) { this.onNavigate = c; }
    public void setOnShowPenjemputanDetail(Consumer<Penjemputan> c) { this.onShowPenjemputanDetail = c; }

    public void reloadData() { onReloadData.run(); }
    public void syncBadges() { onSyncBadges.run(); }
    public void logout() { onLogout.run(); }
    public void navigateTo(String sectionId) { onNavigate.accept(sectionId); }
    public void showPenjemputanDetail(Penjemputan p) { onShowPenjemputanDetail.accept(p); }

    public boolean isAdmin() { return AuthService.isAdmin(); }
    public boolean isPetugas() { return AuthService.isPetugas(); }

    /**
     * Disables an admin-only action button for non-admin roles (PETUGAS / BANK_SAMPAH)
     * with a clear lock icon indicator and explanatory tooltip.
     */
    public void restrictToAdmin(Button button, String reason) {
        if (button == null || isAdmin()) return;
        button.setDisable(true);
        button.setOpacity(0.48);
        button.setGraphic(Icon.LOCK.node(12, Color.web("#A1A1AA")));
        button.setGraphicTextGap(6);
        Tooltip.install(button, new Tooltip("Khusus Admin: " + reason));
    }

    public Label roleRestrictedBadge(String text) {
        return Ui.badge(text, Theme.WARNING, Theme.WARNING_SOFT, Theme.WARNING_BORDER);
    }

    public void recordAudit(String aksi, String detail) {
        String admin = AppConfig.userName != null ? AppConfig.userName : "Administrator";
        auditLogRows.add(0, new String[]{LocalDate.now().toString(), admin, aksi, detail});
    }

    public PageHeader pageHeader(String title, String description) {
        return new PageHeader(title, description);
    }

    public <T> TableView<T> styledTable() {
        return Ui.table();
    }

    public TableView<String[]> quickTable(String[] headers, String[][] rows) {
        return quickTable(headers, FXCollections.observableArrayList(Arrays.asList(rows)));
    }

    public TableView<String[]> quickTable(String[] headers, ObservableList<String[]> items) {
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
            } else if (lower.contains("harga") || lower.contains("margin")
                    || lower.contains("pendapatan") || lower.contains("pencairan")) {
                Ui.moneyColumn(col, true);
            }
            table.getColumns().add(col);
        }
        table.setItems(items);
        return table;
    }

    public File chooseExportFile(String title, String defaultFileName, String extDesc, String extPattern) {
        FileChooser fc = new FileChooser();
        fc.setTitle(title);
        fc.setInitialFileName(defaultFileName);
        File desktopDir = new File(System.getProperty("user.home"), "Desktop");
        fc.setInitialDirectory(desktopDir.isDirectory() ? desktopDir : new File(System.getProperty("user.home")));
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(extDesc, extPattern));
        return fc.showSaveDialog(rootView.getScene().getWindow());
    }

    public void pilihFileGambar(String judul) {
        FileChooser fc = new FileChooser();
        fc.setTitle(judul);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Gambar (PNG, JPG, JPEG)", "*.png", "*.jpg", "*.jpeg"));
        File file = fc.showOpenDialog(rootView.getScene().getWindow());
        if (file == null) return;
        try {
            Path dir = Paths.get("uploads");
            Files.createDirectories(dir);
            Path target = dir.resolve(System.currentTimeMillis() + "-" + file.getName());
            Files.copy(file.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
            CrudDialog.showInfo("Upload berhasil", "File tersimpan di:\n" + target.toAbsolutePath());
        } catch (Exception ex) {
            CrudDialog.showInfo("Error", "Gagal menyimpan file: " + ex.getMessage());
        }
    }

    public static String namaMasyarakat(Penjemputan p) {
        if (p.getUser() != null && p.getUser().getNama() != null && !p.getUser().getNama().isBlank()) {
            return p.getUser().getNama();
        }
        return "Masyarakat #" + p.getId();
    }

    public static String todayLabel() {
        LocalDate today = LocalDate.now();
        String day = today.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("id"));
        String month = today.getMonth().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("id"));
        return day + ", " + today.getDayOfMonth() + " " + month + " " + today.getYear();
    }

    public static long parseNumeric(Object raw) {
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

    public static String formatSaldoLabel(Object raw) {
        return LaporanService.formatRupiah(BigDecimal.valueOf(parseNumeric(raw)));
    }

    public static String formatPoinLabel(Object raw) {
        return parseNumeric(raw) + " poin";
    }

    public static Label boldMono(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("mono-text");
        l.setStyle("-fx-font-size: 12.5px; -fx-font-weight: 700; -fx-text-fill: -resik-text;");
        return l;
    }

    public static Label boldLabel(String text, double size) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: " + size + "px; -fx-font-weight: 700; -fx-text-fill: -resik-text;");
        return l;
    }
}
