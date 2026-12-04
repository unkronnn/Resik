package com.resik.admin.ui.design;

import java.util.Locale;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/**
 * Design tokens for the Resik desktop admin application — Obsidian UI Atomic.
 *
 * <p>Layered obsidian depth (#0C0C0E -> #141416 -> #1C1C1F -> #242428) separated by
 * crisp 1px hairlines, cobalt #006FEE primary CTAs, neutral secondary controls, and
 * #17C964 emerald operational status indicators.</p>
 */
public final class Theme {

    /* ---------- canvas (Obsidian Layered Depth) ---------- */
    public static final String CANVAS_TOP = "#0C0C0E";
    public static final String CANVAS_BOTTOM = "#09090B";

    /* ---------- surfaces ---------- */
    public static final String GLASS = "#141416";
    public static final String GLASS_CARD = "#141416";
    public static final String GLASS_SOLID = "#1C1C1F";
    public static final String GLASS_TABLE = "#141416";
    public static final String GLASS_OUTLINE = "rgba(255,255,255,0.08)";
    public static final String INPUT_WELL = "#1F1F22";
    public static final String SURFACE_HOVER = "#242428";

    /* ---------- lines ---------- */
    public static final String BORDER = "rgba(255,255,255,0.06)";
    public static final String BORDER_STRONG = "rgba(255,255,255,0.10)";

    /* ---------- text ---------- */
    public static final String TEXT = "#FFFFFF";
    public static final String TEXT_MUTED = "#8D8D8D";
    public static final String TEXT_SUBTLE = "#6B6B70";
    public static final String TEXT_ON_ACCENT = "#FFFFFF";

    /* ---------- accent (Cobalt primary CTA + Emerald operational signal) ---------- */
    public static final String ACCENT = "#006FEE";
    public static final String ACCENT_DEEP = "#005BC4";
    public static final String ACCENT_LIGHT = "#338EF7";
    public static final String ACCENT_SOFT = "rgba(0,111,238,0.14)";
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
    public static final String VIOLET_SOFT = "rgba(139,92,246,0.14)";
    public static final String VIOLET_BORDER = "rgba(139,92,246,0.32)";

    public static final String NEUTRAL = "#A1A1AA";
    public static final String NEUTRAL_SOFT = "rgba(255,255,255,0.06)";
    public static final String NEUTRAL_BORDER = "rgba(255,255,255,0.10)";

    /* ---------- accents used by summary icon chips ---------- */
    public static final Color TINT_GREEN = Color.web("#17C964");
    public static final Color TINT_SKY = Color.web("#06B6D4");
    public static final Color TINT_TEAL = Color.web("#10B981");
    public static final Color TINT_VIOLET = Color.web("#8B5CF6");
    public static final Color TINT_AMBER = Color.web("#F59E0B");
    public static final Color TINT_ROSE = Color.web("#F31260");
    public static final Color TINT_BLUE = Color.web("#006FEE");
    public static final Color TINT_SLATE = Color.web("#8D8D8D");

    /* ---------- typography ---------- */
    public static final String FAMILY = "SF Pro Display";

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
    public static final int CONTROL_HEIGHT = 40;
    public static final int SIDEBAR_WIDTH = 244;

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
        String value = status.toUpperCase(Locale.ROOT);
        return switch (value) {
            case "SELESAI", "BERHASIL", "ACTIVE", "AKTIF", "APPROVED", "SUKSES" ->
                    new StatusStyle(SUCCESS, SUCCESS_SOFT, SUCCESS_BORDER);
            case "MENUNGGU", "PENDING", "BELUM", "MENUNGGU KONFIRMASI" ->
                    new StatusStyle(WARNING, WARNING_SOFT, WARNING_BORDER);
            case "DIJADWALKAN", "TERJADWAL", "DALAM PROSES" ->
                    new StatusStyle(INFO, INFO_SOFT, INFO_BORDER);
            case "DIPROSES" ->
                    new StatusStyle(VIOLET, VIOLET_SOFT, VIOLET_BORDER);
            case "DIBATALKAN", "REJECTED", "GAGAL", "EXPIRED", "DITOLAK", "NONAKTIF" ->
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
