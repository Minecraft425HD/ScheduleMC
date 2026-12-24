package de.rolandsw.schedulemc.weapon.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Armhaltung mit gezogener Schusswaffe: die Waffe zeigt dorthin, wohin der Kopf schaut.
 */
@OnlyIn(Dist.CLIENT)
public final class WeaponArmPoses {

    public static final HumanoidModel.ArmPose ONE_HANDED = HumanoidModel.ArmPose.create(
            "SCHEDULEMC_ONE_HANDED", false, (model, entity, arm) -> aim(model, entity, arm, false));

    public static final HumanoidModel.ArmPose TWO_HANDED = HumanoidModel.ArmPose.create(
            "SCHEDULEMC_TWO_HANDED", true, (model, entity, arm) -> aim(model, entity, arm, true));

    private WeaponArmPoses() {
    }

    private static void aim(HumanoidModel<?> model, LivingEntity entity, net.minecraft.world.entity.HumanoidArm arm,
                            boolean twoHanded) {
        boolean right = arm == net.minecraft.world.entity.HumanoidArm.RIGHT;
        float side = right ? 1.0F : -1.0F;
        var main = right ? model.rightArm : model.leftArm;
        var support = right ? model.leftArm : model.rightArm;
        main.xRot = -(float) (Math.PI / 2) + model.head.xRot;
        main.yRot = -0.1F * side + model.head.yRot;
        if (twoHanded) {
            support.xRot = -(float) (Math.PI / 2) + 0.1F + model.head.xRot;
            support.yRot = 0.55F * side + model.head.yRot;
        }
    }
}
