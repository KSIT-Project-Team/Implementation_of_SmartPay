package org.example.smartpay.repository;

import org.example.smartpay.model.Transaction;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransactionRepository {

    public Transaction save(Transaction transaction) throws SQLException {
        String query = "INSERT INTO transactions (user_id, merchant_id, amount, payment_mode, transaction_status, external_txn_id) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, transaction.getUserId());
            stmt.setInt(2, transaction.getMerchantId());
            stmt.setDouble(3, transaction.getAmount());
            stmt.setString(4, transaction.getPaymentMode());
            stmt.setString(5, transaction.getTransactionStatus());
            stmt.setString(6, transaction.getExternalTxnId());

            stmt.executeUpdate();
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    transaction.setId(generatedKeys.getInt(1));
                }
            }
        }
        return transaction;
    }

    public Transaction findById(int id) throws SQLException {
        String query = "SELECT t.*, u.full_name AS user_name, m.merchant_name AS merchant_name " +
                       "FROM transactions t " +
                       "JOIN users u ON t.user_id = u.id " +
                       "JOIN merchants m ON t.merchant_id = m.id " +
                       "WHERE t.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToTransaction(rs);
                }
            }
        }
        return null;
    }

    public List<Transaction> findAll() throws SQLException {
        List<Transaction> list = new ArrayList<>();
        String query = "SELECT t.*, u.full_name AS user_name, m.merchant_name AS merchant_name " +
                       "FROM transactions t " +
                       "JOIN users u ON t.user_id = u.id " +
                       "JOIN merchants m ON t.merchant_id = m.id " +
                       "ORDER BY t.transaction_time DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRowToTransaction(rs));
            }
        }
        return list;
    }

    public List<Transaction> findByMerchantId(int merchantId) throws SQLException {
        List<Transaction> list = new ArrayList<>();
        String query = "SELECT t.*, u.full_name AS user_name, m.merchant_name AS merchant_name " +
                       "FROM transactions t " +
                       "JOIN users u ON t.user_id = u.id " +
                       "JOIN merchants m ON t.merchant_id = m.id " +
                       "WHERE t.merchant_id = ? " +
                       "ORDER BY t.transaction_time DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, merchantId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRowToTransaction(rs));
                }
            }
        }
        return list;
    }

    public double getUserDailyTotal(int userId) throws SQLException {
        String query = "SELECT SUM(amount) FROM transactions WHERE user_id = ? AND transaction_status = 'SUCCESS' AND DATE(transaction_time) = CURDATE()";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble(1);
                }
            }
        }
        return 0.0;
    }

    // Reports: Daily Revenue
    public Map<String, Double> getDailyRevenue() throws SQLException {
        Map<String, Double> map = new HashMap<>();
        String query = "SELECT DATE(transaction_time) AS tx_date, SUM(amount) AS revenue " +
                       "FROM transactions WHERE transaction_status = 'SUCCESS' " +
                       "GROUP BY DATE(transaction_time) ORDER BY tx_date DESC LIMIT 30";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("tx_date"), rs.getDouble("revenue"));
            }
        }
        return map;
    }

    // Reports: Daily Transactions count and volumes
    public List<Map<String, Object>> getDailyTransactionReport() throws SQLException {
        List<Map<String, Object>> report = new ArrayList<>();
        String query = "SELECT DATE(transaction_time) AS tx_date, COUNT(*) AS total_tx, " +
                       "SUM(CASE WHEN transaction_status='SUCCESS' THEN amount ELSE 0 END) AS success_amt, " +
                       "SUM(CASE WHEN transaction_status='FAILED' THEN amount ELSE 0 END) AS failed_amt " +
                       "FROM transactions GROUP BY DATE(transaction_time) ORDER BY tx_date DESC LIMIT 30";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("date", rs.getString("tx_date"));
                row.put("count", rs.getInt("total_tx"));
                row.put("success_amount", rs.getDouble("success_amt"));
                row.put("failed_amount", rs.getDouble("failed_amt"));
                report.add(row);
            }
        }
        return report;
    }

    // Reports: Merchant summaries
    public List<Map<String, Object>> getMerchantSummary() throws SQLException {
        List<Map<String, Object>> report = new ArrayList<>();
        String query = "SELECT m.merchant_name, COUNT(t.id) AS tx_count, SUM(t.amount) AS total_amount " +
                       "FROM transactions t JOIN merchants m ON t.merchant_id = m.id " +
                       "WHERE t.transaction_status = 'SUCCESS' " +
                       "GROUP BY m.id, m.merchant_name ORDER BY total_amount DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("merchant_name", rs.getString("merchant_name"));
                row.put("tx_count", rs.getInt("tx_count"));
                row.put("total_amount", rs.getDouble("total_amount"));
                report.add(row);
            }
        }
        return report;
    }

    // Reports: User Registration Summaries
    public List<Map<String, Object>> getUserRegistrationSummary() throws SQLException {
        List<Map<String, Object>> report = new ArrayList<>();
        String query = "SELECT DATE(created_at) AS reg_date, COUNT(*) AS reg_count " +
                       "FROM users GROUP BY DATE(created_at) ORDER BY reg_date DESC LIMIT 30";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("date", rs.getString("reg_date"));
                row.put("count", rs.getInt("reg_count"));
                report.add(row);
            }
        }
        return report;
    }

    private Transaction mapRowToTransaction(ResultSet rs) throws SQLException {
        Transaction t = new Transaction();
        t.setId(rs.getInt("id"));
        t.setUserId(rs.getInt("user_id"));
        t.setMerchantId(rs.getInt("merchant_id"));
        t.setAmount(rs.getDouble("amount"));
        t.setPaymentMode(rs.getString("payment_mode"));
        t.setTransactionStatus(rs.getString("transaction_status"));
        t.setTransactionTime(rs.getTimestamp("transaction_time"));
        try { t.setExternalTxnId(rs.getString("external_txn_id")); } catch (SQLException ignored) {}
        try {
            t.setUserFullName(rs.getString("user_name"));
            t.setMerchantName(rs.getString("merchant_name"));
        } catch (SQLException ignored) {
            // Joined columns might not always be fetched in all custom select statements
        }
        return t;
    }
}
