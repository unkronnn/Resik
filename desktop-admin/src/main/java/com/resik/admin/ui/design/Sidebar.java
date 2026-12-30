package com.resik.admin.ui.design;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Navigasi samping: penanda menu aktif bergeser, dan lebarnya menciut dengan halus. */
public final class Sidebar extends VBox {

    private static final double LEBAR = 240, CIUT = 78;

    private final VBox daftar = new VBox(2);
    private final Region penanda = new Region();
    private final ScrollPane gulir;
    private final Map<String, Item> item = new LinkedHashMap<>();
    private final List<Label> bagian = new ArrayList<>();
    private final Consumer<String> navigasi;
    private final Label nama = new Label();
    private final Label peran = new Label();
    private final HBox profil;
    private final Item tombolCiut;
    private Timeline geseran;
    private String aktif;
    private boolean ciut;
    private Boolean pilihanPengguna;

    public Sidebar(String namaPengguna, String teksPeran, Consumer<String> navigasi, Runnable keluar) {
        super(8);
        this.navigasi = navigasi;
        getStyleClass().add("sidebar-docked");
        setPadding(new Insets(18, 10, 24, 22));
        setMinWidth(LEBAR); setPrefWidth(LEBAR); setMaxWidth(LEBAR);

        nama.setText(namaPengguna);
        nama.getStyleClass().add("profile-name");
        nama.setStyle("-fx-font-size: 14px;");
        peran.setText(teksPeran);
        peran.getStyleClass().add("sidebar-meta-key");
        profil = new HBox(11, Ui.avatar(namaPengguna, 38), new VBox(1, nama, peran));
        profil.setAlignment(Pos.CENTER_LEFT);
        profil.setPadding(new Insets(10, 4, 0, 4));

        penanda.getStyleClass().add("nav-penanda");
        penanda.setManaged(false);
        penanda.setMouseTransparent(true);
        penanda.setOpacity(0);
        Pane alas = new Pane(penanda);
        alas.setMouseTransparent(true);
        StackPane tumpuk = new StackPane(alas, daftar);
        tumpuk.setAlignment(Pos.TOP_LEFT);
        gulir = Ui.scroll(tumpuk);
        VBox.setVgrow(gulir, Priority.ALWAYS);

        Item keluarItem = new Item("Keluar", Icon.LOGOUT, keluar);
        keluarItem.getStyleClass().add("nav-item-logout");
        tombolCiut = new Item("Ciutkan menu", Icon.SIDEBAR, () -> { pilihanPengguna = !ciut; setCiut(!ciut); });
        VBox bawah = new VBox(2, tombolCiut, keluarItem);
        bawah.getStyleClass().add("sidebar-footer");
        bawah.setPadding(new Insets(8, 0, 0, 0));
        item.put("_ciut", tombolCiut);
        item.put("_keluar", keluarItem);
        getChildren().addAll(gulir, bawah, profil);
        daftar.heightProperty().addListener((o, a, b) -> Platform.runLater(() -> geserPenanda(false)));
        daftar.widthProperty().addListener((o, a, b) -> geserPenanda(false));
    }

    public void tambahBagian(String teks) {
        Label l = new Label(teks);
        l.getStyleClass().add("nav-section");
        bagian.add(l);
        daftar.getChildren().add(l);
    }

    public void tambah(String id, String teks, Icon ikon) {
        Item i = new Item(teks, ikon, () -> navigasi.accept(id));
        item.put(id, i);
        daftar.getChildren().add(i);
    }

    public void setNama(String teks) { nama.setText(teks); }

    public void setLencana(String id, int jumlah) {
        Item i = item.get(id);
        if (i != null) i.setLencana(jumlah);
    }

    public void pilih(String id) {
        aktif = id;
        item.forEach((k, v) -> v.setAktif(k.equals(id)));
        geserPenanda(true);
    }

    private void geserPenanda(boolean animasi) {
        Item i = item.get(aktif);
        if (i == null || i.getHeight() <= 0) return;
        penanda.resize(i.getWidth(), i.getHeight());
        penanda.setLayoutX(i.getLayoutX());
        perlihatkan(i);
        // Geseran lama menuju posisi lama; tanpa dihentikan ia menimpa posisi baru setelah menu berubah ukuran.
        if (geseran != null) geseran.stop();
        if (animasi && !Gerak.dikurangi() && penanda.getOpacity() > 0) {
            geseran = new Timeline(new KeyFrame(Duration.millis(560), new KeyValue(penanda.layoutYProperty(), i.getLayoutY(), Gerak.PEGAS)));
            geseran.play();
        } else {
            penanda.setLayoutY(i.getLayoutY());
            penanda.setOpacity(1);
        }
    }

    /** Menggulir menu bila pilihan aktif berada di luar pandangan. */
    private void perlihatkan(Item i) {
        double tampak = gulir.getViewportBounds().getHeight(), sisa = daftar.getHeight() - tampak;
        if (sisa <= 1 || tampak <= 0) return;
        double atas = gulir.getVvalue() * sisa, y = i.getLayoutY();
        double ke = y < atas ? y - 12 : y + i.getHeight() > atas + tampak ? y + i.getHeight() - tampak + 12 : atas;
        if (ke == atas) return;
        double v = Math.max(0, Math.min(1, ke / sisa));
        if (Gerak.dikurangi()) gulir.setVvalue(v);
        else new Timeline(new KeyFrame(Duration.millis(320), new KeyValue(gulir.vvalueProperty(), v, Gerak.KELUAR))).play();
    }

    /** Menciut otomatis di jendela sempit, kecuali pengguna sudah memilih sendiri. */
    public void sesuaikan(double lebarJendela) {
        if (pilihanPengguna == null) setCiut(lebarJendela < 1060);
    }

    private void setCiut(boolean nilai) {
        if (ciut == nilai) return;
        ciut = nilai;
        profil.getChildren().get(1).setVisible(!nilai);
        profil.getChildren().get(1).setManaged(!nilai);
        bagian.forEach(l -> { l.setVisible(!nilai); l.setManaged(!nilai); });
        item.values().forEach(i -> i.setCiut(nilai));
        tombolCiut.setTeks(nilai ? "Lebarkan menu" : "Ciutkan menu");
        double tujuan = nilai ? CIUT : LEBAR;
        if (Gerak.dikurangi() || getScene() == null) {
            setMinWidth(tujuan); setPrefWidth(tujuan); setMaxWidth(tujuan);
        } else {
            new Timeline(new KeyFrame(Duration.millis(240), new KeyValue(minWidthProperty(), tujuan, Gerak.KELUAR),
                    new KeyValue(prefWidthProperty(), tujuan, Gerak.KELUAR), new KeyValue(maxWidthProperty(), tujuan, Gerak.KELUAR))).play();
        }
    }

    private static final class Item extends Button {
        private final Label teks;
        private final Label lencana = new Label();
        private final Region ruang = Ui.spacer();
        private final Tooltip petunjuk;
        private boolean ciut;
        private int jumlah;

        Item(String label, Icon ikon, Runnable aksi) {
            teks = new Label(label);
            teks.getStyleClass().add("nav-label");
            lencana.getStyleClass().addAll("nav-badge", "nav-badge-accent");
            lencana.setMinWidth(Region.USE_PREF_SIZE);
            var n = ikon.node(17);
            n.getStyleClass().add("nav-icon");
            HBox isi = new HBox(11, n, teks, ruang, lencana);
            isi.setAlignment(Pos.CENTER_LEFT);
            isi.prefWidthProperty().bind(widthProperty().subtract(26));
            setGraphic(isi);
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            getStyleClass().setAll("nav-item");
            setAlignment(Pos.CENTER_LEFT);
            setPadding(new Insets(9, 12, 9, 13));
            setMaxWidth(Double.MAX_VALUE);
            setMinWidth(0);
            setPrefWidth(0);
            setAccessibleText(label);
            petunjuk = new Tooltip(label);
            petunjuk.setShowDelay(Duration.millis(250));
            setOnAction(e -> aksi.run());
            segarkan();
        }

        void setTeks(String t) { teks.setText(t); petunjuk.setText(t); setAccessibleText(t); }

        void setAktif(boolean a) {
            getStyleClass().remove("nav-item-active");
            if (a) getStyleClass().add("nav-item-active");
        }

        void setLencana(int n) {
            if (n > jumlah) Gerak.denyut(lencana);
            jumlah = n;
            segarkan();
        }

        void setCiut(boolean c) { ciut = c; segarkan(); }

        private void segarkan() {
            teks.setVisible(!ciut); teks.setManaged(!ciut);
            ruang.setManaged(!ciut);
            lencana.setText(jumlah > 99 ? "99+" : String.valueOf(jumlah));
            lencana.setVisible(!ciut && jumlah > 0);
            lencana.setManaged(lencana.isVisible());
            setTooltip(ciut ? petunjuk : null);
        }
    }
}
