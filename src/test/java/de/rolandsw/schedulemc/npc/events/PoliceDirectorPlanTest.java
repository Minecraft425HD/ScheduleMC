package de.rolandsw.schedulemc.npc.events;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PoliceDirectorPlan")
class PoliceDirectorPlanTest {

    @Test
    void unitsFollowTheStarTable() {
        assertEquals(0, PoliceDirectorPlan.desiredUnits(0, 1.0));
        assertEquals(2, PoliceDirectorPlan.desiredUnits(1, 1.0));
        assertEquals(4, PoliceDirectorPlan.desiredUnits(2, 1.0));
        assertEquals(6, PoliceDirectorPlan.desiredUnits(3, 1.0));
        assertEquals(8, PoliceDirectorPlan.desiredUnits(4, 1.0));
        assertEquals(12, PoliceDirectorPlan.desiredUnits(5, 1.0));
        assertEquals(12, PoliceDirectorPlan.desiredUnits(9, 1.0));
        assertEquals(24, PoliceDirectorPlan.desiredUnits(5, 2.0));
        assertEquals(1, PoliceDirectorPlan.desiredUnits(1, 0.25));
    }

    @Test
    void stationUnitsAreUsedBeforeSpawning() {
        PoliceDirectorPlan.Plan p = PoliceDirectorPlan.plan(6, 1, 3, 0, 24);
        assertEquals(3, p.assignExisting());
        assertEquals(PoliceDirectorPlan.MAX_SPAWNS_PER_CYCLE, p.spawn());
    }

    @Test
    void nothingIsNeededWhenEnoughAreAssigned() {
        PoliceDirectorPlan.Plan p = PoliceDirectorPlan.plan(4, 4, 5, 0, 24);
        assertEquals(0, p.assignExisting());
        assertEquals(0, p.spawn());
    }

    @Test
    void globalCapLimitsSpawning() {
        assertEquals(1, PoliceDirectorPlan.plan(12, 0, 0, 23, 24).spawn());
        assertEquals(0, PoliceDirectorPlan.plan(12, 0, 0, 24, 24).spawn());
        assertEquals(0, PoliceDirectorPlan.plan(12, 0, 0, 40, 24).spawn());
    }

    @Test
    void patrolsOfWantedTargetsStayUnlessStuck() {
        assertFalse(PoliceDirectorPlan.shouldDespawn(true, 0, 100, true));
        assertTrue(PoliceDirectorPlan.shouldDespawn(true, 0, PoliceDirectorPlan.STUCK_DISTANCE + 1, false));
    }

    @Test
    void unneededPatrolsVanishOutOfSightOrAfterThreeMinutes() {
        assertFalse(PoliceDirectorPlan.shouldDespawn(false, 10, 100, true));
        assertTrue(PoliceDirectorPlan.shouldDespawn(false, 10, 100, false));
        assertFalse(PoliceDirectorPlan.shouldDespawn(false, 10, 10, false));
        assertTrue(PoliceDirectorPlan.shouldDespawn(false, PoliceDirectorPlan.FORCE_DESPAWN_TICKS, 5, true));
    }

    @org.junit.jupiter.api.Test
    void swatSpawnRespectsNeedRateAndCap() {
        assertEquals(2, PoliceDirectorPlan.swatSpawn(4, 0, 0, 24));
        assertEquals(1, PoliceDirectorPlan.swatSpawn(2, 1, 0, 24));
        assertEquals(0, PoliceDirectorPlan.swatSpawn(2, 2, 0, 24));
        assertEquals(1, PoliceDirectorPlan.swatSpawn(4, 0, 23, 24));
        assertEquals(0, PoliceDirectorPlan.swatSpawn(4, 0, 24, 24));
    }
}
