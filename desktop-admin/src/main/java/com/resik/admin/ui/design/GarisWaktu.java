package com.resik.admin.ui.design;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Line;
import javafx.util.Duration;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Penjemputan satu hari pada sumbu jam. Yang bertabrakan waktunya turun ke baris berikutnya. */
public final class GarisWaktu extends Pane {

    /** @param jam misalnya "08:00 - 10:00"; tanpa jam berarti sepanjang hari. */
    public record Isi(long id, String nama, String rinci, String jam, String status) { }

    private record Palang(HBox kotak, double mulai, double akhir, int baris) { }

    private static final Pattern JAM = Pattern.compile("(\\d{1,2})[:.](\\d{2})");
    private static final double KEPALA = 30, TINGGI = 44, SELA = 8;
    private final List<Palang> palang = new ArrayList<>();
    private final List<Line> garis = new ArrayList<>();
    private final List<Label> jam = new ArrayList<>();
    private final Line kini = new Line();
    private final boolean hariIni;
    private final DoubleProperty maju = new SimpleDoubleProperty();
    private int dari = 8, sampai = 17;

    public GarisWaktu(List<Isi> isi, boolean hariIni, LongConsumer buka) {
        this.hariIni = hariIni;
        setMinWidth(0);
        List<double[]> waktu = isi.stream().map(i -> baca(i.jam())).toList();
        for (double[] w : waktu) if (w != null) { dari = (int) Math.min(dari, Math.floor(w[0])); sampai = (int) Math.max(sampai, Math.ceil(w[1])); }
        for (int j = dari; j <= sampai; j++) {
            Line l = new Line();
            l.getStyleClass().add("garis-jam");
            garis.add(l);
            Label t = new Label(String.format("%02d.00", j));
            t.getStyleClass().add("jam");
            jam.add(t);
        }
        kini.getStyleClass().add("garis-kini");
        getChildren().addAll(garis);
        getChildren().addAll(jam);
        getChildren().add(kini);

        List<Double> ujung = new ArrayList<>();
        for (int k = 0; k < isi.size(); k++) {
            Isi i = isi.get(k);
            double a = waktu.get(k) == null ? dari : waktu.get(k)[0], b = waktu.get(k) == null ? sampai : waktu.get(k)[1];
            int baris = 0;
            while (baris < ujung.size() && ujung.get(baris) > a + 0.01) baris++;
            if (baris == ujung.size()) ujung.add(b); else ujung.set(baris, b);
            HBox h = kotak(i, buka);
            palang.add(new Palang(h, a, b, baris));
            getChildren().add(h);
        }
        double tinggi = KEPALA + Math.max(1, ujung.size()) * (TINGGI + SELA) + 4;
        setMinHeight(tinggi);
        setPrefHeight(tinggi);
        maju.addListener((o, x, y) -> requestLayout());
        if (Gerak.dikurangi()) maju.set(1);
        else new Timeline(new KeyFrame(Duration.millis(700), new KeyValue(maju, 1, Gerak.KELUAR))).play();
    }

    private static HBox kotak(Isi i, LongConsumer buka) {
        Label inisial = new Label(Ui.initials(i.nama()));
        inisial.getStyleClass().add("inisial");
        inisial.setMinSize(34, 34);
        inisial.setPrefSize(34, 34);
        Label nama = new Label(i.nama()), rinci = new Label(i.rinci());
        nama.setStyle("-fx-font-weight: 600;");
        rinci.setStyle("-fx-font-size: 11.5px;");
        VBox teks = new VBox(-1, nama, rinci);
        teks.setAlignment(Pos.CENTER_LEFT);
        teks.setMinWidth(0);
        HBox h = new HBox(9, inisial, teks);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add("palang");
        if ("DIPROSES".equals(i.status())) h.getStyleClass().add("palang-jalan");
        if ("SELESAI".equals(i.status())) h.getStyleClass().add("palang-selesai");
        h.setOnMouseClicked(e -> buka.accept(i.id()));
        Tooltip.install(h, new Tooltip(i.nama() + ", " + (i.jam() == null ? "jam bebas" : i.jam()) + "\n" + i.rinci()));
        return h;
    }

    static double[] baca(String s) {
        if (s == null) return null;
        Matcher m = JAM.matcher(s);
        if (!m.find()) return null;
        double a = Integer.parseInt(m.group(1)) + Integer.parseInt(m.group(2)) / 60.0;
        double b = m.find() ? Integer.parseInt(m.group(1)) + Integer.parseInt(m.group(2)) / 60.0 : a + 1;
        return new double[]{a, b > a ? b : a + 1};
    }

    @Override protected void layoutChildren() {
        double w = getWidth(), h = getHeight(), tepi = 18, per = (w - 2 * tepi) / (sampai - dari);
        for (int i = 0; i < garis.size(); i++) {
            double x = Math.round(tepi + i * per) + 0.5;
            Line l = garis.get(i);
            l.setStartX(x); l.setEndX(x); l.setStartY(KEPALA - 4); l.setEndY(h);
            Label t = jam.get(i);
            t.autosize();
            t.relocate(x - t.getWidth() / 2, 0);
        }
        double s = LocalTime.now().toSecondOfDay() / 3600.0, x = tepi + (s - dari) * per;
        kini.setVisible(hariIni && s >= dari && s <= sampai);
        kini.setStartX(x); kini.setEndX(x); kini.setStartY(KEPALA - 8); kini.setEndY(h);
        for (Palang p : palang) {
            double penuh = Math.max(TINGGI, (p.akhir - p.mulai) * per - 6);
            p.kotak.resizeRelocate(tepi + (p.mulai - dari) * per + 3, KEPALA + p.baris * (TINGGI + SELA), TINGGI + (penuh - TINGGI) * maju.get(), TINGGI);
        }
    }
}