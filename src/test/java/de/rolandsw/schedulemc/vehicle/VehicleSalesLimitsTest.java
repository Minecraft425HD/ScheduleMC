package de.rolandsw.schedulemc.vehicle;

import de.rolandsw.schedulemc.vehicle.vehicle.VehicleSalesLimits;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VehicleSalesLimitsTest {

    private final UUID dealer = UUID.randomUUID();
    private final ServerLevel level = mock(ServerLevel.class);

    @BeforeAll
    static void initTestEnvironment() {
        de.rolandsw.schedulemc.test.TestEnvironment.init();
    }

    private void day(long day) {
        MinecraftServer server = mock(MinecraftServer.class);
        when(level.getServer()).thenReturn(server);
        when(server.overworld()).thenReturn(level);
        when(level.getDayTime()).thenReturn(day * 24000L + 100);
    }

    @Test
    @DisplayName("two small cars a day, six a week, then new ones next week")
    void dailyAndWeeklyLimit() {
        VehicleSalesLimits limits = new VehicleSalesLimits();
        for (int day = 0; day < 3; day++) {
            day(day);
            assertThat(limits.remaining(level, dealer, VehicleType.SMALL_CAR)).isEqualTo(2);
            limits.record(level, dealer, VehicleType.SMALL_CAR);
            limits.record(level, dealer, VehicleType.SMALL_CAR);
            assertThat(limits.remaining(level, dealer, VehicleType.SMALL_CAR)).isZero();
        }
        day(3);
        assertThat(limits.remainingToday(level, dealer, VehicleType.SMALL_CAR)).isEqualTo(2);
        assertThat(limits.remaining(level, dealer, VehicleType.SMALL_CAR)).as("week sold out").isZero();
        day(7);
        assertThat(limits.remaining(level, dealer, VehicleType.SMALL_CAR)).isEqualTo(2);
    }

    @Test
    @DisplayName("each dealer and model counts on its own, also after loading")
    void separateCountsSurviveSaving() throws Exception {
        VehicleSalesLimits limits = new VehicleSalesLimits();
        day(0);
        limits.record(level, dealer, VehicleType.AIRPLANE);
        assertThat(limits.remaining(level, dealer, VehicleType.AIRPLANE)).isZero();
        assertThat(limits.remaining(level, dealer, VehicleType.MOTORCYCLE)).isEqualTo(2);
        assertThat(limits.remaining(level, UUID.randomUUID(), VehicleType.AIRPLANE)).isEqualTo(1);
        var load = VehicleSalesLimits.class.getDeclaredMethod("load", CompoundTag.class);
        load.setAccessible(true);
        VehicleSalesLimits loaded = (VehicleSalesLimits) load.invoke(null, limits.save(new CompoundTag()));
        assertThat(loaded.remaining(level, dealer, VehicleType.AIRPLANE)).as("sold stays sold after a restart").isZero();
    }
}
