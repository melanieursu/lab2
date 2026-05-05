package ru.itmo.TolstovaUrsu.ui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class LabApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        MainWindow window = new MainWindow();
        Scene scene = window.buildScene();
        primaryStage.setTitle("Отчёты по анализам — ЛР2");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(850);
        primaryStage.setMinHeight(500);
        primaryStage.show();
    }

    public static void startUI(String[] args) {
        Application.launch(LabApp.class, args);
    }
}
