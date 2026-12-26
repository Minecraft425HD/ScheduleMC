package de.rolandsw.schedulemc.traffic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Speed camera rules")
class SpeedRulesTest {

    @Test
    void camerasAreTwoChunksApart() {
        assertTrue(SpeedRules.tooClose(0, 0, 0, 0));
        assertTrue(SpeedRules.tooClose(0, 0, 1, -1));
        assertFalse(SpeedRules.tooClose(0, 0, 2, 0));
        assertFalse(SpeedRules.tooClose(0, 0, 1, 2));
    }

    @Test
    void slightlyOverTheLimitIsTolerated() {
        assertFalse(SpeedRules.speeding(0.52, 0.5));
        assertTrue(SpeedRules.speeding(0.6, 0.5));
    }

    @Test
    void everyTenthOffenceMeansJail() {
        assertFalse(SpeedRules.jailed(1));
        assertFalse(SpeedRules.jailed(9));
        assertTrue(SpeedRules.jailed(10));
        assertFalse(SpeedRules.jailed(11));
        assertTrue(SpeedRules.jailed(20));
    }

    @Test
    void speedIsShownInKmh() {
        assertEquals(36, SpeedRules.kmh(0.5));
    }
}
