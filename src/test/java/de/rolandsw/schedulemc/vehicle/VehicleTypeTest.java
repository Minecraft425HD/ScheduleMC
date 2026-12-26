package de.rolandsw.schedulemc.vehicle;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class VehicleTypeTest {

    @Test
    @DisplayName("17 vehicles with unique lowercase ids that can be looked up")
    void ids() {
        assertThat(VehicleType.values()).hasSize(17);
        for (VehicleType type : VehicleType.values()) {
            assertThat(type.id).isEqualTo(type.id.toLowerCase());
            assertThat(VehicleType.byId(type.id)).isSameAs(type);
        }
        assertThat(VehicleType.byId("limousine")).isNull();
    }

    @Test
    @DisplayName("better motors are faster, the sports car is the fastest with 54 km/h")
    void speeds() {
        for (VehicleType type : VehicleType.values()) {
            assertThat(type.topSpeedKmh(1)).isLessThan(type.topSpeedKmh(2));
            assertThat(type.topSpeedKmh(2)).isLessThan(type.topSpeedKmh(3));
            assertThat(type.topSpeedKmh(3)).isLessThanOrEqualTo(VehicleType.SPORTS_CAR.topSpeedKmh(3));
        }
        assertThat(VehicleType.SPORTS_CAR.topSpeedKmh(3)).isEqualTo(54);
        // Stufen außerhalb 1 bis 3 werden begrenzt
        assertThat(VehicleType.SPORTS_CAR.topSpeedKmh(9)).isEqualTo(54);
        assertThat(VehicleType.SPORTS_CAR.topSpeedKmh(0)).isEqualTo(40);
    }

    @Test
    @DisplayName("police car and ambulance are not for sale and cannot be painted")
    void stateVehicles() {
        assertThat(Arrays.stream(VehicleType.values()).filter(t -> t.sale == null))
                .containsExactly(VehicleType.POLICE_CAR, VehicleType.AMBULANCE);
        for (VehicleType type : VehicleType.values()) {
            assertThat(type.isStateVehicle()).isEqualTo(type.sale == null);
            assertThat(type.isPaintable()).isEqualTo(!type.isStateVehicle());
        }
    }

    @Test
    @DisplayName("prices go from 3,000 to 75,000 and every vehicle is scarce")
    void prices() {
        for (VehicleType type : VehicleType.values()) {
            if (type.sale == null) continue;
            assertThat(type.sale.price()).isBetween(3000, 75000);
            assertThat(type.sale.perDay()).isBetween(1, 2);
            assertThat(type.sale.perWeek()).isBetween(type.sale.perDay(), 6);
        }
        assertThat(VehicleType.MOTORCYCLE.sale.price()).isEqualTo(3000);
        assertThat(VehicleType.AIRPLANE.sale.price()).isEqualTo(75000);
    }

    @Test
    @DisplayName("boat and airplane take no tires")
    void tires() {
        assertThat(VehicleType.MOTORBOAT.tires).isEqualTo(VehicleType.TireFamily.NONE);
        assertThat(VehicleType.AIRPLANE.tires).isEqualTo(VehicleType.TireFamily.NONE);
        assertThat(VehicleType.SMALL_CAR.tires).isEqualTo(VehicleType.TireFamily.ROAD);
        assertThat(VehicleType.SUV.tires).isEqualTo(VehicleType.TireFamily.OFFROAD);
    }
}
