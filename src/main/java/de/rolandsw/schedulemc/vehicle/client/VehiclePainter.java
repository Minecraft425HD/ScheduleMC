package de.rolandsw.schedulemc.vehicle.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.rolandsw.schedulemc.vehicle.Main;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.EnumMap;
import java.util.Map;

/** Zeichnet ein Fahrzeugmodell in seiner Farbe samt Kennzeichen; für Entities und NPC-Fahrten. */
public final class VehiclePainter {
    private static final String[] COLORS = {"white", "black", "red", "blue", "yellow"};
    private static final Map<VehicleType, VehicleModel> MODELS = new EnumMap<>(VehicleType.class);

    private VehiclePainter() {}

    /** Gemeinsames Modell je Fahrzeug; die Knochendrehungen vor jedem Zeichnen setzen. */
    public static VehicleModel model(VehicleType type) {
        return MODELS.computeIfAbsent(type, VehicleModels::build);
    }

    public static ResourceLocation texture(VehicleType type, int paint) {
        String name = type.isPaintable() ? type.id + "_" + COLORS[Math.max(0, Math.min(COLORS.length - 1, paint))] : type.id;
        return ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/entity/vehicle/" + name + ".png");
    }

    /** wheelRoll in Grad, steering in Grad (positiv = links), propeller in Grad. */
    public static void pose(VehicleModel model, float wheelRoll, float steering, float propeller) {
        for (String wheel : new String[]{"wheel_front_left", "wheel_front_right", "wheel_rear_left", "wheel_rear_right",
                "wheel_front", "wheel_rear", "wheel_left", "wheel_right"}) model.bone(wheel).rotX = wheelRoll;
        model.bone("wheel_front_left").rotY = steering;
        model.bone("wheel_front_right").rotY = steering;
        model.bone("steering_wheel").rotZ = steering * 4;
        model.bone("fork").rotY = steering;
        model.bone("handlebar").rotY = steering;
        model.bone("propeller").rotZ = propeller % 360;
    }

    /** Der PoseStack steht schon am Fahrzeug, gedreht und geneigt. */
    public static void draw(VehicleModel model, ResourceLocation texture, String plate, PoseStack pose, MultiBufferSource buffers, int light) {
        model.render(pose, buffers.getBuffer(RenderType.entityCutout(texture)), light, OverlayTexture.NO_OVERLAY, false);
        model.render(pose, buffers.getBuffer(GlassRenderType.glass(texture)), light, OverlayTexture.NO_OVERLAY, true);
        if (!plate.isEmpty()) for (VehicleModel.Plate p : model.plates()) drawPlate(p, plate, pose, buffers, light);
    }

    private static void drawPlate(VehicleModel.Plate plate, String text, PoseStack pose, MultiBufferSource buffers, int light) {
        Font font = Minecraft.getInstance().font;
        Vec3 c = plate.center().add(plate.normal().scale(0.003));
        Vec3 right = plate.right(), down = plate.down(), depth = right.cross(down);
        pose.pushPose();
        pose.translate(c.x, c.y, c.z);
        pose.mulPoseMatrix(new Matrix4f(
                (float) right.x, (float) right.y, (float) right.z, 0,
                (float) down.x, (float) down.y, (float) down.z, 0,
                (float) depth.x, (float) depth.y, (float) depth.z, 0,
                0, 0, 0, 1));
        int width = font.width(text);
        // links ist der blaue Streifen, die Schrift rückt nach rechts
        float scale = Math.min(plate.height() * 0.85F / 8F, plate.width() * 0.8F / width);
        pose.translate(plate.width() * 0.08F, 0, 0);
        pose.scale(scale, scale, scale);
        font.drawInBatch(text, -width / 2F, -3.5F, 0xFF101014, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, light);
        pose.popPose();
    }
}
