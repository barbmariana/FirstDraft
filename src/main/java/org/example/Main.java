package org.example;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/org/example/welcome.fxml"));
        Scene scene = new Scene(loader.load(), 680, 460);
        scene.getStylesheets().add(
                getClass().getResource("/org/example/styles/app.css").toExternalForm());
        primaryStage.setTitle("FirstDraft");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.show();
    }
}
