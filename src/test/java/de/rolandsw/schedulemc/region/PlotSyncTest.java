package de.rolandsw.schedulemc.region;

import de.rolandsw.schedulemc.region.network.PlotSyncPacket;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlotSyncTest {

    @AfterEach
    void cleanup() {
        PlotManager.clearAllPlots();
    }

    @Test
    void snapshotKeepsRentInformationAndSurvivesCompression() throws IOException {
        UUID owner = UUID.randomUUID();
        UUID renter = UUID.randomUUID();
        PlotRegion plot = new PlotRegion("plot_sync_1", new BlockPos(0, 0, 0), new BlockPos(10, 10, 10), 100);
        plot.setOwner(owner, "Owner");
        plot.setForRent(true);
        plot.setRentPricePerDay(25);
        plot.setRenterUUID(renter.toString());
        plot.setRentEndTime(System.currentTimeMillis() + 86_400_000L);

        byte[] data = PlotSyncPacket.compress(PlotManager.toSnapshotJson(List.of(plot)));
        PlotManager.clearAllPlots();
        PlotManager.applyClientSnapshot(PlotSyncPacket.decompress(data));

        PlotRegion received = PlotManager.getPlotAt(new BlockPos(5, 5, 5));
        assertNotNull(received);
        assertEquals("plot_sync_1", received.getPlotId());
        assertEquals(renter.toString(), received.getRenterUUID());
        assertTrue(received.isRented());
        assertEquals(25, received.getRentPricePerDay());
    }

    @Test
    void applyingASnapshotReplacesOldClientData() {
        PlotRegion old = new PlotRegion("plot_old", new BlockPos(100, 0, 100), new BlockPos(110, 10, 110), 1);
        PlotManager.applyClientSnapshot(PlotManager.toSnapshotJson(List.of(old)));
        assertNotNull(PlotManager.getPlotAt(new BlockPos(105, 5, 105)));

        PlotRegion fresh = new PlotRegion("plot_new", new BlockPos(0, 0, 0), new BlockPos(5, 5, 5), 1);
        PlotManager.applyClientSnapshot(PlotManager.toSnapshotJson(List.of(fresh)));
        assertNull(PlotManager.getPlotAt(new BlockPos(105, 5, 105)));
        assertNotNull(PlotManager.getPlotAt(new BlockPos(1, 1, 1)));
    }
}
