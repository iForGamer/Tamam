package com.tamam.app.data.model;

public class SeniorProfile {

    private final String fullName;
    private final String phone;
    private final String emergencyNotes;

    public SeniorProfile(String fullName, String phone, String emergencyNotes) {
        this.fullName = fullName;
        this.phone = phone;
        this.emergencyNotes = emergencyNotes;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmergencyNotes() {
        return emergencyNotes;
    }
}
