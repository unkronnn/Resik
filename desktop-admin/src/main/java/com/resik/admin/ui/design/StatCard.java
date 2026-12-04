package com.resik.admin.ui.design;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * Clean KPI summary card with inline colored icon, optional top-right status pill,
 * tabular readout, delta/hint subtitle, and optional smooth mini sparkline curve.
 */
public final class StatCard extends VBox {

    private final Label value;
    private final Label hint;
    private final Label pill;
    private final Pane sparkHost = new Pane();

    public StatCard(String caption, String initialValue) {
        this(caption, initialValue, Icon.DASHBOARD, Theme.TINT_GREEN);
    }

    public StatCard(String caption, String initialValue, Icon icon, Color tint) {
        super(12);
        setPadding(new Insets(16, 18, 16, 18));
        setMinHeight(114);
        setMinWidth(0);
        setMaxWidth(Double.MAX_VALUE);
        getStyleClass().addAll("glass-card", "stat-card");

        // Top row: inline icon + caption on left, optional pill on right
        HBox head = new HBox(7);
        head.setAlignment(Pos.CENTER_LEFT);
        head.setMinWidth(0);

        Label captionLabel = new Label(caption);
        captionLabel.setMinWidth(0);
        captionLabel.getStyleClass().add("kpi-caption");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        pill = new Label();
        pill.getStyleClass().add("kpi-pill");
        pill.setVisible(false);
        pill.setManaged(false);
        pill.setMinWidth(Region.USE_PREF_SIZE);

        head.getChildren().addAll(icon.node(15, tint), captionLabel, spacer, pill);

        // Bottom row: value + hint on left, optional sparkline on right
        value = new Label(initialValue == null ? "—" : initialValue);
        value.setMinWidth(0);
        value.getStyleClass().add("kpi-value");

        hint = new Label("");
        hint.setMinWidth(0);
        hint.getStyleClass().add("kpi-hint");
        hint.setVisible(false);
        hint.setManaged(false);

        VBox valueCol = new VBox(4, value, hint);
        valueCol.setMinWidth(0);
        HBox.setHgrow(valueCol, Priority.ALWAYS);

        sparkHost.setMinSize(66, 26);
        sparkHost.setPrefSize(66, 26);
        sparkHost.setMaxSize(66, 26);
        sparkHost.setVisible(false);
        sparkHost.setManaged(false);

        HBox bottom = new HBox(10, valueCol, sparkHost);
        bottom.setAlignment(Pos.BOTTOM_LEFT);
        bottom.setMinWidth(0);

        getChildren().addAll(head, bottom);
    }

    public void setValue(String text) {
        value.setText(text == null || text.isBlank() ? "—" : text);
    }

    public void setHint(String text) {
        setHint(text, false);
    }

    public void setHint(String text, boolean positive) {
        hint.setText(text == null ? "" : text);
        boolean visible = !hint.getText().isEmpty();
        hint.setVisible(visible);
        hint.setManaged(visible);
        hint.getStyleClass().removeAll("kpi-hint", "kpi-hint-positive");
        hint.getStyleClass().add(positive ? "kpi-hint-positive" : "kpi-hint");
    }

    public void setPill(String text, boolean success) {
        boolean show = text != null && !text.isBlank();
        pill.setText(show ? text : "");
        pill.setVisible(show);
        pill.setManaged(show);
        pill.getStyleClass().removeAll("kpi-pill", "kpi-pill-success");
        pill.getStyleClass().add(success ? "kpi-pill-success" : "kpi-pill");
    }

    /** Renders a crisp mini vector sparkline curve in the bottom-right corner of the KPI card. */
    public void setSparkline(double[] points, Color color) {
        sparkHost.getChildren().clear();
        if (points == null || points.length < 2) {
            sparkHost.setVisible(false);
            sparkHost.setManaged(false);
            return;
        }
        double min = Double.MAX_VALUE, max = Double.MIN_VALUE;
        for (double p : points) {
            if (p < min) min = p;
            if (p > max) max = p;
        }
        double range = Math.max(1e-6, max - min);
        double w = 64.0, h = 24.0;
        Polyline line = new Polyline();
        for (int i = 0; i < points.length; i++) {
            double x = (w / (points.length - 1)) * i + 1;
            double norm = (points[i] - min) / range;
            double y = h - 3 - norm * (h - 6);
            line.getPoints().addAll(x, y);
        }
        line.setStroke(color == null ? Theme.TINT_GREEN : color);
        line.setStrokeWidth(2.0);
        line.setStrokeLineCap(StrokeLineCap.ROUND);
        line.setStrokeLineJoin(StrokeLineJoin.ROUND);
        sparkHost.getChildren().add(line);
        sparkHost.setVisible(true);
        sparkHost.setManaged(true);
    }
}
