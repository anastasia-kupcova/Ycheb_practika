package com.progressdiary.controller;

import com.progressdiary.dao.GoalDAO;
import com.progressdiary.model.Goal;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class GoalController implements Initializable {

    @FXML private TableView<Goal> goalTable;
    @FXML private TableColumn<Goal, String> titleColumn;
    @FXML private TableColumn<Goal, Integer> progressColumn;
    @FXML private TableColumn<Goal, String> statusColumn;
    @FXML private TableColumn<Goal, String> startDateColumn;
    @FXML private TableColumn<Goal, String> endDateColumn;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterComboBox;

    @FXML private TextField goalTitleField;
    @FXML private TextArea goalDescriptionArea;
    @FXML private DatePicker goalStartDatePicker;
    @FXML private DatePicker goalEndDatePicker;
    @FXML private Slider goalProgressSlider;
    @FXML private Label goalProgressValueLabel;

    @FXML private Label goalCountLabel;
    @FXML private ProgressBar avgProgressBar;
    @FXML private Label avgProgressLabel;

    private GoalDAO goalDAO;
    private int currentUserId = -1;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        try {
            goalDAO = new GoalDAO();
            setupTableColumns();
            setupFilters();
            loadGoals();
            setupEventHandlers();
            updateStatistics();
        } catch (Exception e) {
            showError("Ошибка инициализации", "Не удалось инициализировать контроллер: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void setCurrentUserId(int userId) {
        this.currentUserId = userId;
        refreshData();
    }

    private void refreshData() {
        loadGoals();
        updateStatistics();
    }

    private void setupTableColumns() {
        titleColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getTitle()));

        progressColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleIntegerProperty(cellData.getValue().getProgress()).asObject());

        progressColumn.setCellFactory(column -> new TableCell<Goal, Integer>() {
            private final ProgressBar progressBar = new ProgressBar();
            private final Label label = new Label();
            private final HBox container = new HBox(5, progressBar, label);

            {
                progressBar.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(progressBar, Priority.ALWAYS);
                container.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(Integer progress, boolean empty) {
                super.updateItem(progress, empty);
                if (empty || progress == null) {
                    setGraphic(null);
                } else {
                    double progressValue = progress / 100.0;
                    progressBar.setProgress(progressValue);
                    label.setText(progress + "%");

                    if (progressValue >= 0.8) {
                        progressBar.setStyle("-fx-accent: green;");
                    } else if (progressValue >= 0.5) {
                        progressBar.setStyle("-fx-accent: orange;");
                    } else {
                        progressBar.setStyle("-fx-accent: red;");
                    }

                    setGraphic(container);
                }
            }
        });

        statusColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getStatus().getDisplayName()));

        startDateColumn.setCellValueFactory(cellData -> {
            LocalDate startDate = cellData.getValue().getStartDate();
            return new javafx.beans.property.SimpleStringProperty(
                    startDate != null ? startDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : ""
            );
        });

        endDateColumn.setCellValueFactory(cellData -> {
            LocalDate endDate = cellData.getValue().getEndDate();
            return new javafx.beans.property.SimpleStringProperty(
                    endDate != null ? endDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : ""
            );
        });

        goalTable.setRowFactory(tv -> new TableRow<Goal>() {
            @Override
            protected void updateItem(Goal goal, boolean empty) {
                super.updateItem(goal, empty);
                if (goal == null || empty) {
                    setStyle("");
                } else {
                    if (goal.isCompleted()) {
                        setStyle("-fx-background-color: #d4edda;");
                    } else if (goal.isExpired()) {
                        setStyle("-fx-background-color: #f8d7da;");
                    } else {
                        setStyle("-fx-background-color: white;");
                    }
                }
            }
        });
    }

    private void setupFilters() {
        statusFilterComboBox.getItems().addAll("Все", "Активные", "Завершенные", "Отмененные");
        statusFilterComboBox.setValue("Все");

        goalProgressSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            int progress = newVal.intValue();
            goalProgressValueLabel.setText(progress + "%");
        });

        goalStartDatePicker.setValue(LocalDate.now());
    }

    private void loadGoals() {
        try {
            goalTable.getItems().clear();
            if (currentUserId != -1) {
                goalTable.getItems().addAll(goalDAO.getGoalsByUser(currentUserId));
            }
            updateStatistics();
        } catch (SQLException e) {
            showError("Ошибка загрузки целей", e.getMessage());
        }
    }

    private void setupEventHandlers() {
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filterGoals();
        });

        statusFilterComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            filterGoals();
        });

        goalTable.setRowFactory(tv -> {
            TableRow<Goal> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && (!row.isEmpty())) {
                    Goal goal = row.getItem();
                    openGoalEditDialog(goal);
                }
            });
            return row;
        });
    }

    private void filterGoals() {
        String searchText = searchField.getText().toLowerCase();
        String statusFilter = statusFilterComboBox.getValue();

        goalTable.getItems().clear();

        try {
            if (currentUserId != -1) {
                switch (statusFilter) {
                    case "Активные":
                        goalTable.getItems().addAll(goalDAO.getActiveGoals(currentUserId));
                        break;
                    case "Завершенные":
                        goalTable.getItems().addAll(goalDAO.getCompletedGoals(currentUserId));
                        break;
                    default:
                        goalTable.getItems().addAll(goalDAO.getGoalsByUser(currentUserId));
                        break;
                }

                if (!searchText.isEmpty()) {
                    goalTable.getItems().removeIf(goal ->
                            !goal.getTitle().toLowerCase().contains(searchText) &&
                                    (goal.getDescription() == null ||
                                            !goal.getDescription().toLowerCase().contains(searchText)));
                }
            }
        } catch (SQLException e) {
            showError("Ошибка фильтрации", e.getMessage());
        }
    }

    @FXML
    private void handleAddGoal() {
        if (goalTitleField.getText().trim().isEmpty()) {
            showError("Ошибка", "Название цели обязательно!");
            goalTitleField.requestFocus();
            return;
        }

        Goal goal = new Goal(goalTitleField.getText().trim());
        goal.setDescription(goalDescriptionArea.getText().trim());
        goal.setStartDate(goalStartDatePicker.getValue());
        goal.setEndDate(goalEndDatePicker.getValue());
        goal.setProgress((int) goalProgressSlider.getValue());

        try {
            if (currentUserId != -1) {
                goalDAO.createGoal(goal, currentUserId);
            }
            loadGoals();
            clearGoalForm();
            showInfo("Успех", "Цель успешно создана!");
        } catch (SQLException e) {
            showError("Ошибка базы данных", e.getMessage());
        }
    }

    @FXML
    private void handleEditGoal() {
        Goal selectedGoal = goalTable.getSelectionModel().getSelectedItem();
        if (selectedGoal != null) {
            openGoalEditDialog(selectedGoal);
        } else {
            showWarning("Внимание", "Пожалуйста, выберите цель для редактирования.");
        }
    }

    private void openGoalEditDialog(Goal goal) {
        Dialog<Goal> dialog = new Dialog<>();
        dialog.setTitle("Редактирование цели");
        dialog.setHeaderText("Измените данные цели");

        ButtonType saveButtonType = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));

        TextField titleField = new TextField(goal.getTitle());
        TextArea descriptionArea = new TextArea(goal.getDescription());
        descriptionArea.setPrefRowCount(3);

        DatePicker startDatePicker = new DatePicker(goal.getStartDate());
        DatePicker endDatePicker = new DatePicker(goal.getEndDate());

        Slider progressSlider = new Slider(0, 100, goal.getProgress());
        Label progressLabel = new Label(goal.getProgress() + "%");

        progressSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            int progress = newVal.intValue();
            progressLabel.setText(progress + "%");
        });

        ComboBox<Goal.GoalStatus> statusBox = new ComboBox<>();
        statusBox.getItems().addAll(Goal.GoalStatus.values());
        statusBox.setValue(goal.getStatus());

        grid.add(new Label("Название:"), 0, 0);
        grid.add(titleField, 1, 0);
        grid.add(new Label("Описание:"), 0, 1);
        grid.add(descriptionArea, 1, 1);
        grid.add(new Label("Дата начала:"), 0, 2);
        grid.add(startDatePicker, 1, 2);
        grid.add(new Label("Дата окончания:"), 0, 3);
        grid.add(endDatePicker, 1, 3);
        grid.add(new Label("Прогресс:"), 0, 4);
        grid.add(progressSlider, 1, 4);
        grid.add(progressLabel, 2, 4);
        grid.add(new Label("Статус:"), 0, 5);
        grid.add(statusBox, 1, 5);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                goal.setTitle(titleField.getText());
                goal.setDescription(descriptionArea.getText());
                goal.setStartDate(startDatePicker.getValue());
                goal.setEndDate(endDatePicker.getValue());
                goal.setProgress((int) progressSlider.getValue());
                goal.setStatus(statusBox.getValue());
                return goal;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(updatedGoal -> {
            try {
                goalDAO.updateGoal(updatedGoal, currentUserId);
                loadGoals();
                showInfo("Успех", "Цель успешно обновлена!");
            } catch (SQLException e) {
                showError("Ошибка базы данных", e.getMessage());
            }
        });
    }

    @FXML
    private void handleDeleteGoal() {
        Goal selectedGoal = goalTable.getSelectionModel().getSelectedItem();
        if (selectedGoal != null) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Подтверждение удаления");
            alert.setHeaderText("Удалить цель: " + selectedGoal.getTitle());
            alert.setContentText("Вы уверены? Это действие нельзя отменить.");

            if (alert.showAndWait().get() == ButtonType.OK) {
                try {
                    goalDAO.deleteGoal(selectedGoal.getId(), currentUserId);
                    loadGoals();
                    showInfo("Успех", "Цель успешно удалена!");
                } catch (SQLException e) {
                    showError("Ошибка базы данных", e.getMessage());
                }
            }
        } else {
            showWarning("Внимание", "Пожалуйста, выберите цель для удаления.");
        }
    }

    @FXML
    private void handleUpdateProgress() {
        Goal selectedGoal = goalTable.getSelectionModel().getSelectedItem();
        if (selectedGoal != null) {
            TextInputDialog dialog = new TextInputDialog(String.valueOf(selectedGoal.getProgress()));
            dialog.setTitle("Обновление прогресса");
            dialog.setHeaderText("Измените прогресс цели: " + selectedGoal.getTitle());
            dialog.setContentText("Прогресс (0-100%):");

            dialog.showAndWait().ifPresent(progressStr -> {
                try {
                    int progress = Integer.parseInt(progressStr);
                    if (progress >= 0 && progress <= 100) {
                        selectedGoal.setProgress(progress);
                        goalDAO.updateGoal(selectedGoal, currentUserId);
                        loadGoals();
                        showInfo("Успех", "Прогресс обновлен!");
                    } else {
                        showError("Ошибка", "Введите число от 0 до 100");
                    }
                } catch (NumberFormatException e) {
                    showError("Ошибка", "Введите корректное число");
                } catch (SQLException e) {
                    showError("Ошибка базы данных", e.getMessage());
                }
            });
        } else {
            showWarning("Внимание", "Выберите цель.");
        }
    }

    @FXML
    private void handleMarkCompleted() {
        Goal selectedGoal = goalTable.getSelectionModel().getSelectedItem();
        if (selectedGoal != null) {
            try {
                goalDAO.completeGoal(selectedGoal.getId());
                loadGoals();
                showInfo("Успех", "Цель отмечена как завершенная!");
            } catch (SQLException e) {
                showError("Ошибка базы данных", e.getMessage());
            }
        } else {
            showWarning("Внимание", "Выберите цель.");
        }
    }

    @FXML
    private void handleClearFilters() {
        searchField.clear();
        statusFilterComboBox.setValue("Все");
    }

    @FXML
    private void handleRefresh() {
        loadGoals();
        handleClearFilters();
    }

    @FXML
    private void handleClearForm() {
        clearGoalForm();
    }

    private void clearGoalForm() {
        goalTitleField.clear();
        goalDescriptionArea.clear();
        goalStartDatePicker.setValue(LocalDate.now());
        goalEndDatePicker.setValue(null);
        goalProgressSlider.setValue(0);
        goalProgressValueLabel.setText("0%");
    }

    private void updateStatistics() {
        try {
            int totalGoals = goalTable.getItems().size();
            long activeGoals = goalTable.getItems().stream()
                    .filter(Goal::isActive)
                    .count();

            goalCountLabel.setText("Целей: " + totalGoals + " (Активных: " + activeGoals + ")");

            if (activeGoals > 0) {
                double avgProgress = goalTable.getItems().stream()
                        .filter(Goal::isActive)
                        .mapToInt(Goal::getProgress)
                        .average()
                        .orElse(0);

                avgProgressBar.setProgress(avgProgress / 100);
                avgProgressLabel.setText(String.format("%.1f%%", avgProgress));
            } else {
                avgProgressBar.setProgress(0);
                avgProgressLabel.setText("0%");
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