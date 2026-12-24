package de.rolandsw.schedulemc.poppy.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.poppy.menu.HeroinRefineryMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class HeroinRefineryScreen extends AbstractContainerScreen<HeroinRefineryMenu> {

    private static final int COLOR_BG        = UiTheme.LINE;
    private static final int COLOR_PANEL     = UiTheme.BG;
    private static final int COLOR_HEADER    = UiTheme.SURFACE;
    private static final int COLOR_SEP       = UiTheme.LINE;
    private static final int COLOR_PROGRESS  = 0xFF44AA44;
    private static final int COLOR_HIGHLIGHT = 0xFF66CC66;
    private static final int COLOR_FUEL_BG   = UiTheme.SLOT;
    private static final int COLOR_FUEL_FILL = 0xFFCC6600;
    private static final int COLOR_FUEL_TOP  = 0xFFFF8800;

    public HeroinRefineryScreen(HeroinRefineryMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth  = 176;
        this.imageHeight = 224;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void drawSlot(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, UiTheme.SLOT_EDGE);
        g.fill(x,     y,     x + 16, y + 16, UiTheme.SLOT);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        g.fill(x,     y,     x + 176, y + imageHeight, COLOR_BG);
        g.fill(x + 2, y + 2, x + 174, y + imageHeight - 2, COLOR_PANEL);
        g.fill(x + 2, y + 2, x + 174, y + 18,  COLOR_HEADER);

        int barX = x + 8;
        int barY = y + 30;
        int barW = 10;
        int barH = 28;
        g.fill(barX, barY, barX + barW, barY + barH, COLOR_FUEL_BG);

        int fuelLevel = menu.getFuelLevel();
        int fuelMax   = menu.getFuelMax();
        if (fuelMax > 0 && fuelLevel > 0) {
            int filled = (int)((float)fuelLevel / fuelMax * barH);
            g.fill(barX, barY + barH - filled, barX + barW, barY + barH, COLOR_FUEL_FILL);
            g.fill(barX, barY + barH - filled, barX + barW, barY + barH - filled + 1, COLOR_FUEL_TOP);
        }

        drawSlot(g, x + 22, y + 30);
        drawSlot(g, x + 74, y + 30);

        g.fill(x + 94, y + 26, x + 114, y + 52, COLOR_FUEL_BG);
        float progress = menu.getProgressScaled();
        if (progress > 0 && menu.getInputCount() > 0) {
            int filled = (int)(progress * 20);
            g.fill(x + 94, y + 26, x + 94 + filled, y + 52, COLOR_PROGRESS);
            g.fill(x + 94, y + 26, x + 94 + filled, y + 29, COLOR_HIGHLIGHT);
        }

        drawSlot(g, x + 124, y + 30);

        g.fill(x + 8, y + 62, x + 168, y + 63, COLOR_SEP);
        g.fill(x + 8, y + 134, x + 168, y + 135, COLOR_SEP);

        for (var slot : menu.slots) {
            drawSlot(g, x + slot.x, y + slot.y);
        }
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);

        int x = leftPos;
        int y = topPos;

        g.drawString(font, Component.translatable("gui.heroin_refinery.title").getString(),
                x + 8, y + 6, 0xFFFFFF, false);

        g.drawString(font, Component.translatable("gui.heroin_refinery.input_label").getString(),
                x + 74, y + 19, 0xAAAAAA, false);
        g.drawString(font, Component.translatable("gui.heroin_refinery.output_label").getString(),
                x + 124, y + 19, 0xAAAAAA, false);

        if (menu.getInputCount() > 0) {
            String pct = (int)(menu.getProgressScaled() * 100) + "%";
            g.drawCenteredString(font, pct, x + 104, y + 36, 0xFFFFFF);
        }

        g.drawString(font,
                Component.translatable("gui.heroin_refinery.fuel_label").getString()
                + ": " + menu.getFuelLevel() + "/" + menu.getFuelMax(),
                x + 8, y + 65, 0xFFAA44, false);
        g.drawString(font,
                Component.translatable("gui.heroin_refinery.info_slots").getString()
                + menu.getInputCount() + "/" + menu.getCapacity()
                + " | "
                + Component.translatable("gui.heroin_refinery.info_output").getString()
                + menu.getOutputCount(),
                x + 8, y + 75, 0xFFFFFF, false);

        float prog = menu.getProgressScaled() * 100;
        g.drawString(font,
                Component.translatable("gui.heroin_refinery.info_progress").getString()
                + String.format("%.1f", prog) + "%",
                x + 8, y + 85, 0xFFFFFF, false);

        g.drawString(font, Component.translatable("gui.heroin_refinery.inventory_label").getString(),
                x + 8, y + 130, 0xAAAAAA, false);

        if (mouseX >= x + 8 && mouseX < x + 44 && mouseY >= y + 30 && mouseY < y + 58) {
            List<FormattedCharSequence> tip = List.of(
                de.rolandsw.schedulemc.util.Tx.c("§eAccepted fuels:").getVisualOrderText(),
                de.rolandsw.schedulemc.util.Tx.c("§7Coal, Charcoal").getVisualOrderText(),
                de.rolandsw.schedulemc.util.Tx.c("§7Coal block (×800)").getVisualOrderText(),
                de.rolandsw.schedulemc.util.Tx.c("§7Logs, planks").getVisualOrderText()
            );
            g.renderTooltip(font, tip, mouseX, mouseY);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) { }

    @Override
    public boolean isPauseScreen() { return false; }
}
