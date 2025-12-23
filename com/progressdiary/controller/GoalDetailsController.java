package com.progressdiary.controller;

import com.progressdiary.model.Goal;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class GoalDetailsController implements Initializable {

    @FXML private Label titleLabel;
    @FXML private Label descriptionLabel;
    @FXML private Label startDateLabel;
    @FXML private Label endDateLabel;
    @FXML private Label progressLabel;
    @FXML private Label statusLabel;
    @FXML private ProgressBar progressBar;

    @FXML private Button closeButton;

    private Goal goal;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        closeButton.setOnAction(event -> closeWindow());
    }

    public void setGoal(Goal goal) {
        this.goal = goal;
        updateGoalDetails();
    }

    private void updateGoalDetails() {
        if (goal != null) {
            titleLabel.setText(goal.getTitle());
            descriptionLabel.setText(goal.getDescription() != null ? goal.getDescription() : "Нет описания");

            if (goal.getStartDate() != null) {
                startDateLabel.setText(goal.getStartDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
            } else {
                startDateLabel.setText("Не указана");
            }

            if (goal.getEndDate() != null) {
                endDateLabel.setText(goal.getEndDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
            } else {
                endDateLabel.setText("Не указана");
            }

            progressLabel.setText(goal.getProgress() + "%");
            progressBar.setProgress(goal.getProgress() / 100.0);

            if (goal.getProgress() >= 66) {
                progressBar.setStyle("-fx-accent: #4CAF50;");
            } else if (goal.getProgress() >= 33) {
                progressBar.setStyle("-fx-accent: #FF9800;");
            } else {
                progressBar.setStyle("-fx-accent: #F44336;");
            }

            statusLabel.setText(goal.getStatus().getDisplayName());
        }
    }

    private void closeWindow() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();
    }
}