package com.resik.admin;

import com.resik.admin.ui.LoginView;
import com.resik.admin.ui.design.Theme;
import com.resik.admin.ui.design.WindowChrome;
import javafx.application.Application;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class ResikDesktopApp extends Application {

    @Override
    public void start(Stage stage) {
        stage.initStyle(StageStyle.UNDECORATED);

        var logoStream = getClass().getResourceAsStream("/resik-logo.png");
        if (logoStream != null) {
            stage.getIcons().add(new Image(logoStream));
        }

        LoginView loginView = new LoginView(stage);
        Rectangle2D vb = Screen.getPrimary().getVisualBounds();
        double initW = Math.min(1120, Math.max(820, vb.getWidth() - 100));
        double initH = Math.min(700, Math.max(580, vb.getHeight() - 100));

        Scene scene = new Scene(loginView.getView(), initW, initH,
                Color.web(Theme.isDarkMode() ? Theme.CANVAS_TOP : Theme.CANVAS_LIGHT));
        Theme.darkModeProperty().addListener((obs, o, dark) ->
                scene.setFill(Color.web(dark ? Theme.CANVAS_TOP : Theme.CANVAS_LIGHT)));
        var css = getClass().getResource("/style.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }

        WindowChrome chrome = WindowChrome.of(stage);
        chrome.setMinSize(680, 520);
        chrome.attachScene(scene, loginView.getView());

        stage.setTitle("Resik — Bank Sampah Digital");
        stage.setScene(scene);
        stage.setResizable(true);
        chrome.centerWithSize(initW, initH);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
