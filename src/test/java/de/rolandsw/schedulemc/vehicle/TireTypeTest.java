package de.rolandsw.schedulemc.vehicle;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Reifentypen: Jahreszeit, Stufen, passende Fahrzeuge und Werkstattpreise.
 */
public class TireTypeTest {

    @Test
    void seasons() {
        assertThat(TireType.STANDARD.getSeasonType()).isEqualTo(TireSeasonType.SUMMER);
        assertThat(TireType.SPORT.getSeasonType()).isEqualTo(TireSeasonType.SUMMER);
        assertThat(TireType.PREMIUM.getSeasonType()).isEqualTo(TireSeasonType.SUMMER);
        assertThat(TireType.WINTER.getSeasonType()).isEqualTo(TireSeasonType.WINTER);
        assertThat(TireType.OFFROAD_WINTER.getSeasonType()).isEqualTo(TireSeasonType.WINTER);
        assertThat(TireType.ALLSEASON.getSeasonType()).isEqualTo(TireSeasonType.ALL_SEASON);
        assertThat(TireType.OFFROAD.getSeasonType()).isEqualTo(TireSeasonType.ALL_SEASON);
        assertThat(TireType.ALLTERRAIN.getSeasonType()).isEqualTo(TireSeasonType.ALL_SEASON);
        assertThat(TireType.HEAVYDUTY.getSeasonType()).isEqualTo(TireSeasonType.ALL_SEASON);
    }

    @Test
    @DisplayName("higher stages brake and steer better")
    void stages() {
        TireType[][] families = {
                {TireType.STANDARD, TireType.SPORT, TireType.PREMIUM},
                {TireType.OFFROAD, TireType.ALLTERRAIN, TireType.HEAVYDUTY}};
        for (TireType[] family : families) {
            for (int i = 1; i < family.length; i++) {
                assertThat(family[i].brakeFactor()).isGreaterThan(family[i - 1].brakeFactor());
                assertThat(family[i].steeringFactor()).isGreaterThan(family[i - 1].steeringFactor());
            }
        }
    }

    @Test
    @DisplayName("off road tires lose less speed off road, the better the less")
    void offroad() {
        assertThat(TireType.STANDARD.offroadSpeed()).isLessThan(TireType.OFFROAD.offroadSpeed());
        assertThat(TireType.OFFROAD.offroadSpeed()).isLessThan(TireType.ALLTERRAIN.offroadSpeed());
        assertThat(TireType.ALLTERRAIN.offroadSpeed()).isLessThan(TireType.HEAVYDUTY.offroadSpeed());
    }

    @Test
    @DisplayName("every tire fits exactly one family, boat and plane take none")
    void families() {
        assertThat(VehicleUpgrades.tires(VehicleType.SMALL_CAR))
                .containsExactly(TireType.STANDARD, TireType.SPORT, TireType.PREMIUM, TireType.WINTER, TireType.ALLSEASON);
        assertThat(VehicleUpgrades.tires(VehicleType.SUV))
                .containsExactly(TireType.OFFROAD, TireType.ALLTERRAIN, TireType.HEAVYDUTY, TireType.OFFROAD_WINTER);
        assertThat(VehicleUpgrades.tires(VehicleType.MOTORBOAT)).isEmpty();
        assertThat(VehicleUpgrades.tires(VehicleType.AIRPLANE)).isEmpty();
        for (TireType tire : TireType.values()) {
            assertThat(VehicleUpgrades.fits(VehicleType.SMALL_CAR, tire))
                    .as(tire.name()).isNotEqualTo(VehicleUpgrades.fits(VehicleType.SUV, tire));
        }
    }

    @Test
    @DisplayName("mounting costs once, every stage not yet paid once more")
    void price() {
        assertThat(VehicleUpgrades.priceFactor(0, TireType.SPORT)).isEqualTo(1);
        assertThat(VehicleUpgrades.priceFactor(0, TireType.PREMIUM)).isEqualTo(2);
        assertThat(VehicleUpgrades.priceFactor(0, TireType.WINTER)).isEqualTo(1);
        assertThat(VehicleUpgrades.priceFactor(2, TireType.PREMIUM)).isEqualTo(1);
        assertThat(VehicleUpgrades.priceFactor(2, TireType.STANDARD)).isEqualTo(1);
        assertThat(VehicleUpgrades.priceFactor(1, TireType.HEAVYDUTY)).isEqualTo(1);
    }
}
