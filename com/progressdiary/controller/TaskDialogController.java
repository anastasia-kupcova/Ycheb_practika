package com.progressdiary.controller;

import com.progressdiary.dao.TaskDAO;
import com.progressdiary.model.Task;
import com.progressdiary.model.Category;
import com.progressdiary.model.User;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class TaskDialogController implements Initializable {

    @FXML private TextField titleField;
    @FXML private TextArea descriptionArea;
    @FXML private ComboBox<Category> categoryComboBox;
    @FXML private ComboBox<String> priorityComboBox;
    @FXML private DatePicker dueDatePicker;
    @FXML private ComboBox<String> repeatComboBox;

    @FXML private Button saveButton;
    @FXML private Button cancelButton;

    private Task task;
    private ObservableList<Category> categories;
    private MainController mainController;
    private TaskDAO taskDAO;
    private User currentUser;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        taskDAO = new TaskDAO();
        setupComboBoxes();
        setupEventHandlers();
    }

    private void setupComboBoxes() {
        priorityComboBox.setItems(FXCollections.observableArrayList(
                "Низкий", "Средний", "Высокий"
        ));

        repeatComboBox.setItems(FXCollections.observableArrayList(
                "Одноразово", "Ежедневно", "По дням недели", "Ежемесячно"
        ));

        dueDatePicker.setValue(LocalDate.now());
    }

    private void setupEventHandlers() {
        saveButton.setOnAction(event -> handleSave());
        cancelButton.setOnAction(event -> handleCancel());
    }

    public void setTask(Task task) {
        this.task = task;
        if (task != null) {
            titleField.setText(task.getTitle());
            descriptionArea.setText(task.getDescription());

            if (task.getCategory() != null) {
                categoryComboBox.setValue(task.getCategory());
            }

            if (task.getPriority() != null) {
                priorityComboBox.setValue(getPriorityDisplayName(task.getPriority()));
            }

            if (task.getDueDate() != null) {
                dueDatePicker.setValue(task.getDueDate());
            }

            if (task.getRepeatType() != null) {
                repeatComboBox.setValue(getRepeatTypeDisplayName(task.getRepeatType()));
            }
        }
    }

    public void setCategories(ObservableList<Category> categories) {
        this.categories = categories;
        categoryComboBox.setItems(categories);
    }

    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    private void handleSave() {
        try {
            if (titleField.getText().trim().isEmpty()) {
                showError("Ошибка", "Название задачи обязательно!");
                titleField.requestFocus();
                return;
            }

            boolean isNewTask = (task == null);

            if (isNewTask) {
                task = new Task();
            }

            task.setTitle(titleField.getText().trim());
            task.setDescription(descriptionArea.getText().trim());
            task.setCategory(categoryComboBox.getValue());

            String priorityStr = priorityComboBox.getValue();
            if (priorityStr != null) {
                task.setPriority(getPriorityFromDisplayName(priorityStr));
            } else {
                task.setPriority(Task.Priority.MEDIUM);
            }

            if (dueDatePicker.getValue() != null) {
                task.setDueDate(dueDatePicker.getValue());
            } else {
                task.setDueDate(LocalDate.now());
            }

            String repeatStr = repeatComboBox.getValue();
            if (repeatStr != null) {
                task.setRepeatType(getRepeatTypeFromDisplayName(repeatStr));
            } else {
                task.setRepeatType(Task.RepeatType.ONCE);
            }

            task.setStatus(Task.TaskStatus.PENDING);

            if (isNewTask) {
                if (currentUser != null) {
                    taskDAO.createTask(task, currentUser.getId());
                    System.out.println("Создана задача: " + task.getTitle() + " для пользователя ID: " + currentUser.getId());
                }
            } else {
                taskDAO.updateTask(task);
            }

            if (mainController != null) {
                mainController.refreshTaskList();
            }

            closeWindow();

        } catch (Exception e) {
            System.err.println("Ошибка при сохранении задачи:");
            e.printStackTrace();
            showError("Ошибка", "Не удалось сохранить задачу: " + e.getMessage());
        }
    }

    private void handleCancel() {
        closeWindow();
    }

    private void closeWindow() {
        Stage stage = (Stage) saveButton.getScene().getWindow();
        stage.close();
    }

    private String getPriorityDisplayName(Task.Priority priority) {
        if (priority == null) return "";
        switch (priority) {
            case LOW: return "Низкий";
            case MEDIUM: return "Средний";
            case HIGH: return "Высокий";
            default: return "";
        }
    }

    private Task.Priority getPriorityFromDisplayName(String displayName) {
        if (displayName == null) return null;
        switch (displayName) {
            case "Низкий": return Task.Priority.LOW;
            case "Средний": return Task.Priority.MEDIUM;
            case "Высокий": return Task.Priority.HIGH;
            default: return null;
        }
    }

    private String getRepeatTypeDisplayName(Task.RepeatType repeatType) {
        if (repeatType == null) return "";
        switch (repeatType) {
            case ONCE: return "Одноразово";
            case DAILY: return "Ежедневно";
            case WEEKLY: return "По дням недели";
            case MONTHLY: return "Ежемесячно";
            default: return "";
        }
    }

    private Task.RepeatType getRepeatTypeFromDisplayName(String displayName) {
        if (displayName == null) return null;
        switch (displayName) {
            case "Одноразово": return Task.RepeatType.ONCE;
            case "Ежедневно": return Task.RepeatType.DAILY;
            case "По дням недели": return Task.RepeatType.WEEKLY;
            case "Ежемесячно": return Task.RepeatType.MONTHLY;
            default: return null;
        }
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}