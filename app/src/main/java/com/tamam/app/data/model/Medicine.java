package com.tamam.app.data.model;

import java.util.ArrayList;
import java.util.List;

public class Medicine {

    private long id;
    private String name;
    private String dosage;
    private String notes;
    private String startDate;
    private String endDate;
    private boolean active = true;
    private long createdAt;
    private List<MedicineSchedule> schedules = new ArrayList<>();

    public Medicine() {
    }

    public Medicine(String name, String dosage, String startDate) {
        this.name = name;
        this.dosage = dosage;
        this.startDate = startDate;
        this.createdAt = System.currentTimeMillis();
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public List<MedicineSchedule> getSchedules() {
        return schedules;
    }

    public void setSchedules(List<MedicineSchedule> schedules) {
        this.schedules = schedules;
    }
}
