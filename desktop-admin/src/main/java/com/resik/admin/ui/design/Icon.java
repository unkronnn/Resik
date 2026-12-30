package com.resik.admin.ui.design;

import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * Monochrome 24x24 line icons rendered with an {@link SVGPath}. Each icon scales
 * cleanly to the requested size and can be coloured either by CSS or inline stroke.
 */
public enum Icon {

    DASHBOARD("M3 3h8v9H3zM13 3h8v5h-8zM13 12h8v9h-8zM3 16h8v5H3z"),
    PICKUP("M14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11a1 1 0 0 0 1 1h2"
            + " M15 18H9"
            + " M19 18h2a1 1 0 0 0 1-1v-3.65a1 1 0 0 0-.22-.62l-3.48-4.35A1 1 0 0 0 17.52 8H14"
            + " M5 18a2 2 0 1 0 4 0a2 2 0 1 0-4 0"
            + " M15 18a2 2 0 1 0 4 0a2 2 0 1 0-4 0"),
    TIMBANG("M12 3v3M7 6h10M4 21h16M6 21l2.5-8h7L18 21M12 9a2.5 2.5 0 0 0-2.5 2.5"),
    SAMPAH("M3 6h18"
            + " M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6"
            + " M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"
            + " M10 11v6M14 11v6"),
    EDUKASI("M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"
            + " M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"),
    LOKASI("M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z"
            + " M9 10a3 3 0 1 0 6 0a3 3 0 1 0-6 0"),
    BINTANG("M12 3l2.7 5.6 6.1.8-4.5 4.2 1.1 6-5.4-2.9-5.4 2.9 1.1-6-4.5-4.2 6.1-.8z"),
    PENGUMUMAN("M3 11v3l14 5V6L3 11z M17 9a3.5 3.5 0 0 1 0 7 M7 15.5l1 4.5h3l-1-3.4"),
    CHAT("M7.9 20A9 9 0 1 0 4 16.1L2 22z"),
    WALLET("M21 12V7H5a2 2 0 0 1 0-4h14v4"
            + " M3 5v14a2 2 0 0 0 2 2h16v-5"
            + " M18 12a2 2 0 0 0 0 4h4v-4Z"),
    LEADERBOARD("M6 9H4.5a2.5 2.5 0 0 1 0-5H6"
            + " M18 9h1.5a2.5 2.5 0 0 0 0-5H18"
            + " M4 22h16"
            + " M10 14.66V17c0 .55-.47.98-.97 1.21C7.85 18.75 7 20.24 7 22"
            + " M14 14.66V17c0 .55.47.98.97 1.21C16.15 18.75 17 20.24 17 22"
            + " M18 2H6v7a6 6 0 0 0 12 0V2Z"),
    LAPORAN("M3 3v18h18M18 17V9M13 17V5M8 17v-3"),
    RIWAYAT("M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8"
            + " M3 3v5h5M12 7v5l4 2"),
    USERS("M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"
            + " M5 7a4 4 0 1 0 8 0a4 4 0 1 0-8 0"
            + " M22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75"),
    PROFIL("M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"
            + " M8 7a4 4 0 1 0 8 0a4 4 0 1 0-8 0"),
    LOGOUT("M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"
            + " M16 17l5-5-5-5M21 12H9"),
    SIDEBAR("M4 5a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V5z"
            + " M9 3v18"),
    MAIL("M4 6h16a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z"
            + " M22 8l-10 6L2 8"),
    LOCK("M5 11h14a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2z"
            + " M7 11V7a5 5 0 0 1 10 0v4"),
    EYE("M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7z M12 9a3 3 0 1 0 0 6 3 3 0 1 0 0-6z"),
    EYE_OFF("M17.94 17.94A10.94 10.94 0 0 1 12 19c-6.5 0-10-7-10-7a18.5 18.5 0 0 1 5.06-5.94"
            + " M9.9 4.24A9.12 9.12 0 0 1 12 4c6.5 0 10 7 10 7a18.5 18.5 0 0 1-2.16 3.19"
            + " M3 3l18 18"),
    ARROW_RIGHT("M5 12h14 M13 6l6 6-6 6"),
    KEMBALI("M19 12H5 M11 18l-6-6 6-6"),
    TURUN("M6 9l6 6 6-6"),
    KIRIM("M12 19V5 M5 12l7-7 7 7"),
    SEARCH("M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16z M21 21l-4.35-4.35"),
    SUN("M12 16a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M12 2v2 M12 20v2 M4.93 4.93l1.41 1.41 M17.66 17.66l1.41 1.41 M2 12h2 M20 12h2 M6.34 17.66l-1.41 1.41 M19.07 4.93l-1.41 1.41"),
    MOON("M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"),
    MINIMIZE("M5 12h14"),
    MAXIMIZE("M5 5h14v14H5z"),
    RESTORE("M8 8h11v11H8z M5 16H4V4h12v1"),
    CLOSE("M6 6l12 12 M18 6L6 18");

    private final String path;

    Icon(String path) {
        this.path = path;
    }

    public String path() { return path; }

    /** Creates a scalable stroke icon whose colour is driven by CSS (see style.css). */
    public Node node(double size) {
        return node(size, null);
    }

    /** Creates a scalable stroke icon with an inline stroke colour. */
    public Node node(double size, Color color) {
        return node(size, color, 1.85);
    }

    /** Creates a scalable stroke icon with custom stroke width. */
    public Node node(double size, Color color, double strokeWidth) {
        SVGPath glyph = new SVGPath();
        glyph.setContent(path);
        glyph.setFill(Color.TRANSPARENT);
        glyph.setStroke(color == null ? Color.web("#9898A0") : color);
        glyph.setStrokeWidth(strokeWidth);
        glyph.setStrokeLineCap(StrokeLineCap.ROUND);
        glyph.setStrokeLineJoin(StrokeLineJoin.ROUND);
        glyph.getStyleClass().add("icon-path");

        double scale = size / 24.0;
        glyph.setScaleX(scale);
        glyph.setScaleY(scale);

        StackPane host = new StackPane(glyph);
        host.setMinSize(size, size);
        host.setPrefSize(size, size);
        host.setMaxSize(size, size);
        host.getStyleClass().add("icon-host");
        return host;
    }
}
