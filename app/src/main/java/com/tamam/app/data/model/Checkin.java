package com.tamam.app.data.model;

public class Checkin {

    private long id;
    private String day;
    private CheckinStatus status = CheckinStatus.PENDING;
    private long checkedInAt;
    private long alertSentAt;
    private long deadlineAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getDay() {
        return day;
    }

    public void setDay(String day) {
        this.day = day;
    }

    public CheckinStatus getStatus() {
        return status;
    }

    public void setStatus(CheckinStatus status) {
        this.status = status;
    }

    public long getCheckedInAt() {
        return checkedInAt;
    }

    public void setCheckedInAt(long checkedInAt) {
        this.checkedInAt = checkedInAt;
    }

    public long getAlertSentAt() {
        return alertSentAt;
    }

    public void setAlertSentAt(long alertSentAt) {
        this.alertSentAt = alertSentAt;
    }

    public long getDeadlineAt() {
        return deadlineAt;
    }

    public void setDeadlineAt(long deadlineAt) {
        this.deadlineAt = deadlineAt;
    }

    public boolean isLate() {
        return status == CheckinStatus.CHECKED_IN && checkedInAt > deadlineAt;
    }
}
