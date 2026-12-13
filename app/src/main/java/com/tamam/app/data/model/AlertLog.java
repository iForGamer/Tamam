package com.tamam.app.data.model;

public class AlertLog {

    private long id;
    private AlertType type;
    private String day;
    private long createdAt;
    private Double latitude;
    private Double longitude;
    private String message;
    private int recipients;
    private int failedCount;
    private AlertOutcome outcome = AlertOutcome.PENDING;

    public AlertLog() {
    }

    public AlertLog(AlertType type, String day, long createdAt, String message, int recipients) {
        this.type = type;
        this.day = day;
        this.createdAt = createdAt;
        this.message = message;
        this.recipients = recipients;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public AlertType getType() {
        return type;
    }

    public void setType(AlertType type) {
        this.type = type;
    }

    public String getDay() {
        return day;
    }

    public void setDay(String day) {
        this.day = day;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getRecipients() {
        return recipients;
    }

    public void setRecipients(int recipients) {
        this.recipients = recipients;
    }

    public int getFailedCount() {
        return failedCount;
    }

    public void setFailedCount(int failedCount) {
        this.failedCount = failedCount;
    }

    public AlertOutcome getOutcome() {
        return outcome;
    }

    public void setOutcome(AlertOutcome outcome) {
        this.outcome = outcome;
    }
}
