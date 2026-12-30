package com.resik.admin.ui.halaman;

import com.fasterxml.jackson.databind.JsonNode;
import com.resik.admin.service.ApiService;
import com.resik.admin.ui.design.*;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.util.*;

/** Pesan warga: tab hitam di pojok kanan bawah yang naik menjadi kartu, tanpa meninggalkan halaman yang sedang dibuka. */
public final class KartuPesan extends StackPane {

    private static final double LEBAR = 380, LEBAR_DUA = 780, LEBAR_DAFTAR = 290, TINGGI = 580;

    private final PusatChat chat;
    private final Button tab = new Button("Pesan");
    private final HBox bilahTab;
    private final VBox kartu = new VBox();
    private final VBox daftar = new VBox(2);
    private final VBox pesan = new VBox(8);
    private final ScrollPane gulirDaftar = Ui.scroll(daftar);
    private final ScrollPane gulirPesan = Ui.scroll(pesan);
    private final Label judul = new Label();
    private final Label status = new Label();
    private final Button balik = tombolIkon(Icon.KEMBALI, "Kembali ke daftar");
    private final StackPane wajah = new StackPane();
    private final TextField tulis = Ui.textField("Tulis balasan");
    private final HBox bawah;
    private final HBox saring = new HBox(6);
    private final VBox panelDaftar;
    private final VBox panelIsi;
    private final HBox kepalaIsi;
    private final Label namaIsi = new Label();
    private final StackPane wajahIsi = new StackPane();
    private final EmptyState kosong = new EmptyState(Icon.CHAT, "Pilih percakapan", "Balasan langsung sampai ke aplikasi warga.");
    /** Daftar dan isi chat tampil berdampingan bila jendela cukup lebar. */
    private boolean dua;
    private boolean hanyaBaru;
    /** Balasan yang belum terkirim, per warga. */
    private final Map<String, String> draf = new HashMap<>();
    private String aktif;
    private int terakhir;
    private boolean terbuka;
    private Timeline gerakan;

    public KartuPesan(PusatChat chat) {
        this.chat = chat;
        setPickOnBounds(false);
        setAlignment(Pos.BOTTOM_RIGHT);
        setPadding(new Insets(0, 30, 0, 30));
        setMinSize(0, 0);

        Label lencana = new Label();
        lencana.getStyleClass().addAll("nav-badge", "nav-badge-accent");
        lencana.setMinWidth(Region.USE_PREF_SIZE);
        lencana.textProperty().bind(Bindings.createStringBinding(() -> chat.belumDibaca.get() > 99 ? "99+" : String.valueOf(chat.belumDibaca.get()), chat.belumDibaca));
        lencana.visibleProperty().bind(chat.belumDibaca.greaterThan(0));
        lencana.managedProperty().bind(lencana.visibleProperty());
        HBox isiTab = new HBox(9, Icon.CHAT.node(17), new Label("Pesan"), lencana);
        isiTab.setAlignment(Pos.CENTER);
        tab.setGraphic(isiTab);
        tab.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        tab.getStyleClass().setAll("pesan-tab");
        tab.accessibleTextProperty().bind(Bindings.concat("Pesan warga, ", chat.belumDibaca, " belum dibaca"));
        tab.setOnAction(e -> buka());
        Region kiri = lengkung(1), kanan = lengkung(-1);
        bilahTab = new HBox(kiri, tab, kanan);
        bilahTab.setAlignment(Pos.BOTTOM_LEFT);
        bilahTab.setPickOnBounds(false);
        bilahTab.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        judul.getStyleClass().add("pesan-judul");
        status.getStyleClass().add("redup");
        VBox teks = new VBox(judul, status);
        teks.setMinWidth(0);
        HBox.setHgrow(teks, Priority.ALWAYS);
        Button turun = tombolIkon(Icon.TURUN, "Kecilkan pesan");
        turun.setOnAction(e -> tutup());
        balik.setOnAction(e -> keDaftar());
        HBox kepala = new HBox(10, balik, wajah, teks, turun);
        kepala.setAlignment(Pos.CENTER_LEFT);
        kepala.getStyleClass().add("pesan-kepala");

        daftar.setPadding(new Insets(8));
        pesan.setPadding(new Insets(14, 16, 14, 16));

        Button kirim = tombolIkon(Icon.KIRIM, "Kirim");
        kirim.getStyleClass().setAll("pesan-kirim");
        kirim.setMinSize(38, 38);
        kirim.disableProperty().bind(Bindings.createBooleanBinding(() -> tulis.getText().isBlank(), tulis.textProperty()));
        kirim.setOnAction(e -> kirimPesan());
        tulis.setOnAction(e -> kirimPesan());
        HBox.setHgrow(tulis, Priority.ALWAYS);
        bawah = new HBox(8, tulis, kirim);
        bawah.setAlignment(Pos.CENTER);
        bawah.setPadding(new Insets(10, 12, 12, 12));

        saring.setPadding(new Insets(12, 12, 4, 12));
        saring.getChildren().addAll(tombolSaring("Semua", false), tombolSaring("Belum dibaca", true));
        VBox.setVgrow(gulirDaftar, Priority.ALWAYS);
        gulirDaftar.setMinHeight(0);
        panelDaftar = new VBox(saring, gulirDaftar);
        panelDaftar.setMinWidth(0);
        namaIsi.getStyleClass().add("pesan-judul");
        kepalaIsi = new HBox(10, wajahIsi, namaIsi);
        kepalaIsi.setAlignment(Pos.CENTER_LEFT);
        kepalaIsi.getStyleClass().add("pesan-kepala-isi");
        StackPane isi = new StackPane(gulirPesan, kosong);
        isi.setMinHeight(0);
        VBox.setVgrow(isi, Priority.ALWAYS);
        panelIsi = new VBox(kepalaIsi, isi, bawah);
        panelIsi.setMinWidth(0);
        HBox.setHgrow(panelIsi, Priority.ALWAYS);
        HBox tengah = new HBox(panelDaftar, panelIsi);
        tengah.setMinHeight(0);
        VBox.setVgrow(tengah, Priority.ALWAYS);

        kartu.getChildren().addAll(kepala, tengah);
        kartu.getStyleClass().add("pesan-kartu");
        kartu.maxHeightProperty().bind(Bindings.min(TINGGI, heightProperty().subtract(24)));
        kartu.setVisible(false);
        kartu.addEventHandler(KeyEvent.KEY_PRESSED, e -> { if (e.getCode() == KeyCode.ESCAPE) { tutup(); e.consume(); } });
        getChildren().addAll(bilahTab, kartu);

        chat.percakapan.addListener((javafx.collections.ListChangeListener<JsonNode>) c -> isiDaftar());
        chat.denyut.addListener((o, a, b) -> { if (terbuka && aktif != null) muat(aktif); });
        chat.belumDibaca.addListener((o, a, b) -> { if (b.intValue() > a.intValue() && !terbuka) Gerak.denyut(lencana); perbaruiStatus(); });
        chat.terhubung.addListener((o, a, b) -> perbaruiStatus());
        widthProperty().addListener((o, a, b) -> { boolean n = b.doubleValue() >= 760; if (n != dua) { dua = n; tata(); } });
        keDaftar();
    }

    private Button tombolSaring(String teks, boolean baru) {
        Button b = new Button(teks);
        b.getStyleClass().setAll("pesan-saring");
        if (baru == hanyaBaru) b.getStyleClass().add("pesan-saring-aktif");
        b.setOnAction(e -> {
            hanyaBaru = baru;
            for (Node n : saring.getChildren()) n.getStyleClass().remove("pesan-saring-aktif");
            b.getStyleClass().add("pesan-saring-aktif");
            isiDaftar();
        });
        return b;
    }

    private static Button tombolIkon(Icon ikon, String teks) {
        Button b = new Button();
        b.setGraphic(ikon.node(17));
        b.getStyleClass().setAll("pesan-ikon");
        b.setMinSize(34, 34);
        b.setAlignment(Pos.CENTER);
        b.setAccessibleText(teks);
        b.setTooltip(new Tooltip(teks));
        return b;
    }

    /** Sudut cekung yang menyambungkan tab ke tepi bawah jendela. */
    private static Region lengkung(int arah) {
        Region r = new Region();
        r.getStyleClass().add("pesan-lengkung");
        r.setMinSize(14, 14);
        r.setPrefSize(14, 14);
        r.setMaxSize(14, 14);
        r.setScaleX(arah);
        return r;
    }

    public void buka() {
        if (terbuka) return;
        terbuka = true;
        bilahTab.setVisible(false);
        kartu.setVisible(true);
        chat.segarkan();
        if (aktif != null) muat(aktif);
        geser(Math.max(kartu.getHeight(), 60), 0, 340, null);
        Platform.runLater(() -> { if (aktif != null) tulis.requestFocus(); else kartu.requestFocus(); });
    }

    public void tutup() {
        if (!terbuka) return;
        terbuka = false;
        geser(kartu.getTranslateY(), kartu.getHeight() + 30, 220, () -> {
            kartu.setVisible(false);
            bilahTab.setVisible(true);
            Gerak.masuk(bilahTab, 0, 30);
            tab.requestFocus();
        });
    }

    private void geser(double dari, double ke, double ms, Runnable usai) {
        if (gerakan != null) gerakan.stop();
        if (Gerak.dikurangi()) { kartu.setTranslateY(ke); if (usai != null) usai.run(); return; }
        kartu.setTranslateY(dari);
        gerakan = new Timeline(new KeyFrame(Duration.millis(ms), new KeyValue(kartu.translateYProperty(), ke, Gerak.KELUAR)));
        if (usai != null) gerakan.setOnFinished(e -> usai.run());
        gerakan.play();
    }

    private void perbaruiStatus() {
        int n = chat.belumDibaca.get();
        status.setText(!chat.terhubung.get() ? "Menyambungkan kembali..." : aktif != null && !dua ? "Warga" : n > 0 ? n + " belum dibaca" : "Semua sudah dibaca");
    }

    private static void tampak(Node n, boolean ya) { n.setVisible(ya); n.setManaged(ya); }

    private void tata() {
        boolean ada = aktif != null;
        kartu.setMaxWidth(dua ? LEBAR_DUA : LEBAR);
        tampak(panelDaftar, dua || !ada);
        tampak(panelIsi, dua || ada);
        panelDaftar.setPrefWidth(dua ? LEBAR_DAFTAR : LEBAR);
        panelDaftar.setMinWidth(dua ? LEBAR_DAFTAR : 0);
        HBox.setHgrow(panelDaftar, dua ? Priority.NEVER : Priority.ALWAYS);
        panelDaftar.getStyleClass().setAll(dua ? "pesan-daftar" : "pesan-daftar-penuh");
        tampak(kepalaIsi, dua && ada);
        tampak(bawah, ada);
        gulirPesan.setVisible(ada);
        kosong.setVisible(!ada);
        tampak(balik, !dua && ada);
        judul.setText(ada && !dua ? namaIsi.getText() : "Pesan warga");
        wajah.getChildren().setAll(ada && !dua ? Ui.avatar(namaIsi.getText(), 34) : Icon.CHAT.node(19));
        perbaruiStatus();
    }

    private void simpanDraf() { if (aktif != null) draf.put(aktif, tulis.getText()); }

    private void keDaftar() {
        simpanDraf();
        aktif = null;
        tata();
        isiDaftar();
    }

    private void isiDaftar() {
        daftar.getChildren().clear();
        List<JsonNode> tampil = chat.percakapan.stream().filter(c -> !hanyaBaru || PusatChat.baru(c) || F.s(c.path("user"), "id").equals(aktif)).toList();
        if (tampil.isEmpty()) daftar.getChildren().add(hanyaBaru ? new EmptyState(Icon.CHAT, "Semua sudah dibaca", "Pesan baru muncul di sini.") : new EmptyState(Icon.CHAT, "Belum ada pesan", "Pesan warga muncul di sini."));
        for (JsonNode c : tampil) {
            String id = F.s(c.path("user"), "id"), n = F.s(c.path("user"), "nama");
            boolean baru = PusatChat.baru(c);
            Label nama = new Label(n), waktu = Ui.subtle(F.waktu(F.s(c, "createdAt")));
            waktu.setMinWidth(Region.USE_PREF_SIZE);
            Label isi = Ui.subtle((F.s(c, "pengirim").equals("ADMIN") ? "Anda: " : "") + F.s(c, "pesan").replace('\n', ' '));
            HBox atas = new HBox(8, nama, Ui.spacer(), waktu), baris = new HBox(8, isi, Ui.spacer());
            if (baru) {
                nama.setStyle("-fx-font-weight: 700;");
                isi.setStyle("-fx-text-fill: -resik-text;");
                Region titik = new Region();
                titik.getStyleClass().add("pesan-titik");
                titik.setMinSize(9, 9);
                titik.setMaxSize(9, 9);
                baris.getChildren().add(titik);
            }
            baris.setAlignment(Pos.CENTER_LEFT);
            VBox v = new VBox(2, atas, baris);
            v.setMinWidth(0);
            HBox.setHgrow(v, Priority.ALWAYS);
            HBox h = new HBox(11, Ui.avatar(n, 40), v);
            h.setAlignment(Pos.CENTER_LEFT);
            h.setMinWidth(0);
            Button b = new Button();
            b.setGraphic(h);
            b.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            b.getStyleClass().setAll("percakapan");
            if (id.equals(aktif)) b.getStyleClass().add("percakapan-aktif");
            b.setAccessibleText(n + (baru ? ", belum dibaca" : ""));
            b.setMinWidth(0);
            b.setPrefWidth(0);
            b.setMaxWidth(Double.MAX_VALUE);
            h.prefWidthProperty().bind(b.widthProperty().subtract(24));
            b.setOnAction(e -> pilih(id, n));
            daftar.getChildren().add(b);
        }
    }

    private void pilih(String id, String n) {
        simpanDraf();
        aktif = id;
        terakhir = 0;
        namaIsi.setText(n);
        wajahIsi.getChildren().setAll(Ui.avatar(n, 32));
        tulis.setText(draf.getOrDefault(id, ""));
        pesan.getChildren().clear();
        tata();
        isiDaftar();
        tulis.requestFocus();
        tulis.end();
        muat(id);
    }

    private void muat(String id) {
        Latar.jalankan(() -> {
            List<JsonNode> d = ApiService.daftar("/chat/" + id);
            if (!d.isEmpty() && PusatChat.baru(d.get(d.size() - 1))) ApiService.put("/chat/" + id + "/read", null);
            return d;
        }, d -> {
            if (!id.equals(aktif)) return;
            // Yang sedang membaca pesan lama tidak ditarik ke bawah.
            boolean diBawah = terakhir == 0 || gulirPesan.getVvalue() > 0.97 || pesan.getHeight() <= gulirPesan.getViewportBounds().getHeight();
            boolean bertambah = d.size() > terakhir;
            pesan.getChildren().clear();
            for (int i = 0; i < d.size(); i++) {
                JsonNode c = d.get(i);
                boolean staf = F.s(c, "pengirim").equals("ADMIN");
                Label b = new Label(F.s(c, "pesan"));
                b.setWrapText(true);
                b.setMaxWidth(dua ? 340 : 270);
                b.setMinHeight(Region.USE_PREF_SIZE);
                b.getStyleClass().addAll("balon", staf ? "balon-staf" : "balon-warga");
                VBox v = new VBox(3, b, Ui.subtle(F.waktu(F.s(c, "createdAt"))));
                v.setAlignment(staf ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
                pesan.getChildren().add(v);
                if (terakhir > 0 && i >= terakhir) Gerak.masuk(v, 0, 14);
            }
            terakhir = d.size();
            if (bertambah && diBawah) Platform.runLater(() -> { gulirPesan.layout(); gulirPesan.setVvalue(1); });
            chat.segarkan();
        }, Lembar::gagal);
    }

    private void kirimPesan() {
        String t = tulis.getText().trim(), id = aktif;
        if (t.isEmpty() || id == null) return;
        tulis.clear();
        gulirPesan.setVvalue(1);
        Latar.jalankan(() -> ApiService.post("/chat", Map.of("userId", Long.valueOf(id), "pesan", t)), x -> { if (id.equals(aktif)) muat(id); }, m -> {
            if (id.equals(aktif) && tulis.getText().isEmpty()) tulis.setText(t); else draf.putIfAbsent(id, t);
            Lembar.gagal(m);
        });
    }
}