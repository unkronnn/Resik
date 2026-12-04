package com.resik.admin.ui.design;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/**
 * Docked dark sidebar rail with horizontal ProfileHero at top, pill nav entries
 * with #17C964 active dot, sign-out + collapse controls at bottom, and full
 * 242px / 68px icon-rail responsiveness.
 */
public final class Sidebar extends VBox {

    public static final double EXPANDED_WIDTH = 242;
    public static final double COLLAPSED_WIDTH = 68;

    private final VBox items = new VBox(3);
    private final Map<String, NavItem> entries = new LinkedHashMap<>();
    private final List<Label> sectionLabels = new ArrayList<>();

    private final HBox profileHero = new HBox(12);
    private final StackPane avatarTile = new StackPane();
    private final Label avatarInitial = new Label("A");
    private final VBox profileMeta = new VBox(4);
    private final Label profileName = new Label("Administrator");
    private final Label profileRolePill = new Label("Admin");

    private final VBox footerBox = new VBox(4);
    private final HBox statusRow = new HBox(8);
    private final Circle statusDot = new Circle(3.5, Color.web(Theme.SUCCESS));
    private final Label statusText = new Label("Online · VPS");
    private final NavItem logoutItem;
    private final NavItem collapseItem;

    private String activeId;
    private boolean collapsed = false;
    private boolean userCollapsedPreference = false;
    private Runnable onProfileClick;
    private Runnable onLogoutClick;

    public Sidebar() {
        super(6);
        setPrefWidth(EXPANDED_WIDTH);
        setMinWidth(EXPANDED_WIDTH);
        setMaxWidth(EXPANDED_WIDTH);
        getStyleClass().add("sidebar-docked");
        setPadding(new Insets(14, 10, 12, 10));

        buildProfileHero();
        getChildren().add(profileHero);

        items.setPadding(new Insets(2, 0, 6, 0));
        ScrollPane navScroll = Ui.scroll(items);
        navScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(navScroll, Priority.ALWAYS);
        getChildren().add(navScroll);

        // Footer: Sign Out + Collapse toggle
        footerBox.getStyleClass().add("sidebar-footer");
        footerBox.setPadding(new Insets(10, 0, 0, 0));

        statusRow.setAlignment(Pos.CENTER_LEFT);
        statusRow.setPadding(new Insets(4, 12, 6, 12));
        statusText.setStyle("-fx-font-size: 11.5px; -fx-font-weight: 600; -fx-text-fill: " + Theme.TEXT_MUTED + ";");
        statusRow.getChildren().addAll(statusDot, statusText);

        logoutItem = new NavItem("Keluar", Icon.LOGOUT, false);
        logoutItem.getStyleClass().add("nav-item-logout");
        logoutItem.setOnMouseClicked(e -> {
            if (onLogoutClick != null) onLogoutClick.run();
        });

        collapseItem = new NavItem("Ciutkan", Icon.SIDEBAR, false);
        collapseItem.setOnMouseClicked(e -> {
            userCollapsedPreference = !collapsed;
            setCollapsed(!collapsed);
        });

        footerBox.getChildren().addAll(logoutItem, collapseItem);
        getChildren().add(footerBox);
    }

    private void buildProfileHero() {
        profileHero.setAlignment(Pos.CENTER_LEFT);
        profileHero.setPadding(new Insets(6, 8, 12, 8));
        profileHero.getStyleClass().add("profile-hero");
        profileHero.setOnMouseClicked(e -> {
            if (onProfileClick != null) onProfileClick.run();
        });

        avatarTile.setMinSize(44, 44);
        avatarTile.setPrefSize(44, 44);
        avatarTile.setMaxSize(44, 44);
        avatarTile.getStyleClass().add("profile-avatar-tile");
        avatarInitial.setStyle("-fx-font-size: 17px; -fx-font-weight: 800; -fx-text-fill: #FFFFFF;");
        avatarTile.getChildren().add(avatarInitial);

        profileName.setStyle("-fx-font-size: 15px; -fx-font-weight: 700; -fx-text-fill: " + Theme.TEXT + ";");
        profileName.setMinWidth(0);
        profileName.setMaxWidth(Double.MAX_VALUE);

        profileRolePill.getStyleClass().add("role-pill-admin");

        profileMeta.setMinWidth(0);
        HBox.setHgrow(profileMeta, Priority.ALWAYS);
        profileMeta.getChildren().addAll(profileName, profileRolePill);

        profileHero.getChildren().addAll(avatarTile, profileMeta);
        Tooltip.install(profileHero, new Tooltip("Buka Profil Akun"));
    }

    public void setProfile(String name, String role) {
        String safeName = (name == null || name.isBlank()) ? "Administrator" : name.trim();
        String safeRole = (role == null || role.isBlank()) ? "ADMIN" : role.trim().toUpperCase();
        boolean isBank = "BANK_SAMPAH".equals(safeRole) || "PETUGAS".equals(safeRole);

        profileName.setText(safeName);
        avatarInitial.setText(Ui.initials(safeName));
        profileRolePill.setText(isBank ? "Bank Sampah" : "Admin");
        profileRolePill.getStyleClass().removeAll("role-pill-admin", "role-pill-bank");
        profileRolePill.getStyleClass().add(isBank ? "role-pill-bank" : "role-pill-admin");
    }

    public void setOnProfileClick(Runnable handler) {
        this.onProfileClick = handler;
    }

    public void setOnLogoutClick(Runnable handler) {
        this.onLogoutClick = handler;
    }

    public void addSection(String title) {
        Label label = new Label(title);
        label.getStyleClass().add("nav-section");
        label.setMaxWidth(Double.MAX_VALUE);
        sectionLabels.add(label);
        items.getChildren().add(label);
    }

    public void addItem(String id, String label, Icon icon, Runnable onSelect) {
        NavItem item = new NavItem(label, icon, true);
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

    public String activeId() {
        return activeId;
    }

    public void setStatus(String text, boolean online) {
        statusText.setText(text == null ? "" : text);
        statusDot.setFill(Color.web(online ? Theme.SUCCESS : Theme.WARNING));
    }

    public boolean isCollapsed() {
        return collapsed;
    }

    public boolean isUserCollapsedPreference() {
        return userCollapsedPreference;
    }

    /** Switches between 232px full sidebar and 68px compact icon rail. */
    public void setCollapsed(boolean collapse) {
        if (this.collapsed == collapse) return;
        this.collapsed = collapse;

        double targetW = collapse ? COLLAPSED_WIDTH : EXPANDED_WIDTH;
        setPrefWidth(targetW);
        setMinWidth(targetW);
        setMaxWidth(targetW);

        profileMeta.setVisible(!collapse);
        profileMeta.setManaged(!collapse);
        profileHero.setAlignment(collapse ? Pos.CENTER : Pos.CENTER_LEFT);
        profileHero.setPadding(collapse ? new Insets(6, 0, 12, 0) : new Insets(6, 8, 12, 8));
        double avSize = collapse ? 38 : 44;
        avatarTile.setMinSize(avSize, avSize);
        avatarTile.setPrefSize(avSize, avSize);
        avatarTile.setMaxSize(avSize, avSize);

        for (Label sec : sectionLabels) {
            sec.setVisible(!collapse);
            sec.setManaged(!collapse);
        }

        statusText.setVisible(!collapse);
        statusText.setManaged(!collapse);
        statusRow.setAlignment(collapse ? Pos.CENTER : Pos.CENTER_LEFT);
        statusRow.setPadding(collapse ? new Insets(4, 0, 6, 0) : new Insets(4, 12, 6, 12));

        items.setAlignment(collapse ? Pos.TOP_CENTER : Pos.TOP_LEFT);
        footerBox.setAlignment(collapse ? Pos.CENTER : Pos.CENTER_LEFT);
        entries.values().forEach(item -> item.setCollapsed(collapse));
        logoutItem.setCollapsed(collapse);
        collapseItem.setCollapsed(collapse);
        collapseItem.setLabelText(collapse ? "Perluas" : "Ciutkan");
    }

    private static final class NavItem extends HBox {

        private final Label label;
        private final Region spacer = new Region();
        private final Circle activeDot = new Circle(3, Color.web(Theme.SUCCESS));
        private final boolean hasActiveDot;
        private final Tooltip tooltip;
        private boolean active;

        NavItem(String text, Icon icon, boolean hasActiveDot) {
            super(10);
            this.hasActiveDot = hasActiveDot;
            setAlignment(Pos.CENTER_LEFT);
            setPadding(new Insets(9, 12, 9, 12));
            getStyleClass().add("nav-item");
            setMaxWidth(Double.MAX_VALUE);

            Node iconNode = icon.node(16);
            iconNode.getStyleClass().add("nav-icon");

            label = new Label(text);
            label.getStyleClass().add("nav-label");
            label.setMinWidth(0);

            HBox.setHgrow(spacer, Priority.ALWAYS);
            activeDot.setOpacity(0);

            if (hasActiveDot) {
                getChildren().addAll(iconNode, label, spacer, activeDot);
            } else {
                getChildren().addAll(iconNode, label);
            }

            tooltip = new Tooltip(text);
        }

        void setLabelText(String text) {
            label.setText(text);
            tooltip.setText(text);
        }

        void setActive(boolean active) {
            this.active = active;
            getStyleClass().remove("nav-item-active");
            if (active) getStyleClass().add("nav-item-active");
            activeDot.setOpacity(active ? 1 : 0);
        }

        void setCollapsed(boolean collapsed) {
            label.setVisible(!collapsed);
            label.setManaged(!collapsed);
            spacer.setVisible(!collapsed);
            spacer.setManaged(!collapsed);
            if (hasActiveDot) {
                activeDot.setVisible(!collapsed);
                activeDot.setManaged(!collapsed);
            }
            setAlignment(collapsed ? Pos.CENTER : Pos.CENTER_LEFT);
            setPadding(collapsed ? new Insets(9, 0, 9, 0) : new Insets(9, 12, 9, 12));
            setMaxWidth(collapsed ? 42 : Double.MAX_VALUE);
            setPrefWidth(collapsed ? 42 : Region.USE_COMPUTED_SIZE);
            if (collapsed) {
                Tooltip.install(this, tooltip);
            } else {
                Tooltip.uninstall(this, tooltip);
            }
        }
    }
}
