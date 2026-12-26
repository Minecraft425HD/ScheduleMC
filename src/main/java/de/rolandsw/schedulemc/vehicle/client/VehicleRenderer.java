package de.rolandsw.schedulemc.vehicle.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class VehicleRenderer extends EntityRenderer<VehicleEntity> {
    private final float wheelRadius;
    private final double pivotHeight, pivotBack;

    public VehicleRenderer(EntityRendererProvider.Context context, VehicleType type) {
        super(context);
        this.wheelRadius = type.dimensions.wheelRadius();
        // Flugzeug: um die Sitze kippen, damit die Insassen drin bleiben. Wheelie: um die Hinterachse
        this.pivotHeight = type.wheelie() > 0 ? type.dimensions.wheelRadius() : type.dimensions.seats().get(0).y;
        this.pivotBack = type.wheelie() > 0 ? type.dimensions.rearAxle() : 0;
        this.shadowRadius = Math.min(type.dimensions.width(), 2.6F) * 0.6F;
    }

    @Override
    public void render(VehicleEntity vehicle, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        VehicleModel model = VehiclePainter.model(vehicle.type);
        // Vorwärts (-z) rollen heißt negative Drehung um x
        float wheelRoll = wheelRadius > 0 ? (float) -Math.toDegrees(vehicle.travel(partial) / wheelRadius) % 360 : 0;
        VehiclePainter.pose(model, wheelRoll, vehicle.steering(partial), vehicle.propeller(partial));

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        float pitch = vehicle.pitch(partial), roll = vehicle.roll(partial);
        if (pitch != 0 || roll != 0) {
            pose.translate(0, pivotHeight, pivotBack);
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            pose.mulPose(Axis.ZP.rotationDegrees(roll));
            pose.translate(0, -pivotHeight, -pivotBack);
        }
        VehiclePainter.draw(model, getTextureLocation(vehicle), vehicle.type.tires == VehicleType.TireFamily.NONE ? null : vehicle.getTire(),
                vehicle.getPlate(), pose, buffers, light);
        pose.popPose();
        super.render(vehicle, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(VehicleEntity vehicle) {
        return VehiclePainter.texture(vehicle.type, vehicle.getPaintColor());
    }
}
