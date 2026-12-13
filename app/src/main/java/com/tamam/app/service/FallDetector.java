package com.tamam.app.service;

public class FallDetector {

    private enum Phase {
        WATCHING,
        FREE_FALL,
        AWAITING_IMPACT,
        SETTLING,
        CHECKING_STILLNESS
    }

    private final double impactThreshold;
    private Phase phase = Phase.WATCHING;
    private long phaseStartedAt;
    private long ignoreUntil = Long.MIN_VALUE;

    public FallDetector(double impactThreshold) {
        this.impactThreshold = impactThreshold;
    }

    public boolean onSample(long timeMillis, float x, float y, float z) {
        if (timeMillis < ignoreUntil) {
            return false;
        }
        double magnitude = Math.sqrt(x * x + y * y + z * z);
        switch (phase) {
            case WATCHING:
                if (magnitude < FallConfig.FREE_FALL_LIMIT) {
                    enter(Phase.FREE_FALL, timeMillis);
                }
                return false;
            case FREE_FALL:
                if (magnitude >= FallConfig.FREE_FALL_LIMIT) {
                    if (elapsed(timeMillis) >= FallConfig.FREE_FALL_MIN_MILLIS) {
                        enter(Phase.AWAITING_IMPACT, timeMillis);
                        checkImpact(timeMillis, magnitude);
                    } else {
                        enter(Phase.WATCHING, timeMillis);
                    }
                }
                return false;
            case AWAITING_IMPACT:
                checkImpact(timeMillis, magnitude);
                return false;
            case SETTLING:
                if (elapsed(timeMillis) >= FallConfig.SETTLE_MILLIS) {
                    enter(Phase.CHECKING_STILLNESS, timeMillis);
                }
                return false;
            default:
                return checkStillness(timeMillis, magnitude);
        }
    }

    private void checkImpact(long timeMillis, double magnitude) {
        if (magnitude > impactThreshold) {
            enter(Phase.SETTLING, timeMillis);
        } else if (elapsed(timeMillis) > FallConfig.IMPACT_WINDOW_MILLIS) {
            enter(Phase.WATCHING, timeMillis);
        }
    }

    private boolean checkStillness(long timeMillis, double magnitude) {
        if (Math.abs(magnitude - FallConfig.GRAVITY) > FallConfig.STILLNESS_TOLERANCE) {
            enter(Phase.WATCHING, timeMillis);
            return false;
        }
        if (elapsed(timeMillis) < FallConfig.STILLNESS_MILLIS) {
            return false;
        }
        enter(Phase.WATCHING, timeMillis);
        ignoreUntil = timeMillis + FallConfig.COOLDOWN_MILLIS;
        return true;
    }

    private void enter(Phase next, long timeMillis) {
        phase = next;
        phaseStartedAt = timeMillis;
    }

    private long elapsed(long timeMillis) {
        return timeMillis - phaseStartedAt;
    }
}
