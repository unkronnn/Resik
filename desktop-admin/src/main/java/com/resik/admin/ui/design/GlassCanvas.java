package com.resik.admin.ui.design;

import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

/**
 * Clean theme-reactive background canvas (#0C0C0E dark / #FAFAFA light) without
 * distracting colour blobs, keeping card contrast crisp and legible.
 */
public final class GlassCanvas extends Pane {

    private final Rectangle base = new Rectangle();

    public GlassCanvas() {
        setMouseTransparent(true);
        base.setMouseTransparent(true);
        getChildren().add(base);
        syncFill();
        Theme.darkModeProperty().addListener((obs, oldV, newV) -> syncFill());
    }

    private void syncFill() {
        base.setFill(Color.web(Theme.isDarkMode() ? Theme.CANVAS_TOP : Theme.CANVAS_LIGHT));
    }

    @Override
    protected void layoutChildren() {
        double width = getWidth();
        double height = getHeight();
        if (width <= 0 || height <= 0) return;
        base.setWidth(width);
        base.setHeight(height);
    }
}
