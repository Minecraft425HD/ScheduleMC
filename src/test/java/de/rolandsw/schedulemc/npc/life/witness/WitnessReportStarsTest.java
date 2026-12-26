package de.rolandsw.schedulemc.npc.life.witness;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("WitnessReport pending stars")
class WitnessReportStarsTest {

    @Test
    void pendingStarsSurviveSaveAndLoad() {
        WitnessReport r = new WitnessReport(UUID.randomUUID(), UUID.randomUUID(), CrimeType.BURGLARY,
            new BlockPos(1, 2, 3), 100L, 1L);
        r.setPendingStars(2);
        assertEquals(2, WitnessReport.load(r.save()).getPendingStars());
    }

    @Test
    void negativeStarsAreClamped() {
        WitnessReport r = new WitnessReport(UUID.randomUUID(), UUID.randomUUID(), CrimeType.BURGLARY,
            new BlockPos(0, 0, 0), 0L, 0L);
        r.setPendingStars(-3);
        assertEquals(0, r.getPendingStars());
    }
}
