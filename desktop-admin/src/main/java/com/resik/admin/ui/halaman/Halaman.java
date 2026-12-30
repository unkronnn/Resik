package com.resik.admin.ui.halaman;

import javafx.animation.Interpolator;
import javafx.animation.Transition;
import javafx.util.Duration;
import com.resik.admin.ui.design.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.*;

import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Kerangka tiap halaman: kepala, kerangka pemuatan, isi, dan pesan gagal dengan tombol coba lagi. */
public abstract class Halaman {

    protected final Konteks k;
    private final VBox akar = new VBox(18);
    private final VBox isi = new VBox(16);
    private boolean pernahTampil;
    private int giliran;

    protected Halaman(Konteks k, String judul, String keterangan, Node... aksi) {
        this.k = k;
        akar.setPadding(new Insets(24, 30, 72, 30));
        akar.setMinWidth(0);
        isi.setMinWidth(0);
        akar.getChildren().addAll(Ui.pageHeaderRow(new PageHeader(judul, keterangan), aksi), isi);
    }

    /** Mengambil data dari server lalu memanggil {@link #isi}. Aman dipanggil ulang setelah ada perubahan. */
    public abstract void muat();

    public Region tampilan() {
        ScrollPane s = Ui.scroll(akar);
        s.setFitToWidth(true);
        return s;
    }

    protected VBox akar() { return akar; }

    protected javafx.beans.property.ReadOnlyDoubleProperty lebar() { return isi.widthProperty(); }

    protected <T> void ambil(Callable<T> kerja, Consumer<T> tampilkan) {
        int ini = ++giliran;
        if (!pernahTampil) kerangka();
        Pemuat.mulai();
        Latar.jalankan(kerja, hasil -> {
            Pemuat.selesai();
            // Jawaban lama yang datang belakangan tidak boleh menimpa data terbaru.
            if (ini == giliran) tampilkan.accept(hasil);
        }, pesan -> {
            Pemuat.selesai();
            if (ini != giliran) return;
            if (pernahTampil) { Lembar.gagal(pesan); return; }
            EmptyState e = new EmptyState("Data belum bisa ditampilkan", pesan);
            e.getChildren().add(Ui.button("Coba lagi", "btn-primary", a -> muat()));
            isi.getChildren().setAll(e);
        });
    }

    protected void isi(Node... nodes) {
        isi.getChildren().setAll(nodes);
        if (!pernahTampil) Gerak.masuk(isi.getChildren());
        pernahTampil = true;
    }

    /** Setelah tindakan berhasil: beri tahu, muat ulang, dan perbarui lencana menu. */
    protected void selesai(String pesan) {
        Lembar.sukses(pesan);
        muat();
        k.segarkanLencana().run();
    }

    protected void kirim(Callable<?> kerja, String pesanSukses) {
        Latar.jalankan(kerja, x -> selesai(pesanSukses), Lembar::gagal);
    }

    private void kerangka() {
        Region a = balok(96), b = balok(300);
        isi.getChildren().setAll(a, b);
    }

    private static Region balok(double tinggi) {
        Region r = new Region();
        r.getStyleClass().add("kerangka");
        r.setMinHeight(tinggi);
        Gerak.kilau(r);
        return r;
    }

    /** Tombol pilihan berderet; memanggil {@code pilih} dengan kunci yang dipilih. */
    protected static HBox segmen(Map<String, String> opsi, String awal, Consumer<String> pilih) {
        HBox h = new HBox(2);
        h.getStyleClass().add("segmented-pill");
        h.setAlignment(Pos.CENTER_LEFT);
        h.setMaxWidth(Region.USE_PREF_SIZE);
        // Satu penanda meluncur di bawah tombol, bukan tiap tombol berganti warna sendiri.
        Region penanda = new Region();
        penanda.getStyleClass().add("seg-penanda");
        penanda.setManaged(false);
        penanda.setMouseTransparent(true);
        h.getChildren().add(penanda);
        ToggleGroup g = new ToggleGroup();
        opsi.forEach((kunci, teks) -> {
            ToggleButton b = new ToggleButton(teks);
            b.getStyleClass().setAll("seg-btn");
            b.setToggleGroup(g);
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.selectedProperty().addListener((o, x, y) -> {
                b.getStyleClass().remove("seg-btn-active");
                if (y) b.getStyleClass().add("seg-btn-active");
            });
            b.boundsInParentProperty().addListener((o, x, y) -> { if (b.isSelected()) penanda.resizeRelocate(b.getLayoutX(), b.getLayoutY(), b.getWidth(), b.getHeight()); });
            b.selectedProperty().addListener((o, x, y) -> { if (y && b.getWidth() > 0) luncurkan(penanda, b); });
            b.setSelected(kunci.equals(awal));
            b.setOnAction(e -> { b.setSelected(true); pilih.accept(kunci); });
            h.getChildren().add(b);
        });
        return h;
    }

    private static void luncurkan(Region p, ToggleButton b) {
        double x0 = p.getLayoutX(), w0 = p.getWidth(), x1 = b.getLayoutX(), w1 = b.getWidth();
        if (Gerak.dikurangi() || w0 <= 0) { p.resizeRelocate(x1, b.getLayoutY(), w1, b.getHeight()); return; }
        // Tepi depan lebih cepat dari tepi belakang, sehingga penanda meregang seperti tetesan.
        Transition t = new Transition() {
            { setCycleDuration(Duration.millis(430)); setInterpolator(Interpolator.LINEAR); }
            @Override protected void interpolate(double f) {
                double cepat = 1 - Math.pow(1 - Math.min(1, f * 1.6), 3), lambat = f * f * (3 - 2 * f);
                boolean kanan = x1 > x0;
                double kiri = x0 + (x1 - x0) * (kanan ? lambat : cepat), ujung = x0 + w0 + (x1 + w1 - x0 - w0) * (kanan ? cepat : lambat);
                p.resizeRelocate(kiri, b.getLayoutY(), ujung - kiri, b.getHeight());
            }
        };
        t.play();
    }

    protected static Node baris(String label, Node nilai) {
        Label l = Ui.muted(label);
        l.setMinWidth(130);
        HBox h = new HBox(12, l, nilai);
        h.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(nilai, Priority.ALWAYS);
        return h;
    }

    protected static Node baris(String label, String nilai) {
        Label v = new Label(nilai == null || nilai.isBlank() ? "Belum diisi" : nilai);
        v.setWrapText(true);
        return baris(label, v);
    }
}
