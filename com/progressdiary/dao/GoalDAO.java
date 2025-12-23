package com.progressdiary.dao;

import com.progressdiary.config.DatabaseConfig;
import com.progressdiary.model.Goal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class GoalDAO {

    public void createGoal(Goal goal, int userId) throws SQLException {
        String sql = "INSERT INTO goals (title, description, start_date, end_date, progress, status, user_id) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            setGoalParameters(stmt, goal);
            stmt.setInt(7, userId);

            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    goal.setId(rs.getInt(1));
                }
            }
        }
    }

    public List<Goal> getGoalsByUser(int userId) throws SQLException {
        List<Goal> goals = new ArrayList<>();
        String sql = "SELECT * FROM goals WHERE user_id = ? ORDER BY status, end_date";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    goals.add(mapResultSetToGoal(rs));
                }
            }
        }
        return goals;
    }

    public Goal getGoalById(int id) throws SQLException {
        String sql = "SELECT * FROM goals WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToGoal(rs);
                }
            }
        }
        return null;
    }

    public List<Goal> getActiveGoals(int userId) throws SQLException {
        List<Goal> goals = new ArrayList<>();
        String sql = "SELECT * FROM goals WHERE status = 'ACTIVE' AND user_id = ? ORDER BY end_date";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    goals.add(mapResultSetToGoal(rs));
                }
            }
        }
        return goals;
    }

    public List<Goal> getCompletedGoals(int userId) throws SQLException {
        List<Goal> goals = new ArrayList<>();
        String sql = "SELECT * FROM goals WHERE status = 'COMPLETED' AND user_id = ? ORDER BY end_date DESC";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    goals.add(mapResultSetToGoal(rs));
                }
            }
        }
        return goals;
    }

    public List<Goal> getGoalsByProgressRange(int minProgress, int maxProgress) throws SQLException {
        List<Goal> goals = new ArrayList<>();
        String sql = "SELECT * FROM goals WHERE progress >= ? AND progress <= ? AND status = 'ACTIVE'";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, minProgress);
            stmt.setInt(2, maxProgress);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    goals.add(mapResultSetToGoal(rs));
                }
            }
        }
        return goals;
    }

    public List<Goal> getExpiringGoals(int daysThreshold) throws SQLException {
        List<Goal> goals = new ArrayList<>();
        LocalDate thresholdDate = LocalDate.now().plusDays(daysThreshold);

        String sql = "SELECT * FROM goals WHERE status = 'ACTIVE' " +
                "AND end_date IS NOT NULL AND end_date <= ? " +
                "ORDER BY end_date";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setDate(1, Date.valueOf(thresholdDate));

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    goals.add(mapResultSetToGoal(rs));
                }
            }
        }
        return goals;
    }

    public void updateGoal(Goal goal, int userId) throws SQLException {
        String sql = "UPDATE goals SET title = ?, description = ?, start_date = ?, " +
                "end_date = ?, progress = ?, status = ? WHERE id = ? AND user_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            setGoalParameters(stmt, goal);
            stmt.setInt(7, goal.getId());
            stmt.setInt(8, userId);

            stmt.executeUpdate();
        }
    }

    public void updateGoalProgress(int goalId, int progress) throws SQLException {
        String sql = "UPDATE goals SET progress = ? WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, progress);
            stmt.setInt(2, goalId);

            stmt.executeUpdate();
        }
    }

    public void completeGoal(int goalId) throws SQLException {
        String sql = "UPDATE goals SET progress = 100, status = 'COMPLETED' WHERE id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, goalId);
            stmt.executeUpdate();
        }
    }

    public void deleteGoal(int goalId, int userId) throws SQLException {
        String sql = "DELETE FROM goals WHERE id = ? AND user_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, goalId);
            stmt.setInt(2, userId);

            stmt.executeUpdate();
        }
    }

    public int getTotalGoalsCount(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) as count FROM goals WHERE user_id = ?";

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

    public int getActiveGoalsCount(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) as count FROM goals WHERE status = 'ACTIVE' AND user_id = ?";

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

    public double getAverageProgress(int userId) throws SQLException {
        String sql = "SELECT AVG(progress) as avg_progress FROM goals WHERE status = 'ACTIVE' AND user_id = ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("avg_progress");
                }
            }
        }
        return 0.0;
    }

    private Goal mapResultSetToGoal(ResultSet rs) throws SQLException {
        Goal goal = new Goal();
        goal.setId(rs.getInt("id"));
        goal.setTitle(rs.getString("title"));
        goal.setDescription(rs.getString("description"));

        Date startDate = rs.getDate("start_date");
        if (startDate != null) {
            goal.setStartDate(startDate.toLocalDate());
        }

        Date endDate = rs.getDate("end_date");
        if (endDate != null) {
            goal.setEndDate(endDate.toLocalDate());
        }

        goal.setProgress(rs.getInt("progress"));
        goal.setStatus(Goal.GoalStatus.valueOf(rs.getString("status")));

        return goal;
    }

    private void setGoalParameters(PreparedStatement stmt, Goal goal) throws SQLException {
        stmt.setString(1, goal.getTitle());
        stmt.setString(2, goal.getDescription());

        if (goal.getStartDate() != null) {
            stmt.setDate(3, Date.valueOf(goal.getStartDate()));
        } else {
            stmt.setNull(3, Types.DATE);
        }

        if (goal.getEndDate() != null) {
            stmt.setDate(4, Date.valueOf(goal.getEndDate()));
        } else {
            stmt.setNull(4, Types.DATE);
        }

        stmt.setInt(5, goal.getProgress());
        stmt.setString(6, goal.getStatus().name());
    }
}