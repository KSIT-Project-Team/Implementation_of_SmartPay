package org.example.smartpay.model;

import java.sql.Timestamp;

public class User {
    private int id;
    private String fullName;
    private String mobileNumber;
    private String upiId;
    private String encryptedVeinTemplate;
    private double walletBalance;
    private Timestamp createdAt;
    private String status;

    public User() {}

    public User(String fullName, String mobileNumber, String upiId, String encryptedVeinTemplate, double walletBalance, String status) {
        this.fullName = fullName;
        this.mobileNumber = mobileNumber;
        this.upiId = upiId;
        this.encryptedVeinTemplate = encryptedVeinTemplate;
        this.walletBalance = walletBalance;
        this.status = status;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getMobileNumber() { return mobileNumber; }
    public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

    public String getUpiId() { return upiId; }
    public void setUpiId(String upiId) { this.upiId = upiId; }

    public String getEncryptedVeinTemplate() { return encryptedVeinTemplate; }
    public void setEncryptedVeinTemplate(String encryptedVeinTemplate) { this.encryptedVeinTemplate = encryptedVeinTemplate; }

    public double getWalletBalance() { return walletBalance; }
    public void setWalletBalance(double walletBalance) { this.walletBalance = walletBalance; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", fullName='" + fullName + '\'' +
                ", mobileNumber='" + mobileNumber + '\'' +
                ", upiId='" + upiId + '\'' +
                ", walletBalance=" + walletBalance +
                ", status='" + status + '\'' +
                '}';
    }
}
