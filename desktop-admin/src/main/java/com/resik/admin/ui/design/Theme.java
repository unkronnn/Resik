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

    private static final BooleanProperty DARK_MODE = new SimpleBooleanProperty(true);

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
        DARK_MODE.addListener((obs, oldV, newV) -> apply.run());
    }

    /* ---------- canvas (Layered Dark Depth) ---------- */
    public static final String CANVAS_TOP = "#0C0C0E";
    public static final String CANVAS_BOTTOM = "#0A0A0C";
    public static final String CANVAS_LIGHT = "#FAFAFA";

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

    /* ---------- accent (Cobalt primary CTA + Emerald operational signal) ---------- */
    public static final String ACCENT = "#006FEE";
    public static final String ACCENT_DEEP = "#005BC4";
    public static final String ACCENT_LIGHT = "#3B82F6";
    public static final String ACCENT_SOFT = "rgba(0,111,238,0.16)";
    public static final String ACCENT_BORDER = "rgba(0,111,238,0.34)";

    /* ---------- status ---------- */
    public static final String SUCCESS = "#17C964";
    public static final String SUCCESS_SOFT = "rgba(23,201,100,0.14)";
    public static final String SUCCESS_BORDER = "rgba(23,201,100,0.30)";

    public static final String WARNING = "#F59E0B";
    public static final String WARNING_SOFT = "rgba(245,158,11,0.14)";
    public static final String WARNING_BORDER = "rgba(245,158,11,0.30)";

    public static final String DANGER = "#F31260";
    public static final String DANGER_SOFT = "rgba(243,18,96,0.14)";
    public static final String DANGER_BORDER = "rgba(243,18,96,0.32)";

    public static final String INFO = "#3B82F6";
    public static final String INFO_SOFT = "rgba(59,130,246,0.14)";
    public static final String INFO_BORDER = "rgba(59,130,246,0.32)";

    public static final String VIOLET = "#A78BFA";
    public static final String VIOLET_SOFT = "rgba(139,92,246,0.16)";
    public static final String VIOLET_BORDER = "rgba(139,92,246,0.32)";

    public static final String NEUTRAL = "-resik-text-secondary";
    public static final String NEUTRAL_SOFT = "-resik-neutral-bg";
    public static final String NEUTRAL_BORDER = "-resik-neutral-border";

    /* ---------- accents used by summary icons & charts ---------- */
    public static final Color TINT_GREEN = Color.web("#17C964");
    public static final Color TINT_SKY = Color.web("#06B6D4");
    public static final Color TINT_TEAL = Color.web("#10B981");
    public static final Color TINT_VIOLET = Color.web("#8B5CF6");
    public static final Color TINT_AMBER = Color.web("#F59E0B");
    public static final Color TINT_ROSE = Color.web("#F31260");
    public static final Color TINT_BLUE = Color.web("#006FEE");
    public static final Color TINT_SLATE = Color.web("#9898A0");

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
            case "SELESAI", "BERHASIL", "ACTIVE", "AKTIF", "APPROVED", "SUKSES", "LUNAS", "OK", "ORGANIK" ->
                    new StatusStyle(SUCCESS, SUCCESS_SOFT, SUCCESS_BORDER);
            case "MENUNGGU", "PENDING", "BELUM", "MENUNGGU KONFIRMASI", "WARN", "B3" ->
                    new StatusStyle(WARNING, WARNING_SOFT, WARNING_BORDER);
            case "DIJADWALKAN", "TERJADWAL", "DALAM PROSES", "INFO", "ANORGANIK" ->
                    new StatusStyle(INFO, INFO_SOFT, INFO_BORDER);
            case "DIPROSES", "ADMIN", "PETUGAS" ->
                    new StatusStyle(VIOLET, VIOLET_SOFT, VIOLET_BORDER);
            case "DIBATALKAN", "REJECTED", "GAGAL", "EXPIRED", "DITOLAK", "NONAKTIF", "VOID" ->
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
