package de.rolandsw.schedulemc.cheese.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.cheese.menu.MediumAgingCaveMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class MediumAgingCaveScreen extends AbstractContainerScreen<MediumAgingCaveMenu> {
    public MediumAgingCaveScreen(MediumAgingCaveMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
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
        graphics.drawString(this.font, Component.translatable("block.schedulemc.medium_aging_cave"), x + 8, y + 6, 0xFFFFFF, false);

        if (!menu.slots.isEmpty() && menu.slots.get(0).hasItem()) {
            graphics.drawCenteredString(this.font, ageLine(menu.getAgingTicks()), x + this.imageWidth / 2, y + 60, 0xFFFFFF);
        }
    }

    private static Component ageLine(int ticks) {
        var level = de.rolandsw.schedulemc.cheese.CheeseAgeLevel.determineAgeLevel(ticks);
        var levels = de.rolandsw.schedulemc.cheese.CheeseAgeLevel.values();
        if (level.ordinal() + 1 >= levels.length) {
            return Component.translatable("gui.aging.done", level.getDisplayName());
        }
        var next = levels[level.ordinal() + 1];
        int percent = 100 * (ticks - level.getRequiredAgingTicks())
                / (next.getRequiredAgingTicks() - level.getRequiredAgingTicks());
        return Component.translatable("gui.aging.progress", level.getDisplayName(), percent, next.getDisplayName());
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Empty - render in render() method
    }
}
