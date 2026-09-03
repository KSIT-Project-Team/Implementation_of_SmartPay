package org.example.smartpay.service;

import org.example.smartpay.model.AuditLog;
import org.example.smartpay.model.Merchant;
import org.example.smartpay.model.Transaction;
import org.example.smartpay.model.User;
import org.example.smartpay.repository.*;

import java.sql.SQLException;

public class PaymentService {
    private final UserRepository userRepository;
    private final MerchantRepository merchantRepository;
    private final TransactionRepository transactionRepository;
    private final AuditLogRepository auditLogRepository;
    private final SettingRepository settingRepository;
    private final CashfreeGateway cashfreeGateway;

    public PaymentService(UserRepository userRepository,
                          MerchantRepository merchantRepository,
                          TransactionRepository transactionRepository,
                          AuditLogRepository auditLogRepository,
                          SettingRepository settingRepository) {
        this.userRepository = userRepository;
        this.merchantRepository = merchantRepository;
        this.transactionRepository = transactionRepository;
        this.auditLogRepository = auditLogRepository;
        this.settingRepository = settingRepository;
        this.cashfreeGateway = new CashfreeGateway(settingRepository);
    }

    public synchronized Transaction processPayment(User user, Merchant merchant, double amount, String paymentMode) throws Exception {
        // 1. Verify user status
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            logAudit("PAYMENT_FAILED", "User account is inactive: " + user.getMobileNumber(), user.getId(), merchant.getId());
            throw new Exception("Customer account is suspended or inactive");
        }

        // 2. Verify daily transaction limit (50,000 INR default or customized in settings)
        String limitStr = settingRepository.getByKey("daily_transaction_limit", "50000.00");
        double dailyLimit = Double.parseDouble(limitStr);
        double todayTotal = transactionRepository.getUserDailyTotal(user.getId());

        if (todayTotal + amount > dailyLimit) {
            logAudit("PAYMENT_FAILED", String.format("Daily limit exceeded. Today total: %.2f, Attempted: %.2f, Limit: %.2f", todayTotal, amount, dailyLimit), user.getId(), merchant.getId());
            Transaction tx = new Transaction(user.getId(), merchant.getId(), amount, paymentMode, "FAILED");
            transactionRepository.save(tx);
            throw new Exception(String.format("Transaction declined. Daily spending limit of %.2f INR exceeded.", dailyLimit));
        }

        // 3. Process payment depending on payment mode
        if ("WALLET".equalsIgnoreCase(paymentMode)) {
            // Check wallet balance
            if (user.getWalletBalance() < amount) {
                logAudit("PAYMENT_FAILED", String.format("Insufficient wallet balance: Current = %.2f, Required = %.2f", user.getWalletBalance(), amount), user.getId(), merchant.getId());
                Transaction tx = new Transaction(user.getId(), merchant.getId(), amount, paymentMode, "FAILED");
                transactionRepository.save(tx);
                throw new Exception("Transaction declined. Insufficient wallet balance.");
            }

            // Debit user wallet
            double newBalance = user.getWalletBalance() - amount;
            userRepository.updateWalletBalance(user.getId(), newBalance);
            user.setWalletBalance(newBalance); // Update in-memory user reference
        } else if ("UPI".equalsIgnoreCase(paymentMode)) {
            // Simulate external bank/UPI gateway authorization
            System.out.println("Processing UPI payment request through UPI ID: " + user.getUpiId());
            // In a real system, we'd trigger a payment gateway API. Here we assume success.
        } else {
            throw new IllegalArgumentException("Unsupported payment mode: " + paymentMode);
        }

        // 4. Save successful transaction record
        Transaction tx = new Transaction(user.getId(), merchant.getId(), amount, paymentMode, "SUCCESS");
        tx = transactionRepository.save(tx);

        // 5. Log audit trail
        logAudit("PAYMENT_SUCCESS", String.format("Successfully processed payment of %.2f INR via %s", amount, paymentMode), user.getId(), merchant.getId());

        return tx;
    }

    public Transaction initiateUPIPayment(User user, Merchant merchant, double amount) throws Exception {
        // 1. Verify user status
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            logAudit("PAYMENT_FAILED", "User account is inactive: " + user.getMobileNumber(), user.getId(), merchant.getId());
            throw new Exception("Customer account is suspended or inactive");
        }

        // 2. Verify daily transaction limit
        String limitStr = settingRepository.getByKey("daily_transaction_limit", "50000.00");
        double dailyLimit = Double.parseDouble(limitStr);
        double todayTotal = transactionRepository.getUserDailyTotal(user.getId());

        if (todayTotal + amount > dailyLimit) {
            logAudit("PAYMENT_FAILED", String.format("Daily limit exceeded. Today total: %.2f, Attempted: %.2f, Limit: %.2f", todayTotal, amount, dailyLimit), user.getId(), merchant.getId());
            Transaction tx = new Transaction(user.getId(), merchant.getId(), amount, "UPI", "FAILED");
            transactionRepository.save(tx);
            throw new Exception(String.format("Transaction declined. Daily spending limit of %.2f INR exceeded.", dailyLimit));
        }

        // 3. Initiate Cashfree Order
        CashfreeGateway.OrderResponse response = cashfreeGateway.createOrder(amount, user.getFullName(), user.getMobileNumber());
        
        // 4. Trigger UPI Collect
        cashfreeGateway.triggerUPICollect(response.paymentSessionId, user.getUpiId());

        // 5. Save pending transaction
        Transaction tx = new Transaction(user.getId(), merchant.getId(), amount, "UPI", "PENDING");
        tx.setExternalTxnId(response.orderId);
        tx = transactionRepository.save(tx);

        logAudit("PAYMENT_PENDING", String.format("Initiated UPI Collect of %.2f INR to %s", amount, user.getUpiId()), user.getId(), merchant.getId());

        return tx;
    }

    public void finalizeUPIPayment(Transaction tx, String status, String message) throws SQLException {
        tx.setTransactionStatus(status);
        
        // Save the updated status to the DB by writing a custom update query since save() is insert only.
        String query = "UPDATE transactions SET transaction_status = ? WHERE id = ?";
        try (java.sql.Connection conn = DatabaseConnection.getConnection();
             java.sql.PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, status);
            stmt.setInt(2, tx.getId());
            stmt.executeUpdate();
        }

        if ("SUCCESS".equalsIgnoreCase(status)) {
            logAudit("PAYMENT_SUCCESS", "UPI Payment confirmed: " + message, tx.getUserId(), tx.getMerchantId());
        } else {
            logAudit("PAYMENT_FAILED", "UPI Payment failed/cancelled: " + message, tx.getUserId(), tx.getMerchantId());
        }
    }

    public CashfreeGateway getCashfreeGateway() {
        return cashfreeGateway;
    }

    private void logAudit(String eventType, String description, Integer userId, Integer merchantId) {
        try {
            AuditLog log = new AuditLog(eventType, description, userId, merchantId, "Sonix RGB Camera & SM2 Chip");
            auditLogRepository.save(log);
        } catch (SQLException e) {
            System.err.println("Failed to write payment audit log: " + e.getMessage());
        }
    }
}
