package com.resik.admin.ui;

import com.resik.admin.config.AppConfig;
import com.resik.admin.service.ApiService;
import com.resik.admin.ui.design.AppTitleBar;
import com.resik.admin.ui.design.GlassCanvas;
import com.resik.admin.ui.design.Icon;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.Ui;
import com.resik.admin.ui.design.WindowChrome;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.Map;

/**
 * Responsive Split-Auth dark login screen topped with the unified frameless {@link AppTitleBar}.
 */
public class LoginView {

    private final VBox view;
    private final Label errorLabel;
    private final ComboBox<String> roleCombo;
    private final Button loginBtn;
    private final Label loginBtnLabel;
    private boolean passwordVisible = false;

    public LoginView() {
        this(null);
    }

    public LoginView(Stage stage) {
        view = new VBox(0);
        view.getStyleClass().add("app-window");

        // Unified frameless titlebar
        AppTitleBar titleBar = new AppTitleBar();
        titleBar.setStatus(AppConfig.DEMO_MODE ? "Mode Demo" : "VPS Live", true);
        if (stage != null) {
            titleBar.bindStage(stage);
        } else {
            view.sceneProperty().addListener((obs, oldScene, newScene) -> {
                if (newScene != null) {
                    newScene.windowProperty().addListener((wObs, oldW, newW) -> {
                        if (newW instanceof Stage s) {
                            titleBar.bindStage(s);
                        }
                    });
                    if (newScene.getWindow() instanceof Stage s) {
                        titleBar.bindStage(s);
                    }
                }
            });
        }

        // Main Split-Auth Content
        StackPane bodyStack = new StackPane();
        VBox.setVgrow(bodyStack, Priority.ALWAYS);
        bodyStack.getChildren().add(new GlassCanvas());

        HBox splitRoot = new HBox(0);
        splitRoot.setAlignment(Pos.CENTER);

        // ===== Left: Clean Borderless Centered Form Column =====
        StackPane leftPane = new StackPane();
        leftPane.setPadding(new Insets(28, 36, 28, 36));
        leftPane.setMinWidth(320);
        HBox.setHgrow(leftPane, Priority.ALWAYS);

        VBox formBox = new VBox(14);
        formBox.setAlignment(Pos.CENTER_LEFT);
        formBox.setMaxWidth(368);
        formBox.setPrefWidth(368);
        formBox.setMinWidth(280);

        VBox headingBlock = new VBox(5);
        Label titleLabel = new Label("Selamat datang");
        titleLabel.setStyle("-fx-font-size: 26px; -fx-font-weight: 700; -fx-text-fill: #FFFFFF;");
        Label subtitleLabel = new Label("Masuk ke konsol Bank Sampah Digital Resik.");
        subtitleLabel.setWrapText(true);
        subtitleLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #8D8D8D;");
        headingBlock.getChildren().addAll(titleLabel, subtitleLabel);

        // Optional demo role picker
        VBox roleBlock = new VBox(6);
        Label roleLabel = new Label("Role Demo");
        roleLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #A1A1AA;");
        roleCombo = new ComboBox<>(FXCollections.observableArrayList("ADMIN", "BANK_SAMPAH"));
        roleCombo.setValue("ADMIN");
        roleCombo.setMaxWidth(Double.MAX_VALUE);
        roleCombo.getStyleClass().add("glass-combo");
        roleBlock.getChildren().addAll(roleLabel, roleCombo);
        roleBlock.setVisible(AppConfig.DEMO_MODE);
        roleBlock.setManaged(AppConfig.DEMO_MODE);

        // Email input with leading mail icon
        VBox emailBlock = new VBox(6);
        Label emailLabel = new Label("Email");
        emailLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #A1A1AA;");

        HBox emailWrap = new HBox(10);
        emailWrap.setAlignment(Pos.CENTER_LEFT);
        emailWrap.getStyleClass().add("auth-input-wrap");
        emailWrap.setPadding(new Insets(0, 12, 0, 14));
        emailWrap.setMinHeight(44);
        emailWrap.setPrefHeight(44);

        TextField emailField = new TextField();
        emailField.setPromptText("admin2@resik.id");
        emailField.getStyleClass().add("auth-input-bare");
        HBox.setHgrow(emailField, Priority.ALWAYS);
        emailWrap.getChildren().addAll(Icon.MAIL.node(15, Color.web("#6B6B70")), emailField);
        bindFocusStyle(emailField, emailWrap);
        emailBlock.getChildren().addAll(emailLabel, emailWrap);

        // Password input with leading lock icon + show/hide eye toggle
        VBox passBlock = new VBox(6);
        Label passLabel = new Label("Password");
        passLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #A1A1AA;");

        HBox passWrap = new HBox(10);
        passWrap.setAlignment(Pos.CENTER_LEFT);
        passWrap.getStyleClass().add("auth-input-wrap");
        passWrap.setPadding(new Insets(0, 8, 0, 14));
        passWrap.setMinHeight(44);
        passWrap.setPrefHeight(44);

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Masukkan password");
        passwordField.getStyleClass().add("auth-input-bare");

        TextField visiblePassField = new TextField();
        visiblePassField.setPromptText("Masukkan password");
        visiblePassField.getStyleClass().add("auth-input-bare");
        visiblePassField.setVisible(false);
        visiblePassField.setManaged(false);
        visiblePassField.textProperty().bindBidirectional(passwordField.textProperty());

        StackPane passInputStack = new StackPane(passwordField, visiblePassField);
        HBox.setHgrow(passInputStack, Priority.ALWAYS);

        Button eyeBtn = new Button();
        eyeBtn.setGraphic(Icon.EYE.node(15, Color.web("#8D8D8D")));
        eyeBtn.getStyleClass().add("auth-eye-btn");
        eyeBtn.setFocusTraversable(false);
        eyeBtn.setOnAction(e -> {
            passwordVisible = !passwordVisible;
            visiblePassField.setVisible(passwordVisible);
            visiblePassField.setManaged(passwordVisible);
            passwordField.setVisible(!passwordVisible);
            passwordField.setManaged(!passwordVisible);
            eyeBtn.setGraphic((passwordVisible ? Icon.EYE_OFF : Icon.EYE).node(15, Color.web("#A1A1AA")));
        });

        passWrap.getChildren().addAll(Icon.LOCK.node(15, Color.web("#6B6B70")), passInputStack, eyeBtn);
        bindFocusStyle(passwordField, passWrap);
        bindFocusStyle(visiblePassField, passWrap);
        passBlock.getChildren().addAll(passLabel, passWrap);

        // Error banner
        errorLabel = new Label();
        errorLabel.getStyleClass().add("auth-error-banner");
        errorLabel.setWrapText(true);
        errorLabel.setMaxWidth(Double.MAX_VALUE);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        // High-contrast crisp white pill CTA ("Masuk →")
        loginBtn = new Button();
        loginBtn.getStyleClass().add("auth-cta-pill");
        loginBtn.setMaxWidth(Double.MAX_VALUE);
        loginBtn.setMinHeight(44);
        loginBtn.setPrefHeight(44);

        loginBtnLabel = new Label("Masuk");
        loginBtnLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #0C0C0E;");
        HBox ctaInner = new HBox(8, loginBtnLabel, Icon.ARROW_RIGHT.node(15, Color.web("#0C0C0E"), 2.1));
        ctaInner.setAlignment(Pos.CENTER);
        loginBtn.setGraphic(ctaInner);

        Runnable submit = () -> handleLogin(emailField.getText(), passwordField.getText());
        loginBtn.setOnAction(e -> submit.run());
        emailField.setOnAction(e -> (passwordVisible ? visiblePassField : passwordField).requestFocus());
        passwordField.setOnAction(e -> submit.run());
        visiblePassField.setOnAction(e -> submit.run());

        Label serverHint = new Label("Endpoint · " + AppConfig.API_BASE_URL);
        serverHint.setStyle("-fx-font-size: 11px; -fx-text-fill: #52525B;");
        serverHint.setPadding(new Insets(6, 0, 0, 0));

        formBox.getChildren().addAll(
                headingBlock,
                roleBlock,
                emailBlock,
                passBlock,
                errorLabel,
                loginBtn,
                serverHint
        );
        leftPane.getChildren().add(formBox);

        // ===== Right: Dark Painted Squircle Hero Panel (rounded-l 44px, hides responsively < 840px) =====
        VBox heroPane = new VBox(20);
        heroPane.setAlignment(Pos.CENTER_LEFT);
        heroPane.setPadding(new Insets(42, 44, 42, 48));
        heroPane.getStyleClass().add("auth-hero-panel");
        HBox.setHgrow(heroPane, Priority.ALWAYS);

        // Top brand row inside hero
        HBox heroBrand = new HBox(10);
        heroBrand.setAlignment(Pos.CENTER_LEFT);
        StackPane heroLogoBox = new StackPane();
        heroLogoBox.setMinSize(32, 32);
        heroLogoBox.setPrefSize(32, 32);
        heroLogoBox.setMaxSize(32, 32);
        heroLogoBox.setStyle("-fx-background-color: #1C1C1F; -fx-background-radius: 10;"
                + " -fx-border-color: rgba(255,255,255,0.08); -fx-border-width: 1; -fx-border-radius: 10;");
        var logoStream = getClass().getResourceAsStream("/resik-logo.png");
        if (logoStream != null) {
            ImageView logoView = new ImageView(new Image(logoStream));
            logoView.setFitWidth(20);
            logoView.setFitHeight(20);
            logoView.setPreserveRatio(true);
            heroLogoBox.getChildren().add(logoView);
        } else {
            Label fb = new Label("R");
            fb.setStyle("-fx-font-size: 15px; -fx-font-weight: 800; -fx-text-fill: " + Theme.SUCCESS + ";");
            heroLogoBox.getChildren().add(fb);
        }
        Label heroBrandLbl = new Label("Resik");
        heroBrandLbl.setStyle("-fx-font-size: 16px; -fx-font-weight: 700; -fx-text-fill: #FFFFFF;");
        heroBrand.getChildren().addAll(heroLogoBox, heroBrandLbl);

        Region topSpacer = new Region();
        VBox.setVgrow(topSpacer, Priority.ALWAYS);

        HBox statusChip = new HBox(8);
        statusChip.setAlignment(Pos.CENTER_LEFT);
        statusChip.setPadding(new Insets(6, 13, 6, 12));
        statusChip.setMaxWidth(Region.USE_PREF_SIZE);
        statusChip.setStyle("-fx-background-color: rgba(23,201,100,0.12); -fx-background-radius: 999;"
                + " -fx-border-color: rgba(23,201,100,0.28); -fx-border-radius: 999; -fx-border-width: 1;");
        Circle pulse = new Circle(3.5, Color.web(Theme.SUCCESS));
        Label statusLbl = new Label("PostgreSQL 16 · WebSocket Live");
        statusLbl.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #17C964;");
        statusChip.getChildren().addAll(pulse, statusLbl);

        Label heroTitle = new Label("Kendali Operasional\nBank Sampah Digital.");
        heroTitle.setWrapText(true);
        heroTitle.setStyle("-fx-font-size: 32px; -fx-font-weight: 700; -fx-text-fill: #FFFFFF;");

        Label heroSub = new Label("Kelola penjemputan, penimbangan terverifikasi, buku besar dompet, pembatalan transaksi, dan ekspor laporan periode dalam satu aplikasi.");
        heroSub.setWrapText(true);
        heroSub.setStyle("-fx-font-size: 13px; -fx-text-fill: #8D8D8D;");

        HBox miniMetrics = new HBox(12);
        VBox m1 = heroMetric("Terverifikasi", "Ledger Dompet & Void");
        VBox m2 = heroMetric("Real-Time", "Chat & Laporan PDF");
        HBox.setHgrow(m1, Priority.ALWAYS);
        HBox.setHgrow(m2, Priority.ALWAYS);
        miniMetrics.getChildren().addAll(m1, m2);

        Region bottomSpacer = new Region();
        VBox.setVgrow(bottomSpacer, Priority.ALWAYS);

        Label heroFoot = new Label("Resik Desktop Admin · v3.8 · Bank Sampah Digital");
        heroFoot.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #6B6B70;");

        heroPane.getChildren().addAll(heroBrand, topSpacer, statusChip, heroTitle, heroSub, miniMetrics, bottomSpacer, heroFoot);

        splitRoot.getChildren().addAll(leftPane, heroPane);
        bodyStack.getChildren().add(splitRoot);

        view.getChildren().addAll(titleBar, bodyStack);

        // True responsive layout: collapse hero panel smoothly below 840px width
        view.widthProperty().addListener((obs, oldW, newW) -> {
            double w = newW.doubleValue();
            boolean showHero = w >= 840;
            heroPane.setVisible(showHero);
            heroPane.setManaged(showHero);
            if (showHero) {
                double heroW = Math.max(360, Math.min(540, w * 0.48));
                heroPane.setPrefWidth(heroW);
                heroPane.setMaxWidth(heroW);
                heroPane.setMinWidth(340);
            }
            titleBar.setCompact(w < 740);
        });
    }

    private static void bindFocusStyle(TextField field, HBox wrapper) {
        field.focusedProperty().addListener((obs, oldF, focused) -> {
            wrapper.getStyleClass().remove("auth-input-wrap-focused");
            if (focused) wrapper.getStyleClass().add("auth-input-wrap-focused");
        });
    }

    private VBox heroMetric(String title, String caption) {
        VBox box = new VBox(3);
        box.setMinWidth(0);
        box.setPadding(new Insets(12, 16, 12, 16));
        box.setStyle("-fx-background-color: rgba(28,28,31,0.85); -fx-background-radius: 16;"
                + " -fx-border-color: rgba(255,255,255,0.07); -fx-border-width: 1; -fx-border-radius: 16;");
        Label t = new Label(title);
        t.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #FFFFFF;");
        Label c = new Label(caption);
        c.setWrapText(true);
        c.setStyle("-fx-font-size: 11px; -fx-text-fill: #8D8D8D;");
        box.getChildren().addAll(t, c);
        return box;
    }

    private void handleLogin(String email, String password) {
        String trimmedEmail = email == null ? "" : email.trim();
        if (trimmedEmail.isEmpty()) {
            showError("Email tidak boleh kosong");
            return;
        }

        if (AppConfig.DEMO_MODE) {
            AppConfig.authToken = "demo-token";
            AppConfig.userId = 1L;
            AppConfig.userRole = roleCombo.getValue() == null ? "ADMIN" : roleCombo.getValue();
            AppConfig.userName = "BANK_SAMPAH".equals(AppConfig.userRole)
                    ? "Bank Sampah Resik Pusat"
                    : (trimmedEmail.contains("@") ? trimmedEmail.split("@")[0] : "Administrator");
            AppConfig.userEmail = trimmedEmail;
            openDashboard();
            return;
        }

        if (password == null || password.isEmpty()) {
            showError("Password tidak boleh kosong");
            return;
        }

        hideError();
        setLoading(true);
        Thread loginThread = new Thread(() -> {
            try {
                Map<String, Object> result = ApiService.login(trimmedEmail, password);
                String role = String.valueOf(result.getOrDefault("role", "MASYARAKAT")).toUpperCase();
                if ("MASYARAKAT".equals(role)) {
                    Platform.runLater(() -> {
                        setLoading(false);
                        showError("Akun Masyarakat tidak memiliki akses ke aplikasi Desktop. Gunakan aplikasi Mobile.");
                    });
                    return;
                }
                Platform.runLater(() -> {
                    AppConfig.authToken = (String) result.get("token");
                    Object uidObj = result.get("userId");
                    AppConfig.userId = uidObj instanceof Number ? ((Number) uidObj).longValue() : null;
                    AppConfig.userRole = role;
                    AppConfig.userName = (String) result.get("nama");
                    AppConfig.userEmail = trimmedEmail;
                    setLoading(false);
                    openDashboard();
                });
            } catch (Exception e) {
                String msg = e.getMessage() != null ? e.getMessage() : "";
                Platform.runLater(() -> {
                    setLoading(false);
                    if (msg.contains("Email tidak ditemukan")) {
                        showError("Email tidak ditemukan. Periksa kembali email Anda.");
                    } else if (msg.contains("Password salah")) {
                        showError("Password salah. Coba lagi.");
                    } else if (msg.contains("401")) {
                        showError("Email atau password salah.");
                    } else if (msg.contains("403")) {
                        showError("Akses ditolak oleh server.");
                    } else if (msg.contains("Koneksi gagal") || msg.contains("Server tidak")) {
                        showError("Koneksi gagal. Pastikan server dapat dijangkau (" + AppConfig.API_BASE_URL + ").");
                    } else {
                        showError("Login gagal: " + msg);
                    }
                });
            }
        }, "desktop-login");
        loginThread.setDaemon(true);
        loginThread.start();
    }

    private void setLoading(boolean loading) {
        loginBtn.setDisable(loading);
        loginBtnLabel.setText(loading ? "Memproses..." : "Masuk");
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    private void showError(String text) {
        errorLabel.setText(text);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void openDashboard() {
        Stage stage = (Stage) view.getScene().getWindow();
        DashboardView dashboard = new DashboardView(stage);

        Rectangle2D vb = Screen.getPrimary().getVisualBounds();
        double w = Math.min(1320, vb.getWidth() - 48);
        double h = Math.min(820, vb.getHeight() - 48);

        Scene scene = new Scene(dashboard.getView(), w, h, Color.web("#0C0C0E"));
        var css = getClass().getResource("/style.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());

        WindowChrome chrome = WindowChrome.of(stage);
        chrome.setMinSize(820, 560);
        chrome.attachScene(scene, dashboard.getView());

        stage.setScene(scene);
        stage.setTitle("Resik Admin — " + (AppConfig.userName != null ? AppConfig.userName : "Dashboard"));
        chrome.maximize();
    }

    public VBox getView() {
        return view;
    }
}
