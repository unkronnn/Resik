package com.resik.admin.ui;

import com.resik.admin.config.AppConfig;
import com.resik.admin.service.ApiService;
import com.resik.admin.service.AuthService;
import com.resik.admin.ui.design.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/** Layar masuk petugas dan admin. */
public final class LoginView {

    private final VBox view = new VBox();
    private final Stage stage;
    private final AuthService auth = new AuthService();
    private final TextField email = new TextField();
    private final PasswordField sandi = new PasswordField();
    private final Label pesan = new Label();
    private final Button masuk = Ui.button("Masuk", "btn-primary");
    private final VBox form;

    public LoginView(Stage stage) { this(stage, null); }

    public LoginView(Stage stage, String pesanAwal) {
        this.stage = stage;
        view.getStyleClass().add("app-window");
        Theme.bindRoot(view);
        AppTitleBar judul = new AppTitleBar();
        judul.bindStage(stage);

        Label h = new Label("Masuk ke Resik");
        h.getStyleClass().add("auth-heading");
        TextField terlihat = new TextField();
        terlihat.textProperty().bindBidirectional(sandi.textProperty());
        terlihat.setVisible(false);
        Button mata = new Button();
        mata.setGraphic(Icon.EYE.node(16));
        mata.getStyleClass().add("auth-eye-btn");
        mata.setAccessibleText("Tampilkan password");
        mata.setOnAction(e -> {
            boolean tampil = !terlihat.isVisible();
            terlihat.setVisible(tampil);
            sandi.setVisible(!tampil);
            mata.setGraphic((tampil ? Icon.EYE_OFF : Icon.EYE).node(16));
        });
        pesan.getStyleClass().add("auth-error-banner");
        pesan.setWrapText(true);
        pesan.setMaxWidth(Double.MAX_VALUE);
        pesan.managedProperty().bind(pesan.visibleProperty());
        pesan.setVisible(false);
        masuk.setMaxWidth(Double.MAX_VALUE);
        masuk.setMinHeight(44);
        masuk.setDefaultButton(true);
        masuk.setOnAction(e -> kirim());

        form = new VBox(16, new VBox(5, h, Ui.subtitle("Untuk admin dan petugas bank sampah.")),
                isian("Email, username, atau nomor WA", Icon.MAIL, email, email, null), isian("Password", Icon.LOCK, new StackPane(sandi, terlihat), sandi, mata), pesan, masuk,
                Ui.button("Lupa password", "btn-ghost", e -> lupa()));
        for (TextField f : new TextField[]{email, sandi, terlihat}) f.getStyleClass().add("auth-input-bare");
        if (AppConfig.koneksiTerbuka()) {
            Label w = new Label("Koneksi ke server belum terenkripsi (HTTP). Hindari masuk lewat Wi-Fi umum.");
            w.setWrapText(true);
            w.setStyle("-fx-font-size: 12px; -fx-text-fill: -resik-warning;");
            form.getChildren().add(w);
        }
        form.setMaxWidth(360);
        form.setAlignment(Pos.CENTER_LEFT);
        StackPane kiri = new StackPane(form);
        kiri.setPadding(new Insets(28));
        HBox.setHgrow(kiri, Priority.ALWAYS);

        Label tagar = new Label("Dari rumah warga,\nterpilah sampai gudang.");
        tagar.setStyle("-fx-font-size: 36px;");
        tagar.setMinHeight(Region.USE_PREF_SIZE);
        Pemilahan gambar = new Pemilahan();
        VBox.setVgrow(gambar, Priority.ALWAYS);
        VBox kanan = new VBox(6, tagar, gambar);
        kanan.setPadding(new Insets(38, 34, 26, 34));
        kanan.getStyleClass().add("panel-hitam");
        HBox.setMargin(kanan, new Insets(4, 12, 12, 0));

        HBox badan = new HBox(kiri, kanan);
        StackPane lapisan = new StackPane(badan);
        VBox.setVgrow(lapisan, Priority.ALWAYS);
        Lembar.pasang(lapisan);
        view.getChildren().addAll(judul, lapisan);
        view.widthProperty().addListener((o, a, w) -> {
            boolean muat = w.doubleValue() >= 840;
            kanan.setVisible(muat);
            kanan.setManaged(muat);
            double l = Math.min(600, w.doubleValue() * 0.52);
            kanan.setMinWidth(l); kanan.setPrefWidth(l); kanan.setMaxWidth(l);
        });
        Gerak.masuk(form.getChildren());
        if (pesanAwal != null) tolak(pesanAwal);
        javafx.application.Platform.runLater(email::requestFocus);
    }

    private static Node isian(String label, Icon ikon, Node kendali, Control fokus, Node akhir) {
        Label l = new Label(label);
        l.getStyleClass().add("auth-field-label");
        l.setLabelFor(fokus);
        HBox b = new HBox(10, ikon.node(16, Color.web("#7C7C83")), kendali);
        if (akhir != null) b.getChildren().add(akhir);
        b.setAlignment(Pos.CENTER_LEFT);
        b.setPadding(new Insets(0, 8, 0, 14));
        b.setMinHeight(46);
        b.getStyleClass().add("auth-input-wrap");
        HBox.setHgrow(kendali, Priority.ALWAYS);
        b.focusWithinProperty().addListener((o, x, f) -> {
            b.getStyleClass().remove("auth-input-wrap-focused");
            if (f) b.getStyleClass().add("auth-input-wrap-focused");
        });
        return new VBox(6, l, b);
    }

    private void kirim() {
        pesan.setVisible(false);
        masuk.setDisable(true);
        masuk.setText("Memeriksa...");
        String e = email.getText(), s = sandi.getText();
        Latar.jalankan(() -> auth.login(e, s), u -> {
            pulih();
            if (AuthService.wajibGantiPassword()) DashboardView.gantiSandi(true, this::buka); else buka();
        }, m -> { pulih(); tolak(m); });
    }

    private void lupa() {
        new Formulir("Lupa password", "Admin akan mendapat permintaan Anda dan memberikan password sementara.", "Kirim permintaan")
                .teks("email", "Email, username, atau nomor WA", email.getText()).wajib()
                .buka(v -> ApiService.post("/auth/lupa-password", v), x -> Lembar.sukses("Permintaan terkirim. Hubungi admin untuk password sementara."));
    }

    private void pulih() { masuk.setDisable(false); masuk.setText("Masuk"); }

    private void tolak(String m) {
        pesan.setText(m);
        pesan.setVisible(true);
        Gerak.geleng(form);
    }

    private void buka() { Jendela.tampilkan(stage, new DashboardView(stage).getView(), "Resik", true); }

    public VBox getView() { return view; }
}
