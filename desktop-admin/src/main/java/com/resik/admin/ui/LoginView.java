package com.resik.admin.ui;

import com.resik.admin.config.AppConfig;
import com.resik.admin.service.ApiService;
import com.resik.admin.ui.design.GlassCanvas;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.Ui;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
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
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;

import java.util.Map;

/** Split-Auth Obsidian Atomic login screen matching Lua Aegis Design System. */
public class LoginView {

    private final StackPane view;
    private final Label errorLabel;
    private final ComboBox<String> roleCombo;
    private final Button loginBtn;

    public LoginView() {
        view = new StackPane();
        view.getChildren().add(new GlassCanvas());

        HBox splitRoot = new HBox(0);
        splitRoot.setAlignment(Pos.CENTER);

        // Left: Centered Obsidian Form Panel (max 420px)
        StackPane leftPane = new StackPane();
        leftPane.setPadding(new Insets(36));
        HBox.setHgrow(leftPane, Priority.ALWAYS);

        VBox card = new VBox(12);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(36, 34, 36, 34));
        card.setMaxWidth(400);
        card.setMinWidth(350);
        card.getStyleClass().add("glass-card-strong");

        HBox brandRow = new HBox(12);
        brandRow.setAlignment(Pos.CENTER_LEFT);
        StackPane logoPane = new StackPane();
        logoPane.setMinSize(46, 46);
        logoPane.setPrefSize(46, 46);
        logoPane.setMaxSize(46, 46);
        logoPane.setStyle("-fx-background-color: #1C1C1F; -fx-background-radius: 14;"
                + " -fx-border-color: rgba(255,255,255,0.08); -fx-border-width: 1; -fx-border-radius: 14;");
        var logoStream = getClass().getResourceAsStream("/resik-logo.png");
        if (logoStream != null) {
            ImageView logoView = new ImageView(new Image(logoStream));
            logoView.setFitWidth(26);
            logoView.setFitHeight(26);
            logoView.setPreserveRatio(true);
            logoPane.getChildren().add(logoView);
        } else {
            Label fallback = new Label("R");
            fallback.setFont(Theme.fontBold(22));
            fallback.setTextFill(Color.web(Theme.SUCCESS));
            logoPane.getChildren().add(fallback);
        }

        VBox brandText = new VBox(2);
        Label titleLabel = new Label("Masuk ke Resik");
        titleLabel.setStyle("-fx-font-size: 21px; -fx-font-weight: 700; -fx-text-fill: #FFFFFF;");
        Label subtitleLabel = new Label("Bank Sampah Digital · Obsidian Console");
        subtitleLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #8D8D8D;");
        brandText.getChildren().addAll(titleLabel, subtitleLabel);
        brandRow.getChildren().addAll(logoPane, brandText);

        Label roleLabel = new Label("ROLE DEMO");
        roleLabel.setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #6B6B70;");
        roleLabel.setPadding(new Insets(10, 0, 2, 0));

        roleCombo = new ComboBox<>(FXCollections.observableArrayList("ADMIN", "BANK_SAMPAH"));
        roleCombo.setValue("ADMIN");
        roleCombo.setMaxWidth(Double.MAX_VALUE);
        roleCombo.getStyleClass().add("glass-combo");

        roleLabel.setVisible(AppConfig.DEMO_MODE);
        roleLabel.setManaged(AppConfig.DEMO_MODE);
        roleCombo.setVisible(AppConfig.DEMO_MODE);
        roleCombo.setManaged(AppConfig.DEMO_MODE);

        Label emailLabel = new Label("Email");
        emailLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #A1A1AA;");
        emailLabel.setPadding(new Insets(8, 0, 0, 0));

        TextField emailField = Ui.textField("admin2@resik.id");
        emailField.setMaxWidth(Double.MAX_VALUE);

        Label passLabel = new Label("Password");
        passLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #A1A1AA;");
        passLabel.setPadding(new Insets(6, 0, 0, 0));

        PasswordField passwordField = Ui.passwordField("Masukkan password");
        passwordField.setMaxWidth(Double.MAX_VALUE);

        errorLabel = new Label();
        errorLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: " + Theme.DANGER + ";");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        loginBtn = Ui.button("Masuk", "btn-primary");
        loginBtn.setMaxWidth(Double.MAX_VALUE);
        loginBtn.setStyle(loginBtn.getStyle() + " -fx-padding: 12 0; -fx-font-size: 14px;");
        loginBtn.setOnAction(e -> handleLogin(emailField.getText(), passwordField.getText()));
        emailField.setOnAction(e -> passwordField.requestFocus());
        passwordField.setOnAction(e -> handleLogin(emailField.getText(), passwordField.getText()));

        card.getChildren().addAll(
                brandRow,
                roleLabel,
                roleCombo,
                emailLabel, emailField,
                passLabel, passwordField,
                errorLabel,
                loginBtn
        );
        leftPane.getChildren().add(card);

        // Right: Dark Painted Squircle Hero Panel (rounded-l 44px)
        VBox heroPane = new VBox(18);
        heroPane.setAlignment(Pos.CENTER_LEFT);
        heroPane.setPadding(new Insets(48, 48, 48, 52));
        heroPane.setPrefWidth(460);
        heroPane.setMinWidth(380);
        heroPane.setStyle("-fx-background-color: linear-gradient(to bottom right, #141416, #0E1612);"
                + " -fx-background-radius: 44 0 0 44;"
                + " -fx-border-color: rgba(255,255,255,0.06);"
                + " -fx-border-width: 1 0 1 1;"
                + " -fx-border-radius: 44 0 0 44;");

        HBox statusChip = new HBox(8);
        statusChip.setAlignment(Pos.CENTER_LEFT);
        statusChip.setPadding(new Insets(6, 14, 6, 14));
        statusChip.setMaxWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        statusChip.setStyle("-fx-background-color: rgba(23,201,100,0.12); -fx-background-radius: 999;"
                + " -fx-border-color: rgba(23,201,100,0.28); -fx-border-radius: 999; -fx-border-width: 1;");
        Circle pulse = new Circle(3.5, Color.web(Theme.SUCCESS));
        Label statusLbl = new Label("PostgreSQL 16 · WebSocket Live");
        statusLbl.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #17C964;");
        statusChip.getChildren().addAll(pulse, statusLbl);

        Label heroTitle = new Label("Kendali Operasional\nBank Sampah Digital.");
        heroTitle.setStyle("-fx-font-size: 32px; -fx-font-weight: 700; -fx-text-fill: #FFFFFF;");

        Label heroSub = new Label("Kelola penjemputan, penimbangan atomik, buku besar dompet, void transaksi, dan ekspor laporan harian dalam satu konsol terpadu.");
        heroSub.setWrapText(true);
        heroSub.setStyle("-fx-font-size: 13px; -fx-text-fill: #8D8D8D;");

        HBox miniMetrics = new HBox(12);
        miniMetrics.getChildren().addAll(
                heroMetric("Atomik", "Ledger Dompet & Void"),
                heroMetric("Real-Time", "Chat & Status GPS")
        );

        heroPane.getChildren().addAll(statusChip, heroTitle, heroSub, miniMetrics);

        splitRoot.getChildren().addAll(leftPane, heroPane);
        view.getChildren().add(splitRoot);
        view.setStyle("-fx-background-color: #0C0C0E;");
    }

    private VBox heroMetric(String title, String caption) {
        VBox box = new VBox(3);
        box.setPadding(new Insets(12, 16, 12, 16));
        box.setStyle("-fx-background-color: #1C1C1F; -fx-background-radius: 16;"
                + " -fx-border-color: rgba(255,255,255,0.06); -fx-border-width: 1; -fx-border-radius: 16;");
        Label t = new Label(title);
        t.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #FFFFFF;");
        Label c = new Label(caption);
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
        loginBtn.setText(loading ? "Memproses..." : "Masuk");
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
        DashboardView dashboard = new DashboardView();
        Scene scene = new Scene(dashboard.getView(), 1280, 780);
        var css = getClass().getResource("/style.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        stage.setScene(scene);
        stage.setTitle("Resik Admin — " + (AppConfig.userName != null ? AppConfig.userName : "Dashboard"));
        stage.setResizable(true);
        stage.centerOnScreen();
        stage.setMaximized(true);
    }

    public StackPane getView() {
        return view;
    }
}
