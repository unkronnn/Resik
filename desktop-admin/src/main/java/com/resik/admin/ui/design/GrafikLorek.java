package com.resik.admin.ui.design;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.util.List;
import java.util.function.DoubleFunction;

/** Batang harian dari garis-garis tipis bertumpuk, untuk panel hitam. Batang terakhir adalah hari ini. */
public final class GrafikLorek extends Region {

    private static final double GARIS = 3, SELA = 4;
    private final Canvas canvas = new Canvas();
    private final List<String> label;
    private final double[] nilai;
    private final DoubleFunction<String> format;
    private final DoubleProperty maju = new SimpleDoubleProperty();
    private int tunjuk = -1;

    public GrafikLorek(List<String> label, double[] nilai, DoubleFunction<String> format) {
        this.label = label;
        this.nilai = nilai;
        this.format = format;
        getChildren().add(canvas);
        setMinHeight(210);
        setPrefHeight(230);
        setMinWidth(0);
        maju.addListener((o, a, b) -> gambar());
        if (Gerak.dikurangi()) maju.set(1);
        else new Timeline(new KeyFrame(Duration.millis(900), new KeyValue(maju, 1, Gerak.KELUAR))).play();
        setOnMouseMoved(e -> sorot((int) (e.getX() / getWidth() * nilai.length)));
        setOnMouseExited(e -> sorot(-1));
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < nilai.length; i++) s.append(label.get(i)).append(' ').append(format.apply(nilai[i])).append(", ");
        setAccessibleText(s.toString());
    }

    private void sorot(int i) { if (i != tunjuk) { tunjuk = i; gambar(); } }

    @Override protected void layoutChildren() {
        canvas.setWidth(getWidth());
        canvas.setHeight(getHeight());
        gambar();
    }

    private void gambar() {
        double w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        int n = nilai.length, puncak = 0;
        for (int i = 1; i < n; i++) if (nilai[i] > nilai[puncak]) puncak = i;
        double maks = nilai[puncak], kolom = w / n, lebar = kolom * 0.66, dasar = h - 28;
        int barisMaks = (int) ((dasar - 26) / (GARIS + SELA));
        int baca = tunjuk >= 0 && tunjuk < n ? tunjuk : puncak;
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        for (int i = 0; i < n; i++) {
            double x = kolom * i + (kolom - lebar) / 2;
            int penuh = nilai[i] <= 0 || maks <= 0 ? 0 : (int) Math.max(1, Math.round(nilai[i] / maks * barisMaks));
            int baris = (int) Math.round(penuh * maju.get());
            g.setFill(i == n - 1 ? Theme.LIME : Color.color(1, 1, 1, tunjuk < 0 || i == tunjuk ? 0.92 : 0.45));
            for (int b = 0; b < baris; b++) g.fillRoundRect(x, dasar - (b + 1) * (GARIS + SELA), lebar, GARIS, GARIS, GARIS);
            if (penuh == 0) { g.setFill(Color.color(1, 1, 1, 0.24)); g.fillRoundRect(x, dasar - GARIS - SELA, lebar, GARIS, GARIS, GARIS); }
            if (i == baca && maks > 0) {
                g.setFill(Color.WHITE);
                g.setFont(Theme.font(13));
                double tepi = 28;
                g.fillText(format.apply(nilai[i]), Math.max(tepi, Math.min(w - tepi, x + lebar / 2)), dasar - penuh * (GARIS + SELA) - 13);
            }
            if (kolom > 34 || i % 2 == n % 2 - 1 + (n % 2 == 0 ? 2 : 0) || n - 1 == i) {
                g.setFill(Color.web("#B9B9BF"));
                g.setFont(Theme.font(12));
                g.fillText(label.get(i), x + lebar / 2, h - 10);
            }
        }
    }
}