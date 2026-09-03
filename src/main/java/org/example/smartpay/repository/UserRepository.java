package org.example.smartpay.repository;

import org.example.smartpay.model.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserRepository {

    public User save(User user) throws SQLException {
        String query = "INSERT INTO users (full_name, mobile_number, upi_id, encrypted_vein_template, wallet_balance, status) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, user.getFullName());
            stmt.setString(2, user.getMobileNumber());
            stmt.setString(3, user.getUpiId());
            stmt.setString(4, user.getEncryptedVeinTemplate());
            stmt.setDouble(5, user.getWalletBalance());
            stmt.setString(6, user.getStatus());
            
            stmt.executeUpdate();
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    user.setId(generatedKeys.getInt(1));
                }
            }
        }
        return user;
    }

    public User findById(int id) throws SQLException {
        String query = "SELECT * FROM users WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        }
        return null;
    }

    public User findByMobileNumber(String mobileNumber) throws SQLException {
        String query = "SELECT * FROM users WHERE mobile_number = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, mobileNumber);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        }
        return null;
    }

    public User findByUpiId(String upiId) throws SQLException {
        String query = "SELECT * FROM users WHERE upi_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, upiId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToUser(rs);
                }
            }
        }
        return null;
    }

    public void updateWalletBalance(int userId, double newBalance) throws SQLException {
        String query = "UPDATE users SET wallet_balance = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setDouble(1, newBalance);
            stmt.setInt(2, userId);
            stmt.executeUpdate();
        }
    }

    public void updateStatus(int userId, String status) throws SQLException {
        String query = "UPDATE users SET status = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, status);
            stmt.setInt(2, userId);
            stmt.executeUpdate();
        }
    }

    public List<User> findAll() throws SQLException {
        List<User> list = new ArrayList<>();
        String query = "SELECT * FROM users ORDER BY id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRowToUser(rs));
            }
        }
        return list;
    }

    private User mapRowToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getInt("id"));
        user.setFullName(rs.getString("full_name"));
        user.setMobileNumber(rs.getString("mobile_number"));
        user.setUpiId(rs.getString("upi_id"));
        user.setEncryptedVeinTemplate(rs.getString("encrypted_vein_template"));
        user.setWalletBalance(rs.getDouble("wallet_balance"));
        user.setCreatedAt(rs.getTimestamp("created_at"));
        user.setStatus(rs.getString("status"));
        return user;
    }

    public void deleteUserAndTransactions(int userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Delete all transactions associated with this user
                String deleteTxQuery = "DELETE FROM transactions WHERE user_id = ?";
                try (PreparedStatement stmt1 = conn.prepareStatement(deleteTxQuery)) {
                    stmt1.setInt(1, userId);
                    stmt1.executeUpdate();
                }
                
                // Delete the user record
                String deleteUserQuery = "DELETE FROM users WHERE id = ?";
                try (PreparedStatement stmt2 = conn.prepareStatement(deleteUserQuery)) {
                    stmt2.setInt(1, userId);
                    stmt2.executeUpdate();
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
}
