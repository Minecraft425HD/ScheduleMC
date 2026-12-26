package de.rolandsw.schedulemc.secretdoors.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.rolandsw.schedulemc.secretdoors.blockentity.ElevatorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Rendert den Aufzug-Controller mit seiner Tarnung.
 * Wenn keine Tarnung gesetzt: Standard-Eisen-Block.
 */
@OnlyIn(Dist.CLIENT)
public class ElevatorBlockEntityRenderer implements BlockEntityRenderer<ElevatorBlockEntity> {

    public ElevatorBlockEntityRenderer(BlockEntityRendererProvider.Context _ctx) {}

    @Override
    public void render(ElevatorBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        render(be.getCamoBlock(), be.getBlockState(), poseStack, bufferSource, packedLight, packedOverlay);
    }

    /** Tarnung zeichnen; ohne Tarnung das eigene Aufzug-Modell (der Block selbst zeichnet sich nicht). */
    static void render(Block camoBlock, BlockState elevatorState, PoseStack poseStack, MultiBufferSource bufferSource,
                       int packedLight, int packedOverlay) {
        var blocks = Minecraft.getInstance().getBlockRenderer();
        if (camoBlock != null) {
            blocks.renderSingleBlock(camoBlock.defaultBlockState(), poseStack, bufferSource, packedLight, packedOverlay);
            return;
        }
        blocks.getModelRenderer().renderModel(poseStack.last(), bufferSource.getBuffer(net.minecraft.client.renderer.Sheets.solidBlockSheet()),
                elevatorState, blocks.getBlockModel(elevatorState), 1.0F, 1.0F, 1.0F, packedLight, packedOverlay,
                net.minecraftforge.client.model.data.ModelData.EMPTY, null);
    }

    @Override
    public boolean shouldRenderOffScreen(ElevatorBlockEntity be) {
        return true;
    }
}
