package org.example.smartpay.model;

import java.sql.Timestamp;

public class AuditLog {
    private int id;
    private String eventType;
    private String eventDescription;
    private Integer userId; // Nullable
    private Integer merchantId; // Nullable
    private String deviceInfo;
    private Timestamp createdAt;

    public AuditLog() {}

    public AuditLog(String eventType, String eventDescription, Integer userId, Integer merchantId, String deviceInfo) {
        this.eventType = eventType;
        this.eventDescription = eventDescription;
        this.userId = userId;
        this.merchantId = merchantId;
        this.deviceInfo = deviceInfo;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getEventDescription() { return eventDescription; }
    public void setEventDescription(String eventDescription) { this.eventDescription = eventDescription; }

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }

    public Integer getMerchantId() { return merchantId; }
    public void setMerchantId(Integer merchantId) { this.merchantId = merchantId; }

    public String getDeviceInfo() { return deviceInfo; }
    public void setDeviceInfo(String deviceInfo) { this.deviceInfo = deviceInfo; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return "AuditLog{" +
                "id=" + id +
                ", eventType='" + eventType + '\'' +
                ", userId=" + userId +
                ", merchantId=" + merchantId +
                ", deviceInfo='" + deviceInfo + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
