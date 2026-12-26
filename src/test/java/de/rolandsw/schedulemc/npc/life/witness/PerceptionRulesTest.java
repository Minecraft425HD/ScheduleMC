package de.rolandsw.schedulemc.npc.life.witness;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PerceptionRules")
class PerceptionRulesTest {

    @Test
    void nightStartsAt13000AndEndsAt23000() {
        assertFalse(PerceptionRules.isNight(6000));
        assertTrue(PerceptionRules.isNight(13000));
        assertTrue(PerceptionRules.isNight(22999));
        assertFalse(PerceptionRules.isNight(23000));
        assertTrue(PerceptionRules.isNight(24000 + 14000));
    }

    @Test
    void sightRangeDependsOnNightAndRain() {
        assertEquals(40.0, PerceptionRules.sightRange(false, false));
        assertEquals(25.0, PerceptionRules.sightRange(true, false));
        assertEquals(32.0, PerceptionRules.sightRange(false, true), 1e-9);
        assertEquals(20.0, PerceptionRules.sightRange(true, true), 1e-9);
    }

    @Test
    void noLineOfSightMeansNoSight() {
        assertFalse(PerceptionRules.canSee(2, 0, false, false, false));
    }

    @Test
    void closeRangeSeesInAnyDirection() {
        assertTrue(PerceptionRules.canSee(8, 180, true, true, true));
        assertFalse(PerceptionRules.canSee(8.5, 180, true, false, false));
    }

    @Test
    void farAwayNeedsTheViewCone() {
        assertTrue(PerceptionRules.canSee(30, 60, true, false, false));
        assertFalse(PerceptionRules.canSee(30, 61, true, false, false));
        assertFalse(PerceptionRules.canSee(41, 0, true, false, false));
        assertFalse(PerceptionRules.canSee(26, 0, true, true, false));
    }

    @Test
    void hearingRangesMatchThePlan() {
        assertEquals(60, PerceptionRules.Noise.GUNSHOT.hearingRange());
        assertEquals(15, PerceptionRules.Noise.SILENCED_SHOT.hearingRange());
        assertEquals(100, PerceptionRules.Noise.EXPLOSION.hearingRange());
        assertEquals(20, PerceptionRules.Noise.BRAWL.hearingRange());
        assertTrue(PerceptionRules.canHear(PerceptionRules.Noise.GUNSHOT, 59));
        assertFalse(PerceptionRules.canHear(PerceptionRules.Noise.SILENCED_SHOT, 16));
    }
}
