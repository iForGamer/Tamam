package com.tamam.app.util;

public class PinManager {

    public static final int MAX_ATTEMPTS = 5;
    public static final long LOCK_MILLIS = 30_000L;

    public enum Result {
        CORRECT,
        WRONG,
        LOCKED
    }

    private final Prefs prefs;

    public PinManager(Prefs prefs) {
        this.prefs = prefs;
    }

    public boolean hasPin() {
        return prefs.getPinHash() != null;
    }

    public void setPin(String pin) {
        String salt = PinHasher.newSalt();
        prefs.setPin(PinHasher.hash(pin, salt), salt);
        prefs.setPinFailCount(0);
        prefs.setPinLockedUntil(0);
    }

    public long lockedMillisLeft(long now) {
        return Math.max(0, prefs.getPinLockedUntil() - now);
    }

    public Result check(String pin, long now) {
        if (lockedMillisLeft(now) > 0) {
            return Result.LOCKED;
        }
        if (PinHasher.hash(pin, prefs.getPinSalt()).equals(prefs.getPinHash())) {
            prefs.setPinFailCount(0);
            return Result.CORRECT;
        }
        int failures = prefs.getPinFailCount() + 1;
        if (failures >= MAX_ATTEMPTS) {
            prefs.setPinFailCount(0);
            prefs.setPinLockedUntil(now + LOCK_MILLIS);
            return Result.LOCKED;
        }
        prefs.setPinFailCount(failures);
        return Result.WRONG;
    }
}
