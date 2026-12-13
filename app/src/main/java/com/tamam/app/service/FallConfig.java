package com.tamam.app.service;

public final class FallConfig {

    public static final double GRAVITY = 9.8;
    public static final double FREE_FALL_LIMIT = 3.0;
    public static final long FREE_FALL_MIN_MILLIS = 80;
    public static final long IMPACT_WINDOW_MILLIS = 1_000;
    public static final double IMPACT_LOW_SENSITIVITY = 35;
    public static final double IMPACT_MEDIUM_SENSITIVITY = 28;
    public static final double IMPACT_HIGH_SENSITIVITY = 22;
    public static final long SETTLE_MILLIS = 500;
    public static final long STILLNESS_MILLIS = 2_000;
    public static final double STILLNESS_TOLERANCE = 2.0;
    public static final long COOLDOWN_MILLIS = 60_000;
    public static final long COUNTDOWN_MILLIS = 30_000;

    private FallConfig() {
    }
}
