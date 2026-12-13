package com.tamam.app.data.model;

public class MedicineSchedule {

    public static final int EVERY_DAY = 127;

    private long id;
    private long medicineId;
    private String timeOfDay;
    private int daysMask = EVERY_DAY;

    public MedicineSchedule() {
    }

    public MedicineSchedule(String timeOfDay, int daysMask) {
        this.timeOfDay = timeOfDay;
        this.daysMask = daysMask;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getMedicineId() {
        return medicineId;
    }

    public void setMedicineId(long medicineId) {
        this.medicineId = medicineId;
    }

    public String getTimeOfDay() {
        return timeOfDay;
    }

    public void setTimeOfDay(String timeOfDay) {
        this.timeOfDay = timeOfDay;
    }

    public int getDaysMask() {
        return daysMask;
    }

    public void setDaysMask(int daysMask) {
        this.daysMask = daysMask;
    }
}
