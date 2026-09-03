package org.example.smartpay.repository;

import org.example.smartpay.model.AuditLog;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AuditLogRepository {

    private String calculateHash(String previousHash, AuditLog log) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            String data = (previousHash != null ? previousHash : "0") +
                    log.getEventType() +
                    log.getEventDescription() +
                    log.getUserId() +
                    log.getMerchantId() +
                    log.getDeviceInfo();
            byte[] hash = digest.digest(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return "0";
        }
    }

    public AuditLog save(AuditLog log) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Get previous hash
                String previousHash = "0";
                String prevQuery = "SELECT current_hash FROM audit_logs ORDER BY id DESC LIMIT 1";
                try (PreparedStatement prevStmt = conn.prepareStatement(prevQuery);
                     ResultSet prevRs = prevStmt.executeQuery()) {
                    if (prevRs.next()) {
                        String h = prevRs.getString("current_hash");
                        if (h != null) previousHash = h;
                    }
                }

                String currentHash = calculateHash(previousHash, log);

                String query = "INSERT INTO audit_logs (event_type, event_description, user_id, merchant_id, device_info, previous_hash, current_hash) VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement stmt = conn.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
                    stmt.setString(1, log.getEventType());
                    stmt.setString(2, log.getEventDescription());
                    if (log.getUserId() != null) stmt.setInt(3, log.getUserId()); else stmt.setNull(3, Types.INTEGER);
                    if (log.getMerchantId() != null) stmt.setInt(4, log.getMerchantId()); else stmt.setNull(4, Types.INTEGER);
                    stmt.setString(5, log.getDeviceInfo());
                    stmt.setString(6, previousHash);
                    stmt.setString(7, currentHash);

                    stmt.executeUpdate();
                    try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            log.setId(generatedKeys.getInt(1));
                        }
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        return log;
    }

    public List<AuditLog> findAll() throws SQLException {
        List<AuditLog> list = new ArrayList<>();
        // Modified query to just fetch basic data since we didn't add previous_hash to the AuditLog model, 
        // but it is in the database securing the records.
        String query = "SELECT * FROM audit_logs ORDER BY id DESC LIMIT 500";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                AuditLog log = new AuditLog();
                log.setId(rs.getInt("id"));
                log.setEventType(rs.getString("event_type"));
                log.setEventDescription(rs.getString("event_description"));
                
                int uId = rs.getInt("user_id");
                log.setUserId(rs.wasNull() ? null : uId);
                
                int mId = rs.getInt("merchant_id");
                log.setMerchantId(rs.wasNull() ? null : mId);
                
                log.setDeviceInfo(rs.getString("device_info"));
                log.setCreatedAt(rs.getTimestamp("created_at"));
                list.add(log);
            }
        }
        return list;
    }
}
