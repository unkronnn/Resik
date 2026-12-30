package com.resik.admin.ui.design;

import javafx.animation.*;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.Collection;
import java.util.function.DoubleFunction;
import java.util.prefs.Preferences;

/**
 * Seluruh gerakan aplikasi. Saat pengguna memilih "Kurangi animasi", setiap fungsi langsung
 * menampilkan keadaan akhir.
 */
public final class Gerak {

    public static final Interpolator KELUAR = Interpolator.SPLINE(0.16, 0.84, 0.3, 1.0);
    /** Pegas teredam: melewati tujuan sedikit lalu kembali, seperti spring pada Framer Motion. */
    public static final Interpolator PEGAS = new Interpolator() {
        @Override protected double curve(double t) { return t >= 1 ? 1 : 1 - Math.exp(-6.2 * t) * (Math.cos(8.2 * t) + 0.62 * Math.sin(8.2 * t)); }
    };
    private static final Preferences PREF = Preferences.userRoot().node("com/resik/admin");
    private static boolean kurangi = PREF.getBoolean("kurangiAnimasi", false);

    private Gerak() { }

    public static boolean dikurangi() { return kurangi; }

    public static void setKurangi(boolean nilai) {
        kurangi = nilai;
        PREF.putBoolean("kurangiAnimasi", nilai);
    }

    /** Muncul berurutan: memudar masuk sambil naik sedikit. */
    public static void masuk(Collection<? extends Node> nodes) {
        int i = 0;
        for (Node n : nodes) masuk(n, Math.min(i++, 9) * 45, 16);
    }

    public static void masuk(Node n, double tundaMs, double jarak) {
        if (kurangi) return;
        n.setOpacity(0);
        n.setTranslateY(jarak * 1.6);
        n.setScaleX(0.975);
        n.setScaleY(0.975);
        Timeline t = new Timeline(new KeyFrame(Duration.millis(260), new KeyValue(n.opacityProperty(), 1, KELUAR)),
                new KeyFrame(Duration.millis(680), new KeyValue(n.translateYProperty(), 0, PEGAS), new KeyValue(n.scaleXProperty(), 1, PEGAS), new KeyValue(n.scaleYProperty(), 1, PEGAS)));
        t.setDelay(Duration.millis(tundaMs));
        t.play();
    }

    /** Angka berjalan dari nol ke nilai akhir. */
    public static void hitung(Label label, double akhir, DoubleFunction<String> format) {
        if (kurangi || akhir == 0) {
            label.setText(format.apply(akhir));
            return;
        }
        Transition t = new Transition() {
            { setCycleDuration(Duration.millis(900)); setInterpolator(KELUAR); }
            @Override protected void interpolate(double f) { label.setText(format.apply(f >= 1 ? akhir : akhir * f)); }
        };
        t.play();
    }

    /** Membuka grafik dari kiri ke kanan. */
    public static void sapu(Region r) {
        if (kurangi) return;
        Rectangle clip = new Rectangle(0, 4000);
        clip.setY(-1000);
        r.setClip(clip);
        r.widthProperty().addListener(new javafx.beans.value.ChangeListener<>() {
            @Override public void changed(javafx.beans.value.ObservableValue<? extends Number> o, Number a, Number w) {
                if (w.doubleValue() < 10) return;
                r.widthProperty().removeListener(this);
                Timeline t = new Timeline(new KeyFrame(Duration.millis(850), new KeyValue(clip.widthProperty(), w.doubleValue() + 40, KELUAR)));
                t.setDelay(Duration.millis(160));
                t.setOnFinished(e -> r.setClip(null));
                t.play();
            }
        });
    }

    /** Kartu terangkat halus saat disorot. */
    public static void angkat(Node n) {
        n.setOnMouseEntered(e -> geserY(n, -3));
        n.setOnMouseExited(e -> geserY(n, 0));
    }

    private static void geserY(Node n, double y) {
        if (kurangi) return;
        TranslateTransition t = new TranslateTransition(Duration.millis(150), n);
        t.setToY(y);
        t.setInterpolator(KELUAR);
        t.play();
    }

    /** Tombol mengecil saat ditekan lalu memantul kembali. */
    public static void tekan(Node n) {
        n.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> skala(n, 0.955, 90, KELUAR));
        n.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_RELEASED, e -> skala(n, 1, 460, PEGAS));
    }

    private static void skala(Node n, double s, double ms, Interpolator i) {
        if (kurangi) return;
        ScaleTransition t = new ScaleTransition(Duration.millis(ms), n);
        t.setToX(s); t.setToY(s);
        t.setInterpolator(i);
        t.play();
    }

    /** Roda tetikus meluncur dengan perlambatan. Tabel di dalamnya tetap menggulir sendiri. */
    public static void gulirHalus(javafx.scene.control.ScrollPane s, Node isi) {
        double[] tujuan = {Double.NaN};
        AnimationTimer luncur = new AnimationTimer() {
            @Override public void handle(long now) {
                double beda = tujuan[0] - s.getVvalue();
                if (Double.isNaN(beda) || Math.abs(beda) < 0.0004) {
                    if (!Double.isNaN(beda)) s.setVvalue(tujuan[0]);
                    tujuan[0] = Double.NaN;
                    stop();
                } else s.setVvalue(s.getVvalue() + beda * 0.17);
            }
        };
        s.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> { tujuan[0] = Double.NaN; });
        isi.addEventHandler(javafx.scene.input.ScrollEvent.SCROLL, e -> {
            double sisa = isi.getLayoutBounds().getHeight() - s.getViewportBounds().getHeight();
            if (kurangi || e.isInertia() || e.isShiftDown() || e.getDeltaY() == 0 || sisa <= 1) return;
            double dari = Double.isNaN(tujuan[0]) ? s.getVvalue() : tujuan[0];
            tujuan[0] = Math.max(0, Math.min(1, dari - e.getDeltaY() * 2.1 / sisa));
            luncur.start();
            e.consume();
        });
    }

    /** Gelengan singkat untuk isian yang ditolak. */
    public static void geleng(Node n) {
        if (kurangi) return;
        Timeline t = new Timeline();
        double[] x = {0, -8, 7, -5, 3, 0};
        for (int i = 0; i < x.length; i++) t.getKeyFrames().add(new KeyFrame(Duration.millis(i * 55), new KeyValue(n.translateXProperty(), x[i])));
        t.play();
    }

    public static void denyut(Node n) {
        if (kurangi) return;
        ScaleTransition s = new ScaleTransition(Duration.millis(150), n);
        s.setToX(1.12); s.setToY(1.12);
        s.setAutoReverse(true);
        s.setCycleCount(2);
        s.play();
    }

    /** Kilau kerangka selama data dimuat. Berhenti sendiri ketika node dilepas dari layar. */
    public static void kilau(Node n) {
        if (kurangi) return;
        FadeTransition f = new FadeTransition(Duration.millis(750), n);
        f.setFromValue(1); f.setToValue(0.45);
        f.setAutoReverse(true);
        f.setCycleCount(Animation.INDEFINITE);
        selamaTampil(n, f);
    }

    /** Menjalankan animasi berulang hanya selama node ada di layar, supaya tidak memakan CPU di latar. */
    public static void selamaTampil(Node n, Animation a) {
        n.sceneProperty().addListener((o, lama, baru) -> { if (baru != null) a.play(); else a.stop(); });
        if (n.getScene() != null) a.play();
    }
}
