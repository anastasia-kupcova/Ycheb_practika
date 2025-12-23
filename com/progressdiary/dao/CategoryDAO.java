package com.progressdiary.dao;

import com.progressdiary.config.DatabaseConfig;
import com.progressdiary.model.Category;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CategoryDAO {

    public List<Category> getAllCategories(int userId) throws SQLException {
        List<Category> categories = new ArrayList<>();
        // Получаем категории пользователя и стандартные категории (user_id = NULL)
        String sql = "SELECT * FROM categories WHERE user_id = ? OR user_id IS NULL ORDER BY is_default DESC, name";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Category category = new Category();
                    category.setId(rs.getInt("id"));
                    category.setName(rs.getString("name"));
                    category.setDefault(rs.getBoolean("is_default"));
                    categories.add(category);
                }
            }
        }
        return categories;
    }

    public Category getCategoryById(int id) throws SQLException {
        String sql = "SELECT * FROM categories WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Category category = new Category();
                    category.setId(rs.getInt("id"));
                    category.setName(rs.getString("name"));
                    category.setDefault(rs.getBoolean("is_default"));
                    return category;
                }
            }
        }
        return null;
    }

    public Category getCategoryByName(String name, int userId) throws SQLException {
        String sql = "SELECT * FROM categories WHERE name = ? AND (user_id = ? OR user_id IS NULL)";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, name);
            stmt.setInt(2, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Category category = new Category();
                    category.setId(rs.getInt("id"));
                    category.setName(rs.getString("name"));
                    category.setDefault(rs.getBoolean("is_default"));
                    return category;
                }
            }
        }
        return null;
    }

    public void createCategory(Category category, int userId) throws SQLException {
        // Проверяем, существует ли уже категория с таким именем
        Category existing = getCategoryByName(category.getName(), userId);
        if (existing != null) {
            throw new SQLException("Категория с таким названием уже существует");
        }

        String sql = "INSERT INTO categories (name, is_default, user_id) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, category.getName());
            stmt.setBoolean(2, category.isDefault());
            stmt.setInt(3, userId);

            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    category.setId(rs.getInt(1));
                }
            }
        }
    }

    public void updateCategory(Category category) throws SQLException {
        String sql = "UPDATE categories SET name = ?, is_default = ? WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, category.getName());
            stmt.setBoolean(2, category.isDefault());
            stmt.setInt(3, category.getId());

            stmt.executeUpdate();
        }
    }

    public void deleteCategory(int categoryId, int userId) throws SQLException {
        // Проверяем, не стандартная ли это категория
        Category category = getCategoryById(categoryId);
        if (category != null && category.isDefault()) {
            throw new SQLException("Нельзя удалить стандартную категорию");
        }

        // Проверяем, принадлежит ли категория пользователю
        if (!isCategoryOwnedByUser(categoryId, userId)) {
            throw new SQLException("Категория не принадлежит пользователю");
        }

        // Сначала обновляем задачи с этой категорией, устанавливая category_id = NULL
        String updateTasksSql = "UPDATE tasks SET category_id = NULL WHERE category_id = ? AND user_id = ?";
        String deleteCategorySql = "DELETE FROM categories WHERE id = ? AND user_id = ?";

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement updateStmt = conn.prepareStatement(updateTasksSql);
                 PreparedStatement deleteStmt = conn.prepareStatement(deleteCategorySql)) {

                updateStmt.setInt(1, categoryId);
                updateStmt.setInt(2, userId);
                updateStmt.executeUpdate();

                deleteStmt.setInt(1, categoryId);
                deleteStmt.setInt(2, userId);
                int rowsAffected = deleteStmt.executeUpdate();

                if (rowsAffected == 0) {
                    throw new SQLException("Категория не найдена или не принадлежит пользователю");
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean isCategoryInUse(int categoryId, int userId) throws SQLException {
        String sql = "SELECT COUNT(*) as count FROM tasks WHERE category_id = ? AND user_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, categoryId);
            stmt.setInt(2, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("count") > 0;
                }
            }
        }
        return false;
    }

    public int getTaskCountByCategory(int categoryId, int userId) throws SQLException {
        String sql = "SELECT COUNT(*) as count FROM tasks WHERE category_id = ? AND user_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, categoryId);
            stmt.setInt(2, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("count");
                }
            }
        }
        return 0;
    }

    public String getMostProductiveCategory(int userId) throws SQLException {
        String sql = "SELECT c.name, COUNT(t.id) as task_count, " +
                "SUM(CASE WHEN t.status = 'COMPLETED' THEN 1 ELSE 0 END) as completed_count " +
                "FROM categories c " +
                "LEFT JOIN tasks t ON c.id = t.category_id AND t.user_id = ? " +
                "WHERE (c.user_id = ? OR c.user_id IS NULL) " +
                "GROUP BY c.id, c.name " +
                "HAVING completed_count > 0 " +
                "ORDER BY completed_count DESC, task_count DESC " +
                "LIMIT 1";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setInt(2, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("name");
                }
            }
        }
        return "Нет данных";
    }

    public List<Category> getDefaultCategories() throws SQLException {
        List<Category> categories = new ArrayList<>();
        String sql = "SELECT * FROM categories WHERE is_default = TRUE ORDER BY name";

        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Category category = new Category();
                category.setId(rs.getInt("id"));
                category.setName(rs.getString("name"));
                category.setDefault(true);
                categories.add(category);
            }
        }
        return categories;
    }

    public void createDefaultCategoriesIfNeeded() throws SQLException {
        String checkSql = "SELECT COUNT(*) as count FROM categories WHERE is_default = TRUE";
        String insertSql = "INSERT IGNORE INTO categories (name, is_default, user_id) VALUES (?, TRUE, NULL)";

        String[] defaultCategories = {
                "Работа", "Учеба", "Здоровье", "Семья",
                "Хобби", "Финансы", "Другое"
        };

        try (Connection conn = DatabaseConfig.getConnection();
             Statement checkStmt = conn.createStatement();
             PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {

            // Проверяем, есть ли уже стандартные категории
            try (ResultSet rs = checkStmt.executeQuery(checkSql)) {
                if (rs.next() && rs.getInt("count") == 0) {
                    // Создаем стандартные категории
                    for (String categoryName : defaultCategories) {
                        insertStmt.setString(1, categoryName);
                        insertStmt.executeUpdate();
                    }
                    System.out.println("✓ Созданы стандартные категории");
                }
            }
        }
    }

    private boolean isCategoryOwnedByUser(int categoryId, int userId) throws SQLException {
        String sql = "SELECT COUNT(*) as count FROM categories WHERE id = ? AND user_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, categoryId);
            stmt.setInt(2, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("count") > 0;
                }
            }
        }
        return false;
    }
}