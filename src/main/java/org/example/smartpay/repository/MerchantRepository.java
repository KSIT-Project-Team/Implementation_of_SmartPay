package org.example.smartpay.repository;

import org.example.smartpay.model.Merchant;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MerchantRepository {

    public Merchant save(Merchant merchant) throws SQLException {
        String query = "INSERT INTO merchants (merchant_name, owner_name, mobile_number, bank_account_number, ifsc_code, business_address, password_hash) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, merchant.getMerchantName());
            stmt.setString(2, merchant.getOwnerName());
            stmt.setString(3, merchant.getMobileNumber());
            stmt.setString(4, merchant.getBankAccountNumber());
            stmt.setString(5, merchant.getIfscCode());
            stmt.setString(6, merchant.getBusinessAddress());
            stmt.setString(7, merchant.getPasswordHash());

            stmt.executeUpdate();
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    merchant.setId(generatedKeys.getInt(1));
                }
            }
        }
        return merchant;
    }

    public void update(Merchant merchant) throws SQLException {
        String query = "UPDATE merchants SET merchant_name = ?, owner_name = ?, bank_account_number = ?, ifsc_code = ?, business_address = ?, password_hash = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, merchant.getMerchantName());
            stmt.setString(2, merchant.getOwnerName());
            stmt.setString(3, merchant.getBankAccountNumber());
            stmt.setString(4, merchant.getIfscCode());
            stmt.setString(5, merchant.getBusinessAddress());
            stmt.setString(6, merchant.getPasswordHash());
            stmt.setInt(7, merchant.getId());
            stmt.executeUpdate();
        }
    }

    public Merchant findById(int id) throws SQLException {
        String query = "SELECT * FROM merchants WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToMerchant(rs);
                }
            }
        }
        return null;
    }

    public Merchant findByMobileNumber(String mobileNumber) throws SQLException {
        String query = "SELECT * FROM merchants WHERE mobile_number = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, mobileNumber);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRowToMerchant(rs);
                }
            }
        }
        return null;
    }

    public List<Merchant> findAll() throws SQLException {
        List<Merchant> list = new ArrayList<>();
        String query = "SELECT * FROM merchants ORDER BY id DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRowToMerchant(rs));
            }
        }
        return list;
    }

    private Merchant mapRowToMerchant(ResultSet rs) throws SQLException {
        Merchant m = new Merchant();
        m.setId(rs.getInt("id"));
        m.setMerchantName(rs.getString("merchant_name"));
        m.setOwnerName(rs.getString("owner_name"));
        m.setMobileNumber(rs.getString("mobile_number"));
        m.setBankAccountNumber(rs.getString("bank_account_number"));
        m.setIfscCode(rs.getString("ifsc_code"));
        m.setBusinessAddress(rs.getString("business_address"));
        m.setPasswordHash(rs.getString("password_hash"));
        m.setCreatedAt(rs.getTimestamp("created_at"));
        return m;
    }

    public void deleteMerchantAndTransactions(int merchantId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Delete all transactions associated with this merchant
                String deleteTxQuery = "DELETE FROM transactions WHERE merchant_id = ?";
                try (PreparedStatement stmt1 = conn.prepareStatement(deleteTxQuery)) {
                    stmt1.setInt(1, merchantId);
                    stmt1.executeUpdate();
                }
                
                // Delete the merchant record
                String deleteMerchantQuery = "DELETE FROM merchants WHERE id = ?";
                try (PreparedStatement stmt2 = conn.prepareStatement(deleteMerchantQuery)) {
                    stmt2.setInt(1, merchantId);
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
