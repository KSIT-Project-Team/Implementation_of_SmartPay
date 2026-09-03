package org.example.smartpay.model;

import java.sql.Timestamp;

public class Transaction {
    private int id;
    private int userId;
    private int merchantId;
    private double amount;
    private String paymentMode; // WALLET or UPI
    private String transactionStatus; // SUCCESS or FAILED
    private Timestamp transactionTime;
    private String externalTxnId; // Cashfree Order ID

    // Joins/Extra Info for convenience in display tables
    private String userFullName;
    private String merchantName;

    public Transaction() {}

    public Transaction(int userId, int merchantId, double amount, String paymentMode, String transactionStatus) {
        this.userId = userId;
        this.merchantId = merchantId;
        this.amount = amount;
        this.paymentMode = paymentMode;
        this.transactionStatus = transactionStatus;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getMerchantId() { return merchantId; }
    public void setMerchantId(int merchantId) { this.merchantId = merchantId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getPaymentMode() { return paymentMode; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }

    public String getTransactionStatus() { return transactionStatus; }
    public void setTransactionStatus(String transactionStatus) { this.transactionStatus = transactionStatus; }

    public Timestamp getTransactionTime() { return transactionTime; }
    public void setTransactionTime(Timestamp transactionTime) { this.transactionTime = transactionTime; }

    public String getExternalTxnId() { return externalTxnId; }
    public void setExternalTxnId(String externalTxnId) { this.externalTxnId = externalTxnId; }

    public String getUserFullName() { return userFullName; }
    public void setUserFullName(String userFullName) { this.userFullName = userFullName; }

    public String getMerchantName() { return merchantName; }
    public void setMerchantName(String merchantName) { this.merchantName = merchantName; }

    @Override
    public String toString() {
        return "Transaction{" +
                "id=" + id +
                ", userId=" + userId +
                ", merchantId=" + merchantId +
                ", amount=" + amount +
                ", paymentMode='" + paymentMode + '\'' +
                ", transactionStatus='" + transactionStatus + '\'' +
                ", transactionTime=" + transactionTime +
                ", externalTxnId='" + externalTxnId + '\'' +
                '}';
    }
}
