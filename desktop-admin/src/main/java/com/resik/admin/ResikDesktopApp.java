package com.resik.admin;

import com.resik.admin.ui.Jendela;
import com.resik.admin.ui.LoginView;
import javafx.application.Application;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class ResikDesktopApp extends Application {

    @Override
    public void start(Stage stage) {
        stage.initStyle(StageStyle.UNDECORATED);
        var logo = getClass().getResourceAsStream("/resik-logo.png");
        if (logo != null) stage.getIcons().add(new Image(logo));
        stage.setResizable(true);
        Jendela.tampilkan(stage, new LoginView(stage).getView(), "Resik", false);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
