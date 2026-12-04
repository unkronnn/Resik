package com.resik.admin.ui.design;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.stage.Screen;
import javafx.stage.Stage;

/**
 * Frameless window chrome manager for {@link javafx.stage.StageStyle#UNDECORATED} stages.
 * Provides taskbar-aware maximize/restore, titlebar drag-to-move (including drag-to-unmaximize),
 * double-click maximize, and smooth 8-direction edge/corner resizing.
 */
public final class WindowChrome {

    private static final String PROP_KEY = "resik.window.chrome";
    private static final double RESIZE_MARGIN = 6.0;

    private final Stage stage;
    private final BooleanProperty maximized = new SimpleBooleanProperty(false);
    private Rectangle2D restoreBounds;
    private double minWidth = 760;
    private double minHeight = 540;

    private double dragOffsetX;
    private double dragOffsetY;
    private boolean draggingWindow;

    private Cursor activeResizeCursor = Cursor.DEFAULT;
    private double resizeStartX;
    private double resizeStartY;
    private double resizeStartStageX;
    private double resizeStartStageY;
    private double resizeStartStageW;
    private double resizeStartStageH;
    private boolean resizingWindow;

    private WindowChrome(Stage stage) {
        this.stage = stage;
        Rectangle2D vb = Screen.getPrimary().getVisualBounds();
        double defW = Math.min(1180, Math.max(820, vb.getWidth() - 90));
        double defH = Math.min(760, Math.max(580, vb.getHeight() - 80));
        double defX = vb.getMinX() + (vb.getWidth() - defW) / 2.0;
        double defY = vb.getMinY() + (vb.getHeight() - defH) / 2.0;
        this.restoreBounds = new Rectangle2D(defX, defY, defW, defH);
    }

    public static WindowChrome of(Stage stage) {
        Object existing = stage.getProperties().get(PROP_KEY);
        if (existing instanceof WindowChrome chrome) {
            return chrome;
        }
        WindowChrome created = new WindowChrome(stage);
        stage.getProperties().put(PROP_KEY, created);
        return created;
    }

    public BooleanProperty maximizedProperty() {
        return maximized;
    }

    public boolean isMaximized() {
        return maximized.get();
    }

    public void setMinSize(double minW, double minH) {
        this.minWidth = minW;
        this.minHeight = minH;
        stage.setMinWidth(minW);
        stage.setMinHeight(minH);
    }

    /** Places the window centered within the primary screen visual bounds without exceeding them. */
    public void centerWithSize(double targetW, double targetH) {
        Rectangle2D vb = Screen.getPrimary().getVisualBounds();
        double w = Math.min(targetW, vb.getWidth() - 48);
        double h = Math.min(targetH, vb.getHeight() - 48);
        double x = vb.getMinX() + (vb.getWidth() - w) / 2.0;
        double y = vb.getMinY() + (vb.getHeight() - h) / 2.0;
        maximized.set(false);
        restoreBounds = new Rectangle2D(x, y, w, h);
        stage.setX(x);
        stage.setY(y);
        stage.setWidth(w);
        stage.setHeight(h);
        syncRootClass();
    }

    /** Snaps to the active monitor's visual bounds (leaving Windows taskbar unobstructed). */
    public void maximize() {
        if (maximized.get()) return;
        if (stage.getWidth() > 0 && stage.getHeight() > 0) {
            restoreBounds = new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
        }
        Rectangle2D vb = currentScreenVisualBounds();
        stage.setX(vb.getMinX());
        stage.setY(vb.getMinY());
        stage.setWidth(vb.getWidth());
        stage.setHeight(vb.getHeight());
        maximized.set(true);
        syncRootClass();
    }

    /** Restores the previous windowed bounds. */
    public void restore() {
        if (!maximized.get()) return;
        Rectangle2D b = restoreBounds;
        if (b == null || b.getWidth() < minWidth || b.getHeight() < minHeight) {
            Rectangle2D vb = currentScreenVisualBounds();
            double w = Math.min(1180, vb.getWidth() - 80);
            double h = Math.min(760, vb.getHeight() - 80);
            b = new Rectangle2D(vb.getMinX() + (vb.getWidth() - w) / 2.0,
                    vb.getMinY() + (vb.getHeight() - h) / 2.0, w, h);
        }
        stage.setX(b.getMinX());
        stage.setY(b.getMinY());
        stage.setWidth(b.getWidth());
        stage.setHeight(b.getHeight());
        maximized.set(false);
        syncRootClass();
    }

    public void toggleMaximize() {
        if (maximized.get()) {
            restore();
        } else {
            maximize();
        }
    }

    public void minimize() {
        stage.setIconified(true);
    }

    public void close() {
        stage.close();
    }

    /** Installs smooth titlebar dragging & double-click maximize on a drag target node. */
    public void installDrag(Node dragNode) {
        dragNode.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
            if (e.getButton() != MouseButton.PRIMARY) return;
            if (e.getClickCount() == 2) {
                toggleMaximize();
                e.consume();
                return;
            }
            if (isOnResizeEdge(e.getSceneX(), e.getSceneY())) return;
            draggingWindow = true;
            dragOffsetX = e.getScreenX() - stage.getX();
            dragOffsetY = e.getScreenY() - stage.getY();
        });

        dragNode.addEventHandler(MouseEvent.MOUSE_DRAGGED, e -> {
            if (!draggingWindow || e.getButton() != MouseButton.PRIMARY) return;
            if (maximized.get()) {
                double ratio = stage.getWidth() > 0 ? e.getSceneX() / stage.getWidth() : 0.5;
                restore();
                dragOffsetX = stage.getWidth() * Math.max(0.15, Math.min(0.85, ratio));
                dragOffsetY = Math.min(20, e.getSceneY());
            }
            stage.setX(e.getScreenX() - dragOffsetX);
            stage.setY(e.getScreenY() - dragOffsetY);
        });

        dragNode.addEventHandler(MouseEvent.MOUSE_RELEASED, e -> draggingWindow = false);
    }

    /** Installs 8-direction edge/corner resizing on the given scene and syncs root chrome styling. */
    public void attachScene(Scene scene, Region root) {
        syncRootClass(root);
        maximized.addListener((obs, oldV, newV) -> syncRootClass(root));

        scene.addEventFilter(MouseEvent.MOUSE_MOVED, e -> {
            if (maximized.get()) {
                if (scene.getCursor() != Cursor.DEFAULT) scene.setCursor(Cursor.DEFAULT);
                activeResizeCursor = Cursor.DEFAULT;
                return;
            }
            Cursor cursor = edgeCursor(e.getSceneX(), e.getSceneY(), scene.getWidth(), scene.getHeight());
            activeResizeCursor = cursor;
            if (scene.getCursor() != cursor) {
                scene.setCursor(cursor);
            }
        });

        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            if (maximized.get() || e.getButton() != MouseButton.PRIMARY) return;
            Cursor cursor = edgeCursor(e.getSceneX(), e.getSceneY(), scene.getWidth(), scene.getHeight());
            if (cursor != Cursor.DEFAULT) {
                resizingWindow = true;
                activeResizeCursor = cursor;
                resizeStartX = e.getScreenX();
                resizeStartY = e.getScreenY();
                resizeStartStageX = stage.getX();
                resizeStartStageY = stage.getY();
                resizeStartStageW = stage.getWidth();
                resizeStartStageH = stage.getHeight();
                e.consume();
            }
        });

        scene.addEventFilter(MouseEvent.MOUSE_DRAGGED, e -> {
            if (!resizingWindow) return;
            double dx = e.getScreenX() - resizeStartX;
            double dy = e.getScreenY() - resizeStartY;

            boolean west = activeResizeCursor == Cursor.W_RESIZE
                    || activeResizeCursor == Cursor.NW_RESIZE
                    || activeResizeCursor == Cursor.SW_RESIZE;
            boolean east = activeResizeCursor == Cursor.E_RESIZE
                    || activeResizeCursor == Cursor.NE_RESIZE
                    || activeResizeCursor == Cursor.SE_RESIZE;
            boolean north = activeResizeCursor == Cursor.N_RESIZE
                    || activeResizeCursor == Cursor.NW_RESIZE
                    || activeResizeCursor == Cursor.NE_RESIZE;
            boolean south = activeResizeCursor == Cursor.S_RESIZE
                    || activeResizeCursor == Cursor.SW_RESIZE
                    || activeResizeCursor == Cursor.SE_RESIZE;

            if (east) {
                stage.setWidth(Math.max(minWidth, resizeStartStageW + dx));
            } else if (west) {
                double newW = Math.max(minWidth, resizeStartStageW - dx);
                double actualDx = resizeStartStageW - newW;
                stage.setX(resizeStartStageX + actualDx);
                stage.setWidth(newW);
            }

            if (south) {
                stage.setHeight(Math.max(minHeight, resizeStartStageH + dy));
            } else if (north) {
                double newH = Math.max(minHeight, resizeStartStageH - dy);
                double actualDy = resizeStartStageH - newH;
                stage.setY(resizeStartStageY + actualDy);
                stage.setHeight(newH);
            }
            e.consume();
        });

        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, e -> {
            if (resizingWindow) {
                resizingWindow = false;
                if (!maximized.get()) {
                    restoreBounds = new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
                }
                e.consume();
            }
        });
    }

    private boolean isOnResizeEdge(double sx, double sy) {
        if (maximized.get() || stage.getScene() == null) return false;
        return edgeCursor(sx, sy, stage.getScene().getWidth(), stage.getScene().getHeight()) != Cursor.DEFAULT;
    }

    private static Cursor edgeCursor(double x, double y, double w, double h) {
        boolean left = x <= RESIZE_MARGIN;
        boolean right = x >= w - RESIZE_MARGIN;
        boolean top = y <= RESIZE_MARGIN;
        boolean bottom = y >= h - RESIZE_MARGIN;
        if (top && left) return Cursor.NW_RESIZE;
        if (top && right) return Cursor.NE_RESIZE;
        if (bottom && left) return Cursor.SW_RESIZE;
        if (bottom && right) return Cursor.SE_RESIZE;
        if (left) return Cursor.W_RESIZE;
        if (right) return Cursor.E_RESIZE;
        if (top) return Cursor.N_RESIZE;
        if (bottom) return Cursor.S_RESIZE;
        return Cursor.DEFAULT;
    }

    private Rectangle2D currentScreenVisualBounds() {
        double cx = stage.getX() + Math.max(10, stage.getWidth()) / 2.0;
        double cy = stage.getY() + Math.max(10, stage.getHeight()) / 2.0;
        var screens = Screen.getScreensForRectangle(cx, cy, 1, 1);
        Screen target = screens.isEmpty() ? Screen.getPrimary() : screens.get(0);
        return target.getVisualBounds();
    }

    private void syncRootClass() {
        if (stage.getScene() != null && stage.getScene().getRoot() instanceof Region r) {
            syncRootClass(r);
        }
    }

    private void syncRootClass(Region root) {
        root.getStyleClass().remove("app-window-maximized");
        if (maximized.get()) {
            root.getStyleClass().add("app-window-maximized");
        }
    }
}
