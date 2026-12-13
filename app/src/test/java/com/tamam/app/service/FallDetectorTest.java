package com.tamam.app.service;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FallDetectorTest {

    private static final long STEP = 20;
    private static final float REST = 9.8f;

    private final FallDetector detector =
            new FallDetector(FallConfig.IMPACT_MEDIUM_SENSITIVITY);
    private long time;

    @Test
    public void fallFollowedByStillnessIsDetected() {
        assertTrue(fall(detector, 31f));
    }

    @Test
    public void walkingIsIgnored() {
        boolean detected = false;
        for (int step = 0; step < 500; step++) {
            float magnitude = REST + 4f * (float) Math.sin(step / 4.0);
            detected |= sample(detector, magnitude);
        }
        assertFalse(detected);
    }

    @Test
    public void sittingDownHardWithoutFreeFallIsIgnored() {
        assertFalse(feed(detector, REST, 500)
                | feed(detector, 32f, 40)
                | feed(detector, REST, 4_000));
    }

    @Test
    public void veryShortDropIsIgnored() {
        assertFalse(feed(detector, 1f, 40)
                | feed(detector, 32f, 40)
                | feed(detector, REST, 4_000));
    }

    @Test
    public void droppedPhoneThatIsPickedUpIsIgnored() {
        assertFalse(feed(detector, 1f, 200)
                | feed(detector, 32f, 40)
                | feed(detector, REST, 1_000)
                | feed(detector, 15f, 200)
                | feed(detector, REST, 4_000));
    }

    @Test
    public void lateImpactIsIgnored() {
        assertFalse(feed(detector, 1f, 200)
                | feed(detector, REST, 1_500)
                | feed(detector, 32f, 40)
                | feed(detector, REST, 4_000));
    }

    @Test
    public void sensitivityChangesTheImpactThreshold() {
        assertFalse(fall(new FallDetector(FallConfig.IMPACT_LOW_SENSITIVITY), 25f));
        assertFalse(fall(new FallDetector(FallConfig.IMPACT_MEDIUM_SENSITIVITY), 25f));
        assertTrue(fall(new FallDetector(FallConfig.IMPACT_HIGH_SENSITIVITY), 25f));
    }

    @Test
    public void secondFallInsideTheCooldownIsIgnored() {
        assertTrue(fall(detector, 31f));
        assertFalse(fall(detector, 31f));

        time += FallConfig.COOLDOWN_MILLIS;

        assertTrue(fall(detector, 31f));
    }

    private boolean fall(FallDetector target, float impact) {
        return feed(target, REST, 500)
                | feed(target, 1f, 200)
                | feed(target, impact, 40)
                | feed(target, REST, 4_000);
    }

    private boolean feed(FallDetector target, float magnitude, long duration) {
        boolean detected = false;
        for (long passed = 0; passed < duration; passed += STEP) {
            detected |= sample(target, magnitude);
        }
        return detected;
    }

    private boolean sample(FallDetector target, float magnitude) {
        time += STEP;
        return target.onSample(time, 0, 0, magnitude);
    }
}
