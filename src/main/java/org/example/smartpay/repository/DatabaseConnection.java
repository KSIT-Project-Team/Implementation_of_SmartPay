package org.example.smartpay.repository;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConnection {
    private static String url;
    private static String user;
    private static String password;
    private static String driver;

    static {
        try {
            Properties prop = new Properties();
            try (InputStream input = DatabaseConnection.class.getClassLoader().getResourceAsStream("config.properties")) {
                if (input != null) {
                    prop.load(input);
                    url = prop.getProperty("db.url");
                    user = prop.getProperty("db.user");
                    password = prop.getProperty("db.password");
                    driver = prop.getProperty("db.driver");
                } else {
                    throw new RuntimeException("config.properties not found");
                }
            }
            Class.forName(driver);
        } catch (Exception e) {
            e.printStackTrace();
            // Fallbacks
            url = "jdbc:mysql://localhost:3310/smartpay?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
            user = "root";
            password = "TDX_face@2012";
        }
        initializeDatabase();
    }

    private static void initializeDatabase() {
        try (Connection conn = getConnection(); java.sql.Statement stmt = conn.createStatement()) {
            // Add hashing columns to audit_logs for immutability (ignore errors if columns already exist)
            try {
                stmt.execute("ALTER TABLE audit_logs ADD COLUMN previous_hash VARCHAR(64)");
            } catch (SQLException ignore) {}
            try {
                stmt.execute("ALTER TABLE audit_logs ADD COLUMN current_hash VARCHAR(64)");
            } catch (SQLException ignore) {}
            try {
                stmt.execute("ALTER TABLE transactions ADD COLUMN external_txn_id VARCHAR(100)");
            } catch (SQLException ignore) {}
        } catch (SQLException e) {
            System.err.println("Database init error: " + e.getMessage());
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
}
