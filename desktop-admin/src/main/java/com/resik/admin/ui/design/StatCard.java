package com.resik.admin.ui.design;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/**
 * Dark KPI summary card with subtle hairline border, responsive minWidth(0),
 * and crisp tabular metric readout.
 */
public final class StatCard extends VBox {

    private final Label value;
    private final Label hint;

    public StatCard(String caption, String initialValue) {
        this(caption, initialValue, Icon.DASHBOARD, Theme.TINT_GREEN);
    }

    public StatCard(String caption, String initialValue, Icon icon, Color tint) {
        super(8);
        setPadding(new Insets(16, 18, 16, 18));
        setMinWidth(0);
        setMaxWidth(Double.MAX_VALUE);
        getStyleClass().addAll("glass-card", "stat-card");

        HBox head = new HBox(9);
        head.setAlignment(Pos.CENTER_LEFT);
        head.setMinWidth(0);

        StackPane chip = new StackPane(icon.node(15, tint));
        chip.setMinSize(30, 30);
        chip.setPrefSize(30, 30);
        chip.setMaxSize(30, 30);
        chip.setStyle("-fx-background-color: " + Theme.rgba(tint, 0.14) + ";"
                + " -fx-background-radius: 9;"
                + " -fx-border-color: " + Theme.rgba(tint, 0.26) + ";"
                + " -fx-border-width: 1;"
                + " -fx-border-radius: 9;");

        Label captionLabel = Ui.muted(caption);
        captionLabel.setMinWidth(0);
        captionLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: " + Theme.TEXT_MUTED + ";");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        head.getChildren().addAll(chip, captionLabel, spacer);

        value = new Label(initialValue == null ? "—" : initialValue);
        value.setMinWidth(0);
        value.setStyle("-fx-font-size: 25px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT + ";");

        hint = Ui.subtle("");
        hint.setMinWidth(0);
        hint.setStyle("-fx-font-size: 11.5px; -fx-text-fill: " + Theme.TEXT_SUBTLE + ";");
        hint.setVisible(false);
        hint.setManaged(false);

        getChildren().addAll(head, value, hint);
    }

    public void setValue(String text) {
        value.setText(text == null || text.isBlank() ? "—" : text);
    }

    public void setHint(String text) {
        hint.setText(text == null ? "" : text);
        boolean visible = !hint.getText().isEmpty();
        hint.setVisible(visible);
        hint.setManaged(visible);
    }
}
