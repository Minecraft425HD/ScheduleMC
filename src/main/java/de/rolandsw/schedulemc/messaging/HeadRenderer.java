package de.rolandsw.schedulemc.messaging;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Utility class for rendering player and NPC heads in GUIs
 */
public class HeadRenderer {

    /**
     * Renders a player head in the GUI using UUID
     * @param guiGraphics Graphics context
     * @param x X position
     * @param y Y position
     * @param size Size of the head
     * @param playerUuid Player UUID (can be null for Steve skin)
     */
    public static void renderPlayerHead(GuiGraphics guiGraphics, int x, int y, int size, UUID playerUuid) {
        ResourceLocation skinTexture = null;
        if (playerUuid != null) {
            skinTexture = DefaultPlayerSkin.getDefaultSkin(playerUuid);
        }
        renderPlayerHead(guiGraphics, x, y, size, skinTexture);
    }

    /**
     * Renders a player head in the GUI
     * @param guiGraphics Graphics context
     * @param x X position
     * @param y Y position
     * @param size Size of the head
     * @param skinTexture Skin texture location (can be null for Steve skin)
     */
    public static void renderPlayerHead(GuiGraphics guiGraphics, int x, int y, int size, ResourceLocation skinTexture) {
        ResourceLocation effectiveSkin = skinTexture == null ? DefaultPlayerSkin.getDefaultSkin() : skinTexture;

        PoseStack poseStack = guiGraphics.pose();
        poseStack.pushPose();

        // Bind skin texture
        RenderSystem.setShaderTexture(0, effectiveSkin);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        // Draw head front (face)
        int textureSize = 64;
        int headTexX = 8;
        int headTexY = 8;
        int headTexWidth = 8;
        int headTexHeight = 8;

        // Main head layer
        guiGraphics.blit(effectiveSkin, x, y, size, size,
            headTexX, headTexY, headTexWidth, headTexHeight,
            textureSize, textureSize);

        // Overlay layer (hat/hair)
        int overlayTexX = 40;
        int overlayTexY = 8;
        guiGraphics.blit(effectiveSkin, x, y, size, size,
            overlayTexX, overlayTexY, headTexWidth, headTexHeight,
            textureSize, textureSize);

        poseStack.popPose();
    }

}
