package org.example.smartpay.repository;

import org.example.smartpay.model.Setting;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SettingRepository {

    public String getByKey(String key, String defaultValue) {
        String query = "SELECT setting_value FROM settings WHERE setting_key = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, key);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("setting_value");
                }
            }
        } catch (SQLException e) {
            System.err.println("Error fetching setting: " + key + ", error: " + e.getMessage());
        }
        return defaultValue;
    }

    public void update(String key, String value) throws SQLException {
        String query = "UPDATE settings SET setting_value = ? WHERE setting_key = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, value);
            stmt.setString(2, key);
            int rows = stmt.executeUpdate();
            if (rows == 0) {
                // Key does not exist, insert it
                String insertQuery = "INSERT INTO settings (setting_key, setting_value) VALUES (?, ?)";
                try (PreparedStatement insertStmt = conn.prepareStatement(insertQuery)) {
                    insertStmt.setString(1, key);
                    insertStmt.setString(2, value);
                    insertStmt.executeUpdate();
                }
            }
        }
    }

    public List<Setting> findAll() throws SQLException {
        List<Setting> list = new ArrayList<>();
        String query = "SELECT * FROM settings ORDER BY setting_key";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Setting s = new Setting();
                s.setId(rs.getInt("id"));
                s.setSettingKey(rs.getString("setting_key"));
                s.setSettingValue(rs.getString("setting_value"));
                list.add(s);
            }
        }
        return list;
    }
}
