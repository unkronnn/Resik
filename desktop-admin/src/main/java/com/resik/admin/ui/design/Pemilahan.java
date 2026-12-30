package com.resik.admin.ui.design;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Ilustrasi halaman masuk: barang jatuh dan masuk ke empat tempat sampah sesuai kategorinya. */
public final class Pemilahan extends Region {

    private static final String[] KATEGORI = {"ORGANIK", "ANORGANIK", "B3", "RESIDU"};
    private static final String[] NAMA = {"Organik", "Anorganik", "B3", "Residu"};

    private static final class Barang {
        double x0, y, laju, putar, lajuPutar, ukuran;
        int jenis, bentuk;
    }

    private final Canvas canvas = new Canvas();
    private final List<Barang> barang = new ArrayList<>();
    private final Random acak = new Random(7);
    private final double[] pantul = new double[4];
    private long lalu;
    private double tunggu;
    private final AnimationTimer waktu = new AnimationTimer() {
        @Override public void handle(long now) {
            double dt = lalu == 0 ? 0.016 : Math.min(0.05, (now - lalu) / 1e9);
            lalu = now;
            langkah(dt);
            gambar();
        }
    };

    public Pemilahan() {
        getChildren().add(canvas);
        setMouseTransparent(true);
        setMinSize(0, 0);
        sceneProperty().addListener((o, a, s) -> {
            if (s != null && !Gerak.dikurangi()) waktu.start(); else waktu.stop();
        });
        for (int i = 0; i < 6; i++) {
            Barang b = baru();
            b.y = 0.12 + i * 0.09;
            barang.add(b);
        }
    }

    @Override protected void layoutChildren() {
        canvas.setWidth(getWidth());
        canvas.setHeight(getHeight());
        gambar();
    }

    private Barang baru() {
        Barang b = new Barang();
        b.jenis = acak.nextInt(4);
        b.bentuk = acak.nextInt(2);
        b.x0 = 0.12 + acak.nextDouble() * 0.76;
        b.y = -0.08;
        b.laju = 0.13 + acak.nextDouble() * 0.06;
        b.putar = acak.nextDouble() * 360;
        b.lajuPutar = -50 + acak.nextDouble() * 100;
        b.ukuran = 22 + acak.nextDouble() * 12;
        return b;
    }

    private void langkah(double dt) {
        tunggu -= dt;
        if (tunggu <= 0 && barang.size() < 9) { barang.add(baru()); tunggu = 0.75; }
        for (int i = barang.size() - 1; i >= 0; i--) {
            Barang b = barang.get(i);
            b.laju += dt * 0.05;
            b.y += b.laju * dt;
            b.putar += b.lajuPutar * dt;
            if (b.y > 0.80) { pantul[b.jenis] = 1; barang.remove(i); }
        }
        for (int k = 0; k < 4; k++) pantul[k] = Math.max(0, pantul[k] - dt * 3.2);
    }

    private void gambar() {
        double w = canvas.getWidth(), h = canvas.getHeight();
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        if (w < 40 || h < 40) return;
        double kolom = w / 4, lebar = Math.min(kolom - 16, 104), tinggi = lebar * 0.98;
        for (Barang b : barang) {
            double tujuan = kolom * b.jenis + kolom / 2, m = Math.max(0, Math.min(1, (b.y - 0.1) / 0.55));
            m = m * m * (3 - 2 * m);
            g.save();
            g.translate(b.x0 * w * (1 - m) + tujuan * m, b.y * h);
            g.rotate(b.putar);
            benda(g, b);
            g.restore();
        }
        for (int k = 0; k < 4; k++) {
            double cx = kolom * k + kolom / 2, y = h - tinggi - 6, tekan = Math.sin(pantul[k] * Math.PI) * 5;
            Color c = Theme.kategori(KATEGORI[k]);
            g.setFill(c);
            g.fillPolygon(new double[]{cx - lebar / 2 + 4, cx + lebar / 2 - 4, cx + lebar / 2 - 13, cx - lebar / 2 + 13},
                    new double[]{y + 12 + tekan, y + 12 + tekan, h - 6, h - 6}, 4);
            g.setFill(c.deriveColor(0, 1, 1.18, 1));
            g.fillRoundRect(cx - lebar / 2, y + tekan, lebar, 14, 7, 7);
            g.setFill(k == 1 ? Color.web("#2B2200") : Color.WHITE);
            g.setTextAlign(TextAlignment.CENTER);
            g.setFont(Font.font("Segoe UI Semibold", Math.max(11, lebar * 0.15)));
            g.fillText(NAMA[k], cx, y + tinggi * 0.6 + tekan);
        }
    }

    private void benda(GraphicsContext g, Barang b) {
        double s = b.ukuran;
        Color c = Theme.kategori(KATEGORI[b.jenis]).deriveColor(0, 0.85, 1.15, 1);
        g.setFill(c);
        switch (b.jenis * 2 + b.bentuk) {
            case 0 -> { // daun
                g.beginPath(); g.moveTo(0, -s * .7); g.quadraticCurveTo(s * .75, 0, 0, s * .7); g.quadraticCurveTo(-s * .75, 0, 0, -s * .7); g.fill();
                g.setStroke(Color.color(0, 0, 0, .25)); g.setLineWidth(2); g.strokeLine(0, -s * .45, 0, s * .85);
            }
            case 1 -> { // apel
                g.fillOval(-s * .5, -s * .4, s * .62, s * .85); g.fillOval(-s * .12, -s * .4, s * .62, s * .85);
                g.setStroke(c.darker()); g.setLineWidth(2.5); g.strokeLine(0, -s * .3, s * .12, -s * .68);
            }
            case 2 -> { // botol
                g.fillRoundRect(-s * .28, -s * .35, s * .56, s, 9, 9); g.fillRect(-s * .12, -s * .62, s * .24, s * .3);
                g.setFill(Color.WHITE.deriveColor(0, 1, 1, .8)); g.fillRect(-s * .28, 0, s * .56, s * .24);
            }
            case 3 -> { // kaleng
                g.fillRoundRect(-s * .34, -s * .5, s * .68, s, 7, 7);
                g.setFill(Color.color(1, 1, 1, .55)); g.fillRect(-s * .34, -s * .3, s * .68, 3); g.fillRect(-s * .34, s * .24, s * .68, 3);
            }
            case 4 -> { // baterai
                g.fillRoundRect(-s * .26, -s * .5, s * .52, s, 4, 4); g.fillRect(-s * .1, -s * .62, s * .2, s * .14);
                g.setFill(Color.color(0, 0, 0, .35)); g.fillRect(-s * .26, s * .1, s * .52, s * .4);
            }
            case 5 -> { // lampu
                g.fillOval(-s * .4, -s * .6, s * .8, s * .8); g.setFill(Color.web("#C9D3CD")); g.fillRoundRect(-s * .18, s * .14, s * .36, s * .34, 4, 4);
            }
            case 6 -> { g.fillRoundRect(-s * .5, -s * .22, s, s * .44, 6, 6); g.setFill(Color.color(1, 1, 1, .4)); g.fillRect(-s * .3, -s * .22, 4, s * .44); }
            default -> g.fillPolygon(new double[]{-s * .5, -s * .1, s * .45, s * .5, 0, -s * .4}, new double[]{-s * .1, -s * .5, -s * .3, s * .2, s * .5, s * .35}, 6);
        }
    }
}
