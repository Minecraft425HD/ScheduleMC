package de.rolandsw.schedulemc.vehicle;

import de.rolandsw.schedulemc.vehicle.vehicle.VehicleOwnershipTracker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VehiclePlateTest {

    @BeforeAll
    static void initTestEnvironment() {
        de.rolandsw.schedulemc.test.TestEnvironment.init();
    }

    private static Player player(String name) {
        Player player = mock(Player.class);
        when(player.getUUID()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn(Component.literal(name));
        return player;
    }

    @Test
    @DisplayName("plate prefix is the first three letters of the name")
    void prefix() {
        assertThat(VehicleOwnershipTracker.platePrefix("Dev")).isEqualTo("DEV");
        assertThat(VehicleOwnershipTracker.platePrefix("Ärger_99")).isEqualTo("ARG");
        assertThat(VehicleOwnershipTracker.platePrefix("x1")).isEqualTo("XXX");
    }

    @Test
    @DisplayName("players with the same prefix never get the same plate")
    void playerPlates() {
        VehicleOwnershipTracker tracker = new VehicleOwnershipTracker();
        Player first = player("Minna");
        Player second = player("Minh");
        assertThat(tracker.nextPlate(first)).isEqualTo("MIN-001");
        assertThat(tracker.nextPlate(first)).isEqualTo("MIN-002");
        assertThat(tracker.nextPlate(second)).isEqualTo("MIN-011");
    }

    @Test
    @DisplayName("police and ambulance get their own state plates, also after loading")
    void statePlates() {
        VehicleOwnershipTracker tracker = new VehicleOwnershipTracker();
        assertThat(tracker.nextStatePlate(VehicleType.POLICE_CAR)).isEqualTo("ST-P 001");
        assertThat(tracker.nextStatePlate(VehicleType.POLICE_CAR)).isEqualTo("ST-P 002");
        assertThat(tracker.nextStatePlate(VehicleType.AMBULANCE)).isEqualTo("ST-R 001");
        VehicleOwnershipTracker loaded = new VehicleOwnershipTracker(tracker.save(new CompoundTag()));
        assertThat(loaded.nextStatePlate(VehicleType.POLICE_CAR)).isEqualTo("ST-P 003");
        assertThat(loaded.nextStatePlate(VehicleType.AMBULANCE)).isEqualTo("ST-R 002");
    }
}
