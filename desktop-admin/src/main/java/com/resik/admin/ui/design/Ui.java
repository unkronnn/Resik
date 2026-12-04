package com.resik.admin.ui.design;

import java.util.List;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/** Factory methods and responsive layout builders for Resik Desktop Admin. */
public final class Ui {

    private Ui() { }

    /* ---------- surfaces ---------- */

    public static VBox card() {
        return card("glass-card");
    }

    public static VBox cardStrong() {
        return card("glass-card-strong");
    }

    public static VBox card(String styleClass) {
        VBox box = new VBox(14);
        box.setPadding(new Insets(18, 20, 18, 20));
        box.setMinWidth(0);
        box.setMaxWidth(Double.MAX_VALUE);
        box.getStyleClass().add(styleClass);
        return box;
    }

    /* ---------- responsive layout helpers ---------- */

    /** Wrapping toolbar that never clips buttons on narrower windows. */
    public static FlowPane toolbar(Node... nodes) {
        FlowPane pane = new FlowPane(8, 8);
        pane.setAlignment(Pos.CENTER_LEFT);
        pane.setMinWidth(0);
        pane.setMaxWidth(Double.MAX_VALUE);
        if (nodes != null && nodes.length > 0) {
            pane.getChildren().addAll(nodes);
        }
        return pane;
    }

    /**
     * Responsive bento grid that automatically reflows between 4 columns, 2 columns,
     * and 1 column based on container width with equal percentage widths.
     */
    public static GridPane responsiveGrid(List<? extends Node> nodes, ReadOnlyDoubleProperty widthProp,
                                          double fourColMinWidth, double twoColMinWidth) {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setMinWidth(0);
        grid.setMaxWidth(Double.MAX_VALUE);

        Runnable layout = () -> {
            double w = widthProp == null ? 1200 : widthProp.get();
            int cols = w >= fourColMinWidth ? Math.min(4, nodes.size())
                    : (w >= twoColMinWidth ? Math.min(2, nodes.size()) : 1);
            if (cols <= 0) cols = 1;

            grid.getChildren().clear();
            grid.getColumnConstraints().clear();
            for (int c = 0; c < cols; c++) {
                ColumnConstraints cc = new ColumnConstraints();
                cc.setPercentWidth(100.0 / cols);
                cc.setHgrow(Priority.ALWAYS);
                cc.setFillWidth(true);
                grid.getColumnConstraints().add(cc);
            }
            for (int i = 0; i < nodes.size(); i++) {
                Node n = nodes.get(i);
                if (n instanceof Region r) {
                    r.setMinWidth(0);
                    r.setMaxWidth(Double.MAX_VALUE);
                }
                GridPane.setHgrow(n, Priority.ALWAYS);
                GridPane.setFillWidth(n, true);
                grid.add(n, i % cols, i / cols);
            }
        };

        layout.run();
        if (widthProp != null) {
            final int[] lastCols = {-1};
            widthProp.addListener((obs, oldV, newV) -> {
                double w = newV.doubleValue();
                int cols = w >= fourColMinWidth ? Math.min(4, nodes.size())
                        : (w >= twoColMinWidth ? Math.min(2, nodes.size()) : 1);
                if (cols != lastCols[0]) {
                    lastCols[0] = cols;
                    layout.run();
                }
            });
        }
        return grid;
    }

    /**
     * Responsive 2-column split (e.g. 58% / 42%) that automatically
     * stacks vertically below {@code breakpoint} width.
     */
    public static GridPane responsiveSplit(Node left, Node right, ReadOnlyDoubleProperty widthProp,
                                           double breakpoint, double leftPercent) {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        grid.setMinWidth(0);
        grid.setMaxWidth(Double.MAX_VALUE);

        if (left instanceof Region r) { r.setMinWidth(0); r.setMaxWidth(Double.MAX_VALUE); }
        if (right instanceof Region r) { r.setMinWidth(0); r.setMaxWidth(Double.MAX_VALUE); }

        Runnable apply = () -> {
            double w = widthProp == null ? 1200 : widthProp.get();
            boolean sideBySide = w >= breakpoint;
            grid.getChildren().clear();
            grid.getColumnConstraints().clear();

            if (sideBySide) {
                ColumnConstraints c1 = new ColumnConstraints();
                c1.setPercentWidth(leftPercent);
                c1.setHgrow(Priority.ALWAYS);
                c1.setFillWidth(true);

                ColumnConstraints c2 = new ColumnConstraints();
                c2.setPercentWidth(100.0 - leftPercent);
                c2.setHgrow(Priority.ALWAYS);
                c2.setFillWidth(true);

                grid.getColumnConstraints().addAll(c1, c2);
                grid.add(left, 0, 0);
                grid.add(right, 1, 0);
            } else {
                ColumnConstraints c1 = new ColumnConstraints();
                c1.setPercentWidth(100.0);
                c1.setHgrow(Priority.ALWAYS);
                c1.setFillWidth(true);
                grid.getColumnConstraints().add(c1);
                grid.add(left, 0, 0);
                grid.add(right, 0, 1);
            }
            GridPane.setHgrow(left, Priority.ALWAYS);
            GridPane.setHgrow(right, Priority.ALWAYS);
            GridPane.setFillWidth(left, true);
            GridPane.setFillWidth(right, true);
        };

        apply.run();
        if (widthProp != null) {
            final boolean[] lastSide = {widthProp.get() >= breakpoint};
            widthProp.addListener((obs, oldV, newV) -> {
                boolean side = newV.doubleValue() >= breakpoint;
                if (side != lastSide[0]) {
                    lastSide[0] = side;
                    apply.run();
                }
            });
        }
        return grid;
    }

    public static HBox row() {
        HBox box = new HBox(12);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setMinWidth(0);
        return box;
    }

    public static HBox row(double spacing) {
        HBox box = new HBox(spacing);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setMinWidth(0);
        return box;
    }

    /** A nested dark row used for list entries inside cards. */
    public static HBox rowCard() {
        return rowCard(16);
    }

    public static HBox rowCard(double spacing) {
        HBox box = new HBox(spacing);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(12, 16, 12, 16));
        box.setMinWidth(0);
        box.setMaxWidth(Double.MAX_VALUE);
        box.getStyleClass().add("row-card");
        return box;
    }

    public static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    public static Region vSpacer() {
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    /* ---------- text ---------- */

    public static Label title(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("page-title");
        return label;
    }

    public static Label subtitle(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("page-subtitle");
        return label;
    }

    public static Label eyebrow(String text) {
        Label label = new Label(text == null ? "" : text.toUpperCase(java.util.Locale.ROOT));
        label.getStyleClass().add("page-eyebrow");
        return label;
    }

    public static Label heading(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("card-title");
        return label;
    }

    public static Label muted(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("label-muted");
        return label;
    }

    public static Label subtle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("label-subtle");
        return label;
    }

    /** The heading block used at the top of a card. */
    public static VBox cardHeader(String title, String description) {
        VBox head = new VBox(3);
        head.setMinWidth(0);
        head.getChildren().add(heading(title));
        if (description != null && !description.isBlank()) {
            Label desc = subtle(description);
            desc.setWrapText(true);
            head.getChildren().add(desc);
        }
        return head;
    }

    /* ---------- controls ---------- */

    public static Button button(String text, String variant, EventHandler<ActionEvent> action) {
        Button button = new Button(text);
        button.getStyleClass().addAll("btn", variant);
        if (action != null) button.setOnAction(action);
        return button;
    }

    public static Button button(String text, String variant) {
        return button(text, variant, null);
    }

    public static TextField textField() {
        TextField field = new TextField();
        field.getStyleClass().add("input");
        return field;
    }

    public static TextField textField(String prompt) {
        TextField field = textField();
        field.setPromptText(prompt);
        return field;
    }

    public static PasswordField passwordField(String prompt) {
        PasswordField field = new PasswordField();
        field.getStyleClass().add("input");
        field.setPromptText(prompt);
        return field;
    }

    public static <T> ComboBox<T> comboBox() {
        ComboBox<T> combo = new ComboBox<>();
        combo.setPrefHeight(Theme.CONTROL_HEIGHT);
        combo.getStyleClass().add("glass-combo");
        return combo;
    }

    public static DatePicker datePicker() {
        DatePicker picker = new DatePicker();
        picker.setPrefHeight(Theme.CONTROL_HEIGHT);
        picker.getStyleClass().add("glass-combo");
        return picker;
    }

    public static ScrollPane scroll(Parent content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.getStyleClass().add("scroll-glass");
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(false);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        return scroll;
    }

    public static ScrollPane scrollTransparent(Parent content) {
        return scroll(content);
    }

    public static <T> TableView<T> table() {
        TableView<T> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setMinHeight(300);
        table.setPrefHeight(420);
        table.setMinWidth(0);
        table.setMaxWidth(Double.MAX_VALUE);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.getStyleClass().add("table-glass");
        return table;
    }

    /* ---------- badges & status ---------- */

    public static Label badge(String text, Theme.StatusStyle style) {
        Label badge = new Label(text == null ? "" : text);
        badge.setMinWidth(Region.USE_PREF_SIZE);
        badge.getStyleClass().add("badge");
        badge.setStyle("-fx-background-color: " + style.background() + ";"
                + " -fx-text-fill: " + style.foreground() + ";"
                + " -fx-background-radius: 999;"
                + " -fx-border-color: " + style.border() + ";"
                + " -fx-border-width: 1;"
                + " -fx-border-radius: 999;"
                + " -fx-padding: 4 11;"
                + " -fx-font-size: 10.5px;"
                + " -fx-font-weight: 700;");
        return badge;
    }

    public static Label statusBadge(String status) {
        return badge(status, Theme.statusOf(status));
    }

    public static Label badge(String text, String foreground, String background, String border) {
        return badge(text, new Theme.StatusStyle(foreground, background, border));
    }

    /* ---------- avatar ---------- */

    public static StackPane avatar(String name, double size) {
        Circle circle = new Circle(size / 2);
        circle.setFill(Color.web(Theme.ACCENT_LIGHT));
        Label initials = new Label(initials(name));
        initials.setFont(Theme.fontBold(size * 0.42));
        initials.setTextFill(Color.WHITE);
        StackPane pane = new StackPane(circle, initials);
        pane.setMinSize(size, size);
        pane.setPrefSize(size, size);
        pane.setMaxSize(size, size);
        return pane;
    }

    /* ---------- empty state ---------- */

    public static VBox emptyState(String title, String description) {
        VBox box = new VBox(8);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(48, 24, 48, 24));

        StackPane glyph = new StackPane(Icon.PROFIL.node(26, Color.web(Theme.ACCENT_LIGHT)));
        glyph.setMinSize(54, 54);
        glyph.setPrefSize(54, 54);
        glyph.setMaxSize(54, 54);
        glyph.setStyle("-fx-background-color: " + Theme.ACCENT_SOFT + "; -fx-background-radius: 18;");

        Label titleLabel = heading(title);
        titleLabel.getStyleClass().remove("card-title");
        titleLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT_MUTED + ";");
        Label descLabel = subtle(description);
        descLabel.setWrapText(true);
        descLabel.setAlignment(Pos.CENTER);

        box.getChildren().addAll(glyph, titleLabel, descLabel);
        return box;
    }

    /* ---------- helpers ---------- */

    public static String initials(String name) {
        if (name == null || name.isBlank()) return "?";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1))
                .toUpperCase(java.util.Locale.ROOT);
    }

    public static void grow(Node node, Priority priority) {
        HBox.setHgrow(node, priority);
    }
}
