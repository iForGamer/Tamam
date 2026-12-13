package com.tamam.app.backup;

import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.Contact;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.SeniorProfile;
import com.tamam.app.util.DateUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BackupData {

    long createdAt;
    SeniorProfile senior;
    List<Contact> contacts = new ArrayList<>();
    List<Medicine> medicines = new ArrayList<>();
    List<DoseLog> doses = new ArrayList<>();
    List<Checkin> checkins = new ArrayList<>();
    List<AlertLog> alerts = new ArrayList<>();
    BackupSettings settings = new BackupSettings();

    public List<Contact> getContacts() {
        return contacts;
    }

    public List<Medicine> getMedicines() {
        return medicines;
    }

    public List<DoseLog> getDoses() {
        return doses;
    }

    public List<Checkin> getCheckins() {
        return checkins;
    }

    public List<AlertLog> getAlerts() {
        return alerts;
    }

    public int countHistoryDays() {
        Set<String> days = new HashSet<>();
        for (Checkin checkin : checkins) {
            days.add(checkin.getDay());
        }
        for (DoseLog dose : doses) {
            days.add(DateUtils.dayOf(dose.getScheduledAt()));
        }
        return days.size();
    }
}
