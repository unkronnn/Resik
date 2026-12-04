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
 * Minimal unified frameless titlebar (44px height) combining brand mark, workspace
 * breadcrumb, optional utility pills, dark/light theme toggle, drag region, and
 * native-feel minimize/maximize/close window controls.
 */
public final class AppTitleBar extends HBox {

    private final HBox leftBox = new HBox(8);
    private final HBox contextBox = new HBox(8);
    private final Region dragRegion = new Region();
    private final HBox rightActions = new HBox(6);
    private final HBox winControls = new HBox(2);

    private final Button themeBtn;
    private final Button minBtn;
    private final Button maxBtn;
    private final Button closeBtn;

    private final HBox statusPill = new HBox(6);
    private final Circle statusDot = new Circle(3.2, Color.web(Theme.SUCCESS));
    private final Label statusLabel = new Label();
    private final Label pageBadge = new Label();

    public AppTitleBar() {
        setAlignment(Pos.CENTER_LEFT);
        setMinHeight(44);
        setPrefHeight(44);
        setMaxHeight(44);
        setMaxWidth(Double.MAX_VALUE);
        setPadding(new Insets(0, 10, 0, 16));
        getStyleClass().add("app-titlebar");

        leftBox.setAlignment(Pos.CENTER_LEFT);
        contextBox.setAlignment(Pos.CENTER_LEFT);
        rightActions.setAlignment(Pos.CENTER_RIGHT);
        winControls.setAlignment(Pos.CENTER_RIGHT);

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

        pageBadge.getStyleClass().add("titlebar-page-label");
        pageBadge.setVisible(false);
        pageBadge.setManaged(false);

        dragRegion.setMinWidth(24);
        dragRegion.setMaxHeight(Double.MAX_VALUE);
        HBox.setHgrow(dragRegion, Priority.ALWAYS);

        // Dark / Light mode icon button
        themeBtn = new Button();
        themeBtn.setMinSize(28, 28);
        themeBtn.setPrefSize(28, 28);
        themeBtn.setMaxSize(28, 28);
        themeBtn.setFocusTraversable(false);
        themeBtn.getStyleClass().add("titlebar-icon-btn");
        syncThemeIcon();
        themeBtn.setOnAction(e -> Theme.toggleDarkMode());
        Theme.darkModeProperty().addListener((obs, oldV, newV) -> syncThemeIcon());

        // Window controls (Minimize, Maximize/Restore, Close)
        minBtn = winButton(Icon.MINIMIZE, "Minimize", false);
        maxBtn = winButton(Icon.MAXIMIZE, "Maximize", false);
        closeBtn = winButton(Icon.CLOSE, "Tutup", true);
        winControls.getChildren().addAll(minBtn, maxBtn, closeBtn);
        winControls.setPadding(new Insets(0, 0, 0, 2));

        getChildren().addAll(leftBox, dragRegion, rightActions, statusPill, themeBtn, winControls);
        setSpacing(6);
    }

    private void syncThemeIcon() {
        boolean dark = Theme.isDarkMode();
        Node ic = (dark ? Icon.SUN : Icon.MOON).node(14.5, null, 1.85);
        ic.getStyleClass().add("win-btn-icon");
        themeBtn.setGraphic(ic);
        themeBtn.setTooltip(new Tooltip(dark ? "Ubah ke Mode Terang" : "Ubah ke Mode Gelap"));
    }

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

    public AppTitleBar setWorkspaceContext(String roleText) {
        contextBox.getChildren().clear();
        if (roleText != null && !roleText.isBlank()) {
            Label dot = new Label("·");
            dot.getStyleClass().add("titlebar-sep");
            Label rolePill = new Label(roleText);
            rolePill.getStyleClass().add("titlebar-role-pill");
            contextBox.getChildren().addAll(dot, rolePill, pageBadge);
        }
        return this;
    }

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

    public AppTitleBar addRightAction(Node node) {
        rightActions.getChildren().add(node);
        return this;
    }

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
        btn.setMinSize(30, 28);
        btn.setPrefSize(30, 28);
        btn.setMaxSize(30, 28);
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
