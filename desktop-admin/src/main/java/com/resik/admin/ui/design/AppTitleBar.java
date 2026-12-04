package com.resik.admin.ui.design;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;

/**
 * Unified frameless titlebar (42px height) that merges the OS window chrome,
 * brand identity, live workspace context/status, quick actions, and
 * minimize/maximize/close buttons into a single dark bar.
 */
public final class AppTitleBar extends HBox {

    private final HBox leftBox = new HBox(8);
    private final HBox contextBox = new HBox(8);
    private final Region dragRegion = new Region();
    private final HBox rightActions = new HBox(6);
    private final HBox winControls = new HBox(2);

    private final Button minBtn;
    private final Button maxBtn;
    private final Button closeBtn;

    private final HBox statusPill = new HBox(6);
    private final Circle statusDot = new Circle(3.2, Color.web(Theme.SUCCESS));
    private final Label statusLabel = new Label();
    private final Label pageBadge = new Label();

    public AppTitleBar() {
        setAlignment(Pos.CENTER_LEFT);
        setMinHeight(42);
        setPrefHeight(42);
        setMaxHeight(42);
        setMaxWidth(Double.MAX_VALUE);
        setPadding(new Insets(0, 8, 0, 14));
        getStyleClass().add("app-titlebar");

        leftBox.setAlignment(Pos.CENTER_LEFT);
        contextBox.setAlignment(Pos.CENTER_LEFT);
        rightActions.setAlignment(Pos.CENTER_RIGHT);
        winControls.setAlignment(Pos.CENTER_RIGHT);

        // Brand mark + title
        StackPane brandMark = new StackPane();
        brandMark.setMinSize(22, 22);
        brandMark.setPrefSize(22, 22);
        brandMark.setMaxSize(22, 22);
        brandMark.getStyleClass().add("brand-mark");
        var logoStream = getClass().getResourceAsStream("/resik-logo.png");
        if (logoStream != null) {
            ImageView logo = new ImageView(new Image(logoStream));
            logo.setFitWidth(14);
            logo.setFitHeight(14);
            logo.setPreserveRatio(true);
            brandMark.getChildren().add(logo);
        } else {
            Label fallback = new Label("R");
            fallback.setStyle("-fx-font-size: 11px; -fx-font-weight: 800; -fx-text-fill: " + Theme.SUCCESS + ";");
            brandMark.getChildren().add(fallback);
        }

        Label brandTitle = new Label("Resik");
        brandTitle.getStyleClass().add("brand-title");

        leftBox.getChildren().addAll(brandMark, brandTitle, contextBox);

        // Live status pill (compact 26px height, centered vertically in 42px bar)
        statusPill.setAlignment(Pos.CENTER);
        statusPill.setPadding(new Insets(0, 10, 0, 9));
        statusPill.setMinHeight(26);
        statusPill.setPrefHeight(26);
        statusPill.setMaxHeight(26);
        statusPill.getStyleClass().add("titlebar-status-pill");
        statusLabel.getStyleClass().add("titlebar-status-text");
        statusPill.getChildren().addAll(statusDot, statusLabel);
        statusPill.setVisible(false);
        statusPill.setManaged(false);

        // Page context badge (hidden until setPageTitle is called)
        pageBadge.getStyleClass().add("titlebar-page-label");
        pageBadge.setVisible(false);
        pageBadge.setManaged(false);

        // Drag region fills all available horizontal space
        dragRegion.setMinWidth(24);
        dragRegion.setMaxHeight(Double.MAX_VALUE);
        HBox.setHgrow(dragRegion, Priority.ALWAYS);

        // Window control buttons (Minimize, Maximize/Restore, Close)
        minBtn = winButton(Icon.MINIMIZE, "Minimize", false);
        maxBtn = winButton(Icon.MAXIMIZE, "Maximize", false);
        closeBtn = winButton(Icon.CLOSE, "Tutup", true);
        winControls.getChildren().addAll(minBtn, maxBtn, closeBtn);
        winControls.setPadding(new Insets(0, 0, 0, 4));

        getChildren().addAll(leftBox, dragRegion, rightActions, statusPill, winControls);
        setSpacing(8);
    }

    /** Wires drag, double-click maximize, and minimize/maximize/close actions to a Stage. */
    public void bindStage(Stage stage) {
        WindowChrome chrome = WindowChrome.of(stage);
        chrome.installDrag(leftBox);
        chrome.installDrag(dragRegion);

        minBtn.setOnAction(e -> chrome.minimize());
        maxBtn.setOnAction(e -> chrome.toggleMaximize());
        closeBtn.setOnAction(e -> chrome.close());

        Runnable syncMaxIcon = () -> {
            boolean isMax = chrome.isMaximized();
            maxBtn.setGraphic(winIcon(isMax ? Icon.RESTORE : Icon.MAXIMIZE, 11.5));
            maxBtn.setTooltip(new Tooltip(isMax ? "Restore" : "Maximize"));
        };
        syncMaxIcon.run();
        chrome.maximizedProperty().addListener((obs, oldV, newV) -> syncMaxIcon.run());
    }

    /** Adds a subtle workspace context pill (e.g. role badge) next to the brand name. */
    public AppTitleBar setWorkspaceContext(String roleText) {
        contextBox.getChildren().clear();
        if (roleText != null && !roleText.isBlank()) {
            Label dot = new Label("·");
            dot.setStyle("-fx-text-fill: #52525B; -fx-font-size: 13px; -fx-font-weight: 700;");

            Label rolePill = new Label(roleText);
            rolePill.getStyleClass().add("titlebar-role-pill");

            contextBox.getChildren().addAll(dot, rolePill, pageBadge);
        }
        return this;
    }

    /** Updates the current section label shown subtly beside the role pill. */
    public void setPageTitle(String title) {
        if (title == null || title.isBlank()) {
            pageBadge.setVisible(false);
            pageBadge.setManaged(false);
            return;
        }
        pageBadge.setText("/  " + title);
        pageBadge.setVisible(true);
        pageBadge.setManaged(true);
    }

    /** Updates the live connection status pill on the right side of the titlebar. */
    public void setStatus(String text, boolean online) {
        if (text == null || text.isBlank()) {
            statusPill.setVisible(false);
            statusPill.setManaged(false);
            return;
        }
        statusLabel.setText(text);
        statusDot.setFill(Color.web(online ? Theme.SUCCESS : Theme.WARNING));
        statusPill.setVisible(true);
        statusPill.setManaged(true);
    }

    /** Adds a compact control (such as quick chat pill or refresh button) to the right utility area. */
    public AppTitleBar addRightAction(Node node) {
        rightActions.getChildren().add(node);
        return this;
    }

    /** Toggles compact mode for narrow window widths to prevent titlebar crowding. */
    public void setCompact(boolean compact) {
        pageBadge.setVisible(!compact && pageBadge.getText() != null && !pageBadge.getText().isBlank());
        pageBadge.setManaged(pageBadge.isVisible());
        statusLabel.setVisible(!compact);
        statusLabel.setManaged(!compact);
        statusPill.setPadding(compact ? new Insets(0, 8, 0, 8) : new Insets(0, 10, 0, 9));
    }

    private static Button winButton(Icon icon, String tooltip, boolean isClose) {
        Button btn = new Button();
        btn.setGraphic(winIcon(icon, icon == Icon.MAXIMIZE ? 11.5 : 12.5));
        btn.setMinSize(32, 28);
        btn.setPrefSize(32, 28);
        btn.setMaxSize(32, 28);
        btn.setFocusTraversable(false);
        btn.getStyleClass().add("win-btn");
        if (isClose) btn.getStyleClass().add("win-btn-close");
        btn.setTooltip(new Tooltip(tooltip));
        return btn;
    }

    private static Node winIcon(Icon icon, double size) {
        Node n = icon.node(size, null, 1.85);
        n.getStyleClass().add("win-btn-icon");
        return n;
    }
}
