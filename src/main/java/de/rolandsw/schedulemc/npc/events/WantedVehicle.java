package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * The vehicle the police are looking for: plate, model and paint of the one they last saw the wanted player in.
 * Kept in the player's data, forgotten when the player is no longer wanted.
 */
public final class WantedVehicle {

    private static final String KEY = "ScheduleMCWantedVehicle";

    private WantedVehicle() {
    }

    /** The police see the player: remember what they are driving. */
    public static void seen(ServerPlayer player) {
        VehicleEntity vehicle = VehicleEntity.of(player.getVehicle());
        if (vehicle == null) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("Plate", vehicle.getPlate());
        tag.putString("Look", look(vehicle));
        player.getPersistentData().put(KEY, tag);
    }

    public static void forget(ServerPlayer player) {
        player.getPersistentData().remove(KEY);
    }

    /** Factor on the detection radius; 1 on foot or while the police know no vehicle. */
    public static double recognition(ServerPlayer player) {
        VehicleEntity vehicle = VehicleEntity.of(player.getVehicle());
        if (vehicle == null || !player.getPersistentData().contains(KEY)) {
            return 1.0;
        }
        CompoundTag tag = player.getPersistentData().getCompound(KEY);
        return RecognitionRules.factor(tag.getString("Plate").equals(vehicle.getPlate()),
                tag.getString("Look").equals(look(vehicle)));
    }

    /** Is the player too well disguised to be recognised from this distance? */
    public static boolean unrecognised(ServerPlayer player, double distance) {
        double factor = recognition(player);
        return factor < 1.0 && distance > factor * ModConfigHandler.COMMON.POLICE_DETECTION_RADIUS.get();
    }

    private static String look(VehicleEntity vehicle) {
        return vehicle.type.id + ":" + vehicle.getPaintColor();
    }
}
