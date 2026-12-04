package com.resik.admin.ui;

import com.resik.admin.config.AppConfig;
import com.resik.admin.service.ApiService;
import com.resik.admin.ui.design.AppTitleBar;
import com.resik.admin.ui.design.GlassCanvas;
import com.resik.admin.ui.design.Icon;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.WindowChrome;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.Map;

/**
 * Responsive Split-Auth login screen with unified frameless titlebar, dark/light
 * theme parity, sculptural dark card artwork on the hero panel, and automatic
 * single-column collapse on narrower screens.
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
        Theme.bindRoot(view);

        // Unified frameless titlebar with theme toggle & window controls
        AppTitleBar titleBar = new AppTitleBar();
        titleBar.setStatus(AppConfig.DEMO_MODE ? "Mode Demo" : "VPS Live", true);
        if (stage != null) {
            titleBar.bindStage(stage);
        } else {
            view.sceneProperty().addListener((obs, oldScene, newScene) -> {
                if (newScene != null) {
                    newScene.windowProperty().addListener((wObs, oldW, newW) -> {
                        if (newW instanceof Stage s) titleBar.bindStage(s);
                    });
                    if (newScene.getWindow() instanceof Stage s) titleBar.bindStage(s);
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

        VBox formBox = new VBox(15);
        formBox.setAlignment(Pos.CENTER_LEFT);
        formBox.setMaxWidth(368);
        formBox.setPrefWidth(368);
        formBox.setMinWidth(280);

        VBox headingBlock = new VBox(5);
        Label titleLabel = new Label("Selamat datang");
        titleLabel.getStyleClass().add("auth-heading");
        Label subtitleLabel = new Label("Masuk ke ruang kerja Bank Sampah Digital Resik.");
        subtitleLabel.setWrapText(true);
        subtitleLabel.getStyleClass().add("auth-subhead");
        headingBlock.getChildren().addAll(titleLabel, subtitleLabel);

        // Optional demo role picker
        VBox roleBlock = new VBox(6);
        Label roleLabel = new Label("Role Demo");
        roleLabel.getStyleClass().add("auth-field-label");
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
        emailLabel.getStyleClass().add("auth-field-label");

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
        emailWrap.getChildren().addAll(Icon.MAIL.node(15, Color.web("#71717A")), emailField);
        bindFocusStyle(emailField, emailWrap);
        emailBlock.getChildren().addAll(emailLabel, emailWrap);

        // Password input with leading lock icon + show/hide eye toggle
        VBox passBlock = new VBox(6);
        Label passLabel = new Label("Password");
        passLabel.getStyleClass().add("auth-field-label");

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

        passWrap.getChildren().addAll(Icon.LOCK.node(15, Color.web("#71717A")), passInputStack, eyeBtn);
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

        // High-contrast theme-adaptive pill CTA ("Masuk →")
        loginBtn = new Button();
        loginBtn.getStyleClass().add("auth-cta-pill");
        loginBtn.setMaxWidth(Double.MAX_VALUE);
        loginBtn.setMinHeight(44);
        loginBtn.setPrefHeight(44);

        loginBtnLabel = new Label("Masuk");
        loginBtnLabel.getStyleClass().add("auth-cta-text");
        Node arrow = Icon.ARROW_RIGHT.node(15, null, 2.1);
        arrow.getStyleClass().add("auth-cta-arrow");
        HBox ctaInner = new HBox(8, loginBtnLabel, arrow);
        ctaInner.setAlignment(Pos.CENTER);
        loginBtn.setGraphic(ctaInner);

        Runnable submit = () -> handleLogin(emailField.getText(), passwordField.getText());
        loginBtn.setOnAction(e -> submit.run());
        emailField.setOnAction(e -> (passwordVisible ? visiblePassField : passwordField).requestFocus());
        passwordField.setOnAction(e -> submit.run());
        visiblePassField.setOnAction(e -> submit.run());

        Label serverHint = new Label("Endpoint · " + AppConfig.API_BASE_URL);
        serverHint.getStyleClass().add("auth-server-hint");
        serverHint.setPadding(new Insets(4, 0, 0, 0));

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

        // ===== Right: Sculptural Dark Painted Squircle Hero Panel =====
        StackPane heroPane = new StackPane();
        heroPane.getStyleClass().add("auth-hero-panel");
        HBox.setHgrow(heroPane, Priority.ALWAYS);

        // Clip decorative layered cards cleanly inside the floating rounded hero monolith
        Rectangle heroClip = new Rectangle();
        heroClip.widthProperty().bind(heroPane.widthProperty());
        heroClip.heightProperty().bind(heroPane.heightProperty());
        heroClip.setArcWidth(56);
        heroClip.setArcHeight(56);
        heroPane.setClip(heroClip);
        HBox.setMargin(heroPane, new Insets(14, 14, 14, 0));

        Pane artworkLayer = buildHeroArtwork(heroPane);

        VBox heroContent = new VBox(18);
        heroContent.setAlignment(Pos.CENTER_LEFT);
        heroContent.setPadding(new Insets(38, 44, 38, 48));

        HBox heroBrand = new HBox(10);
        heroBrand.setAlignment(Pos.CENTER_LEFT);
        StackPane heroLogoBox = new StackPane();
        heroLogoBox.setMinSize(32, 32);
        heroLogoBox.setPrefSize(32, 32);
        heroLogoBox.setMaxSize(32, 32);
        heroLogoBox.setStyle("-fx-background-color: rgba(28,28,31,0.92); -fx-background-radius: 10;"
                + " -fx-border-color: rgba(255,255,255,0.10); -fx-border-width: 1; -fx-border-radius: 10;");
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
        statusChip.setPadding(new Insets(5, 13, 5, 11));
        statusChip.setMaxWidth(Region.USE_PREF_SIZE);
        statusChip.setStyle("-fx-background-color: rgba(23,201,100,0.12); -fx-background-radius: 999;"
                + " -fx-border-color: rgba(23,201,100,0.28); -fx-border-radius: 999; -fx-border-width: 1;");
        Circle pulse = new Circle(3.3, Color.web(Theme.SUCCESS));
        Label statusLbl = new Label("PostgreSQL 16 · WebSocket Live");
        statusLbl.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #17C964;");
        statusChip.getChildren().addAll(pulse, statusLbl);

        Label heroTitle = new Label("Cara cerdas\nkelola Bank\nSampah Digital.");
        heroTitle.setWrapText(true);
        heroTitle.setStyle("-fx-font-size: 36px; -fx-font-weight: 700; -fx-text-fill: #FFFFFF;");

        Label heroSub = new Label("Pantau penjemputan, penimbangan terverifikasi, buku besar dompet, dan ekspor laporan CSV/PDF dari satu panel.");
        heroSub.setWrapText(true);
        heroSub.setMaxWidth(380);
        heroSub.setStyle("-fx-font-size: 13px; -fx-text-fill: #9898A0;");

        Region bottomSpacer = new Region();
        VBox.setVgrow(bottomSpacer, Priority.ALWAYS);

        Label heroFoot = new Label("Resik Desktop Admin · v3.8.4 · Bank Sampah Digital");
        heroFoot.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #71717A;");

        heroContent.getChildren().addAll(heroBrand, topSpacer, statusChip, heroTitle, heroSub, bottomSpacer, heroFoot);
        heroPane.getChildren().addAll(artworkLayer, heroContent);

        splitRoot.getChildren().addAll(leftPane, heroPane);
        bodyStack.getChildren().add(splitRoot);

        view.getChildren().addAll(titleBar, bodyStack);

        view.widthProperty().addListener((obs, oldW, newW) -> {
            double w = newW.doubleValue();
            boolean showHero = w >= 840;
            heroPane.setVisible(showHero);
            heroPane.setManaged(showHero);
            if (showHero) {
                double heroW = Math.max(380, Math.min(560, w * 0.49));
                heroPane.setPrefWidth(heroW);
                heroPane.setMaxWidth(heroW);
                heroPane.setMinWidth(360);
            }
            titleBar.setCompact(w < 740);
        });
    }

    /** Creates layered metallic card silhouettes behind the hero text for depth. */
    private static Pane buildHeroArtwork(StackPane host) {
        Pane pane = new Pane();
        pane.setMouseTransparent(true);

        Circle emeraldGlow = new Circle(220);
        emeraldGlow.setFill(new RadialGradient(0, 0, 0.5, 0.5, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(23, 201, 100, 0.14)),
                new Stop(0.6, Color.rgb(0, 111, 238, 0.05)),
                new Stop(1, Color.TRANSPARENT)));

        Rectangle cardBack = glassSlab(210, 310, 0.05, 0.10, -10);
        Rectangle cardMid = glassSlab(215, 320, 0.08, 0.15, -5);
        Rectangle cardFront = glassSlab(220, 330, 0.11, 0.22, -1);

        pane.getChildren().addAll(emeraldGlow, cardBack, cardMid, cardFront);

        Runnable position = () -> {
            double w = host.getWidth();
            double h = host.getHeight();
            if (w <= 0 || h <= 0) return;
            emeraldGlow.setCenterX(w * 0.78);
            emeraldGlow.setCenterY(h * 0.30);

            double cx = w * 0.52;
            double cy = h * 0.18;
            cardBack.setLayoutX(cx + 46);
            cardBack.setLayoutY(cy - 18);
            cardMid.setLayoutX(cx + 12);
            cardMid.setLayoutY(cy + 14);
            cardFront.setLayoutX(cx - 26);
            cardFront.setLayoutY(cy + 46);
        };
        host.widthProperty().addListener((o, a, b) -> position.run());
        host.heightProperty().addListener((o, a, b) -> position.run());
        return pane;
    }

    private static Rectangle glassSlab(double w, double h, double fillAlpha, double strokeAlpha, double rotateDeg) {
        Rectangle r = new Rectangle(w, h);
        r.setArcWidth(32);
        r.setArcHeight(32);
        r.setRotate(rotateDeg);
        r.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(38, 42, 48, fillAlpha + 0.35)),
                new Stop(0.55, Color.rgb(16, 17, 20, 0.72)),
                new Stop(1, Color.rgb(10, 11, 13, 0.90))));
        r.setStroke(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 255, 255, strokeAlpha)),
                new Stop(0.5, Color.rgb(255, 255, 255, 0.03)),
                new Stop(1, Color.rgb(255, 255, 255, strokeAlpha * 0.6))));
        r.setStrokeWidth(1.2);
        return r;
    }

    private static void bindFocusStyle(TextField field, HBox wrapper) {
        field.focusedProperty().addListener((obs, oldF, focused) -> {
            wrapper.getStyleClass().remove("auth-input-wrap-focused");
            if (focused) wrapper.getStyleClass().add("auth-input-wrap-focused");
        });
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

        Scene scene = new Scene(dashboard.getView(), w, h,
                Color.web(Theme.isDarkMode() ? Theme.CANVAS_TOP : Theme.CANVAS_LIGHT));
        Theme.darkModeProperty().addListener((obs, o, dark) ->
                scene.setFill(Color.web(dark ? Theme.CANVAS_TOP : Theme.CANVAS_LIGHT)));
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
