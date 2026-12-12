package de.rolandsw.schedulemc.mission;

import de.rolandsw.schedulemc.util.WorldPaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MissionTrackingStoreTest {

    @Test
    void districtCountsOnlyOncePerPlayer(@TempDir Path dir) {
        WorldPaths.initForRoot(dir);
        try {
            MissionTrackingStore.resetInstance();
            MissionTrackingStore s = MissionTrackingStore.getInstance();
            UUID a = UUID.randomUUID();
            UUID b = UUID.randomUUID();
            assertTrue(s.markDistrictVisited(a, "Downtown"));
            assertFalse(s.markDistrictVisited(a, " downtown "));
            assertTrue(s.markDistrictVisited(b, "Downtown"));
            assertTrue(s.markDistrictVisited(a, "Harbor"));
            assertFalse(s.markDistrictVisited(a, ""));
            assertEquals(2, s.getVisitedDistrictCount(a));
            assertEquals(1, s.getVisitedDistrictCount(b));
        } finally {
            MissionTrackingStore.resetInstance();
            WorldPaths.clear();
        }
    }

    @Test
    void drivenDistanceAccumulatesFractionsAndFiresPerFullKm(@TempDir Path dir) {
        WorldPaths.initForRoot(dir);
        try {
            MissionTrackingStore.resetInstance();
            MissionTrackingStore s = MissionTrackingStore.getInstance();
            UUID a = UUID.randomUUID();
            assertEquals(0, s.addDrivenDistance(a, 0.4));
            assertEquals(0, s.addDrivenDistance(a, 0.4));
            assertEquals(1, s.addDrivenDistance(a, 0.4));
            assertEquals(0.2, s.getDrivenRemainder(a), 1e-9);
            assertEquals(3, s.addDrivenDistance(a, 2.9));
            assertEquals(0, s.addDrivenDistance(a, -1));
        } finally {
            MissionTrackingStore.resetInstance();
            WorldPaths.clear();
        }
    }

    @Test
    void stateSurvivesRestart(@TempDir Path dir) {
        WorldPaths.initForRoot(dir);
        try {
            MissionTrackingStore.resetInstance();
            UUID a = UUID.randomUUID();
            MissionTrackingStore s = MissionTrackingStore.getInstance();
            s.markDistrictVisited(a, "Downtown");
            s.addDrivenDistance(a, 0.75);
            s.save();

            MissionTrackingStore.resetInstance();
            MissionTrackingStore reloaded = MissionTrackingStore.getInstance();
            reloaded.load();
            assertEquals(1, reloaded.getVisitedDistrictCount(a));
            assertFalse(reloaded.markDistrictVisited(a, "downtown"));
            assertEquals(0.75, reloaded.getDrivenRemainder(a), 1e-9);
        } finally {
            MissionTrackingStore.resetInstance();
            WorldPaths.clear();
        }
    }
}
