package de.rolandsw.schedulemc.vehicle.client;

import de.rolandsw.schedulemc.vehicle.VehicleType;
import de.rolandsw.schedulemc.vehicle.client.model.*;

/** Das Quadermodell je Fahrzeug. */
public final class VehicleModels {
    private VehicleModels() {}

    public static VehicleModel build(VehicleType type) {
        return model(type).mapTires();
    }

    private static VehicleModel model(VehicleType type) {
        return switch (type) {
            case SMALL_CAR -> SmallCarModel.build();
            case COMPACT_CAR -> CompactCarModel.build();
            case STATION_WAGON -> StationWagonModel.build();
            case CONVERTIBLE -> ConvertibleModel.build();
            case SPORTS_CAR -> SportsCarModel.build();
            case SUV -> SuvModel.build();
            case OFF_ROAD_CAR -> OffRoadCarModel.build();
            case OFFROADER -> OffroaderModel.build();
            case DELIVERY_VAN -> DeliveryVanModel.build();
            case LARGE_PICKUP -> LargePickupModel.build();
            case SMALL_PICKUP -> SmallPickupModel.build();
            case POLICE_CAR -> PoliceCarModel.build();
            case AMBULANCE -> AmbulanceModel.build();
            case MOTORCYCLE -> MotorcycleModel.build();
            case QUAD -> QuadModel.build();
            case MOTORBOAT -> MotorboatModel.build();
            case AIRPLANE -> AirplaneModel.build();
        };
    }
}
