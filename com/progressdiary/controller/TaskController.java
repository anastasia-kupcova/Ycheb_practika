package com.progressdiary.controller;

import com.progressdiary.dao.TaskDAO;
import com.progressdiary.model.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class TaskController implements Initializable {

    @FXML private TableView<Task> taskTable;
    @FXML private TableColumn<Task, String> titleColumn;
    @FXML private TableColumn<Task, String> categoryColumn;
    @FXML private TableColumn<Task, String> priorityColumn;
    @FXML private TableColumn<Task, String> dueDateColumn;
    @FXML private TableColumn<Task, String> statusColumn;

    @FXML private TextField searchField;
    @FXML private DatePicker dateFilterPicker;
    @FXML private ComboBox<String> statusFilterComboBox;
    @FXML private ComboBox<String> priorityFilterComboBox;

    @FXML private TextField taskTitleField;
    @FXML private TextArea taskDescriptionArea;
    @FXML private ComboBox<String> categoryComboBox;
    @FXML private ComboBox<Task.Priority> priorityComboBox;
    @FXML private DatePicker dueDatePicker;
    @FXML private ComboBox<Task.RepeatType> repeatComboBox;

    @FXML private Label taskCountLabel;
    @FXML private ProgressBar completionProgressBar;
    @FXML private Label completionPercentageLabel;

    private TaskDAO taskDAO;
    private int currentUserId = -1;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        try {
            taskDAO = new TaskDAO();
            setupTableColumns();
            setupFilters();
            loadTasks();
            setupEventHandlers();
            updateStatistics();
        } catch (Exception e) {
            showError("Ошибка инициализации", "Не удалось инициализировать контроллер: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void setCurrentUserId(int userId) {
        this.currentUserId = userId;
    }

    private void setupTableColumns() {
        titleColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getTitle()));

        categoryColumn.setCellValueFactory(cellData -> {
            Task task = cellData.getValue();
            return new javafx.beans.property.SimpleStringProperty(
                    task.getCategory() != null ? task.getCategory().getName() : ""
            );
        });

        priorityColumn.setCellValueFactory(cellData -> {
            Task.Priority priority = cellData.getValue().getPriority();
            return new javafx.beans.property.SimpleStringProperty(
                    priority != null ? priority.getDisplayName() : ""
            );
        });

        dueDateColumn.setCellValueFactory(cellData -> {
            LocalDate dueDate = cellData.getValue().getDueDate();
            return new javafx.beans.property.SimpleStringProperty(
                    dueDate != null ? dueDate.toString() : ""
            );
        });

        statusColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getStatus().getDisplayName()));

        taskTable.setRowFactory(tv -> new TableRow<Task>() {
            @Override
            protected void updateItem(Task task, boolean empty) {
                super.updateItem(task, empty);
                if (task == null || empty) {
                    setStyle("");
                } else {
                    if (task.isCompleted()) {
                        setStyle("-fx-background-color: #d4edda;");
                    } else if (task.isOverdue()) {
                        setStyle("-fx-background-color: #f8d7da;");
                    } else {
                        setStyle("-fx-background-color: white;");
                    }
                }
            }
        });
    }

    private void setupFilters() {
        statusFilterComboBox.getItems().addAll("Все", "Выполненные", "Невыполненные");
        statusFilterComboBox.setValue("Все");

        priorityFilterComboBox.getItems().addAll("Все", "Низкий", "Средний", "Высокий");
        priorityFilterComboBox.setValue("Все");

        priorityComboBox.getItems().addAll(Task.Priority.values());
        repeatComboBox.getItems().addAll(Task.RepeatType.values());

        categoryComboBox.getItems().addAll(
                "Работа", "Здоровье", "Семья", "Обучение", "Финансы", "Хобби", "Другое"
        );
    }

    private void loadTasks() {
        try {
            taskTable.getItems().clear();
            if (currentUserId != -1) {
                taskTable.getItems().addAll(taskDAO.getAllTasks(currentUserId));
            }
        } catch (SQLException e) {
            showError("Ошибка загрузки задач", e.getMessage());
        }
    }

    private void setupEventHandlers() {
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filterTasks();
        });

        statusFilterComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            filterTasks();
        });

        priorityFilterComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            filterTasks();
        });

        dateFilterPicker.valueProperty().addListener((observable, oldValue, newValue) -> {
            filterTasks();
        });

        taskTable.setRowFactory(tv -> {
            TableRow<Task> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && (!row.isEmpty())) {
                    Task task = row.getItem();
                    editTask(task);
                }
            });
            return row;
        });
    }

    private void filterTasks() {
        String searchText = searchField.getText().toLowerCase();
        LocalDate filterDate = dateFilterPicker.getValue();
        String statusFilter = statusFilterComboBox.getValue();
        String priorityFilter = priorityFilterComboBox.getValue();

        taskTable.getItems().clear();

        try {
            if (currentUserId != -1) {
                taskTable.getItems().addAll(taskDAO.getAllTasks(currentUserId));

                if (!searchText.isEmpty()) {
                    taskTable.getItems().removeIf(task ->
                            !task.getTitle().toLowerCase().contains(searchText) &&
                                    (task.getDescription() == null ||
                                            !task.getDescription().toLowerCase().contains(searchText)));
                }

                if (filterDate != null) {
                    taskTable.getItems().removeIf(task ->
                            !task.getDueDate().equals(filterDate));
                }

                if (!statusFilter.equals("Все")) {
                    if (statusFilter.equals("Выполненные")) {
                        taskTable.getItems().removeIf(task -> !task.isCompleted());
                    } else if (statusFilter.equals("Невыполненные")) {
                        taskTable.getItems().removeIf(task -> task.isCompleted());
                    }
                }

                if (!priorityFilter.equals("Все")) {
                    Task.Priority filterPriority = null;
                    switch (priorityFilter) {
                        case "Низкий": filterPriority = Task.Priority.LOW; break;
                        case "Средний": filterPriority = Task.Priority.MEDIUM; break;
                        case "Высокий": filterPriority = Task.Priority.HIGH; break;
                    }
                    Task.Priority finalFilterPriority = filterPriority;
                    taskTable.getItems().removeIf(task ->
                            task.getPriority() != finalFilterPriority);
                }
            }

        } catch (SQLException e) {
            showError("Ошибка фильтрации", e.getMessage());
        }
    }

    @FXML
    private void handleAddTask() {
        if (taskTitleField.getText().trim().isEmpty()) {
            showError("Ошибка", "Название задачи обязательно!");
            taskTitleField.requestFocus();
            return;
        }

        Task task = new Task(taskTitleField.getText().trim());
        task.setDescription(taskDescriptionArea.getText().trim());

        String categoryName = categoryComboBox.getValue();
        if (categoryName != null && !categoryName.isEmpty()) {
            // В реальном приложении здесь нужно получить или создать категорию
        }

        task.setPriority(priorityComboBox.getValue());

        if (dueDatePicker.getValue() != null) {
            task.setDueDate(dueDatePicker.getValue());
        }

        task.setRepeatType(repeatComboBox.getValue());

        try {
            if (currentUserId != -1) {
                taskDAO.createTask(task, currentUserId);
            }
            loadTasks();
            clearTaskForm();
            showInfo("Успех", "Задача успешно создана!");
        } catch (SQLException e) {
            showError("Ошибка базы данных", e.getMessage());
        }
    }

    @FXML
    private void handleEditTask() {
        Task selectedTask = taskTable.getSelectionModel().getSelectedItem();
        if (selectedTask != null) {
            openTaskEditDialog(selectedTask);
        } else {
            showWarning("Внимание", "Пожалуйста, выберите задачу для редактирования.");
        }
    }

    private void editTask(Task task) {
        openTaskEditDialog(task);
    }

    private void openTaskEditDialog(Task task) {
        Dialog<Task> dialog = new Dialog<>();
        dialog.setTitle("Редактирование задачи");
        dialog.setHeaderText("Измените данные задачи");

        ButtonType saveButtonType = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));

        TextField titleField = new TextField(task.getTitle());
        TextArea descriptionArea = new TextArea(task.getDescription());
        descriptionArea.setPrefRowCount(3);

        ComboBox<String> categoryBox = new ComboBox<>();
        categoryBox.getItems().addAll(
                "Работа", "Здоровье", "Семья", "Обучение", "Финансы", "Хобби", "Другое"
        );
        if (task.getCategory() != null) {
            categoryBox.setValue(task.getCategory().getName());
        }

        ComboBox<Task.Priority> priorityBox = new ComboBox<>();
        priorityBox.getItems().addAll(Task.Priority.values());
        priorityBox.setValue(task.getPriority());

        DatePicker datePicker = new DatePicker(task.getDueDate());

        ComboBox<Task.RepeatType> repeatBox = new ComboBox<>();
        repeatBox.getItems().addAll(Task.RepeatType.values());
        repeatBox.setValue(task.getRepeatType());

        ComboBox<Task.TaskStatus> statusBox = new ComboBox<>();
        statusBox.getItems().addAll(Task.TaskStatus.values());
        statusBox.setValue(task.getStatus());

        grid.add(new Label("Название:"), 0, 0);
        grid.add(titleField, 1, 0);
        grid.add(new Label("Описание:"), 0, 1);
        grid.add(descriptionArea, 1, 1);
        grid.add(new Label("Категория:"), 0, 2);
        grid.add(categoryBox, 1, 2);
        grid.add(new Label("Приоритет:"), 0, 3);
        grid.add(priorityBox, 1, 3);
        grid.add(new Label("Дата выполнения:"), 0, 4);
        grid.add(datePicker, 1, 4);
        grid.add(new Label("Повторяемость:"), 0, 5);
        grid.add(repeatBox, 1, 5);
        grid.add(new Label("Статус:"), 0, 6);
        grid.add(statusBox, 1, 6);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                task.setTitle(titleField.getText());
                task.setDescription(descriptionArea.getText());
                // Категория будет обработана позже
                task.setPriority(priorityBox.getValue());
                task.setDueDate(datePicker.getValue());
                task.setRepeatType(repeatBox.getValue());
                task.setStatus(statusBox.getValue());
                return task;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(updatedTask -> {
            try {
                taskDAO.updateTask(updatedTask);
                loadTasks();
                showInfo("Успех", "Задача успешно обновлена!");
            } catch (SQLException e) {
                showError("Ошибка базы данных", e.getMessage());
            }
        });
    }

    @FXML
    private void handleDeleteTask() {
        Task selectedTask = taskTable.getSelectionModel().getSelectedItem();
        if (selectedTask != null) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Подтверждение удаления");
            alert.setHeaderText("Удалить задачу: " + selectedTask.getTitle());
            alert.setContentText("Вы уверены? Это действие нельзя отменить.");

            if (alert.showAndWait().get() == ButtonType.OK) {
                try {
                    taskDAO.deleteTask(selectedTask.getId());
                    loadTasks();
                    showInfo("Успех", "Задача успешно удалена!");
                } catch (SQLException e) {
                    showError("Ошибка базы данных", e.getMessage());
                }
            }
        } else {
            showWarning("Внимание", "Пожалуйста, выберите задачу для удаления.");
        }
    }

    @FXML
    private void handleMarkCompleted() {
        Task selectedTask = taskTable.getSelectionModel().getSelectedItem();
        if (selectedTask != null) {
            try {
                if (selectedTask.isCompleted()) {
                    taskDAO.uncompleteTask(selectedTask.getId());
                } else {
                    taskDAO.completeTask(selectedTask.getId());
                }
                loadTasks();
                updateStatistics();
            } catch (SQLException e) {
                showError("Ошибка базы данных", e.getMessage());
            }
        } else {
            showWarning("Внимание", "Пожалуйста, выберите задачу.");
        }
    }

    @FXML
    private void handleClearFilters() {
        searchField.clear();
        statusFilterComboBox.setValue("Все");
        priorityFilterComboBox.setValue("Все");
        dateFilterPicker.setValue(null);
    }

    @FXML
    private void handleRefresh() {
        loadTasks();
        handleClearFilters();
    }

    @FXML
    private void handleClearForm() {
        clearTaskForm();
    }

    private void clearTaskForm() {
        taskTitleField.clear();
        taskDescriptionArea.clear();
        categoryComboBox.setValue(null);
        priorityComboBox.setValue(null);
        dueDatePicker.setValue(LocalDate.now());
        repeatComboBox.setValue(null);
    }

    private void updateStatistics() {
        try {
            int totalTasks = taskTable.getItems().size();
            long completedTasks = taskTable.getItems().stream()
                    .filter(Task::isCompleted)
                    .count();

            taskCountLabel.setText("Задач: " + totalTasks);

            if (totalTasks > 0) {
                double progress = (double) completedTasks / totalTasks;
                completionProgressBar.setProgress(progress);
                completionPercentageLabel.setText(String.format("%.0f%%", progress * 100));
            } else {
                completionProgressBar.setProgress(0);
                completionPercentageLabel.setText("0%");
            }

        } catch (Exception e) {
            // Игнорируем ошибки статистики
        }
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showWarning(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}