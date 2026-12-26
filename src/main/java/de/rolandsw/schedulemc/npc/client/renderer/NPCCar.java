package de.rolandsw.schedulemc.npc.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import de.rolandsw.schedulemc.vehicle.client.VehicleModel;
import de.rolandsw.schedulemc.vehicle.client.VehiclePainter;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import de.rolandsw.schedulemc.vehicle.vehicle.VehicleOwnershipTracker;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Map;
import java.util.WeakHashMap;

/** Das Fahrzeug eines fahrenden NPCs: Modell je nach Beruf und NPC, der NPC sitzt am Steuer. */
@OnlyIn(Dist.CLIENT)
final class NPCCar {
    private static final VehicleType[] CIVILIAN = {VehicleType.SMALL_CAR, VehicleType.COMPACT_CAR, VehicleType.STATION_WAGON,
            VehicleType.CONVERTIBLE, VehicleType.SPORTS_CAR, VehicleType.SUV, VehicleType.OFF_ROAD_CAR, VehicleType.OFFROADER,
            VehicleType.DELIVERY_VAN, VehicleType.LARGE_PICKUP, VehicleType.SMALL_PICKUP};
    private static final int BLINK_TICKS = 5;

    private NPCCar() {}

    static VehicleType type(CustomNPCEntity npc) {
        if (npc.getNpcType() == NPCType.POLICE) return VehicleType.POLICE_CAR;
        return CIVILIAN[Math.floorMod(npc.getUUID().hashCode(), CIVILIAN.length)];
    }

    /** Polizei: Staatskennzeichen; sonst wie bei Spielern aus dem Namen. Die Nummer bleibt je NPC gleich. */
    static String plate(CustomNPCEntity npc) {
        int number = 900 + Math.floorMod(npc.getUUID().hashCode() >> 8, 100);
        if (npc.getNpcType() == NPCType.POLICE) return String.format("ST-P %03d", number);
        return String.format("%s-%03d", VehicleOwnershipTracker.platePrefix(npc.getNpcName()), number);
    }

    /** Zurückgelegter Weg je NPC, damit sich die Räder drehen. */
    private static final Map<CustomNPCEntity, double[]> TRAVEL = new WeakHashMap<>();

    private static float travelled(CustomNPCEntity npc, float partialTicks) {
        Vec3 now = npc.getPosition(partialTicks);
        double[] state = TRAVEL.computeIfAbsent(npc, n -> new double[]{now.x, now.z, 0});
        double step = Math.hypot(now.x - state[0], now.z - state[1]);
        if (step < 3) state[2] += step;
        state[0] = now.x;
        state[1] = now.z;
        return (float) state[2];
    }

    /** Zeichnet das Fahrzeug an der Position des NPCs. */
    static void draw(CustomNPCEntity npc, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        VehicleType type = type(npc);
        VehicleModel model = VehiclePainter.model(type);
        float radius = type.dimensions.wheelRadius();
        float way = travelled(npc, partialTicks);
        VehiclePainter.pose(model, radius > 0 ? (float) -Math.toDegrees(way / radius) % 360 : 0, 0, 0);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - npc.getVehicleYaw()));
        VehiclePainter.draw(model, VehiclePainter.texture(type, npc.getVehicleColor()), VehiclePainter.defaultTire(type), plate(npc), pose, buffers, light);
        if (npc.isSirenActive()) blink(model, type, npc, pose, buffers);
        pose.popPose();
    }

    private static void blink(VehicleModel model, VehicleType type, CustomNPCEntity npc, PoseStack pose, MultiBufferSource buffers) {
        if (npc.tickCount / BLINK_TICKS % 2 != 0) return;
        VehicleModel.Bone light = model.bone("blue_light");
        light.render(pose, buffers.getBuffer(RenderType.eyes(VehiclePainter.texture(type, 0))), 0xF000F0, OverlayTexture.NO_OVERLAY, false, VehicleModel.Layer.ALL);
    }

    /** Abstand vom Fuß des NPCs zum Fahrersitz, in Weltkoordinaten. */
    static Vec3 seatOffset(CustomNPCEntity npc) {
        Vec3 seat = type(npc).dimensions.seats().get(0);
        return new Vec3(seat.x, seat.y - VehicleEntity.SEAT_DEPTH, seat.z).yRot((float) Math.toRadians(180 - npc.getVehicleYaw()));
    }
}
