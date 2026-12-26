package de.rolandsw.schedulemc.vehicle;

import de.rolandsw.schedulemc.vehicle.client.VehicleModels;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class VehicleAssetsTest {

    private static final String ASSETS = "/assets/schedulemc/";

    private static String text(String path) throws IOException {
        try (InputStream in = VehicleAssetsTest.class.getResourceAsStream(ASSETS + path)) {
            assertThat(in).as(path).isNotNull();
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static boolean exists(String path) {
        return VehicleAssetsTest.class.getResource(ASSETS + path) != null;
    }

    @Test
    @DisplayName("every vehicle has a name in both languages, an item model and its textures")
    void assets() throws IOException {
        String english = text("lang/en_us.json");
        String german = text("lang/de_de.json");
        for (VehicleType type : VehicleType.values()) {
            for (String key : new String[]{"\"item.schedulemc." + type.id + "\"", "\"entity.schedulemc." + type.id + "\""}) {
                assertThat(english).contains(key);
                assertThat(german).contains(key);
            }
            assertThat(exists("models/item/" + type.id + ".json")).as("item model " + type.id).isTrue();
            if (type.isPaintable()) {
                for (String color : new String[]{"white", "black", "red", "blue", "yellow"}) {
                    assertThat(exists("textures/entity/vehicle/" + type.id + "_" + color + ".png")).as(type.id + " " + color).isTrue();
                }
            } else {
                assertThat(exists("textures/entity/vehicle/" + type.id + ".png")).as("texture " + type.id).isTrue();
            }
        }
    }

    @Test
    @DisplayName("every tire has an item, a name and a texture for the wheels")
    void tires() throws IOException {
        String english = text("lang/en_us.json");
        String german = text("lang/de_de.json");
        for (TireType tire : TireType.values()) {
            String item = tire.id + "_tire";
            assertThat(english).contains("\"item.schedulemc." + item + "\"", "\"workshop.gui.tire." + tire.id + "\"");
            assertThat(german).contains("\"item.schedulemc." + item + "\"", "\"workshop.gui.tire." + tire.id + "\"");
            assertThat(exists("models/item/" + item + ".json")).as("item model " + item).isTrue();
            assertThat(exists("textures/item/" + item + ".png")).as("item texture " + item).isTrue();
            assertThat(exists("textures/entity/vehicle/tire/" + tire.id + ".png")).as("wheel texture " + tire.id).isTrue();
        }
    }

    @Test
    @DisplayName("every wheel takes the tire texture, the spare wheel too")
    void wheels() {
        for (VehicleType type : VehicleType.values()) {
            if (type.tires == VehicleType.TireFamily.NONE) continue;
            int expected = type == VehicleType.MOTORCYCLE ? 2 : type == VehicleType.OFF_ROAD_CAR ? 5 : 4;
            assertThat(VehicleModels.build(type).tireWheels()).as("wheels of " + type.id).isEqualTo(expected);
        }
    }

    @Test
    @DisplayName("every vehicle has a seat and a license plate at the back or on both sides")
    void seatsAndPlates() {
        for (VehicleType type : VehicleType.values()) {
            assertThat(type.dimensions.seats()).as("seats of " + type.id).isNotEmpty();
            var plates = VehicleModels.build(type).plates();
            if (type.kind == VehicleType.Kind.LAND) {
                // hinten ist im Modell +z
                assertThat(plates).as("rear plate of " + type.id).anyMatch(p -> p.normal().z > 0.8);
            } else {
                assertThat(plates).as("side plates of " + type.id).hasSize(2)
                        .anyMatch(p -> p.normal().x > 0.8).anyMatch(p -> p.normal().x < -0.8);
            }
        }
    }
}
