package com.tamam.app.ui;

import android.os.SystemClock;

/**
 * Remembers which family-only areas have been unlocked with the PIN.
 * Each area is unlocked on its own: the PIN entered for Medicines does not open
 * Settings, and the PIN entered for Settings does not open Medicines.
 */
public final class FamilySession {

    public enum Area {
        MEDICINES,
        SETTINGS
    }

    private static final long BACKGROUND_LIMIT = 60_000L;

    private static boolean medicinesUnlocked;
    private static boolean settingsUnlocked;
    private static boolean awaitingResult;
    private static long pausedAt;

    private FamilySession() {
    }

    public static boolean isUnlocked(Area area) {
        return area == Area.MEDICINES ? medicinesUnlocked : settingsUnlocked;
    }

    public static void unlock(Area area) {
        if (area == Area.MEDICINES) {
            medicinesUnlocked = true;
        } else {
            settingsUnlocked = true;
        }
    }

    public static void lock() {
        medicinesUnlocked = false;
        settingsUnlocked = false;
    }

    public static void expectResult() {
        awaitingResult = true;
    }

    static void onScreenStarted() {
        if (!awaitingResult && pausedAt > 0
                && SystemClock.elapsedRealtime() - pausedAt > BACKGROUND_LIMIT) {
            lock();
        }
    }

    static void onScreenResumed() {
        awaitingResult = false;
    }

    static void onScreenPaused() {
        pausedAt = SystemClock.elapsedRealtime();
    }
}
