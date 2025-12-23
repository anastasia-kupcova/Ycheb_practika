package com.progressdiary.dao;

import com.progressdiary.config.DatabaseConfig;
import com.progressdiary.model.Task;
import com.progressdiary.model.Category;
import java.sql.*;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TaskDAO {

    public void createTask(Task task, int userId) throws SQLException {
        String sql = "INSERT INTO tasks (title, description, category_id, priority, due_date, " +
                "repeat_type, status, created_date, completed_date, user_id) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            setTaskParameters(stmt, task);
            stmt.setInt(10, userId);

            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    task.setId(rs.getInt(1));
                }
            }
        }
    }

    public int getCompletedTasksCount(LocalDate date, int userId) throws SQLException {
        String sql = "SELECT COUNT(*) as count FROM tasks " +
                "WHERE status = 'COMPLETED' AND DATE(completed_date) = ? AND user_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setDate(1, Date.valueOf(date));
            stmt.setInt(2, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("count");
                }
            }
        }
        return 0;
    }

    public int getTotalTasksCount(LocalDate date, int userId) throws SQLException {
        String sql = "SELECT COUNT(*) as count FROM tasks WHERE due_date = ? AND user_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setDate(1, Date.valueOf(date));
            stmt.setInt(2, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("count");
                }
            }
        }
        return 0;
    }

    public int getTotalTasksCreated(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) as count FROM tasks WHERE user_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("count");
                }
            }
        }
        return 0;
    }

    public int getTotalTasksCompleted(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) as count FROM tasks WHERE status = 'COMPLETED' AND user_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("count");
                }
            }
        }
        return 0;
    }

    public double getCompletionRate(int userId) throws SQLException {
        int total = getTotalTasksCreated(userId);
        if (total == 0) return 0.0;

        int completed = getTotalTasksCompleted(userId);
        return (double) completed / total * 100;
    }

    public List<Task> getTasksByUserAndDate(int userId, LocalDate date) throws SQLException {
        List<Task> tasks = new ArrayList<>();
        String sql = "SELECT t.*, c.id as cat_id, c.name as cat_name, c.is_default " +
                "FROM tasks t LEFT JOIN categories c ON t.category_id = c.id " +
                "WHERE t.user_id = ? AND t.due_date = ? " +
                "ORDER BY t.priority DESC";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setDate(2, Date.valueOf(date));

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    tasks.add(mapResultSetToTask(rs));
                }
            }
        }
        return tasks;
    }

    public List<Task> getTasksByUser(int userId) throws SQLException {
        List<Task> tasks = new ArrayList<>();
        String sql = "SELECT t.*, c.id as cat_id, c.name as cat_name, c.is_default " +
                "FROM tasks t LEFT JOIN categories c ON t.category_id = c.id " +
                "WHERE t.user_id = ? " +
                "ORDER BY t.due_date, t.priority DESC";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    tasks.add(mapResultSetToTask(rs));
                }
            }
        }
        return tasks;
    }

    public Task getTaskById(int id) throws SQLException {
        String sql = "SELECT t.*, c.id as cat_id, c.name as cat_name, c.is_default " +
                "FROM tasks t LEFT JOIN categories c ON t.category_id = c.id " +
                "WHERE t.id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToTask(rs);
                }
            }
        }
        return null;
    }

    public List<Task> getAllTasks(int userId) throws SQLException {
        return getTasksByUser(userId);
    }

    public List<Task> getTasksByDate(LocalDate date) throws SQLException {
        List<Task> tasks = new ArrayList<>();
        String sql = "SELECT t.*, c.id as cat_id, c.name as cat_name, c.is_default " +
                "FROM tasks t LEFT JOIN categories c ON t.category_id = c.id " +
                "WHERE t.due_date = ? " +
                "ORDER BY t.priority DESC";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setDate(1, Date.valueOf(date));

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    tasks.add(mapResultSetToTask(rs));
                }
            }
        }
        return tasks;
    }

    public List<Task> getTasksByStatus(Task.TaskStatus status) throws SQLException {
        List<Task> tasks = new ArrayList<>();
        String sql = "SELECT t.*, c.id as cat_id, c.name as cat_name, c.is_default " +
                "FROM tasks t LEFT JOIN categories c ON t.category_id = c.id " +
                "WHERE t.status = ? " +
                "ORDER BY t.due_date";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, status.name());

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    tasks.add(mapResultSetToTask(rs));
                }
            }
        }
        return tasks;
    }

    public List<Task> getTasksByCategory(int categoryId) throws SQLException {
        List<Task> tasks = new ArrayList<>();
        String sql = "SELECT t.*, c.id as cat_id, c.name as cat_name, c.is_default " +
                "FROM tasks t LEFT JOIN categories c ON t.category_id = c.id " +
                "WHERE t.category_id = ? " +
                "ORDER BY t.due_date";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, categoryId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    tasks.add(mapResultSetToTask(rs));
                }
            }
        }
        return tasks;
    }

    public List<Task> getTasksByPriority(Task.Priority priority) throws SQLException {
        List<Task> tasks = new ArrayList<>();
        String sql = "SELECT t.*, c.id as cat_id, c.name as cat_name, c.is_default " +
                "FROM tasks t LEFT JOIN categories c ON t.category_id = c.id " +
                "WHERE t.priority = ? " +
                "ORDER BY t.due_date";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, priority.name());

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    tasks.add(mapResultSetToTask(rs));
                }
            }
        }
        return tasks;
    }

    public List<Task> getFilteredTasks(Task.TaskStatus status, Integer categoryId,
                                       Task.Priority priority, LocalDate fromDate,
                                       LocalDate toDate) throws SQLException {
        List<Task> tasks = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT t.*, c.id as cat_id, c.name as cat_name, c.is_default " +
                        "FROM tasks t LEFT JOIN categories c ON t.category_id = c.id WHERE 1=1"
        );

        List<Object> parameters = new ArrayList<>();

        if (status != null) {
            sql.append(" AND t.status = ?");
            parameters.add(status.name());
        }

        if (categoryId != null) {
            sql.append(" AND t.category_id = ?");
            parameters.add(categoryId);
        }

        if (priority != null) {
            sql.append(" AND t.priority = ?");
            parameters.add(priority.name());
        }

        if (fromDate != null) {
            sql.append(" AND t.due_date >= ?");
            parameters.add(Date.valueOf(fromDate));
        }

        if (toDate != null) {
            sql.append(" AND t.due_date <= ?");
            parameters.add(Date.valueOf(toDate));
        }

        sql.append(" ORDER BY t.due_date, t.priority DESC");

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < parameters.size(); i++) {
                Object param = parameters.get(i);
                if (param instanceof String) {
                    stmt.setString(i + 1, (String) param);
                } else if (param instanceof Integer) {
                    stmt.setInt(i + 1, (Integer) param);
                } else if (param instanceof Date) {
                    stmt.setDate(i + 1, (Date) param);
                }
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    tasks.add(mapResultSetToTask(rs));
                }
            }
        }
        return tasks;
    }

    public void updateTask(Task task) throws SQLException {
        String sql = "UPDATE tasks SET title = ?, description = ?, category_id = ?, " +
                "priority = ?, due_date = ?, repeat_type = ?, status = ?, " +
                "completed_date = ? WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            setTaskParameters(stmt, task);
            stmt.setInt(9, task.getId());

            stmt.executeUpdate();
        }
    }

    public void deleteTask(int taskId) throws SQLException {
        String sql = "DELETE FROM tasks WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, taskId);
            stmt.executeUpdate();
        }
    }

    public void completeTask(int taskId) throws SQLException {
        String sql = "UPDATE tasks SET status = 'COMPLETED', completed_date = CURDATE() " +
                "WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, taskId);
            stmt.executeUpdate();
        }
    }

    public void uncompleteTask(int taskId) throws SQLException {
        String sql = "UPDATE tasks SET status = 'PENDING', completed_date = NULL " +
                "WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, taskId);
            stmt.executeUpdate();
        }
    }

    public void moveUncompletedTasksToNextDay() throws SQLException {
        String sql = "UPDATE tasks SET due_date = DATE_ADD(due_date, INTERVAL 1 DAY) " +
                "WHERE status = 'PENDING' AND due_date < CURDATE() " +
                "AND repeat_type IS NULL";

        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.executeUpdate(sql);
        }
    }

    public Map<LocalDate, Integer> getWeeklyCompletionData(int userId) throws SQLException {
        Map<LocalDate, Integer> weeklyData = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();

        // Создаем 7 дней назад (включая сегодня)
        LocalDate weekStart = today.minusDays(6);

        // Сначала инициализируем все дни нулями
        for (int i = 0; i < 7; i++) {
            weeklyData.put(weekStart.plusDays(i), 0);
        }

        // Получаем данные из базы
        String sql = "SELECT DATE(completed_date) as date, COUNT(*) as count " +
                "FROM tasks WHERE status = 'COMPLETED' AND user_id = ? " +
                "AND completed_date >= ? AND completed_date <= ? " +
                "GROUP BY DATE(completed_date) " +
                "ORDER BY date";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setDate(2, Date.valueOf(weekStart));
            stmt.setDate(3, Date.valueOf(today));

            try (ResultSet rs = stmt.executeQuery()) {
                // Заполняем реальными данными
                while (rs.next()) {
                    LocalDate date = rs.getDate("date").toLocalDate();
                    int count = rs.getInt("count");
                    weeklyData.put(date, count);
                }
            }
        }
        return weeklyData;
    }

    private Task mapResultSetToTask(ResultSet rs) throws SQLException {
        Task task = new Task();
        task.setId(rs.getInt("id"));
        task.setTitle(rs.getString("title"));
        task.setDescription(rs.getString("description"));

        // Категория
        int categoryId = rs.getInt("category_id");
        if (!rs.wasNull()) {
            Category category = new Category();
            category.setId(rs.getInt("cat_id"));
            category.setName(rs.getString("cat_name"));
            category.setDefault(rs.getBoolean("is_default"));
            task.setCategory(category);
        }

        // Приоритет
        String priorityStr = rs.getString("priority");
        if (priorityStr != null) {
            task.setPriority(Task.Priority.valueOf(priorityStr));
        }

        task.setDueDate(rs.getDate("due_date").toLocalDate());

        // Повторяемость
        String repeatStr = rs.getString("repeat_type");
        if (repeatStr != null) {
            task.setRepeatType(Task.RepeatType.valueOf(repeatStr));
        }

        task.setStatus(Task.TaskStatus.valueOf(rs.getString("status")));
        task.setCreatedDate(rs.getDate("created_date").toLocalDate());

        Date completedDate = rs.getDate("completed_date");
        if (completedDate != null) {
            task.setCompletedDate(completedDate.toLocalDate());
        }

        return task;
    }

    private void setTaskParameters(PreparedStatement stmt, Task task) throws SQLException {
        stmt.setString(1, task.getTitle());
        stmt.setString(2, task.getDescription());

        if (task.getCategory() != null) {
            stmt.setInt(3, task.getCategory().getId());
        } else {
            stmt.setNull(3, Types.INTEGER);
        }

        if (task.getPriority() != null) {
            stmt.setString(4, task.getPriority().name());
        } else {
            stmt.setNull(4, Types.VARCHAR);
        }

        stmt.setDate(5, Date.valueOf(task.getDueDate()));

        if (task.getRepeatType() != null) {
            stmt.setString(6, task.getRepeatType().name());
        } else {
            stmt.setNull(6, Types.VARCHAR);
        }

        stmt.setString(7, task.getStatus().name());
        stmt.setDate(8, Date.valueOf(task.getCreatedDate()));

        if (task.getCompletedDate() != null) {
            stmt.setDate(9, Date.valueOf(task.getCompletedDate()));
        } else {
            stmt.setNull(9, Types.DATE);
        }
    }

    // В TaskDAO.java
    public void saveDailyProgress(int userId, LocalDate date) throws SQLException {
        String sql = "INSERT INTO daily_progress (user_id, date, tasks_total, tasks_completed, completion_rate) " +
                "SELECT ?, ?, " +
                "COUNT(*) as total, " +
                "SUM(CASE WHEN status = 'COMPLETED' AND DATE(completed_date) = ? THEN 1 ELSE 0 END) as completed, " +
                "CASE WHEN COUNT(*) > 0 THEN " +
                "(SUM(CASE WHEN status = 'COMPLETED' AND DATE(completed_date) = ? THEN 1 ELSE 0 END) * 100.0 / COUNT(*)) " +
                "ELSE 0 END as rate " +
                "FROM tasks WHERE user_id = ? AND due_date = ? " +
                "ON DUPLICATE KEY UPDATE " +
                "tasks_total = VALUES(tasks_total), " +
                "tasks_completed = VALUES(tasks_completed), " +
                "completion_rate = VALUES(completion_rate)";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setDate(2, Date.valueOf(date));
            stmt.setDate(3, Date.valueOf(date));
            stmt.setDate(4, Date.valueOf(date));
            stmt.setInt(5, userId);
            stmt.setDate(6, Date.valueOf(date));

            stmt.executeUpdate();
        }
    }

}