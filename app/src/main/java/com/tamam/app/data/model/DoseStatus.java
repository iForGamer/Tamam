package com.tamam.app.data.model;

public enum DoseStatus {
    PENDING,
    TAKEN,
    SNOOZED,
    MISSED,
    SKIPPED;

    public boolean isOpen() {
        return this == PENDING || this == SNOOZED;
    }
}
