package org.example.smartpay.model;

import java.sql.Timestamp;

public class AdminLog {
    private int id;
    private String adminName;
    private String actionType;
    private String actionDetails;
    private Timestamp createdAt;

    public AdminLog() {}

    public AdminLog(String adminName, String actionType, String actionDetails) {
        this.adminName = adminName;
        this.actionType = actionType;
        this.actionDetails = actionDetails;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getAdminName() { return adminName; }
    public void setAdminName(String adminName) { this.adminName = adminName; }

    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }

    public String getActionDetails() { return actionDetails; }
    public void setActionDetails(String actionDetails) { this.actionDetails = actionDetails; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return "AdminLog{" +
                "id=" + id +
                ", adminName='" + adminName + '\'' +
                ", actionType='" + actionType + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
