package com.progressdiary.controller;

import com.progressdiary.model.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class TaskDetailsController implements Initializable {

    @FXML private Label titleLabel;
    @FXML private Label descriptionLabel;
    @FXML private Label categoryLabel;
    @FXML private Label priorityLabel;
    @FXML private Label dueDateLabel;
    @FXML private Label repeatLabel;
    @FXML private Label statusLabel;
    @FXML private Label createdDateLabel;
    @FXML private Label completedDateLabel;

    @FXML private Button closeButton;

    private Task task;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        closeButton.setOnAction(event -> closeWindow());
    }

    public void setTask(Task task) {
        this.task = task;
        updateTaskDetails();
    }

    private void updateTaskDetails() {
        if (task != null) {
            titleLabel.setText(task.getTitle());
            descriptionLabel.setText(task.getDescription() != null ? task.getDescription() : "Нет описания");

            categoryLabel.setText(task.getCategory() != null ? task.getCategory().getName() : "Не указана");

            priorityLabel.setText(getPriorityDisplayName(task.getPriority()));

            dueDateLabel.setText(task.getDueDate() != null ?
                    task.getDueDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "Не указана");

            repeatLabel.setText(getRepeatTypeDisplayName(task.getRepeatType()));
            statusLabel.setText(getTaskStatusDisplayName(task.getStatus()));

            createdDateLabel.setText(task.getCreatedDate() != null ?
                    task.getCreatedDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "");

            if (task.getCompletedDate() != null) {
                completedDateLabel.setText(task.getCompletedDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
            } else {
                completedDateLabel.setText("Не выполнена");
            }
        }
    }

    private String getPriorityDisplayName(Task.Priority priority) {
        if (priority == null) return "Не указан";
        switch (priority) {
            case LOW: return "Низкий";
            case MEDIUM: return "Средний";
            case HIGH: return "Высокий";
            default: return "Не указан";
        }
    }

    private String getRepeatTypeDisplayName(Task.RepeatType repeatType) {
        if (repeatType == null) return "Не указана";
        switch (repeatType) {
            case ONCE: return "Одноразово";
            case DAILY: return "Ежедневно";
            case WEEKLY: return "По дням недели";
            case MONTHLY: return "Ежемесячно";
            default: return "Не указана";
        }
    }

    private String getTaskStatusDisplayName(Task.TaskStatus status) {
        if (status == null) return "";
        switch (status) {
            case PENDING: return "Не выполнена";
            case COMPLETED: return "Выполнена";
            default: return "";
        }
    }

    private void closeWindow() {
        Stage stage = (Stage) closeButton.getScene().getWindow();
        stage.close();
    }
}