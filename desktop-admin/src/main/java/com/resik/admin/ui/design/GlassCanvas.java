package com.resik.admin.ui.design;

import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

/**
 * Obsidian layered canvas (#0C0C0E -> #09090B) with a single restrained ambient halo.
 */
public final class GlassCanvas extends Pane {

    private final Rectangle gradient = new Rectangle();
    private final Circle emeraldHalo = bloom(Color.web("#17C964"), 0.06);
    private final Circle cobaltHalo = bloom(Color.web("#006FEE"), 0.05);

    public GlassCanvas() {
        setMouseTransparent(true);
        gradient.setMouseTransparent(true);
        getChildren().addAll(gradient, emeraldHalo, cobaltHalo);
    }

    private static Circle bloom(Color color, double peakAlpha) {
        Circle circle = new Circle();
        circle.setMouseTransparent(true);
        circle.setFill(new RadialGradient(0, 0, 0.5, 0.5, 1, true,
                CycleMethod.NO_CYCLE,
                new Stop(0, Theme.alpha(color, peakAlpha)),
                new Stop(0.55, Theme.alpha(color, peakAlpha * 0.4)),
                new Stop(1, Theme.alpha(color, 0))));
        return circle;
    }

    @Override
    protected void layoutChildren() {
        double width = getWidth();
        double height = getHeight();
        if (width <= 0 || height <= 0) return;

        gradient.setWidth(width);
        gradient.setHeight(height);
        gradient.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(Theme.CANVAS_TOP)),
                new Stop(1, Color.web(Theme.CANVAS_BOTTOM))));

        double maxDim = Math.max(width, height);
        placeBloom(emeraldHalo, width * 0.14, height * 0.06, maxDim * 0.36);
        placeBloom(cobaltHalo, width * 0.90, height * 0.92, maxDim * 0.34);
    }

    private static void placeBloom(Circle bloom, double centerX, double centerY, double radius) {
        bloom.setCenterX(centerX);
        bloom.setCenterY(centerY);
        bloom.setRadius(radius);
    }
}
