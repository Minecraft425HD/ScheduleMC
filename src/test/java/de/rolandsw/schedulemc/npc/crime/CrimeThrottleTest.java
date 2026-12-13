package de.rolandsw.schedulemc.npc.crime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CrimeThrottle")
class CrimeThrottleTest {

    @Test
    void cooldownBlocksUntilElapsed() {
        CrimeThrottle t = new CrimeThrottle();
        assertTrue(t.tryAcquire("a", 100, 50));
        assertFalse(t.tryAcquire("a", 120, 50));
        assertTrue(t.tryAcquire("a", 150, 50));
        assertTrue(t.tryAcquire("b", 120, 50), "other key independent");
    }

    @Test
    void attemptsTriggerAtThresholdInsideWindow() {
        CrimeThrottle t = new CrimeThrottle();
        assertFalse(t.recordAttempt("v", 0, 100, 3));
        assertFalse(t.recordAttempt("v", 40, 100, 3));
        assertTrue(t.recordAttempt("v", 80, 100, 3));
        // Zaehler wurde zurueckgesetzt
        assertFalse(t.recordAttempt("v", 90, 100, 3));
    }

    @Test
    void oldAttemptsExpire() {
        CrimeThrottle t = new CrimeThrottle();
        t.recordAttempt("v", 0, 100, 3);
        t.recordAttempt("v", 10, 100, 3);
        assertFalse(t.recordAttempt("v", 500, 100, 3), "first two attempts are outside the window");
    }
}
