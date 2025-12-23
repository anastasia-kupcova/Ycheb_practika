package com.progressdiary;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.net.URL;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            System.out.println("Запуск JavaFX приложения...");
            System.out.println("Запуск приложения Дневник прогресса...");

            // Загружаем экран авторизации
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/progressdiary/view/LoginView.fxml"));
            Parent root = loader.load();

            // Настройка окна
            primaryStage.setTitle("Дневник прогресса - Авторизация");
            primaryStage.setScene(new Scene(root, 800, 600));
            primaryStage.setMinWidth(600);
            primaryStage.setMinHeight(500);
            primaryStage.show();

        } catch (Exception e) {
            System.err.println("Ошибка при запуске приложения:");
            e.printStackTrace();

            // Показываем сообщение об ошибке
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Ошибка запуска");
            alert.setHeaderText("Не удалось запустить приложение");
            alert.setContentText("Ошибка: " + e.getMessage());
            alert.showAndWait();
        }
    }

    public static void main(String[] args) {
        // Проверка наличия драйвера MySQL
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            System.out.println("✓ MySQL драйвер найден");
        } catch (ClassNotFoundException e) {
            System.err.println("✗ MySQL драйвер не найден!");
            System.err.println("Добавьте mysql-connector-java в зависимости проекта");
            System.exit(1);
        }

        launch(args);
    }
}