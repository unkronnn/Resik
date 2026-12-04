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
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.CubicCurveTo;
import javafx.scene.shape.Line;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Custom hardware-accelerated JavaFX vector analytics charts with smooth monotone
 * cubic splines, gradient fills, interactive hover crosshairs, rounded column bars,
 * proportional stacked strips, and donut distribution rings.
 * Fully theme-reactive for Dark and Light mode and responsive to container width.
 */
public final class AnalyticsCharts {

    private AnalyticsCharts() { }

    public record SeriesData(String name, Color color, double[] values) { }

    public record CategoryBar(String label, double value, Color color, String detail) { }

    public record DonutSlice(String label, int count, Color color) { }

    /* =========================================================================
       1. SMOOTH MONOTONE-CUBIC AREA CHART (interactive crosshair + hover card)
       ========================================================================= */

    public static final class SmoothAreaChart extends StackPane {

        private final List<String> labels;
        private final List<SeriesData> seriesList;
        private final Set<String> hiddenSeries = new LinkedHashSet<>();
        private final Pane canvas = new Pane();
        private final Pane overlay = new Pane();
        private final VBox hoverCard = new VBox(5);
        private final InvalidationListener themeListener = obs -> redraw();
        private int hoveredIndex = -1;

        public SmoothAreaChart(List<String> labels, List<SeriesData> seriesList) {
            this.labels = labels == null ? List.of() : List.copyOf(labels);
            this.seriesList = seriesList == null ? List.of() : List.copyOf(seriesList);

            setMinWidth(0);
            setMinHeight(215);
            setPrefHeight(248);
            setMaxWidth(Double.MAX_VALUE);

            canvas.setMinWidth(0);
            overlay.setMinWidth(0);
            overlay.setMouseTransparent(true);

            hoverCard.setVisible(false);
            hoverCard.setManaged(false);
            hoverCard.setMouseTransparent(true);
            hoverCard.setPadding(new Insets(9, 12, 9, 12));
            hoverCard.getStyleClass().add("chart-hover-card");

            overlay.getChildren().add(hoverCard);
            getChildren().addAll(canvas, overlay);

            widthProperty().addListener((o, ov, nv) -> redraw());
            heightProperty().addListener((o, ov, nv) -> redraw());
            Theme.darkModeProperty().addListener(new WeakInvalidationListener(themeListener));

            setOnMouseMoved(e -> updateHover(e.getX()));
            setOnMouseExited(e -> {
                hoveredIndex = -1;
                hoverCard.setVisible(false);
                redrawOverlay();
            });
        }

        /** Toggles a series visibility by name and returns true if now visible. */
        public boolean toggleSeries(String name) {
            if (hiddenSeries.contains(name)) {
                hiddenSeries.remove(name);
            } else {
                // Keep at least one series visible
                long visibleCount = seriesList.stream().filter(s -> !hiddenSeries.contains(s.name())).count();
                if (visibleCount <= 1) return true;
                hiddenSeries.add(name);
            }
            redraw();
            return !hiddenSeries.contains(name);
        }

        public boolean isSeriesVisible(String name) {
            return !hiddenSeries.contains(name);
        }

        private double padLeft() { return 34; }
        private double padRight() { return 16; }
        private double padTop() { return 16; }
        private double padBottom() { return 28; }

        private double maxScale() {
            double maxVal = 0;
            for (SeriesData s : seriesList) {
                if (hiddenSeries.contains(s.name())) continue;
                for (double v : s.values()) {
                    if (v > maxVal) maxVal = v;
                }
            }
            if (maxVal <= 0) return 4.0;
            int tick = Math.max(1, (int) Math.ceil(maxVal / 4.0));
            return tick * 4.0;
        }

        private double xFor(int idx, double plotW) {
            int n = labels.size();
            if (n <= 1) return padLeft() + plotW / 2.0;
            return padLeft() + (plotW * idx) / (n - 1);
        }

        private double yFor(double val, double maxY, double plotH) {
            double ratio = Math.max(0, Math.min(1, val / Math.max(1e-6, maxY)));
            return padTop() + plotH * (1.0 - ratio);
        }

        private void redraw() {
            canvas.getChildren().clear();
            double w = getWidth();
            double h = getHeight();
            if (w < 60 || h < 60 || labels.isEmpty()) return;

            boolean dark = Theme.isDarkMode();
            Color gridColor = dark ? Color.rgb(255, 255, 255, 0.065) : Color.rgb(0, 0, 0, 0.075);
            Color baselineColor = dark ? Color.rgb(255, 255, 255, 0.14) : Color.rgb(0, 0, 0, 0.16);
            Color tickColor = dark ? Color.web("#71717A") : Color.web("#6B7280");

            double plotW = Math.max(10, w - padLeft() - padRight());
            double plotH = Math.max(10, h - padTop() - padBottom());
            double maxY = maxScale();
            int steps = 4;

            // Horizontal dashed gridlines + clean Y-axis ticks
            Font axisFont = Font.font(Theme.FAMILY, FontWeight.MEDIUM, 11);
            for (int i = 0; i <= steps; i++) {
                double val = (maxY / steps) * i;
                double y = Math.round(yFor(val, maxY, plotH)) + 0.5;

                Line grid = new Line(padLeft(), y, padLeft() + plotW, y);
                grid.setStroke(i == 0 ? baselineColor : gridColor);
                grid.setStrokeWidth(1.0);
                if (i > 0) {
                    grid.getStrokeDashArray().setAll(3.0, 5.0);
                }
                canvas.getChildren().add(grid);

                String tickText = (val == Math.rint(val))
                        ? String.valueOf((int) val)
                        : String.format(Locale.US, "%.1f", val);
                Text lbl = new Text(tickText);
                lbl.setFont(axisFont);
                lbl.setFill(tickColor);
                double tw = lbl.getLayoutBounds().getWidth();
                lbl.setX(padLeft() - tw - 10);
                lbl.setY(y + 4);
                canvas.getChildren().add(lbl);
            }

            // X-axis bucket labels (skip overlapping labels cleanly on dense ranges)
            int n = labels.size();
            int labelStep = n > 12 ? (int) Math.ceil(n / 8.0) : 1;
            for (int i = 0; i < n; i++) {
                if (i % labelStep != 0 && i != n - 1) continue;
                double x = xFor(i, plotW);
                Text xl = new Text(labels.get(i));
                xl.setFont(axisFont);
                xl.setFill(tickColor);
                double tw = xl.getLayoutBounds().getWidth();
                double clampedX = Math.max(padLeft() - 6, Math.min(w - padRight() - tw + 6, x - tw / 2.0));
                xl.setX(clampedX);
                xl.setY(padTop() + plotH + 18);
                canvas.getChildren().add(xl);
            }

            // Draw active non-zero smooth spline series (area first, then crisp strokes)
            double baseY = padTop() + plotH;
            List<SeriesData> activeNonZero = new ArrayList<>();
            for (SeriesData s : seriesList) {
                if (hiddenSeries.contains(s.name())) continue;
                boolean hasPositive = false;
                for (double v : s.values()) {
                    if (v > 0) { hasPositive = true; break; }
                }
                if (hasPositive) activeNonZero.add(s);
            }

            for (SeriesData s : activeNonZero) {
                double[] xs = new double[n];
                double[] ys = new double[n];
                for (int i = 0; i < n; i++) {
                    double v = i < s.values().length ? s.values()[i] : 0;
                    xs[i] = xFor(i, plotW);
                    ys[i] = yFor(v, maxY, plotH);
                }

                Path area = buildMonotonePath(xs, ys, true, baseY);
                area.setStroke(Color.TRANSPARENT);
                double topAlpha = dark ? 0.28 : 0.20;
                double midAlpha = dark ? 0.09 : 0.06;
                area.setFill(new LinearGradient(0, padTop(), 0, baseY, false, CycleMethod.NO_CYCLE,
                        new Stop(0.0, Theme.alpha(s.color(), topAlpha)),
                        new Stop(0.68, Theme.alpha(s.color(), midAlpha)),
                        new Stop(1.0, Theme.alpha(s.color(), 0.0))));

                Path stroke = buildMonotonePath(xs, ys, false, baseY);
                stroke.setFill(Color.TRANSPARENT);
                stroke.setStroke(s.color());
                stroke.setStrokeWidth(2.4);
                stroke.setStrokeLineCap(StrokeLineCap.ROUND);
                stroke.setStrokeLineJoin(StrokeLineJoin.ROUND);

                canvas.getChildren().addAll(area, stroke);

                // Subtle peak highlight dots on positive points
                for (int i = 0; i < n; i++) {
                    double v = i < s.values().length ? s.values()[i] : 0;
                    if (v > 0) {
                        Circle pt = new Circle(xs[i], ys[i], 3.0);
                        pt.setFill(dark ? Color.web("#141416") : Color.WHITE);
                        pt.setStroke(s.color());
                        pt.setStrokeWidth(2.0);
                        canvas.getChildren().add(pt);
                    }
                }
            }

            redrawOverlay();
        }

        private void updateHover(double mouseX) {
            if (labels.isEmpty() || getWidth() < 60) return;
            double plotW = Math.max(10, getWidth() - padLeft() - padRight());
            if (mouseX < padLeft() - 12 || mouseX > padLeft() + plotW + 12) {
                if (hoveredIndex != -1) {
                    hoveredIndex = -1;
                    hoverCard.setVisible(false);
                    redrawOverlay();
                }
                return;
            }
            int nearest = 0;
            double bestDist = Double.MAX_VALUE;
            for (int i = 0; i < labels.size(); i++) {
                double dist = Math.abs(mouseX - xFor(i, plotW));
                if (dist < bestDist) {
                    bestDist = dist;
                    nearest = i;
                }
            }
            if (nearest != hoveredIndex) {
                hoveredIndex = nearest;
                redrawOverlay();
            }
        }

        private void redrawOverlay() {
            overlay.getChildren().removeIf(node -> node != hoverCard);
            if (hoveredIndex < 0 || hoveredIndex >= labels.size() || getWidth() < 60 || getHeight() < 60) {
                hoverCard.setVisible(false);
                return;
            }

            boolean dark = Theme.isDarkMode();
            double plotW = Math.max(10, getWidth() - padLeft() - padRight());
            double plotH = Math.max(10, getHeight() - padTop() - padBottom());
            double maxY = maxScale();
            double x = xFor(hoveredIndex, plotW);

            // Vertical crosshair hairline
            Line cross = new Line(x, padTop(), x, padTop() + plotH);
            cross.setStroke(dark ? Color.rgb(255, 255, 255, 0.22) : Color.rgb(0, 0, 0, 0.20));
            cross.setStrokeWidth(1.0);
            cross.getStrokeDashArray().setAll(3.0, 3.0);
            overlay.getChildren().add(0, cross);

            // Active point markers + tooltip content
            hoverCard.getChildren().clear();
            Label header = new Label(labels.get(hoveredIndex));
            header.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: -resik-text;");
            hoverCard.getChildren().add(header);

            double sum = 0;
            for (SeriesData s : seriesList) {
                if (hiddenSeries.contains(s.name())) continue;
                double v = hoveredIndex < s.values().length ? s.values()[hoveredIndex] : 0;
                sum += v;

                if (v > 0) {
                    double y = yFor(v, maxY, plotH);
                    Circle glow = new Circle(x, y, 7.5, Theme.alpha(s.color(), 0.22));
                    Circle dot = new Circle(x, y, 4.2, s.color());
                    dot.setStroke(dark ? Color.web("#141416") : Color.WHITE);
                    dot.setStrokeWidth(1.8);
                    overlay.getChildren().addAll(glow, dot);
                }

                HBox row = new HBox(7);
                row.setAlignment(Pos.CENTER_LEFT);
                Circle sw = new Circle(3.2, s.color());
                Label nm = new Label(s.name());
                nm.setStyle("-fx-font-size: 11px; -fx-text-fill: -resik-text-secondary;");
                Region sp = new Region();
                HBox.setHgrow(sp, Priority.ALWAYS);
                Label vl = new Label((v == Math.rint(v) ? String.valueOf((int) v) : String.format(Locale.US, "%.1f", v)));
                vl.getStyleClass().add("mono-text");
                vl.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: -resik-text;");
                row.getChildren().addAll(sw, nm, sp, vl);
                hoverCard.getChildren().add(row);
            }

            HBox totalRow = new HBox(8);
            totalRow.setAlignment(Pos.CENTER_LEFT);
            totalRow.setPadding(new Insets(4, 0, 0, 0));
            totalRow.setStyle("-fx-border-color: -resik-border-subtle; -fx-border-width: 1 0 0 0;");
            Label tl = new Label("Total");
            tl.setStyle("-fx-font-size: 10.5px; -fx-font-weight: 600; -fx-text-fill: -resik-text-muted;");
            Region tsp = new Region();
            HBox.setHgrow(tsp, Priority.ALWAYS);
            Label tv = new Label((int) Math.round(sum) + " setoran");
            tv.getStyleClass().add("mono-text");
            tv.setStyle("-fx-font-size: 10.5px; -fx-font-weight: 700; -fx-text-fill: -resik-success-text;");
            totalRow.getChildren().addAll(tl, tsp, tv);
            hoverCard.getChildren().add(totalRow);

            hoverCard.setVisible(true);
            hoverCard.applyCss();
            hoverCard.autosize();
            double cw = Math.max(138, hoverCard.prefWidth(-1));
            double ch = hoverCard.prefHeight(cw);
            double cardX = (x + 14 + cw <= getWidth() - 6) ? (x + 14) : Math.max(6, x - cw - 14);
            double cardY = Math.max(padTop(), Math.min(getHeight() - padBottom() - ch, padTop() + 6));
            hoverCard.resizeRelocate(cardX, cardY, cw, ch);
            hoverCard.toFront();
        }
    }

    /**
     * Fritsch-Carlson monotone cubic Hermite interpolation so curves flow smoothly
     * without ever dipping below the 0 baseline or oscillating artificially.
     */
    public static Path buildMonotonePath(double[] xs, double[] ys, boolean closedArea, double baseY) {
        Path path = new Path();
        int n = xs.length;
        if (n == 0) return path;

        path.getElements().add(new MoveTo(xs[0], ys[0]));
        if (n == 1) {
            if (closedArea) {
                path.getElements().add(new LineTo(xs[0], baseY));
                path.getElements().add(new ClosePath());
            }
            return path;
        }

        double[] d = new double[n - 1];
        double[] dx = new double[n - 1];
        for (int i = 0; i < n - 1; i++) {
            dx[i] = Math.max(1e-6, xs[i + 1] - xs[i]);
            d[i] = (ys[i + 1] - ys[i]) / dx[i];
        }

        double[] m = new double[n];
        m[0] = d[0];
        m[n - 1] = d[n - 2];
        for (int i = 1; i < n - 1; i++) {
            if (d[i - 1] * d[i] <= 0) {
                m[i] = 0;
            } else {
                m[i] = (d[i - 1] + d[i]) * 0.5;
            }
        }
        // Preserve monotonicity
        for (int i = 0; i < n - 1; i++) {
            if (Math.abs(d[i]) < 1e-9) {
                m[i] = 0;
                m[i + 1] = 0;
            } else {
                double a = m[i] / d[i];
                double b = m[i + 1] / d[i];
                double norm = a * a + b * b;
                if (norm > 9.0) {
                    double tau = 3.0 / Math.sqrt(norm);
                    m[i] = tau * a * d[i];
                    m[i + 1] = tau * b * d[i];
                }
            }
        }

        for (int i = 0; i < n - 1; i++) {
            double c1x = xs[i] + dx[i] / 3.0;
            double c1y = ys[i] + m[i] * dx[i] / 3.0;
            double c2x = xs[i + 1] - dx[i] / 3.0;
            double c2y = ys[i + 1] - m[i + 1] * dx[i] / 3.0;
            path.getElements().add(new CubicCurveTo(c1x, c1y, c2x, c2y, xs[i + 1], ys[i + 1]));
        }

        if (closedArea) {
            path.getElements().add(new LineTo(xs[n - 1], baseY));
            path.getElements().add(new LineTo(xs[0], baseY));
            path.getElements().add(new ClosePath());
        }
        return path;
    }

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
                    fill.setFill(new LinearGradient(0, by, 0, baseY, false, CycleMethod.NO_CYCLE,
                            new Stop(0.0, b.color()),
                            new Stop(1.0, Theme.alpha(b.color(), dark ? 0.55 : 0.72))));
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

    /** Crisp single-value slim horizontal progress bar (theme-reactive). */
    public static StackPane miniProgressBar(double ratio, Color fill, double height) {
        double clamped = Math.max(0, Math.min(1, ratio));
        Pane host = new Pane();
        host.setMinHeight(height);
        host.setPrefHeight(height);
        host.setMaxHeight(height);
        host.setMinWidth(0);
        host.setMaxWidth(Double.MAX_VALUE);

        Runnable draw = () -> {
            host.getChildren().clear();
            double w = host.getWidth();
            if (w <= 2) return;
            boolean dark = Theme.isDarkMode();
            Rectangle track = new Rectangle(0, 0, w, height);
            track.setArcWidth(height);
            track.setArcHeight(height);
            track.setFill(dark ? Color.rgb(255, 255, 255, 0.065) : Color.rgb(0, 0, 0, 0.065));
            host.getChildren().add(track);
            if (clamped > 0) {
                double fw = Math.max(height, w * clamped);
                Rectangle bar = new Rectangle(0, 0, Math.min(w, fw), height);
                bar.setArcWidth(height);
                bar.setArcHeight(height);
                bar.setFill(fill);
                host.getChildren().add(bar);
            }
        };

        InvalidationListener listener = obs -> draw.run();
        host.widthProperty().addListener(listener);
        Theme.darkModeProperty().addListener(new WeakInvalidationListener(listener));

        StackPane wrap = new StackPane(host);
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
