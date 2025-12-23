package com.progressdiary.controller;

import com.progressdiary.config.DatabaseConfig;
import com.progressdiary.dao.UserDAO;
import com.progressdiary.model.User;
import com.progressdiary.util.PasswordUtil;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.net.URL;
import java.sql.SQLException;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

public class LoginController implements Initializable {

    @FXML private TabPane authTabPane;

    @FXML private TextField loginUsernameField;
    @FXML private PasswordField loginPasswordField;
    @FXML private TextField loginPasswordVisibleField;
    @FXML private CheckBox showPasswordCheckbox;
    @FXML private Button loginButton;

    @FXML private TextField registerUsernameField;
    @FXML private TextField registerEmailField;
    @FXML private PasswordField registerPasswordField;
    @FXML private PasswordField registerConfirmPasswordField;
    @FXML private Button registerButton;

    @FXML private Label usernameErrorLabel;
    @FXML private Label emailErrorLabel;
    @FXML private Label passwordStrengthLabel;
    @FXML private Label confirmPasswordErrorLabel;
    @FXML private ProgressBar passwordStrengthBar;

    private UserDAO userDAO;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    private static final Pattern USERNAME_PATTERN =
            Pattern.compile("^[\\p{L}\\p{N}_ ]{3,20}$", Pattern.UNICODE_CHARACTER_CLASS);

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        try {
            System.out.println("Инициализация LoginController...");
            DatabaseConfig.testConnection();

            userDAO = new UserDAO();
            System.out.println("UserDAO создан успешно");

            setupEventHandlers();
            setupPasswordStrengthChecker();

        } catch (SQLException e) {
            System.err.println("Ошибка подключения к БД: " + e.getMessage());
            showError("Ошибка базы данных", "Не удалось подключиться к базе данных: " + e.getMessage());
        }
    }

    private void setupEventHandlers() {
        showPasswordCheckbox.selectedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) {
                loginPasswordVisibleField.setText(loginPasswordField.getText());
                loginPasswordVisibleField.setVisible(true);
                loginPasswordVisibleField.setManaged(true);
                loginPasswordField.setVisible(false);
                loginPasswordField.setManaged(false);
            } else {
                loginPasswordField.setText(loginPasswordVisibleField.getText());
                loginPasswordField.setVisible(true);
                loginPasswordField.setManaged(true);
                loginPasswordVisibleField.setVisible(false);
                loginPasswordVisibleField.setManaged(false);
            }
        });

        loginPasswordField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (showPasswordCheckbox.isSelected()) {
                loginPasswordVisibleField.setText(newVal);
            }
        });

        loginPasswordVisibleField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (showPasswordCheckbox.isSelected()) {
                loginPasswordField.setText(newVal);
            }
        });
    }

    private void setupPasswordStrengthChecker() {
        registerPasswordField.textProperty().addListener((obs, oldVal, newVal) -> {
            updatePasswordStrength(newVal);
        });
    }

    private void updatePasswordStrength(String password) {
        if (password == null || password.isEmpty()) {
            passwordStrengthBar.setProgress(0);
            passwordStrengthLabel.setText("");
            return;
        }

        double strength = 0;
        String message = "";

        if (password.length() >= 6) strength += 0.2;
        if (password.length() >= 8) strength += 0.2;
        if (password.matches(".*[A-Z].*")) strength += 0.2;
        if (password.matches(".*[a-z].*")) strength += 0.2;
        if (password.matches(".*\\d.*")) strength += 0.2;
        if (password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) strength += 0.2;

        if (strength >= 0.8) {
            message = "Отличный пароль!";
            passwordStrengthBar.setStyle("-fx-accent: green;");
        } else if (strength >= 0.6) {
            message = "Хороший пароль";
            passwordStrengthBar.setStyle("-fx-accent: #FF9800;");
        } else if (strength >= 0.4) {
            message = "Средний пароль";
            passwordStrengthBar.setStyle("-fx-accent: orange;");
        } else {
            message = "Слабый пароль";
            passwordStrengthBar.setStyle("-fx-accent: red;");
        }

        passwordStrengthBar.setProgress(strength);
        passwordStrengthLabel.setText(message);
    }

    @FXML
    private void handleLogin() {
        String usernameOrEmail = loginUsernameField.getText().trim();
        String password = showPasswordCheckbox.isSelected() ?
                loginPasswordVisibleField.getText() : loginPasswordField.getText();

        System.out.println("=== ПОПЫТКА ВХОДА ===");
        System.out.println("Введено: " + usernameOrEmail);
        System.out.println("Длина пароля: " + password.length());

        if (usernameOrEmail.isEmpty() || password.isEmpty()) {
            showError("Ошибка", "Заполните все поля");
            return;
        }

        try {
            User user = null;

            if (usernameOrEmail.contains("@")) {
                System.out.println("Поиск по email: " + usernameOrEmail);
                user = userDAO.findUserByEmail(usernameOrEmail);
            } else {
                System.out.println("Поиск по username: " + usernameOrEmail);
                user = userDAO.findUserByUsername(usernameOrEmail);
            }

            if (user == null) {
                System.out.println("❌ Пользователь не найден");
                showError("Ошибка", "Пользователь не найден");
                return;
            }

            System.out.println("✓ Пользователь найден в БД:");
            System.out.println("  ID: " + user.getId());
            System.out.println("  Username: " + user.getUsername());
            System.out.println("  Email: " + user.getEmail());
            System.out.println("  Password hash: " + user.getPasswordHash());

            boolean passwordValid = PasswordUtil.verifyPassword(password, user.getPasswordHash());
            System.out.println("Проверка пароля: " + (passwordValid ? "✓ ВЕРЕН" : "✗ НЕВЕРЕН"));

            if (!passwordValid) {
                showError("Ошибка", "Неверный пароль");
                return;
            }

            System.out.println("✓ Аутентификация успешна!");

            userDAO.updateLastLogin(user.getId());
            loadMainWindow(user);

        } catch (SQLException e) {
            System.err.println("❌ SQL ошибка: " + e.getMessage());
            e.printStackTrace();
            showError("Ошибка базы данных", e.getMessage());
        }
    }

    @FXML
    private void handleRegister() {
        String username = registerUsernameField.getText().trim();
        String email = registerEmailField.getText().trim();
        String password = registerPasswordField.getText();
        String confirmPassword = registerConfirmPasswordField.getText();

        if (!validateRegistration(username, email, password, confirmPassword)) {
            return;
        }

        try {
            if (userDAO.userExists(username, email)) {
                showError("Ошибка", "Пользователь с таким именем или email уже существует");
                return;
            }

            String passwordHash = PasswordUtil.simpleHash(password);
            User newUser = new User(username, email, passwordHash);

            userDAO.createUser(newUser);

            showInfo("Успех", "Регистрация прошла успешно! Теперь вы можете войти.");
            authTabPane.getSelectionModel().select(0);
            clearRegistrationFields();

        } catch (SQLException e) {
            showError("Ошибка базы данных", e.getMessage());
        }
    }

    private boolean validateRegistration(String username, String email, String password, String confirmPassword) {
        boolean isValid = true;

        if (username.isEmpty()) {
            usernameErrorLabel.setText("Имя пользователя обязательно");
            isValid = false;
        } else if (!USERNAME_PATTERN.matcher(username).matches()) {
            usernameErrorLabel.setText("Имя должно содержать только буквы, цифры и пробелы (3-20 символов)");
            isValid = false;
        } else {
            usernameErrorLabel.setText("");
        }

        if (email.isEmpty()) {
            emailErrorLabel.setText("Email обязателен");
            isValid = false;
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
            emailErrorLabel.setText("Введите корректный email");
            isValid = false;
        } else {
            emailErrorLabel.setText("");
        }

        if (password.isEmpty()) {
            passwordStrengthLabel.setText("Пароль обязателен");
            passwordStrengthLabel.setStyle("-fx-text-fill: red;");
            isValid = false;
        } else if (!PasswordUtil.isPasswordStrong(password)) {
            passwordStrengthLabel.setText("Пароль должен содержать минимум 6 символов, включая заглавные и строчные буквы, цифры");
            passwordStrengthLabel.setStyle("-fx-text-fill: red;");
            isValid = false;
        }

        if (confirmPassword.isEmpty()) {
            confirmPasswordErrorLabel.setText("Подтвердите пароль");
            isValid = false;
        } else if (!password.equals(confirmPassword)) {
            confirmPasswordErrorLabel.setText("Пароли не совпадают");
            isValid = false;
        } else {
            confirmPasswordErrorLabel.setText("");
        }

        return isValid;
    }

    private void loadMainWindow(User user) {
        try {
            System.out.println("=== Загрузка главного окна ===");
            System.out.println("Пользователь: " + user.getUsername() + " (ID: " + user.getId() + ")");

            Stage currentStage = (Stage) loginButton.getScene().getWindow();

            URL fxmlUrl = getClass().getResource("/com/progressdiary/view/MainView.fxml");
            if (fxmlUrl == null) {
                System.err.println("❌ FXML файл не найден: MainView.fxml");
                showError("Ошибка", "Файл интерфейса не найден: MainView.fxml");
                return;
            }
            System.out.println("✓ FXML файл найден: " + fxmlUrl.getPath());

            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent root = loader.load();
            System.out.println("✓ FXML загружен успешно");

            MainController mainController = loader.getController();
            if (mainController == null) {
                System.err.println("❌ Контроллер не найден в FXML");
                showError("Ошибка", "Контроллер не найден в файле интерфейса");
                return;
            }
            System.out.println("✓ Контроллер получен");

            mainController.setCurrentUser(user);
            System.out.println("✓ Пользователь передан в контроллер");

            Stage mainStage = new Stage();
            mainStage.setTitle("Дневник прогресса - " + user.getUsername());
            mainStage.setScene(new Scene(root, 1200, 800));
            mainStage.setMinWidth(800);
            mainStage.setMinHeight(600);

            mainStage.show();
            System.out.println("✓ Главное окно показано");

            currentStage.close();
            System.out.println("✓ Окно авторизации закрыто");

        } catch (Exception e) {
            System.err.println("❌ Ошибка при загрузке главного окна:");
            e.printStackTrace();
            showError("Ошибка", "Не удалось открыть главное окно: " + e.getMessage());
        }
    }

    private void clearRegistrationFields() {
        registerUsernameField.clear();
        registerEmailField.clear();
        registerPasswordField.clear();
        registerConfirmPasswordField.clear();
        usernameErrorLabel.setText("");
        emailErrorLabel.setText("");
        passwordStrengthLabel.setText("");
        confirmPasswordErrorLabel.setText("");
        passwordStrengthBar.setProgress(0);
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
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