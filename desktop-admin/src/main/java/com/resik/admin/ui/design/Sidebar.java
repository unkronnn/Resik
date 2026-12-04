package com.resik.admin.ui.design;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/** Obsidian workspace rail with borderless brand hero, neutral pills, and #17C964 active dot. */
public final class Sidebar extends VBox {

    private final VBox items = new VBox(3);
    private final Map<String, NavItem> entries = new LinkedHashMap<>();
    private final Label statusText = new Label();
    private final Circle statusDot = new Circle(3.5, Color.web(Theme.SUCCESS));
    private String activeId;

    public Sidebar() {
        super(4);
        setPrefWidth(Theme.SIDEBAR_WIDTH);
        setMinWidth(Theme.SIDEBAR_WIDTH);
        setMaxWidth(Theme.SIDEBAR_WIDTH);
        getStyleClass().add("sidebar-panel");
        setPadding(new Insets(18, 12, 14, 12));

        getChildren().add(brand());

        items.setPadding(new Insets(4, 0, 4, 0));
        var navScroll = Ui.scroll(items);
        navScroll.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(navScroll, Priority.ALWAYS);
        getChildren().add(navScroll);

        getChildren().add(footer());
    }

    private HBox brand() {
        HBox brand = new HBox(12);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(2, 8, 14, 8));

        StackPane logoPane = new StackPane();
        logoPane.setMinSize(44, 44);
        logoPane.setPrefSize(44, 44);
        logoPane.setMaxSize(44, 44);
        logoPane.setStyle("-fx-background-color: #1C1C1F;"
                + " -fx-background-radius: 14;"
                + " -fx-border-color: rgba(255,255,255,0.08);"
                + " -fx-border-width: 1;"
                + " -fx-border-radius: 14;");
        var logoStream = getClass().getResourceAsStream("/resik-logo.png");
        if (logoStream != null) {
            ImageView logo = new ImageView(new Image(logoStream));
            logo.setFitWidth(24);
            logo.setFitHeight(24);
            logo.setPreserveRatio(true);
            logoPane.getChildren().add(logo);
        } else {
            Label fallback = new Label("R");
            fallback.setFont(Theme.fontBold(18));
            fallback.setTextFill(Color.web(Theme.SUCCESS));
            logoPane.getChildren().add(fallback);
        }

        VBox text = new VBox(2);
        Label title = new Label("Resik");
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT + ";");
        Label caption = new Label("Obsidian Console");
        caption.setStyle("-fx-font-size: 11px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");
        text.getChildren().addAll(title, caption);

        brand.getChildren().addAll(logoPane, text);
        return brand;
    }

    private HBox footer() {
        HBox chip = new HBox(8);
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.setPadding(new Insets(9, 14, 9, 14));
        chip.setStyle("-fx-background-color: #1C1C1F;"
                + " -fx-background-radius: 999;"
                + " -fx-border-color: rgba(255,255,255,0.06);"
                + " -fx-border-width: 1;"
                + " -fx-border-radius: 999;");

        statusText.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: " + Theme.TEXT_MUTED + ";");

        chip.getChildren().addAll(statusDot, statusText);
        HBox wrapper = new HBox(chip);
        HBox.setHgrow(chip, Priority.ALWAYS);
        wrapper.setPadding(new Insets(6, 4, 0, 4));
        return wrapper;
    }

    public void addSection(String title) {
        Label label = new Label(title.toUpperCase(Locale.ROOT));
        label.getStyleClass().add("nav-section");
        label.setMaxWidth(Double.MAX_VALUE);
        items.getChildren().add(label);
    }

    public void addItem(String id, String label, Icon icon, Runnable onSelect) {
        NavItem item = new NavItem(label, icon);
        item.setOnMouseClicked(event -> {
            select(id);
            onSelect.run();
        });
        entries.put(id, item);
        items.getChildren().add(item);
    }

    public void select(String id) {
        activeId = id;
        entries.forEach((key, item) -> item.setActive(key.equals(id)));
    }

    public String activeId() { return activeId; }

    public void setStatus(String text, boolean online) {
        statusText.setText(text);
        statusDot.setFill(Color.web(online ? Theme.SUCCESS : Theme.WARNING));
    }

    private static final class NavItem extends HBox {

        private final Node iconNode;
        private final Label label;
        private final Circle activeDot = new Circle(3, Color.web(Theme.SUCCESS));

        NavItem(String text, Icon icon) {
            super(10);
            setAlignment(Pos.CENTER_LEFT);
            setPadding(new Insets(9, 14, 9, 14));
            getStyleClass().add("nav-item");
            setMaxWidth(Double.MAX_VALUE);

            iconNode = icon.node(16);
            iconNode.getStyleClass().add("nav-icon");

            label = new Label(text);
            label.getStyleClass().add("nav-label");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            activeDot.setOpacity(0);
            getChildren().addAll(iconNode, label, spacer, activeDot);
        }

        void setActive(boolean active) {
            getStyleClass().remove("nav-item-active");
            if (active) getStyleClass().add("nav-item-active");
            activeDot.setOpacity(active ? 1 : 0);
        }
    }
}
