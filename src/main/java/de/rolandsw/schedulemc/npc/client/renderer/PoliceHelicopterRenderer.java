package de.rolandsw.schedulemc.npc.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.rolandsw.schedulemc.npc.entity.PoliceHelicopterEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Placeholder: a helicopter built from a few stretched blocks, until there is a real model. */
@OnlyIn(Dist.CLIENT)
public class PoliceHelicopterRenderer extends EntityRenderer<PoliceHelicopterEntity> {

    public PoliceHelicopterRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PoliceHelicopterEntity entity, float yaw, float partialTicks, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        BlockState body = Blocks.BLUE_CONCRETE.defaultBlockState();
        BlockState metal = Blocks.GRAY_CONCRETE.defaultBlockState();
        // cabin, window, tail, tail fin, skids
        box(pose, buffers, light, body, -1.0F, 0.4F, -1.5F, 2.0F, 1.4F, 3.0F);
        box(pose, buffers, light, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), -0.9F, 0.7F, 1.5F, 1.8F, 0.9F, 0.5F);
        box(pose, buffers, light, body, -0.25F, 1.1F, -4.5F, 0.5F, 0.5F, 3.0F);
        box(pose, buffers, light, Blocks.WHITE_CONCRETE.defaultBlockState(), -0.1F, 1.1F, -4.9F, 0.2F, 1.2F, 0.5F);
        box(pose, buffers, light, metal, -1.0F, 0.0F, -1.3F, 0.2F, 0.2F, 2.8F);
        box(pose, buffers, light, metal, 0.8F, 0.0F, -1.3F, 0.2F, 0.2F, 2.8F);
        // rotor
        pose.translate(0, 2.0F, 0);
        pose.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTicks) * 47.0F));
        box(pose, buffers, light, metal, -3.5F, 0.0F, -0.15F, 7.0F, 0.08F, 0.3F);
        box(pose, buffers, light, metal, -0.15F, 0.0F, -3.5F, 0.3F, 0.08F, 7.0F);
        pose.popPose();
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    private static void box(PoseStack pose, MultiBufferSource buffers, int light, BlockState state,
                            float x, float y, float z, float width, float height, float depth) {
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(width, height, depth);
        blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(PoliceHelicopterEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
