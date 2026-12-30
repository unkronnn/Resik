package com.resik.admin.ui;

import com.resik.admin.ui.design.Gerak;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.WindowChrome;
import javafx.beans.binding.Bindings;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.stage.Screen;
import javafx.stage.Stage;

/** Menampilkan layar masuk atau ruang kerja di jendela yang sama. */
public final class Jendela {

    private Jendela() { }

    public static void tampilkan(Stage stage, Region akar, String judul, boolean penuh) {
        Rectangle2D vb = Screen.getPrimary().getVisualBounds();
        double w = Math.min(penuh ? 1320 : 1080, vb.getWidth() - 48), h = Math.min(penuh ? 820 : 690, vb.getHeight() - 48);
        Scene scene = new Scene(akar, w, h);
        scene.fillProperty().bind(Bindings.createObjectBinding(
                () -> Color.web(Theme.isDarkMode() ? Theme.CANVAS_TOP : Theme.CANVAS_LIGHT), Theme.darkModeProperty()));
        scene.getStylesheets().add(Jendela.class.getResource("/style.css").toExternalForm());
        WindowChrome chrome = WindowChrome.of(stage);
        chrome.setMinSize(penuh ? 840 : 680, 560);
        chrome.attachScene(scene, akar);
        stage.setScene(scene);
        stage.setTitle(judul);
        if (penuh) chrome.maximize(); else chrome.centerWithSize(w, h);
        Gerak.masuk(akar, 0, 0);
    }
}
