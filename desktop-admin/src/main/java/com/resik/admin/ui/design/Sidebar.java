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
 * Docked collapsible navigation rail featuring a horizontal ProfileHero, pill nav
 * items with live count badges or emerald active dot, compact telemetry footer,
 * and automatic/manual 240px / 68px collapse.
 */
public final class Sidebar extends VBox {

    public static final double EXPANDED_WIDTH = 240;
    public static final double COLLAPSED_WIDTH = 68;

    private final VBox items = new VBox(2);
    private final Map<String, NavItem> entries = new LinkedHashMap<>();
    private final List<Label> sectionLabels = new ArrayList<>();

    private final HBox profileHero = new HBox(12);
    private final StackPane avatarTile = new StackPane();
    private final Label avatarInitial = new Label("A");
    private final VBox profileMeta = new VBox(5);
    private final Label profileName = new Label("Administrator");
    private final Label profileHandle = new Label("#01");
    private final Label profileRolePill = new Label("Admin");

    private final VBox footerBox = new VBox(4);
    private final VBox telemetryBox = new VBox(4);
    private final Label serverVal = new Label("Online · VPS");
    private final Label pickupCountVal = new Label("0");
    private final Label userCountVal = new Label("0");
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

        // Footer: compact telemetry summary + Sign Out + Collapse toggle
        footerBox.getStyleClass().add("sidebar-footer");
        footerBox.setPadding(new Insets(10, 0, 0, 0));

        HBox row1 = new HBox();
        row1.setAlignment(Pos.CENTER_LEFT);
        row1.setPadding(new Insets(2, 10, 0, 10));
        Label srvLbl = new Label("Server");
        srvLbl.getStyleClass().add("sidebar-meta-key");
        Region sp1 = Ui.spacer();
        serverVal.getStyleClass().add("sidebar-meta-online");
        row1.getChildren().addAll(srvLbl, sp1, serverVal);

        HBox row2 = new HBox(10);
        row2.setAlignment(Pos.CENTER_LEFT);
        row2.setPadding(new Insets(2, 10, 6, 10));
        Label pKey = new Label("Setoran");
        pKey.getStyleClass().add("sidebar-meta-key");
        pickupCountVal.getStyleClass().add("sidebar-meta-val");
        HBox pPair = new HBox(5, pKey, pickupCountVal);
        pPair.setAlignment(Pos.CENTER_LEFT);

        Region sp2 = Ui.spacer();

        Label uKey = new Label("User");
        uKey.getStyleClass().add("sidebar-meta-key");
        userCountVal.getStyleClass().add("sidebar-meta-val");
        HBox uPair = new HBox(5, uKey, userCountVal);
        uPair.setAlignment(Pos.CENTER_LEFT);

        row2.getChildren().addAll(pPair, sp2, uPair);
        telemetryBox.getChildren().addAll(row1, row2);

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

        footerBox.getChildren().addAll(telemetryBox, logoutItem, collapseItem);
        getChildren().add(footerBox);
    }

    private void buildProfileHero() {
        profileHero.setAlignment(Pos.CENTER_LEFT);
        profileHero.setPadding(new Insets(4, 6, 12, 6));
        profileHero.getStyleClass().add("profile-hero");
        profileHero.setOnMouseClicked(e -> {
            if (onProfileClick != null) onProfileClick.run();
        });

        avatarTile.setMinSize(46, 46);
        avatarTile.setPrefSize(46, 46);
        avatarTile.setMaxSize(46, 46);
        avatarTile.getStyleClass().add("profile-avatar-tile");
        avatarInitial.setStyle("-fx-font-size: 17px; -fx-font-weight: 800; -fx-text-fill: #FFFFFF;");
        avatarTile.getChildren().add(avatarInitial);

        profileName.getStyleClass().add("profile-name");
        profileName.setMinWidth(0);
        profileName.setMaxWidth(Double.MAX_VALUE);

        profileHandle.getStyleClass().add("profile-handle");
        profileRolePill.getStyleClass().add("role-pill-admin");

        HBox subRow = new HBox(7, profileHandle, profileRolePill);
        subRow.setAlignment(Pos.CENTER_LEFT);

        profileMeta.setMinWidth(0);
        HBox.setHgrow(profileMeta, Priority.ALWAYS);
        profileMeta.getChildren().addAll(profileName, subRow);

        profileHero.getChildren().addAll(avatarTile, profileMeta);
        Tooltip.install(profileHero, new Tooltip("Buka Profil Akun"));
    }

    public void setProfile(String name, String role) {
        setProfile(name, role, null);
    }

    public void setProfile(String name, String role, Long userId) {
        String safeName = (name == null || name.isBlank()) ? "Administrator" : name.trim();
        String safeRole = (role == null || role.isBlank()) ? "ADMIN" : role.trim().toUpperCase();
        boolean isBank = "BANK_SAMPAH".equals(safeRole) || "PETUGAS".equals(safeRole);

        profileName.setText(safeName);
        avatarInitial.setText(Ui.initials(safeName));
        profileHandle.setText(userId != null ? String.format("#%02d", userId) : "#01");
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

    /** Sets or clears a right-side counter pill badge on a nav entry. */
    public void setBadge(String id, String text, boolean accent) {
        NavItem item = entries.get(id);
        if (item != null) item.setBadge(text, accent);
    }

    public void select(String id) {
        activeId = id;
        entries.forEach((key, item) -> item.setActive(key.equals(id)));
    }

    public String activeId() {
        return activeId;
    }

    public void setStatus(String text, boolean online) {
        serverVal.setText(text == null ? "" : text);
        serverVal.getStyleClass().removeAll("sidebar-meta-online", "sidebar-meta-val");
        serverVal.getStyleClass().add(online ? "sidebar-meta-online" : "sidebar-meta-val");
    }

    public void setTelemetryCounts(int pickups, int users) {
        pickupCountVal.setText(String.valueOf(pickups));
        userCountVal.setText(String.valueOf(users));
    }

    public boolean isCollapsed() {
        return collapsed;
    }

    public boolean isUserCollapsedPreference() {
        return userCollapsedPreference;
    }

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
        profileHero.setPadding(collapse ? new Insets(4, 0, 12, 0) : new Insets(4, 6, 12, 6));
        double avSize = collapse ? 38 : 46;
        avatarTile.setMinSize(avSize, avSize);
        avatarTile.setPrefSize(avSize, avSize);
        avatarTile.setMaxSize(avSize, avSize);

        for (Label sec : sectionLabels) {
            sec.setVisible(!collapse);
            sec.setManaged(!collapse);
        }

        telemetryBox.setVisible(!collapse);
        telemetryBox.setManaged(!collapse);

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
        private final Label badge = new Label();
        private final Circle activeDot = new Circle(3, Color.web(Theme.SUCCESS));
        private final boolean hasActiveDot;
        private final Tooltip tooltip;
        private boolean hasBadge = false;
        private boolean collapsed = false;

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
            badge.getStyleClass().add("nav-badge");
            badge.setVisible(false);
            badge.setManaged(false);
            activeDot.setOpacity(0);

            if (hasActiveDot) {
                getChildren().addAll(iconNode, label, spacer, badge, activeDot);
            } else {
                getChildren().addAll(iconNode, label);
            }

            tooltip = new Tooltip(text);
        }

        void setLabelText(String text) {
            label.setText(text);
            tooltip.setText(text);
        }

        void setBadge(String text, boolean accent) {
            hasBadge = text != null && !text.isBlank();
            badge.setText(hasBadge ? text : "");
            badge.getStyleClass().remove("nav-badge-accent");
            if (accent) badge.getStyleClass().add("nav-badge-accent");
            syncTrailing();
        }

        void setActive(boolean active) {
            getStyleClass().remove("nav-item-active");
            if (active) getStyleClass().add("nav-item-active");
            activeDot.setOpacity(active ? 1 : 0);
            syncTrailing();
        }

        void setCollapsed(boolean collapsed) {
            this.collapsed = collapsed;
            label.setVisible(!collapsed);
            label.setManaged(!collapsed);
            spacer.setVisible(!collapsed);
            spacer.setManaged(!collapsed);
            syncTrailing();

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

        private void syncTrailing() {
            if (!hasActiveDot) return;
            boolean showBadge = !collapsed && hasBadge;
            badge.setVisible(showBadge);
            badge.setManaged(showBadge);
            boolean showDot = !collapsed && !hasBadge;
            activeDot.setVisible(showDot);
            activeDot.setManaged(showDot);
        }
    }
}
