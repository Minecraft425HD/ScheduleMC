package de.rolandsw.schedulemc.chocolate.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.chocolate.menu.AbstractMoldingStationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/** Shared by the three sizes. */
public abstract class AbstractMoldingStationScreen<M extends AbstractMoldingStationMenu> extends AbstractContainerScreen<M> {
    private final String titleKey;


    protected AbstractMoldingStationScreen(M menu, Inventory playerInventory, Component title, String titleKey) {
        super(menu, playerInventory, title);
        this.titleKey = titleKey;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers); // Block E key
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Dark background
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, UiTheme.LINE);
        graphics.fill(x + 2, y + 2, x + this.imageWidth - 2, y + this.imageHeight - 2, UiTheme.BG);
        graphics.fill(x + 2, y + 2, x + this.imageWidth - 2, y + 18, UiTheme.SURFACE);

        // Slots

        // Progress bar background
        graphics.fill(x + 92, y + 35, x + 110, y + 51, UiTheme.SLOT);

        // Progress bar fill
        int progress = menu.getProgress();
        int maxProgress = menu.getMaxProgress();
        if (maxProgress > 0) {
            float percentage = (float) progress / maxProgress;
            int progressWidth = (int) (18 * percentage);
            if (progressWidth > 0) {
                graphics.fill(x + 92, y + 35, x + 92 + progressWidth, y + 51, 0xFF8B4513); // Chocolate brown color
            }
        }


        // Player Hotbar
        for (var slot : menu.slots) {
            drawSlot(graphics, x + slot.x, y + slot.y);
        }
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x - 1, y - 1, x + 17, y + 17, UiTheme.SLOT_EDGE);
        graphics.fill(x, y, x + 16, y + 16, UiTheme.SLOT);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        int x = this.leftPos;
        int y = this.topPos;

        // Title
        graphics.drawString(this.font, Component.translatable(titleKey).getString(), x + 8, y + 6, 0xFFFFFF, false);

        // Progress percentage
        int progress = menu.getProgress();
        int maxProgress = menu.getMaxProgress();
        if (progress > 0 && maxProgress > 0) {
            int percent = (int) (100.0f * progress / maxProgress);
            graphics.drawCenteredString(this.font, Component.translatable("gui.progress_percent", percent).getString(), x + 101, y + 39, 0xFFFFFF); // im Balken, daneben stehen die Beschriftungen
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Empty - render in render() method
    }
}
