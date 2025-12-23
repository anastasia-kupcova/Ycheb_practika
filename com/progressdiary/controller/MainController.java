package com.progressdiary.controller;

import com.progressdiary.config.DatabaseConfig;
import com.progressdiary.dao.*;
import com.progressdiary.model.*;
import com.progressdiary.util.PDFExporter;
import com.progressdiary.util.PieChartHelper;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.chart.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.net.URL;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class MainController implements Initializable {

    private User currentUser;

    // DAO объекты
    private TaskDAO taskDAO;
    private GoalDAO goalDAO;
    private CategoryDAO categoryDAO;

    // Данные
    private ObservableList<Task> taskList;
    private ObservableList<Goal> goalList;
    private ObservableList<Category> categoryList;
    private FilteredList<Task> filteredTasks;

    // Элементы вкладки задач
    @FXML private TableView<Task> taskTableView;
    @FXML private TableColumn<Task, String> taskTitleColumn;
    @FXML private TableColumn<Task, String> taskCategoryColumn;
    @FXML private TableColumn<Task, String> taskPriorityColumn;
    @FXML private TableColumn<Task, String> taskDueDateColumn;
    @FXML private TableColumn<Task, String> taskStatusColumn;

    @FXML private ComboBox<String> filterStatusComboBox;
    @FXML private ComboBox<Category> filterCategoryComboBox;
    @FXML private ComboBox<String> filterPriorityComboBox;
    @FXML private DatePicker filterFromDatePicker;
    @FXML private DatePicker filterToDatePicker;

    @FXML private ProgressBar dayProgressBar;
    @FXML private Label progressLabel;
    @FXML private Label dayProgressPercentLabel;

    // Элементы вкладки целей
    @FXML private TableView<Goal> goalTableView;
    @FXML private TableColumn<Goal, String> goalTitleColumn;
    @FXML private TableColumn<Goal, Integer> goalProgressColumn;
    @FXML private TableColumn<Goal, String> goalStatusColumn;
    @FXML private TableColumn<Goal, String> goalEndDateColumn;

    @FXML private TextField goalTitleField;
    @FXML private TextArea goalDescriptionArea;
    @FXML private DatePicker goalStartDatePicker;
    @FXML private DatePicker goalEndDatePicker;
    @FXML private Slider goalProgressSlider;
    @FXML private Label goalProgressValueLabel;

    // Элементы вкладки статистики
    @FXML private Label totalTasksLabel;
    @FXML private Label completedTasksLabel;
    @FXML private Label completionRateLabel;
    @FXML private Label productiveCategoryLabel;
    @FXML private Label totalGoalsLabel;
    @FXML private Label activeGoalsLabel;
    @FXML private Label avgProgressLabel;

    @FXML private BarChart<String, Number> weeklyTasksChart;
    @FXML private PieChart goalsProgressChart;

    // Элементы вкладки настроек
    @FXML private ListView<Category> categoriesListView;
    @FXML private TextField newCategoryField;
    @FXML private Button addCategoryButton;
    @FXML private Button deleteCategoryButton;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        try {
            taskDAO = new TaskDAO();
            goalDAO = new GoalDAO();
            categoryDAO = new CategoryDAO();

            initializeTaskTab();
            initializeGoalTab();
            initializeStatisticsTab();
            initializeSettingsTab();

            taskDAO.moveUncompletedTasksToNextDay();
            System.out.println("✓ MainController инициализирован");

        } catch (SQLException e) {
            showError("Ошибка инициализации", "Не удалось подключиться к базе данных: " + e.getMessage());
        }
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
        updateUIForUser();
        clearOldData();
        if (user != null) {
            Platform.runLater(() -> {
                try {
                    // Сохраняем прогресс за вчерашний день
                    LocalDate yesterday = LocalDate.now().minusDays(1);
                    taskDAO.saveDailyProgress(currentUser.getId(), yesterday);

                    refreshTaskList();
                    refreshGoalList();
                    updateStatistics();
                    loadGoalsProgressChart();
                    updateDayProgress();
                    loadCategories();
                } catch (Exception e) {
                    System.err.println("Ошибка при обновлении UI: " + e.getMessage());
                }
            });
        }
    }

    private void updateUIForUser() {
        if (currentUser != null) {
            System.out.println("Пользователь: " + currentUser.getUsername());
        }
    }

    // ========== ИНИЦИАЛИЗАЦИЯ ВКЛАДКИ ЗАДАЧ ==========

    private void initializeTaskTab() {
        taskList = FXCollections.observableArrayList();
        filteredTasks = new FilteredList<>(taskList, p -> true);
        SortedList<Task> sortedTasks = new SortedList<>(filteredTasks);
        sortedTasks.comparatorProperty().bind(taskTableView.comparatorProperty());
        taskTableView.setItems(sortedTasks);

        taskTitleColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getTitle()));

        taskCategoryColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getCategory() != null ?
                                cellData.getValue().getCategory().getName() : ""));

        taskPriorityColumn.setCellValueFactory(cellData -> {
            Task.Priority priority = cellData.getValue().getPriority();
            return new javafx.beans.property.SimpleStringProperty(
                    priority != null ? getPriorityDisplayName(priority) : "");
        });

        taskDueDateColumn.setCellValueFactory(cellData -> {
            LocalDate dueDate = cellData.getValue().getDueDate();
            return new javafx.beans.property.SimpleStringProperty(
                    dueDate != null ? dueDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "");
        });

        taskStatusColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        getTaskStatusDisplayName(cellData.getValue().getStatus())));

        taskTableView.setRowFactory(tv -> {
            TableRow<Task> row = new TableRow<Task>() {
                @Override
                protected void updateItem(Task task, boolean empty) {
                    super.updateItem(task, empty);

                    if (task == null || empty) {
                        setStyle("");
                    } else {
                        if (task.isCompleted()) {
                            setStyle("-fx-background-color: #d4edda; -fx-text-fill: black;");
                        } else if (task.isOverdue()) {
                            setStyle("-fx-background-color: #f8d7da; -fx-text-fill: black;");
                        } else {
                            setStyle("-fx-background-color: white; -fx-text-fill: black;");
                        }

                        if (isSelected()) {
                            setStyle("-fx-background-color: #007acc; -fx-text-fill: white;");
                        }
                    }
                }
            };

            row.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                Task task = row.getItem();
                if (task != null && isNowSelected) {
                    row.setStyle("-fx-background-color: #007acc; -fx-text-fill: white;");
                } else if (task != null) {
                    if (task.isCompleted()) {
                        row.setStyle("-fx-background-color: #d4edda; -fx-text-fill: black;");
                    } else if (task.isOverdue()) {
                        row.setStyle("-fx-background-color: #f8d7da; -fx-text-fill: black;");
                    } else {
                        row.setStyle("-fx-background-color: white; -fx-text-fill: black;");
                    }
                }
            });

            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && (!row.isEmpty())) {
                    Task task = row.getItem();
                    showTaskDetails(task);
                }
            });

            return row;
        });

        loadCategories();

        filterStatusComboBox.setItems(FXCollections.observableArrayList(
                "Все", "Выполненные", "Невыполненные"
        ));
        filterStatusComboBox.setValue("Все");

        filterPriorityComboBox.setItems(FXCollections.observableArrayList(
                "Низкий", "Средний", "Высокий", "Все"
        ));
        filterPriorityComboBox.setValue("Все");

        filterFromDatePicker.setValue(LocalDate.now().minusDays(7));
        filterToDatePicker.setValue(LocalDate.now());

        setupTaskFilters();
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

    private String getTaskStatusDisplayName(Task.TaskStatus status) {
        if (status == null) return "";
        switch (status) {
            case PENDING: return "Не выполнено";
            case COMPLETED: return "Выполнено";
            default: return "";
        }
    }

    private void loadCategories() {
        try {
            // Создаем стандартные категории если их нет
            categoryDAO.createDefaultCategoriesIfNeeded();

            // Загружаем категории пользователя
            List<Category> categories = currentUser != null
                    ? categoryDAO.getAllCategories(currentUser.getId())
                    : new ArrayList<>();
            categoryList = FXCollections.observableArrayList(categories);

            filterCategoryComboBox.setItems(FXCollections.observableArrayList(categoryList));
            filterCategoryComboBox.getItems().add(0, null);
            filterCategoryComboBox.setValue(null);

            categoriesListView.setItems(categoryList);

        } catch (SQLException e) {
            showError("Ошибка загрузки категорий", e.getMessage());
        }
    }

    private void setupTaskFilters() {
        filterStatusComboBox.valueProperty().addListener((obs, oldVal, newVal) -> applyTaskFilters());
        filterCategoryComboBox.valueProperty().addListener((obs, oldVal, newVal) -> applyTaskFilters());
        filterPriorityComboBox.valueProperty().addListener((obs, oldVal, newVal) -> applyTaskFilters());
        filterFromDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> applyTaskFilters());
        filterToDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> applyTaskFilters());
    }

    private void applyTaskFilters() {
        filteredTasks.setPredicate(task -> {
            if (filterStatusComboBox.getValue() != null) {
                String statusFilter = filterStatusComboBox.getValue();
                if (statusFilter.equals("Выполненные") && !task.isCompleted()) {
                    return false;
                }
                if (statusFilter.equals("Невыполненные") && task.isCompleted()) {
                    return false;
                }
            }

            if (filterCategoryComboBox.getValue() != null) {
                Category selectedCategory = filterCategoryComboBox.getValue();
                if (task.getCategory() == null || !task.getCategory().equals(selectedCategory)) {
                    return false;
                }
            }

            if (filterPriorityComboBox.getValue() != null) {
                String priorityFilter = filterPriorityComboBox.getValue();
                if (!priorityFilter.equals("Все")) {
                    Task.Priority filterPriority = getPriorityFromDisplayName(priorityFilter);
                    if (task.getPriority() == null || !task.getPriority().equals(filterPriority)) {
                        return false;
                    }
                }
            }

            if (filterFromDatePicker.getValue() != null &&
                    task.getDueDate().isBefore(filterFromDatePicker.getValue())) {
                return false;
            }

            if (filterToDatePicker.getValue() != null &&
                    task.getDueDate().isAfter(filterToDatePicker.getValue())) {
                return false;
            }

            return true;
        });

        updateDayProgress();
    }

    @FXML
    private void handleCreateTask() {
        showTaskDialog(null);
    }

    @FXML
    private void handleEditTask() {
        Task selectedTask = taskTableView.getSelectionModel().getSelectedItem();
        if (selectedTask != null) {
            showTaskDialog(selectedTask);
        } else {
            showWarning("Внимание", "Пожалуйста, выберите задачу для редактирования.");
        }
    }

    private void showTaskDialog(Task task) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/progressdiary/view/TaskDialog.fxml"));
            Parent root = loader.load();

            TaskDialogController controller = loader.getController();
            controller.setTask(task);
            controller.setCategories(categoryList);
            controller.setMainController(this);
            controller.setCurrentUser(currentUser);

            Stage stage = new Stage();
            stage.setTitle(task == null ? "Создание задачи" : "Редактирование задачи");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.showAndWait();

        } catch (Exception e) {
            showError("Ошибка", "Не удалось открыть диалог задачи: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void showTaskDetails(Task task) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/progressdiary/view/TaskDetails.fxml"));
            Parent root = loader.load();

            TaskDetailsController controller = loader.getController();
            controller.setTask(task);

            Stage stage = new Stage();
            stage.setTitle("Просмотр задачи: " + task.getTitle());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.showAndWait();

        } catch (Exception e) {
            showError("Ошибка", "Не удалось открыть детали задачи: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleCompleteTask() {
        Task selectedTask = taskTableView.getSelectionModel().getSelectedItem();
        if (selectedTask != null) {
            try {
                if (selectedTask.isCompleted()) {
                    taskDAO.uncompleteTask(selectedTask.getId());
                    showInfo("Задача", "Задача отмечена как невыполненная: " + selectedTask.getTitle());
                } else {
                    taskDAO.completeTask(selectedTask.getId());
                    showInfo("Задача", "Задача отмечена как выполненная: " + selectedTask.getTitle());
                }
                refreshTaskList();
                updateDayProgress();
            } catch (SQLException e) {
                showError("Ошибка базы данных", e.getMessage());
            }
        } else {
            showWarning("Внимание", "Пожалуйста, выберите задачу.");
        }
    }

    @FXML
    private void handleDeleteTask() {
        Task selectedTask = taskTableView.getSelectionModel().getSelectedItem();
        if (selectedTask != null) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Подтверждение удаления");
            alert.setHeaderText("Удалить задачу: " + selectedTask.getTitle());
            alert.setContentText("Вы уверены? Это действие нельзя отменить.");

            if (alert.showAndWait().get() == ButtonType.OK) {
                try {
                    taskDAO.deleteTask(selectedTask.getId());
                    refreshTaskList();
                    updateDayProgress();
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
    private void handleClearTaskFilters() {
        filterStatusComboBox.setValue("Все");
        filterCategoryComboBox.setValue(null);
        filterPriorityComboBox.setValue("Все");
        filterFromDatePicker.setValue(LocalDate.now().minusDays(7));
        filterToDatePicker.setValue(LocalDate.now());
    }

    public void refreshTaskList() {
        try {
            taskList.clear();
            if (currentUser != null) {
                taskList.addAll(taskDAO.getTasksByUser(currentUser.getId()));
            }
            applyTaskFilters();
            System.out.println("Загружено задач: " + taskList.size() + " для пользователя ID: " +
                    (currentUser != null ? currentUser.getId() : "null"));
        } catch (SQLException e) {
            showError("Ошибка загрузки задач", e.getMessage());
        }
    }

    private void updateDayProgress() {
        try {
            int completed = 0, total = 0;

            if (currentUser != null) {
                completed = taskDAO.getCompletedTasksCount(LocalDate.now(), currentUser.getId());
                total = taskDAO.getTotalTasksCount(LocalDate.now(), currentUser.getId());
            }

            double progress = total > 0 ? (double) completed / total : 0;
            dayProgressBar.setProgress(progress);
            progressLabel.setText(completed + " из " + total + " задач выполнено");
            dayProgressPercentLabel.setText(String.format("%.0f%%", progress * 100));

        } catch (SQLException e) {
            showError("Ошибка обновления прогресса", e.getMessage());
        }
    }

    // ========== ИНИЦИАЛИЗАЦИЯ ВКЛАДКИ ЦЕЛЕЙ ==========

    private void initializeGoalTab() {
        goalList = FXCollections.observableArrayList();
        goalTableView.setItems(goalList);

        goalTitleColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getTitle()));

        goalProgressColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleIntegerProperty(cellData.getValue().getProgress()).asObject());

        goalProgressColumn.setCellFactory(column -> new TableCell<Goal, Integer>() {
            private final ProgressBar progressBar = new ProgressBar();
            private final Label label = new Label();
            private final HBox container = new HBox(5, progressBar, label);

            {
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

        goalStatusColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getStatus().getDisplayName()));

        goalEndDateColumn.setCellValueFactory(cellData -> {
            LocalDate endDate = cellData.getValue().getEndDate();
            return new javafx.beans.property.SimpleStringProperty(
                    endDate != null ? endDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "");
        });

        goalTableView.setRowFactory(tv -> {
            TableRow<Goal> row = new TableRow<Goal>() {
                @Override
                protected void updateItem(Goal goal, boolean empty) {
                    super.updateItem(goal, empty);

                    if (goal == null || empty) {
                        setStyle("");
                        setTextFill(javafx.scene.paint.Color.BLACK);
                    } else {
                        if (goal.isCompleted()) {
                            setStyle("-fx-background-color: #d4edda; -fx-text-fill: black;");
                        } else if (goal.isExpired()) {
                            setStyle("-fx-background-color: #f8d7da; -fx-text-fill: black;");
                        } else {
                            setStyle("-fx-background-color: white; -fx-text-fill: black;");
                        }

                        if (isSelected()) {
                            setStyle("-fx-background-color: #007acc; -fx-text-fill: white;");
                        }
                    }
                }
            };

            row.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                Goal goal = row.getItem();
                if (goal != null) {
                    if (isNowSelected) {
                        row.setStyle("-fx-background-color: #007acc; -fx-text-fill: white;");
                    } else {
                        if (goal.isCompleted()) {
                            row.setStyle("-fx-background-color: #d4edda; -fx-text-fill: black;");
                        } else if (goal.isExpired()) {
                            row.setStyle("-fx-background-color: #f8d7da; -fx-text-fill: black;");
                        } else {
                            row.setStyle("-fx-background-color: white; -fx-text-fill: black;");
                        }
                    }
                }
            });

            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && (!row.isEmpty())) {
                    Goal goal = row.getItem();
                    showGoalDetails(goal);
                }
            });

            return row;
        });

        goalProgressSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            int progress = newVal.intValue();
            goalProgressValueLabel.setText(progress + "%");
        });

        goalStartDatePicker.setValue(LocalDate.now());
    }

    private void showGoalDetails(Goal goal) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/progressdiary/view/GoalDetails.fxml"));
            Parent root = loader.load();

            GoalDetailsController controller = loader.getController();
            controller.setGoal(goal);

            Stage stage = new Stage();
            stage.setTitle("Просмотр цели: " + goal.getTitle());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.showAndWait();

        } catch (Exception e) {
            showError("Ошибка", "Не удалось открыть детали цели: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleAddGoal() {
        try {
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

            if (currentUser != null) {
                goalDAO.createGoal(goal, currentUser.getId());
            }

            refreshGoalList();
            clearGoalForm();
            updateStatistics();

            showInfo("Успех", "Цель успешно создана!");

        } catch (SQLException e) {
            showError("Ошибка базы данных", e.getMessage());
        }
    }

    @FXML
    private void handleEditGoal() {
        Goal selectedGoal = goalTableView.getSelectionModel().getSelectedItem();
        if (selectedGoal != null) {
            Dialog<Goal> dialog = createGoalEditDialog(selectedGoal);
            dialog.showAndWait().ifPresent(updatedGoal -> {
                try {
                    if (currentUser != null) {
                        goalDAO.updateGoal(updatedGoal, currentUser.getId());
                    }
                    refreshGoalList();
                    updateStatistics();
                    showInfo("Успех", "Цель успешно обновлена!");
                } catch (SQLException e) {
                    showError("Ошибка базы данных", e.getMessage());
                }
            });
        } else {
            showWarning("Внимание", "Пожалуйста, выберите цель для редактирования.");
        }
    }

    @FXML
    private void handleDeleteGoal() {
        Goal selectedGoal = goalTableView.getSelectionModel().getSelectedItem();
        if (selectedGoal != null) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Подтверждение удаления");
            alert.setHeaderText("Удалить цель: " + selectedGoal.getTitle());
            alert.setContentText("Вы уверены? Это действие нельзя отменить.");

            if (alert.showAndWait().get() == ButtonType.OK) {
                try {
                    if (currentUser != null) {
                        goalDAO.deleteGoal(selectedGoal.getId(), currentUser.getId());
                    }
                    refreshGoalList();
                    updateStatistics();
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
    private void handleCompleteGoal() {
        Goal selectedGoal = goalTableView.getSelectionModel().getSelectedItem();
        if (selectedGoal != null) {
            try {
                goalDAO.completeGoal(selectedGoal.getId());
                refreshGoalList();
                updateStatistics();
                showInfo("Успех", "Цель отмечена как выполненная!");
            } catch (SQLException e) {
                showError("Ошибка базы данных", e.getMessage());
            }
        } else {
            showWarning("Внимание", "Пожалуйста, выберите цель.");
        }
    }

    private void refreshGoalList() {
        try {
            goalList.clear();
            if (currentUser != null) {
                goalList.addAll(goalDAO.getGoalsByUser(currentUser.getId()));
            }
        } catch (SQLException e) {
            showError("Ошибка загрузки целей", e.getMessage());
        }
    }

    private void clearGoalForm() {
        goalTitleField.clear();
        goalDescriptionArea.clear();
        goalStartDatePicker.setValue(LocalDate.now());
        goalEndDatePicker.setValue(null);
        goalProgressSlider.setValue(0);
        goalProgressValueLabel.setText("0%");
    }

    private Dialog<Goal> createGoalEditDialog(Goal goal) {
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

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                goal.setTitle(titleField.getText());
                goal.setDescription(descriptionArea.getText());
                goal.setStartDate(startDatePicker.getValue());
                goal.setEndDate(endDatePicker.getValue());
                goal.setProgress((int) progressSlider.getValue());
                return goal;
            }
            return null;
        });

        return dialog;
    }

    // ========== ИНИЦИАЛИЗАЦИЯ ВКЛАДКИ СТАТИСТИКИ ==========

    private void initializeStatisticsTab() {
        updateStatistics();
        loadWeeklyChart();
        loadGoalsProgressChart();
    }

    private void updateStatistics() {
        try {
            int totalTasks = 0, completedTasks = 0;
            double completionRate = 0;

            if (currentUser != null) {
                totalTasks = taskDAO.getTotalTasksCreated(currentUser.getId());
                completedTasks = taskDAO.getTotalTasksCompleted(currentUser.getId());
                completionRate = taskDAO.getCompletionRate(currentUser.getId());
            }

            String productiveCategory = "Нет данных";
            if (currentUser != null) {
                productiveCategory = categoryDAO.getMostProductiveCategory(currentUser.getId());
            }

            totalTasksLabel.setText("Всего задач: " + totalTasks);
            completedTasksLabel.setText("Выполнено: " + completedTasks);
            completionRateLabel.setText("Процент выполнения: " + String.format("%.1f%%", completionRate));
            productiveCategoryLabel.setText("Самая продуктивная категория: " + productiveCategory);

            int totalGoals = 0, activeGoals = 0;
            double avgProgress = 0;

            if (currentUser != null) {
                totalGoals = goalDAO.getTotalGoalsCount(currentUser.getId());
                activeGoals = goalDAO.getActiveGoalsCount(currentUser.getId());
                avgProgress = goalDAO.getAverageProgress(currentUser.getId());
            }

            totalGoalsLabel.setText("Всего целей: " + totalGoals);
            activeGoalsLabel.setText("Активных целей: " + activeGoals);
            avgProgressLabel.setText("Средний прогресс: " + String.format("%.1f%%", avgProgress));

        } catch (SQLException e) {
            showError("Ошибка загрузки статистики", e.getMessage());
        }
    }

    private void loadWeeklyChart() {
        weeklyTasksChart.getData().clear();
        weeklyTasksChart.setAnimated(false);

        // Настраиваем оси
        CategoryAxis xAxis = (CategoryAxis) weeklyTasksChart.getXAxis();
        NumberAxis yAxis = (NumberAxis) weeklyTasksChart.getYAxis();

        xAxis.setLabel("Дни недели");
        yAxis.setLabel("Выполнено задач");

        // Настраиваем деления на оси Y
        yAxis.setAutoRanging(true);
        yAxis.setTickUnit(1);  // Шаг 1 задача
        yAxis.setMinorTickCount(0);
        yAxis.setTickLabelFormatter(new NumberAxis.DefaultFormatter(yAxis) {
            @Override
            public String toString(Number object) {
                // Показываем только целые числа
                return String.valueOf(object.intValue());
            }
        });

        try {
            Map<LocalDate, Integer> weeklyData = new LinkedHashMap<>();

            if (currentUser != null) {
                weeklyData = taskDAO.getWeeklyCompletionData(currentUser.getId());
            } else {
                // Если пользователь не авторизован, показываем нули
                LocalDate today = LocalDate.now();
                LocalDate weekStart = today.minusDays(6);
                for (int i = 0; i < 7; i++) {
                    weeklyData.put(weekStart.plusDays(i), 0);
                }
            }

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Выполнено задач");

            // Русские названия дней недели
            Map<Integer, String> dayNames = new HashMap<>();
            dayNames.put(1, "Пн");
            dayNames.put(2, "Вт");
            dayNames.put(3, "Ср");
            dayNames.put(4, "Чт");
            dayNames.put(5, "Пт");
            dayNames.put(6, "Сб");
            dayNames.put(7, "Вс");

            DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd.MM");

            for (Map.Entry<LocalDate, Integer> entry : weeklyData.entrySet()) {
                LocalDate date = entry.getKey();
                String dayOfWeek = dayNames.get(date.getDayOfWeek().getValue());
                String dateStr = date.format(dateFormatter);

                // Формат: "Пн\n19.12"
                String label = dayOfWeek + "\n" + dateStr;

                XYChart.Data<String, Number> data = new XYChart.Data<>(label, entry.getValue());
                series.getData().add(data);
            }

            weeklyTasksChart.getData().add(series);
            weeklyTasksChart.setLegendVisible(false);
            weeklyTasksChart.setCategoryGap(20);
            weeklyTasksChart.setBarGap(5);

            // Добавляем стили для столбцов
            for (XYChart.Data<String, Number> data : series.getData()) {
                data.nodeProperty().addListener((observable, oldNode, newNode) -> {
                    if (newNode != null) {
                        int value = data.getYValue().intValue();

                        // Разные цвета в зависимости от количества выполненных задач
                        if (value >= 8) {
                            newNode.setStyle("-fx-bar-fill: #4CAF50; -fx-background-radius: 5 5 0 0;");
                        } else if (value >= 5) {
                            newNode.setStyle("-fx-bar-fill: #FF9800; -fx-background-radius: 5 5 0 0;");
                        } else if (value > 0) {
                            newNode.setStyle("-fx-bar-fill: #F44336; -fx-background-radius: 5 5 0 0;");
                        } else {
                            newNode.setStyle("-fx-bar-fill: #CCCCCC; -fx-background-radius: 5 5 0 0;");
                        }

                        // Добавляем Tooltip с информацией
                        Tooltip tooltip = new Tooltip(String.format("Дата: %s\nВыполнено задач: %d",
                                data.getXValue().replace("\n", " "), value));
                        Tooltip.install(newNode, tooltip);
                    }
                });
            }

        } catch (SQLException e) {
            showError("Ошибка загрузки графика", e.getMessage());
        }
    }

    private void loadGoalsProgressChart() {
        goalsProgressChart.getData().clear();

        try {
            List<Goal> allGoals;

            if (currentUser != null) {
                allGoals = goalDAO.getGoalsByUser(currentUser.getId());
            } else {
                allGoals = new ArrayList<>();
            }

            if (allGoals.isEmpty()) {
                PieChart.Data noData = new PieChart.Data("Нет целей", 1);
                goalsProgressChart.getData().add(noData);
                goalsProgressChart.setLabelsVisible(false);
                goalsProgressChart.setLegendVisible(false);
                return;
            }

            // Просто передаем список целей
            PieChartHelper.updateGoalProgressChart(goalsProgressChart, allGoals);

            // Дополнительные настройки для лучшего отображения
            goalsProgressChart.setLabelLineLength(20);
            goalsProgressChart.setLabelsVisible(true);
            goalsProgressChart.setLegendVisible(false);

        } catch (SQLException e) {
            showError("Ошибка загрузки диаграммы", e.getMessage());
        }
    }

    // Добавим метод в MainController.java
    // Исправленный вызов в методе handleExportToPDF()
    @FXML
    private void handleExportToPDF() {
        try {
            // Создаем диалог выбора файла
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Экспорт в PDF");
            fileChooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("PDF Files", "*.pdf")
            );
            fileChooser.setInitialFileName(
                    "progress_diary_" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + ".pdf"
            );

            Stage stage = (Stage) taskTableView.getScene().getWindow();
            File file = fileChooser.showSaveDialog(stage);

            if (file != null) {
                // Показываем индикатор загрузки
                Alert progressAlert = new Alert(Alert.AlertType.INFORMATION);
                progressAlert.setTitle("Экспорт в PDF");
                progressAlert.setHeaderText("Пожалуйста, подождите...");
                progressAlert.setContentText("Идет создание PDF отчета...");
                progressAlert.show();

                // Собираем данные
                List<Task> tasks = taskList; // Используем существующий список задач
                List<Goal> goals = goalList; // Используем существующий список целей

                // Экспортируем в PDF в фоновом потоке
                new Thread(() -> {
                    try {
                        // Исправленный вызов - только необходимые параметры
                        PDFExporter.exportToPDF(
                                currentUser,
                                goals,    // цели
                                tasks,    // задачи
                                file.getAbsolutePath()  // путь к файлу
                        );

                        Platform.runLater(() -> {
                            progressAlert.close();
                            Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
                            successAlert.setTitle("Экспорт завершен");
                            successAlert.setHeaderText("Успешно!");
                            successAlert.setContentText("Отчет успешно сохранен в файл:\n" +
                                    file.getAbsolutePath());
                            successAlert.showAndWait();
                        });

                    } catch (Exception e) {
                        Platform.runLater(() -> {
                            progressAlert.close();
                            Alert errorAlert = new Alert(Alert.AlertType.ERROR);
                            errorAlert.setTitle("Ошибка экспорта");
                            errorAlert.setHeaderText("Не удалось создать PDF");
                            errorAlert.setContentText("Ошибка: " + e.getMessage());
                            errorAlert.showAndWait();
                        });
                        e.printStackTrace();
                    }
                }).start();
            }

        } catch (Exception e) {
            showError("Ошибка экспорта", "Не удалось начать экспорт: " + e.getMessage());
        }
    }

    @FXML
    private void handleRefreshStatistics() {
        updateStatistics();
        loadWeeklyChart();
        loadGoalsProgressChart();
        showInfo("Обновлено", "Статистика успешно обновлена.");
    }

    // ========== ИНИЦИАЛИЗАЦИЯ ВКЛАДКИ НАСТРОЕК ==========

    private void initializeSettingsTab() {
        addCategoryButton.setOnAction(e -> handleAddCategory());
        deleteCategoryButton.setOnAction(e -> handleDeleteCategory());

        categoriesListView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                // Делаем кнопку удаления недоступной для стандартных категорий
                deleteCategoryButton.setDisable(newVal.isDefault());

                // Также скрываем кнопку, если пользователь не авторизован
                if (currentUser == null || currentUser.getId() <= 0) {
                    deleteCategoryButton.setDisable(true);
                    addCategoryButton.setDisable(true);
                }
            }
        });
    }

    @FXML
    private void handleAddCategory() {
        String categoryName = newCategoryField.getText().trim();

        if (categoryName.isEmpty()) {
            showError("Ошибка", "Введите название категории!");
            return;
        }

        // Проверка авторизации
        if (currentUser == null || currentUser.getId() <= 0) {
            showError("Ошибка", "Необходимо войти в систему!");
            return;
        }

        // Проверка на существующую категорию (включая стандартные)
        try {
            Category existingCategory = categoryDAO.getCategoryByName(categoryName, currentUser.getId());
            if (existingCategory != null) {
                showError("Ошибка", "Категория с таким названием уже существует!");
                return;
            }
        } catch (SQLException e) {
            showError("Ошибка базы данных", "Не удалось проверить существование категории: " + e.getMessage());
            return;
        }

        Category newCategory = new Category(categoryName);
        try {
            categoryDAO.createCategory(newCategory, currentUser.getId());
            categoryList.add(newCategory);
            newCategoryField.clear();
            showInfo("Успех", "Категория успешно добавлена!");

            // Обновляем список в комбобоксе фильтра
            ObservableList<Category> filterCategories = FXCollections.observableArrayList(categoryList);
            filterCategories.add(0, null);
            filterCategoryComboBox.setItems(filterCategories);

        } catch (SQLException e) {
            showError("Ошибка базы данных", e.getMessage());
        }
    }

    @FXML
    private void handleDeleteCategory() {
        Category selectedCategory = categoriesListView.getSelectionModel().getSelectedItem();

        if (selectedCategory == null) {
            showWarning("Внимание", "Пожалуйста, выберите категорию для удаления.");
            return;
        }

        if (selectedCategory.isDefault()) {
            showError("Ошибка", "Нельзя удалить стандартную категорию!");
            return;
        }

        // Проверяем, что пользователь авторизован
        if (currentUser == null || currentUser.getId() <= 0) {
            showError("Ошибка", "Пользователь не авторизован!");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Подтверждение удаления");
        alert.setHeaderText("Удалить категорию: " + selectedCategory.getName());
        alert.setContentText("Все задачи этой категории станут без категории. Продолжить?");

        if (alert.showAndWait().get() == ButtonType.OK) {
            try {
                // Передаем ID пользователя вторым параметром
                categoryDAO.deleteCategory(selectedCategory.getId(), currentUser.getId());
                categoryList.remove(selectedCategory);
                showInfo("Успех", "Категория успешно удалена!");

                // Обновляем список категорий в фильтре
                ObservableList<Category> filterCategories = FXCollections.observableArrayList(categoryList);
                filterCategories.add(0, null);
                filterCategoryComboBox.setItems(filterCategories);

                refreshTaskList();

            } catch (SQLException e) {
                showError("Ошибка базы данных", e.getMessage());
            }
        }
    }

    // ========== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ==========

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

    private void clearOldData() {
        taskList.clear();
        goalList.clear();
        categoryList.clear();

        refreshTaskList();
        refreshGoalList();
        updateStatistics();
    }
}