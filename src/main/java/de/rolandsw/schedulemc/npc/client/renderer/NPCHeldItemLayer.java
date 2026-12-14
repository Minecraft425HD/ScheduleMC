package de.rolandsw.schedulemc.npc.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.rolandsw.schedulemc.npc.client.model.CustomNPCModel;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Zeigt den Gegenstand in der Haupthand des NPCs (z. B. die Waffe eines Polizisten im Kampf). */
@OnlyIn(Dist.CLIENT)
public class NPCHeldItemLayer extends RenderLayer<CustomNPCEntity, CustomNPCModel> {

    public NPCHeldItemLayer(RenderLayerParent<CustomNPCEntity, CustomNPCModel> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       CustomNPCEntity npc, float limbSwing, float limbSwingAmount,
                       float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack stack = npc.getMainHandItem();
        if (stack.isEmpty() || npc.isDriving()) {
            return;
        }
        poseStack.pushPose();
        this.getParentModel().translateToRightHand(poseStack);
        // Wie die Vanilla-Hand: Item in die Faust drehen
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.translate(1.0F / 16.0F, 0.125F, -0.625F);
        Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(
            npc, stack, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }
}
