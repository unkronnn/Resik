package com.resik.admin.ui.design;

import javafx.beans.WeakInvalidationListener;
import javafx.beans.InvalidationListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import java.util.List;
import java.util.Locale;

/**
 * Custom hardware-accelerated JavaFX vector analytics charts with smooth monotone
 * cubic splines, gradient fills, interactive hover crosshairs, rounded column bars,
 * proportional stacked strips, and donut distribution rings.
 * Fully theme-reactive for Dark and Light mode and responsive to container width.
 */
public final class AnalyticsCharts {

    private AnalyticsCharts() { }

    public record CategoryBar(String label, double value, Color color, String detail) { }

    public record DonutSlice(String label, int count, Color color) { }

    /* =========================================================================
       1. SMOOTH MONOTONE-CUBIC AREA CHART (interactive crosshair + hover card)
       ========================================================================= */


    /* =========================================================================
       2. MULTI-COLOR ROUNDED COLUMN CHART (category analytics on Laporan)
       ========================================================================= */

    public static final class CategoryColumnChart extends Pane {

        private final List<CategoryBar> bars;
        private final InvalidationListener themeListener = obs -> redraw();

        public CategoryColumnChart(List<CategoryBar> bars) {
            this.bars = bars == null ? List.of() : List.copyOf(bars);
            setMinWidth(0);
            setMinHeight(196);
            setPrefHeight(210);
            setMaxWidth(Double.MAX_VALUE);

            widthProperty().addListener((o, ov, nv) -> redraw());
            heightProperty().addListener((o, ov, nv) -> redraw());
            Theme.darkModeProperty().addListener(new WeakInvalidationListener(themeListener));
        }

        private void redraw() {
            getChildren().clear();
            double w = getWidth();
            double h = getHeight();
            if (w < 80 || h < 80 || bars.isEmpty()) return;

            boolean dark = Theme.isDarkMode();
            Color gridColor = dark ? Color.rgb(255, 255, 255, 0.065) : Color.rgb(0, 0, 0, 0.075);
            Color baseColor = dark ? Color.rgb(255, 255, 255, 0.14) : Color.rgb(0, 0, 0, 0.16);
            Color trackColor = dark ? Color.rgb(255, 255, 255, 0.035) : Color.rgb(0, 0, 0, 0.04);
            Color labelColor = dark ? Color.web("#9898A0") : Color.web("#52525B");
            Color valColor = dark ? Color.web("#FFFFFF") : Color.web("#18181B");
            Color tickColor = dark ? Color.web("#71717A") : Color.web("#6B7280");

            double padL = 30, padR = 10, padT = 26, padB = 30;
            double plotW = Math.max(10, w - padL - padR);
            double plotH = Math.max(10, h - padT - padB);

            double maxVal = 0;
            double total = 0;
            for (CategoryBar b : bars) {
                if (b.value() > maxVal) maxVal = b.value();
                total += Math.max(0, b.value());
            }
            int tickUnit = Math.max(1, (int) Math.ceil(Math.max(1, maxVal) / 4.0));
            double maxY = tickUnit * 4.0;

            Font tickFont = Font.font(Theme.FAMILY, FontWeight.MEDIUM, 10.5);
            Font catFont = Font.font(Theme.FAMILY, FontWeight.SEMI_BOLD, 11);
            Font valFont = Font.font(Theme.FAMILY, FontWeight.BOLD, 11.5);

            // Gridlines + Y ticks
            for (int i = 0; i <= 4; i++) {
                double v = tickUnit * i;
                double y = Math.round(padT + plotH * (1.0 - v / maxY)) + 0.5;
                Line grid = new Line(padL, y, padL + plotW, y);
                grid.setStroke(i == 0 ? baseColor : gridColor);
                grid.setStrokeWidth(1.0);
                if (i > 0) grid.getStrokeDashArray().setAll(3.0, 5.0);
                getChildren().add(grid);

                Text t = new Text(String.valueOf((int) v));
                t.setFont(tickFont);
                t.setFill(tickColor);
                t.setX(padL - t.getLayoutBounds().getWidth() - 8);
                t.setY(y + 4);
                getChildren().add(t);
            }

            // Columns
            int n = bars.size();
            double slotW = plotW / n;
            double barW = Math.max(24, Math.min(54, slotW * 0.52));
            double baseY = padT + plotH;

            for (int i = 0; i < n; i++) {
                CategoryBar b = bars.get(i);
                double cx = padL + slotW * i + slotW / 2.0;
                double bx = cx - barW / 2.0;

                // Subtle vertical track slot behind bar
                Rectangle track = new Rectangle(bx, padT, barW, plotH);
                track.setArcWidth(14);
                track.setArcHeight(14);
                track.setFill(trackColor);
                getChildren().add(track);

                double ratio = Math.max(0, Math.min(1, b.value() / maxY));
                double bh = b.value() > 0 ? Math.max(10, plotH * ratio) : 0;
                double by = baseY - bh;

                if (bh > 0) {
                    Rectangle fill = new Rectangle(bx, by, barW, bh);
                    fill.setArcWidth(14);
                    fill.setArcHeight(14);
                    fill.setFill(b.color());
                    fill.setCursor(javafx.scene.Cursor.HAND);

                    // Hover lift
                    fill.setOnMouseEntered(e -> fill.setOpacity(0.86));
                    fill.setOnMouseExited(e -> fill.setOpacity(1.0));

                    int pct = total > 0 ? (int) Math.round(b.value() * 100.0 / total) : 0;
                    String tip = b.label() + " — " + (int) Math.round(b.value()) + " setoran (" + pct + "%)"
                            + (b.detail() != null && !b.detail().isBlank() ? "\n" + b.detail() : "");
                    Tooltip.install(fill, new Tooltip(tip));
                    getChildren().add(fill);
                }

                // Value + share label directly above bar
                int pct = total > 0 ? (int) Math.round(b.value() * 100.0 / total) : 0;
                String topText = b.value() > 0 ? ((int) Math.round(b.value()) + " · " + pct + "%") : "0";
                Text vt = new Text(topText);
                vt.setFont(valFont);
                vt.setFill(b.value() > 0 ? valColor : tickColor);
                vt.setX(cx - vt.getLayoutBounds().getWidth() / 2.0);
                vt.setY(Math.max(13, (bh > 0 ? by : baseY) - 7));
                getChildren().add(vt);

                // Category label below baseline
                Text cl = new Text(b.label());
                cl.setFont(catFont);
                cl.setFill(labelColor);
                cl.setX(cx - cl.getLayoutBounds().getWidth() / 2.0);
                cl.setY(baseY + 18);
                getChildren().add(cl);
            }
        }
    }

    /* =========================================================================
       3. PROPORTIONAL STACKED SEGMENT BAR (horizontal mix strip)
       ========================================================================= */

    public static StackPane stackedRatioBar(List<CategoryBar> segments) {
        Pane barPane = new Pane();
        barPane.setMinHeight(10);
        barPane.setPrefHeight(10);
        barPane.setMaxHeight(10);
        barPane.setMinWidth(0);
        barPane.setMaxWidth(Double.MAX_VALUE);

        Runnable draw = () -> {
            barPane.getChildren().clear();
            double w = barPane.getWidth();
            double h = 10;
            if (w <= 4) return;
            boolean dark = Theme.isDarkMode();
            Rectangle bg = new Rectangle(0, 0, w, h);
            bg.setArcWidth(10);
            bg.setArcHeight(10);
            bg.setFill(dark ? Color.rgb(255, 255, 255, 0.06) : Color.rgb(0, 0, 0, 0.06));
            barPane.getChildren().add(bg);

            double total = 0;
            for (CategoryBar s : segments) total += Math.max(0, s.value());
            if (total <= 0) return;

            Rectangle clip = new Rectangle(0, 0, w, h);
            clip.setArcWidth(10);
            clip.setArcHeight(10);
            Pane inner = new Pane();
            inner.setClip(clip);

            double x = 0;
            for (int i = 0; i < segments.size(); i++) {
                CategoryBar s = segments.get(i);
                if (s.value() <= 0) continue;
                double sw = (s.value() / total) * w;
                double gap = (x > 0 && sw > 4) ? 2.0 : 0.0;
                Rectangle seg = new Rectangle(x + gap, 0, Math.max(2, sw - gap), h);
                seg.setFill(s.color());
                inner.getChildren().add(seg);
                x += sw;
            }
            barPane.getChildren().add(inner);
        };

        InvalidationListener listener = obs -> draw.run();
        barPane.widthProperty().addListener(listener);
        Theme.darkModeProperty().addListener(new WeakInvalidationListener(listener));

        StackPane wrap = new StackPane(barPane);
        wrap.setMinWidth(0);
        wrap.setMaxWidth(Double.MAX_VALUE);
        return wrap;
    }

    /* =========================================================================
       4. DONUT DISTRIBUTION RING + ALIGNED STATUS PROGRESS BREAKDOWN
       ========================================================================= */

    public static HBox statusDonutBreakdown(List<DonutSlice> slices, String centerSubLabel) {
        int total = slices.stream().mapToInt(DonutSlice::count).sum();

        // Left: Crisp vector Donut ring with centered total
        StackPane ringWrap = new StackPane();
        ringWrap.setMinSize(128, 128);
        ringWrap.setPrefSize(128, 128);
        ringWrap.setMaxSize(128, 128);

        Pane ringCanvas = new Pane();
        ringCanvas.setMinSize(128, 128);
        ringCanvas.setPrefSize(128, 128);

        Runnable drawRing = () -> {
            ringCanvas.getChildren().clear();
            boolean dark = Theme.isDarkMode();
            double cx = 64, cy = 64, r = 50, strokeW = 13;

            Circle track = new Circle(cx, cy, r);
            track.setFill(Color.TRANSPARENT);
            track.setStroke(dark ? Color.rgb(255, 255, 255, 0.07) : Color.rgb(0, 0, 0, 0.07));
            track.setStrokeWidth(strokeW);
            ringCanvas.getChildren().add(track);

            if (total > 0) {
                double startAngle = 90.0;
                long activeSlices = slices.stream().filter(s -> s.count() > 0).count();
                double gapDeg = activeSlices > 1 ? 3.5 : 0.0;

                for (DonutSlice s : slices) {
                    if (s.count() <= 0) continue;
                    double sweep = (s.count() * 360.0) / total;
                    double drawSweep = Math.max(2.0, sweep - gapDeg);
                    Arc arc = new Arc(cx, cy, r, r, startAngle - gapDeg / 2.0, -drawSweep);
                    arc.setType(ArcType.OPEN);
                    arc.setFill(Color.TRANSPARENT);
                    arc.setStroke(s.color());
                    arc.setStrokeWidth(strokeW);
                    arc.setStrokeLineCap(StrokeLineCap.ROUND);
                    ringCanvas.getChildren().add(arc);
                    startAngle -= sweep;
                }
            }
        };
        drawRing.run();
        InvalidationListener ringListener = obs -> drawRing.run();
        Theme.darkModeProperty().addListener(new WeakInvalidationListener(ringListener));

        Label centerVal = new Label(String.valueOf(total));
        centerVal.getStyleClass().add("mono-text");
        centerVal.setStyle("-fx-font-size: 22px; -fx-font-weight: 800; -fx-text-fill: -resik-text;");
        Label centerSub = new Label(centerSubLabel == null ? "Total" : centerSubLabel);
        centerSub.setStyle("-fx-font-size: 10.5px; -fx-font-weight: 600; -fx-text-fill: -resik-text-muted;");
        VBox centerBox = new VBox(0, centerVal, centerSub);
        centerBox.setAlignment(Pos.CENTER);

        ringWrap.getChildren().addAll(ringCanvas, centerBox);

        // Right: Aligned breakdown list with slim proportional bar + count + share %
        VBox list = new VBox(9);
        list.setAlignment(Pos.CENTER_LEFT);
        list.setMinWidth(0);
        HBox.setHgrow(list, Priority.ALWAYS);

        for (DonutSlice s : slices) {
            double pct = total > 0 ? (s.count() * 100.0 / total) : 0.0;

            HBox headRow = new HBox(7);
            headRow.setAlignment(Pos.CENTER_LEFT);
            Circle dot = new Circle(3.5, s.color());
            Label nameL = new Label(formatStatusLabel(s.label()));
            nameL.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: -resik-text;");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label metricL = new Label(s.count() + " · " + Math.round(pct) + "%");
            metricL.getStyleClass().add("mono-text");
            metricL.setStyle("-fx-font-size: 11.5px; -fx-font-weight: 700; -fx-text-fill: -resik-text-secondary;");
            headRow.getChildren().addAll(dot, nameL, sp, metricL);

            StackPane bar = miniProgressBar(pct / 100.0, s.color(), 5);
            VBox item = new VBox(4, headRow, bar);
            item.setMinWidth(0);
            list.getChildren().add(item);
        }

        HBox container = new HBox(20, ringWrap, list);
        container.setAlignment(Pos.CENTER_LEFT);
        container.setMinWidth(0);
        container.setPadding(new Insets(6, 0, 2, 0));
        return container;
    }

    /** Batang persentase ringkas di dalam daftar. */
    public static StackPane miniProgressBar(double ratio, Color fill, double height) {
        StackPane wrap = new StackPane(new Batang(ratio, fill, Math.max(7, height)));
        wrap.setMinWidth(0);
        wrap.setMaxWidth(Double.MAX_VALUE);
        return wrap;
    }

    /** Compact inline metric pill used in chart card analytics strips. */
    public static VBox miniStat(String label, String value, String accentColor) {
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 10.5px; -fx-font-weight: 600; -fx-text-fill: -resik-text-muted;");
        Label val = new Label(value);
        val.getStyleClass().add("mono-text");
        val.setStyle("-fx-font-size: 13.5px; -fx-font-weight: 700; -fx-text-fill: "
                + (accentColor != null ? accentColor : "-resik-text") + ";");
        VBox box = new VBox(2, lbl, val);
        box.setMinWidth(0);
        box.getStyleClass().add("analytics-mini-cell");
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private static String formatStatusLabel(String raw) {
        if (raw == null || raw.isBlank()) return "Lainnya";
        String up = raw.trim().toUpperCase(Locale.ROOT);
        return switch (up) {
            case "MENUNGGU" -> "Menunggu";
            case "DIJADWALKAN" -> "Dijadwalkan";
            case "DIPROSES" -> "Diproses";
            case "SELESAI" -> "Selesai";
            case "DIBATALKAN" -> "Dibatalkan";
            default -> up.substring(0, 1) + up.substring(1).toLowerCase(Locale.ROOT);
        };
    }
}
