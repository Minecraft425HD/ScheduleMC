package de.rolandsw.schedulemc.vehicle.blocks.tileentity.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.rolandsw.schedulemc.vehicle.blocks.tileentity.TileEntityFuelStation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

public class TileentitySpecialRendererFuelStation implements BlockEntityRenderer<TileEntityFuelStation> {

    /** Masse des Anzeigefelds am Modell, in Bloecken. */
    private static final float DISPLAY_WIDTH = 0.68F;
    private static final float DISPLAY_CENTER = 25F / 16F;
    private static final float MAX_TEXT_SCALE = 0.018F;
    private static final int LINE_HEIGHT = 9;

    private final Minecraft minecraft;
    protected BlockEntityRendererProvider.Context renderer;

    public TileentitySpecialRendererFuelStation(BlockEntityRendererProvider.Context renderer) {
        this.renderer = renderer;
        minecraft = Minecraft.getInstance();
    }

    @Override
    public void render(TileEntityFuelStation target, float partialTicks, PoseStack matrixStack, MultiBufferSource buffer, int combinedLightIn, int combinedOverlayIn) {
        if (!target.hasLevel()) {
            return;
        }

        String name = target.getRenderText();

        if (name == null || name.isEmpty()) {
            return;
        }

        matrixStack.pushPose();
        matrixStack.translate(0.5D, 1D, 0.5D);
        matrixStack.mulPose(Axis.XP.rotationDegrees(180F));

        Direction dir = target.getDirection();

        matrixStack.mulPose(Axis.YP.rotationDegrees(dir.toYRot()));

        Font font = renderer.getFont();

        // Woerter untereinander, so gross wie es das Anzeigefeld erlaubt
        String[] lines = name.split(" ", 2);
        int widest = 1;
        for (String line : lines) {
            widest = Math.max(widest, font.width(line));
        }
        float textScale = Math.min(DISPLAY_WIDTH / widest, MAX_TEXT_SCALE);
        float height = (lines.length * LINE_HEIGHT - 1) * textScale;

        matrixStack.translate(0D, -(DISPLAY_CENTER + height / 2F - 1F), -0.1885D);
        matrixStack.scale(textScale, textScale, textScale);

        for (int i = 0; i < lines.length; i++) {
            font.drawInBatch(lines[i], -font.width(lines[i]) / 2F, i * LINE_HEIGHT, 0x0, false,
                    matrixStack.last().pose(), buffer, Font.DisplayMode.NORMAL, 0, combinedLightIn);
        }
        matrixStack.popPose();

        if (minecraft.getEntityRenderDispatcher().shouldRenderHitBoxes() && !Minecraft.getInstance().showOnlyReducedInfo()) {
            matrixStack.pushPose();
            renderBoundingBox(target, partialTicks, matrixStack, buffer, combinedLightIn, combinedOverlayIn);
            matrixStack.popPose();
        }
    }

    public void renderBoundingBox(TileEntityFuelStation target, float partialTicks, PoseStack matrixStack, MultiBufferSource buffer, int combinedLightIn, int combinedOverlayIn) {
        AABB detectionBox = target.getDetectionBox();
        if (detectionBox == null) return;
        AABB axisalignedbb = detectionBox.move(-target.getBlockPos().getX(), -target.getBlockPos().getY(), -target.getBlockPos().getZ());
        LevelRenderer.renderLineBox(matrixStack, buffer.getBuffer(RenderType.lines()), axisalignedbb, 0F, 0F, 1F, 1F);
    }

}
