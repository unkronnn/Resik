package com.resik.admin.ui.design;

import java.util.Locale;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.Parent;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/**
 * Shared design tokens and global dark/light mode state for Resik Desktop Admin.
 */
public final class Theme {

    private static final BooleanProperty DARK_MODE = new SimpleBooleanProperty(false);

    public static BooleanProperty darkModeProperty() {
        return DARK_MODE;
    }

    public static boolean isDarkMode() {
        return DARK_MODE.get();
    }

    public static void setDarkMode(boolean dark) {
        DARK_MODE.set(dark);
    }

    public static void toggleDarkMode() {
        DARK_MODE.set(!DARK_MODE.get());
    }

    /** Binds a scene root so toggling dark/light mode updates CSS classes live. */
    public static void bindRoot(Parent root) {
        Runnable apply = () -> {
            root.getStyleClass().remove("light-theme");
            if (!DARK_MODE.get()) {
                root.getStyleClass().add("light-theme");
            }
        };
        apply.run();
        // Referensi kuat disimpan di root, sehingga pendengar ikut hilang bersama root-nya.
        javafx.beans.value.ChangeListener<Boolean> pendengar = (obs, oldV, newV) -> apply.run();
        root.getProperties().put("resik.tema", pendengar);
        DARK_MODE.addListener(new javafx.beans.value.WeakChangeListener<>(pendengar));
    }

    /* ---------- canvas ---------- */
    public static final String CANVAS_TOP = "#101011";
    public static final String CANVAS_BOTTOM = "#101011";
    public static final String CANVAS_LIGHT = "#E4E4E6";

    /* ---------- surfaces (CSS looked-up tokens — auto-reactive for Dark & Light) ---------- */
    public static final String GLASS = "-resik-surface-1";
    public static final String GLASS_CARD = "-resik-surface-1";
    public static final String GLASS_SOLID = "-resik-surface-2";
    public static final String GLASS_TABLE = "-resik-surface-1";
    public static final String GLASS_OUTLINE = "-resik-border-default";
    public static final String INPUT_WELL = "-resik-input";
    public static final String SURFACE_HOVER = "-resik-hover";

    /* ---------- lines ---------- */
    public static final String BORDER = "-resik-border-subtle";
    public static final String BORDER_STRONG = "-resik-border-strong";

    /* ---------- text ---------- */
    public static final String TEXT = "-resik-text";
    public static final String TEXT_MUTED = "-resik-text-secondary";
    public static final String TEXT_SUBTLE = "-resik-text-muted";
    public static final String TEXT_ON_ACCENT = "#FFFFFF";

    /* ---------- accent ---------- */
    public static final String ACCENT = "#1B1B1D";
    public static final String ACCENT_DEEP = "#3A3A3E";
    public static final String ACCENT_LIGHT = "#8A8A90";
    public static final String ACCENT_SOFT = "rgba(128,128,136,0.16)";
    public static final String ACCENT_BORDER = "rgba(128,128,136,0.34)";

    /* ---------- status ---------- */
    public static final String SUCCESS = "#4C9E3A";
    public static final String SUCCESS_SOFT = "rgba(35,178,109,0.14)";
    public static final String SUCCESS_BORDER = "rgba(35,178,109,0.30)";

    public static final String WARNING = "#D9930D";
    public static final String WARNING_SOFT = "rgba(217,147,13,0.14)";
    public static final String WARNING_BORDER = "rgba(217,147,13,0.30)";

    public static final String DANGER = "#DB4B4B";
    public static final String DANGER_SOFT = "rgba(219,75,75,0.14)";
    public static final String DANGER_BORDER = "rgba(219,75,75,0.32)";

    public static final String INFO = "#4A86CC";
    public static final String INFO_SOFT = "rgba(67,145,207,0.14)";
    public static final String INFO_BORDER = "rgba(67,145,207,0.32)";

    public static final String VIOLET = "#9DBF12";
    public static final String VIOLET_SOFT = "rgba(31,163,175,0.16)";
    public static final String VIOLET_BORDER = "rgba(31,163,175,0.32)";

    public static final String NEUTRAL = "-resik-text-secondary";
    public static final String NEUTRAL_SOFT = "-resik-neutral-bg";
    public static final String NEUTRAL_BORDER = "-resik-neutral-border";

    public static final Color LIME = Color.web("#C6F221");

    /** Warna garis dan batang netral sesuai tema. */
    public static Color tinta() { return Color.web(isDarkMode() ? "#F3F3F4" : "#1B1B1D"); }

    /* ---------- typography ---------- */
    public static final String FAMILY = "Segoe UI";

    public static Font font(double size) {
        return Font.font(FAMILY, FontWeight.NORMAL, size);
    }

    public static Font fontMedium(double size) {
        return Font.font(FAMILY, FontWeight.MEDIUM, size);
    }

    public static Font fontSemiBold(double size) {
        return Font.font(FAMILY, FontWeight.SEMI_BOLD, size);
    }

    public static Font fontBold(double size) {
        return Font.font(FAMILY, FontWeight.BOLD, size);
    }

    /* ---------- shape ---------- */
    public static final int RADIUS = 24;
    public static final int RADIUS_SM = 14;
    public static final int RADIUS_LG = 28;
    public static final int CONTROL_HEIGHT = 38;
    public static final int SIDEBAR_WIDTH = 240;

    /** Warna kategori mengikuti warna tempat sampah terpilah. */
    public static Color kategori(String nama) {
        return switch (nama == null ? "" : nama.toUpperCase(Locale.ROOT)) {
            case "ORGANIK" -> Color.web("#1F9D45");
            case "ANORGANIK" -> Color.web("#FFC400");
            case "B3" -> Color.web("#D9302C");
            default -> Color.web("#737D88");
        };
    }

    private Theme() { }

    public static Color alpha(Color color, double alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    public static String rgba(Color color, double alpha) {
        int r = (int) Math.round(color.getRed() * 255);
        int g = (int) Math.round(color.getGreen() * 255);
        int b = (int) Math.round(color.getBlue() * 255);
        return String.format(Locale.ROOT, "rgba(%d,%d,%d,%.2f)", r, g, b, alpha);
    }

    public static String hex(Color color) {
        int r = (int) Math.round(color.getRed() * 255);
        int g = (int) Math.round(color.getGreen() * 255);
        int b = (int) Math.round(color.getBlue() * 255);
        return String.format(Locale.ROOT, "#%02X%02X%02X", r, g, b);
    }

    public static StatusStyle statusOf(String status) {
        if (status == null) return neutral();
        String value = status.toUpperCase(Locale.ROOT).trim();
        return switch (value) {
            case "SELESAI", "BERHASIL", "ACTIVE", "AKTIF", "APPROVED", "SUKSES", "LUNAS", "OK", "ORGANIK", "DIBAYAR", "DITERIMA", "KREDIT", "SESUAI" ->
                    new StatusStyle(SUCCESS, SUCCESS_SOFT, SUCCESS_BORDER);
            case "MENUNGGU", "LUPA SANDI", "PENDING", "BELUM", "MENUNGGU KONFIRMASI", "WARN", "ANORGANIK" ->
                    new StatusStyle(WARNING, WARNING_SOFT, WARNING_BORDER);
            case "DIJADWALKAN", "TERJADWAL", "DALAM PROSES", "INFO", "DIPAKAI" ->
                    new StatusStyle(INFO, INFO_SOFT, INFO_BORDER);
            case "DIPROSES", "ADMIN", "PETUGAS" ->
                    new StatusStyle(VIOLET, VIOLET_SOFT, VIOLET_BORDER);
            case "DIBATALKAN", "REJECTED", "GAGAL", "EXPIRED", "DITOLAK", "NONAKTIF", "VOID", "B3", "KEBERATAN" ->
                    new StatusStyle(DANGER, DANGER_SOFT, DANGER_BORDER);
            default -> neutral();
        };
    }

    public static StatusStyle neutral() {
        return new StatusStyle(NEUTRAL, NEUTRAL_SOFT, NEUTRAL_BORDER);
    }

    public record StatusStyle(String foreground, String background, String border) {
        public StatusStyle(String foreground, String background) {
            this(foreground, background, foreground);
        }
    }
}
