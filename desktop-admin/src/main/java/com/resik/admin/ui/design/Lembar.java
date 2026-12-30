package com.resik.admin.ui.design;

import javafx.animation.*;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.util.Duration;

/** Dialog dan toast yang tampil di dalam jendela aplikasi, bukan sebagai jendela terpisah. */
public final class Lembar {

    private static StackPane inang;
    private static final java.util.List<Lembar> TERBUKA = new java.util.ArrayList<>();

    private final StackPane tirai = new StackPane();
    private final VBox panel = new VBox(16);
    private final HBox kaki = new HBox(10);
    private final Node fokusSebelumnya;
    private final ChangeListener<Node> penjagaFokus;
    private final Scene scene;
    private boolean bisaDitutup = true;
    private boolean ditutup;

    /** Menentukan lapisan tempat lembar dan toast ditampilkan. */
    public static void pasang(StackPane host) {
        inang = host;
    }

    public Lembar(String judul, String keterangan, Node isi, double lebar) {
        scene = inang.getScene();
        fokusSebelumnya = scene.getFocusOwner();
        tirai.getStyleClass().add("tirai");
        tirai.setPadding(new Insets(24));

        Label j = new Label(judul);
        j.getStyleClass().add("lembar-judul");
        j.setWrapText(true);
        VBox kepala = new VBox(4, j);
        if (keterangan != null) kepala.getChildren().add(Ui.subtitle(keterangan));
        HBox.setHgrow(kepala, Priority.ALWAYS);
        Button x = new Button();
        x.setGraphic(Icon.CLOSE.node(13));
        x.getStyleClass().add("titlebar-icon-btn");
        x.setMinSize(30, 30);
        x.setAccessibleText("Tutup");
        x.setOnAction(e -> tutup());
        HBox atas = new HBox(12, kepala, x);
        atas.setAlignment(Pos.TOP_LEFT);

        StackPane bungkus = new StackPane(isi);
        bungkus.setPadding(new Insets(2, 6, 2, 0));
        ScrollPane gulir = Ui.scroll(bungkus);
        VBox.setVgrow(gulir, Priority.ALWAYS);
        kaki.setAlignment(Pos.CENTER_RIGHT);
        kaki.managedProperty().bind(javafx.beans.binding.Bindings.isNotEmpty(kaki.getChildren()));

        panel.getStyleClass().add("lembar");
        panel.setPadding(new Insets(22, 24, 22, 24));
        panel.setMaxWidth(lebar);
        panel.setMaxHeight(Region.USE_PREF_SIZE);
        panel.getChildren().addAll(atas, gulir, kaki);
        tirai.getChildren().add(panel);
        tirai.setOnMousePressed(e -> { if (e.getTarget() == tirai) tutup(); });
        tirai.addEventHandler(KeyEvent.KEY_PRESSED, e -> { if (e.getCode() == KeyCode.ESCAPE) { tutup(); e.consume(); } });
        // Tab tidak boleh membawa fokus ke halaman di balik lembar.
        penjagaFokus = (o, lama, baru) -> {
            if (ditutup || baru == null || inang.getChildren().get(inang.getChildren().size() - 1) != tirai) return;
            for (Node n = baru; n != null; n = n.getParent()) if (n == tirai) return;
            x.requestFocus();
        };
    }

    public Lembar tombol(Node... nodes) {
        kaki.getChildren().addAll(nodes);
        return this;
    }

    public void setBisaDitutup(boolean nilai) { bisaDitutup = nilai; }

    public Node panel() { return panel; }

    /** Menutup semua lembar, misalnya saat halaman di baliknya berganti. */
    public static void tutupSemua() { java.util.List.copyOf(TERBUKA).forEach(Lembar::tutup); }

    public Lembar buka() {
        TERBUKA.add(this);
        inang.getChildren().add(tirai);
        scene.focusOwnerProperty().addListener(penjagaFokus);
        panel.requestFocus();
        if (!Gerak.dikurangi()) {
            tirai.setOpacity(0);
            panel.setTranslateY(34);
            panel.setScaleX(0.94);
            panel.setScaleY(0.94);
            new Timeline(new KeyFrame(Duration.millis(200), new KeyValue(tirai.opacityProperty(), 1, Gerak.KELUAR)),
                    new KeyFrame(Duration.millis(620), new KeyValue(panel.translateYProperty(), 0, Gerak.PEGAS),
                            new KeyValue(panel.scaleXProperty(), 1, Gerak.PEGAS), new KeyValue(panel.scaleYProperty(), 1, Gerak.PEGAS))).play();
        }
        return this;
    }

    public void tutup() {
        if (!bisaDitutup || ditutup) return;
        ditutup = true;
        TERBUKA.remove(this);
        scene.focusOwnerProperty().removeListener(penjagaFokus);
        Runnable lepas = () -> {
            if (tirai.getParent() instanceof Pane p) p.getChildren().remove(tirai);
            if (fokusSebelumnya != null) fokusSebelumnya.requestFocus();
        };
        if (Gerak.dikurangi()) { lepas.run(); return; }
        Timeline t = new Timeline(new KeyFrame(Duration.millis(150), new KeyValue(tirai.opacityProperty(), 0),
                new KeyValue(panel.translateYProperty(), 14)));
        t.setOnFinished(e -> lepas.run());
        t.play();
    }

    /** Konfirmasi untuk tindakan yang sulit dibatalkan. */
    public static void konfirmasi(String judul, String penjelasan, String teksTombol, Runnable lanjut) {
        Lembar l = new Lembar(judul, penjelasan, new Region(), 440);
        Button ya = Ui.button(teksTombol, "btn-danger", e -> { l.tutup(); lanjut.run(); });
        l.tombol(Ui.button("Batal", "btn-ghost", e -> l.tutup()), ya).buka();
    }

    public static void sukses(String pesan) { toast(pesan, Theme.SUCCESS); }

    public static void gagal(String pesan) { toast(pesan, Theme.DANGER); }

    private static void toast(String pesan, String warna) {
        Region tanda = new Region();
        tanda.setMinSize(4, 20);
        tanda.setMaxHeight(20);
        tanda.setStyle("-fx-background-color: " + warna + "; -fx-background-radius: 4;");
        Label l = new Label(pesan);
        l.setWrapText(true);
        l.setMaxWidth(380);
        HBox t = new HBox(12, tanda, l);
        t.setAlignment(Pos.CENTER_LEFT);
        t.getStyleClass().add("toast");
        t.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        t.setMouseTransparent(true);
        StackPane.setAlignment(t, Pos.TOP_CENTER);
        StackPane.setMargin(t, new Insets(18, 24, 0, 24));
        inang.getChildren().removeIf(n -> n.getStyleClass().contains("toast"));
        StackPane rumah = inang;
        rumah.getChildren().add(t);
        Gerak.masuk(t, 0, -22);
        PauseTransition jeda = new PauseTransition(Duration.millis(Math.max(3200, pesan.length() * 65)));
        jeda.setOnFinished(e -> rumah.getChildren().remove(t));
        jeda.play();
    }
}
