CREATE DATABASE IF NOT EXISTS smartpay;
USE smartpay;

-- Table settings
CREATE TABLE IF NOT EXISTS settings (
    id INT AUTO_INCREMENT PRIMARY KEY,
    setting_key VARCHAR(100) UNIQUE NOT NULL,
    setting_value VARCHAR(255) NOT NULL
);

-- Table users
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    mobile_number VARCHAR(15) UNIQUE NOT NULL,
    upi_id VARCHAR(50) UNIQUE NOT NULL,
    encrypted_vein_template TEXT NOT NULL,
    wallet_balance DECIMAL(10, 2) DEFAULT 0.00,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) DEFAULT 'ACTIVE'
);

-- Table merchants
CREATE TABLE IF NOT EXISTS merchants (
    id INT AUTO_INCREMENT PRIMARY KEY,
    merchant_name VARCHAR(100) NOT NULL,
    owner_name VARCHAR(100) NOT NULL,
    mobile_number VARCHAR(15) UNIQUE NOT NULL,
    bank_account_number VARCHAR(30) NOT NULL,
    ifsc_code VARCHAR(15) NOT NULL,
    business_address TEXT NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Table transactions
CREATE TABLE IF NOT EXISTS transactions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    merchant_id INT NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    payment_mode VARCHAR(20) NOT NULL, -- 'WALLET' or 'UPI'
    transaction_status VARCHAR(20) DEFAULT 'SUCCESS', -- 'SUCCESS' or 'FAILED'
    transaction_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (merchant_id) REFERENCES merchants(id)
);

-- Table audit_logs
CREATE TABLE IF NOT EXISTS audit_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    event_type VARCHAR(50) NOT NULL,
    event_description TEXT NOT NULL,
    user_id INT NULL,
    merchant_id INT NULL,
    device_info VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Table admin_logs
CREATE TABLE IF NOT EXISTS admin_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    admin_name VARCHAR(50) NOT NULL,
    action_type VARCHAR(50) NOT NULL,
    action_details TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Seed initial settings
INSERT IGNORE INTO settings (setting_key, setting_value) VALUES
('daily_transaction_limit', '50000.00'),
('palm_matching_threshold', '0.95'),
('session_timeout_minutes', '30');

-- Seed a default admin/merchant account (mobile: 9876543210, password: merchant123)
INSERT IGNORE INTO merchants (id, merchant_name, owner_name, mobile_number, bank_account_number, ifsc_code, business_address, password_hash)
VALUES (1, 'SmartPay HQ', 'Admin Owner', '9876543210', '1234567890', 'SBIN0001234', 'SmartPay Corporate Office', '$2a$10$7Z2vL2oG8aP/o9l.y8ySLeH.yv3L961xS/eX1U6jHhE4p4Z2m.v2G');
