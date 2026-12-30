package com.resik.admin.ui.design;

import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/** Garis cahaya tipis di atas halaman selama data diambil dari server. */
public final class Pemuat extends Region {

    private static Pemuat aktif;
    private final Region cahaya = new Region();
    private final PauseTransition tunda = new PauseTransition(Duration.millis(140));
    private Timeline lari;
    private int jumlah;

    public Pemuat() {
        aktif = this;
        setMouseTransparent(true);
        setMinHeight(3);
        setMaxHeight(3);
        setOpacity(0);
        cahaya.getStyleClass().add("pemuat");
        getChildren().add(cahaya);
        Rectangle batas = new Rectangle(0, 3);
        batas.widthProperty().bind(widthProperty());
        setClip(batas);
        StackPane.setAlignment(this, Pos.TOP_CENTER);
        tunda.setOnFinished(e -> { if (jumlah > 0) tampil(); });
    }

    public static void mulai() { if (aktif != null && aktif.jumlah++ == 0) aktif.tunda.playFromStart(); }

    public static void selesai() { if (aktif != null && aktif.jumlah > 0 && --aktif.jumlah == 0) aktif.sembunyi(); }

    private void tampil() {
        double w = Math.max(200, getWidth()), b = w * 0.34;
        cahaya.resizeRelocate(0, 0, b, 3);
        setOpacity(1);
        if (Gerak.dikurangi()) { cahaya.resize(w, 3); return; }
        lari = new Timeline(new KeyFrame(Duration.ZERO, new KeyValue(cahaya.translateXProperty(), -b)),
                new KeyFrame(Duration.millis(1050), new KeyValue(cahaya.translateXProperty(), w, Interpolator.EASE_BOTH)));
        lari.setCycleCount(Animation.INDEFINITE);
        lari.play();
    }

    private void sembunyi() {
        tunda.stop();
        FadeTransition f = new FadeTransition(Duration.millis(220), this);
        f.setToValue(0);
        f.setOnFinished(e -> { if (jumlah == 0 && lari != null) lari.stop(); });
        f.play();
    }
}