package de.rolandsw.schedulemc.lock;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CodeAttemptLimiterTest {

    private final UUID player = UUID.randomUUID();

    @Test
    void waitsBetweenAttemptsAndLocksAfterFiveFailures() {
        CodeAttemptLimiter limiter = new CodeAttemptLimiter();
        long now = 100;
        assertTrue(limiter.mayTry(player, now));
        limiter.record(player, now, false);
        assertFalse(limiter.mayTry(player, now + 1));
        for (int i = 1; i < CodeAttemptLimiter.MAX_FAILURES; i++) {
            now += CodeAttemptLimiter.MIN_GAP_TICKS;
            assertTrue(limiter.mayTry(player, now));
            limiter.record(player, now, false);
        }
        assertFalse(limiter.mayTry(player, now + CodeAttemptLimiter.MIN_GAP_TICKS));
        assertTrue(limiter.mayTry(player, now + CodeAttemptLimiter.LOCKOUT_TICKS));
    }

    @Test
    void correctCodeClearsTheCounter() {
        CodeAttemptLimiter limiter = new CodeAttemptLimiter();
        limiter.record(player, 0, false);
        limiter.record(player, 20, true);
        assertTrue(limiter.mayTry(player, 21));
    }

    @Test
    void timeFromAnotherWorldDoesNotLockForever() {
        CodeAttemptLimiter limiter = new CodeAttemptLimiter();
        limiter.record(player, 1_000_000, false);
        assertTrue(limiter.mayTry(player, 5));
    }
}
