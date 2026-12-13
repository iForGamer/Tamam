package com.tamam.app.alarm;

public final class BatteryRules {

    private BatteryRules() {
    }

    public static boolean shouldAlert(int percent, boolean charging, int threshold,
                                      boolean alreadySent) {
        return !alreadySent && !charging && percent <= threshold;
    }

    public static boolean shouldRearm(int percent, boolean charging, int threshold) {
        return charging || percent > threshold;
    }
}
