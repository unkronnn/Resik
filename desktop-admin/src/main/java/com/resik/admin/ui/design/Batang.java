package com.resik.admin.ui.design;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.AccessibleRole;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/** Kemajuan: garis tipis berujung titik, atau deretan batang tegak bila tingginya 14 piksel ke atas. */
public final class Batang extends Region {

    private final Canvas canvas = new Canvas();
    private final Color warna;
    private final double tinggi;
    private final double nilai;
    private final DoubleProperty isi = new SimpleDoubleProperty();
    private final javafx.beans.value.ChangeListener<Boolean> tema = (o, a, b) -> gambar();
    private boolean diHitam;

    /** @param warna null berarti mengikuti warna teks tema. */
    public Batang(double nilai, Color warna, double tinggi) {
        this.nilai = Double.isFinite(nilai) ? Math.max(0, Math.min(1, nilai)) : 0;
        this.warna = warna;
        this.tinggi = tinggi;
        setMinHeight(tinggi);
        setPrefHeight(tinggi);
        setMaxHeight(tinggi);
        setMinWidth(0);
        setMaxWidth(Double.MAX_VALUE);
        canvas.setMouseTransparent(true);
        getChildren().add(canvas);
        setAccessibleRole(AccessibleRole.PROGRESS_INDICATOR);
        setAccessibleText(Math.round(this.nilai * 100) + " persen");
        isi.addListener((o, a, b) -> gambar());
        Theme.darkModeProperty().addListener(new javafx.beans.value.WeakChangeListener<>(tema));
        if (Gerak.dikurangi()) isi.set(this.nilai);
        else new Timeline(new KeyFrame(Duration.millis(350 + 750 * this.nilai), new KeyValue(isi, this.nilai, Gerak.KELUAR))).play();
    }

    /** Untuk panel yang tetap hitam di tema terang. */
    public Batang diHitam() { diHitam = true; return this; }

    @Override protected void layoutChildren() {
        canvas.setWidth(getWidth());
        canvas.setHeight(tinggi);
        gambar();
    }

    private void gambar() {
        double w = getWidth(), h = tinggi;
        if (w <= h) return;
        boolean gelap = diHitam || Theme.isDarkMode();
        Color depan = warna != null ? warna : gelap ? Color.web("#F3F3F4") : Theme.tinta();
        Color jalur = gelap ? Color.color(1, 1, 1, 0.2) : Color.color(0, 0, 0, 0.16);
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        if (h >= 14) {
            double sela = 4;
            int n = Math.max(1, (int) ((w + sela) / 8));
            double l = (w - sela * (n - 1)) / n;
            for (int i = 0; i < n; i++) {
                g.setFill(i < Math.round(isi.get() * n) ? depan : jalur);
                g.fillRoundRect(i * (l + sela), 0, l, h, l, l);
            }
            return;
        }
        double y = h / 2, r = Math.min(h, 8) / 2, x = r + (w - 2 * r) * isi.get();
        g.setFill(jalur);
        g.fillRoundRect(0, y - 1, w, 2, 2, 2);
        if (nilai <= 0) return;
        g.setFill(depan);
        g.fillRoundRect(0, y - 1.5, x, 3, 3, 3);
        g.fillOval(x - r, y - r, 2 * r, 2 * r);
    }
}