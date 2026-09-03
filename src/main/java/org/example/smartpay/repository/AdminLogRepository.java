package org.example.smartpay.repository;

import org.example.smartpay.model.AdminLog;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AdminLogRepository {

    public AdminLog save(AdminLog log) throws SQLException {
        String query = "INSERT INTO admin_logs (admin_name, action_type, action_details) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, log.getAdminName());
            stmt.setString(2, log.getActionType());
            stmt.setString(3, log.getActionDetails());

            stmt.executeUpdate();
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    log.setId(generatedKeys.getInt(1));
                }
            }
        }
        return log;
    }

    public List<AdminLog> findAll() throws SQLException {
        List<AdminLog> list = new ArrayList<>();
        String query = "SELECT * FROM admin_logs ORDER BY id DESC LIMIT 500";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                AdminLog log = new AdminLog();
                log.setId(rs.getInt("id"));
                log.setAdminName(rs.getString("admin_name"));
                log.setActionType(rs.getString("action_type"));
                log.setActionDetails(rs.getString("action_details"));
                log.setCreatedAt(rs.getTimestamp("created_at"));
                list.add(log);
            }
        }
        return list;
    }
}
