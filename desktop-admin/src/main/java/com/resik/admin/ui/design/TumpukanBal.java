package com.resik.admin.ui.design;

import javafx.animation.*;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.util.List;
import java.util.Locale;

/** Stok gudang sebagai tumpukan bal terpres: satu tumpukan per kategori, tingginya sebanding dengan beratnya. */
public final class TumpukanBal extends Region {

    public record Isi(String kategori, double kg) { }

    private static final double TINGGI_BAL = 17;
    private final Canvas canvas = new Canvas();
    private final List<Isi> isi;
    private final javafx.beans.property.DoubleProperty maju = new javafx.beans.property.SimpleDoubleProperty(0);
    private final javafx.beans.value.ChangeListener<Boolean> tema = (o, a, b) -> gambar();

    public TumpukanBal(List<Isi> isi) {
        this.isi = isi;
        getChildren().add(canvas);
        setMinHeight(190);
        setPrefHeight(210);
        setMinWidth(0);
        javafx.scene.layout.VBox.setVgrow(this, javafx.scene.layout.Priority.ALWAYS);
        maju.addListener((o, a, b) -> gambar());
        Theme.darkModeProperty().addListener(new javafx.beans.value.WeakChangeListener<>(tema));
        if (Gerak.dikurangi()) maju.set(1);
        else new Timeline(new KeyFrame(Duration.millis(1100), new KeyValue(maju, 1, Interpolator.LINEAR))).play();
        StringBuilder s = new StringBuilder("Stok gudang: ");
        for (Isi i : isi) s.append(i.kategori()).append(' ').append(kg(i.kg())).append(", ");
        setAccessibleText(s.toString());
    }

    @Override protected void layoutChildren() {
        canvas.setWidth(getWidth());
        canvas.setHeight(getHeight());
        gambar();
    }

    private void gambar() {
        double w = canvas.getWidth(), h = canvas.getHeight();
        if (w <= 0 || h <= 0) return;
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        boolean gelap = Theme.isDarkMode();
        Color teks = Color.web(gelap ? "#F3F3F4" : "#1B1B1D"), redup = Color.web(gelap ? "#B7B7BC" : "#57575C");
        double lantai = h - 28, maks = isi.stream().mapToDouble(Isi::kg).max().orElse(0);
        int barisMaks = (int) Math.max(1, Math.floor((lantai - 26) / (TINGGI_BAL + 3)));
        double kolom = w / Math.max(1, isi.size()), lebar = Math.min(kolom - 18, 150);
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.setStroke(Color.web(gelap ? "#45454A" : "#C9C9CD"));
        g.setLineWidth(1.5);
        g.strokeLine(0, lantai + 1, w, lantai + 1);
        for (int k = 0; k < isi.size(); k++) {
            Isi it = isi.get(k);
            double cx = kolom * k + kolom / 2, x = cx - lebar / 2;
            int bal = it.kg() <= 0 ? 0 : (int) Math.max(1, Math.round(it.kg() / maks * barisMaks));
            Color warna = Theme.kategori(it.kategori());
            for (int b = 0; b < bal; b++) {
                // Tiap bal jatuh bergiliran dari atas lalu berhenti di tumpukannya.
                double t = Math.max(0, Math.min(1, (maju.get() * 1.55 - (b * 0.07 + k * 0.05)) / 0.45));
                if (t <= 0) continue;
                double jatuh = 1 - Math.pow(1 - t, 3);
                double y = lantai - (b + 1) * (TINGGI_BAL + 3) + 2 - (1 - jatuh) * 90;
                double geser = ((b * 7 + k * 3) % 5 - 2) * 1.2;
                g.setGlobalAlpha(Math.min(1, t * 2));
                g.setFill(b % 2 == 0 ? warna : warna.deriveColor(0, 1, gelap ? 0.86 : 1.08, 1));
                g.fillRoundRect(x + geser, y, lebar, TINGGI_BAL, 5, 5);
                g.setStroke(Color.color(0, 0, 0, 0.22));
                g.setLineWidth(1.6);
                g.strokeLine(x + geser + lebar * 0.28, y, x + geser + lebar * 0.28, y + TINGGI_BAL);
                g.strokeLine(x + geser + lebar * 0.72, y, x + geser + lebar * 0.72, y + TINGGI_BAL);
            }
            g.setGlobalAlpha(1);
            g.setFill(teks);
            g.setFont(Font.font("Segoe UI", 15));
            g.fillText(kg(it.kg() * Math.min(1, maju.get() * 1.2)), cx, lantai - bal * (TINGGI_BAL + 3) - 11);
            g.setFill(redup);
            g.setFont(Font.font("Segoe UI", 12));
            g.fillText(it.kategori().equals("B3") ? "B3" : it.kategori().charAt(0) + it.kategori().substring(1).toLowerCase(Locale.ROOT), cx, h - 11);
        }
    }

    public static String kg(double v) {
        return String.format(Locale.forLanguageTag("id"), v >= 100 ? "%,.0f kg" : "%,.1f kg", v);
    }
}
