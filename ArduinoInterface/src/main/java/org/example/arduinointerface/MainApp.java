package org.example.arduinointerface;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.kordamp.bootstrapfx.BootstrapFX;

import java.io.IOException;

public class MainApp extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(MainApp.class.getResource("app-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1480, 960);

        // Подключение BootstrapFX
        scene.getStylesheets().add(BootstrapFX.bootstrapFXStylesheet());
        scene.getStylesheets().add(MainApp.class.getResource("style.css").toExternalForm());
        scene.getStylesheets().add(UiFontSizes.stylesheet());

        stage.setTitle("Arduino Interface");
        stage.setScene(scene);
        stage.show();
    }
}
