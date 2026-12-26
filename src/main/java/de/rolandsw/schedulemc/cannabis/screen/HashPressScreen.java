package de.rolandsw.schedulemc.cannabis.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.cannabis.blockentity.HashPressBlockEntity;
import de.rolandsw.schedulemc.cannabis.menu.HashPressMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class HashPressScreen extends AbstractContainerScreen<HashPressMenu> {

    private static final int COLOR_PROGRESS = 0xFF44AA44;
    private static final int COLOR_HIGHLIGHT = 0xFF66CC66;
    private static final int COLOR_SEP       = UiTheme.LINE;

    private static final int BUTTON_X      = 48;
    private static final int BUTTON_Y      = 94;
    private static final int BUTTON_W      = 80;
    private static final int BUTTON_H      = 20;

    public HashPressScreen(HashPressMenu menu, Inventory inv, Component title) {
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
        g.fill(x,     y,     x + 16, y + 16,  UiTheme.SLOT);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        // Panel
        g.fill(x,     y,     x + 176, y + imageHeight, UiTheme.LINE);
        g.fill(x + 2, y + 2, x + 174, y + imageHeight - 2, UiTheme.BG);
        g.fill(x + 2, y + 2, x + 174, y + 18,  UiTheme.SURFACE);

        // Machine slots
        drawSlot(g, x + 22,  y + 30);  // IN (Trim)
        drawSlot(g, x + 134, y + 30);  // OUT (Hash)

        // Arrow / press progress area
        g.fill(x + 54, y + 26, x + 122, y + 52, UiTheme.SLOT);
        if (menu.isPressing()) {
            int filled = (int)(menu.getPressProgressF() * 68);
            if (filled > 0) {
                g.fill(x + 54, y + 26, x + 54 + filled, y + 52, COLOR_PROGRESS);
                g.fill(x + 54, y + 26, x + 54 + filled, y + 29, COLOR_HIGHLIGHT);
            }
        } else if (menu.hasOutput()) {
            g.fill(x + 54, y + 26, x + 122, y + 52, COLOR_PROGRESS);
            g.fill(x + 54, y + 26, x + 122, y + 29, COLOR_HIGHLIGHT);
        }

        // Separator after machine area
        g.fill(x + 8, y + 62, x + 168, y + 63, COLOR_SEP);

        // Action button
        renderButton(g, x + BUTTON_X, y + BUTTON_Y, mouseX, mouseY);

        // Separator before hotbar
        g.fill(x + 8, y + 134, x + 168, y + 135, COLOR_SEP);

        // Hotbar slots
        for (var slot : menu.slots) {
            drawSlot(g, x + slot.x, y + slot.y);
        }
    }

    private void renderButton(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX < x + BUTTON_W && mouseY >= y && mouseY < y + BUTTON_H;
        String text;

        if (menu.hasOutput()) {
            text = Component.translatable("gui.hash_press.hash_ready").getString();
        } else if (menu.isPressing()) {
            text  = Component.translatable("gui.hash_press.pressing").getString();
        } else if (menu.canStart()) {
            text  = Component.translatable("gui.hash_press.button_start").getString();
        } else {
            text  = Component.translatable("gui.hash_press.button_start").getString();
        }

        UiButton.draw(g, x, y, BUTTON_W, BUTTON_H, text, hovered, menu.canStart(), true);
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);

        int x = leftPos;
        int y = topPos;

        // Title
        g.drawString(font, Component.translatable("gui.hash_press.title").getString(),
                x + 8, y + 6, 0xFFFFFF, false);

        // Slot labels
        g.drawString(font, Component.translatable("gui.fermentation.input_label").getString(),
                x + 16, y + 19, 0xAAAAAA, false);
        g.drawString(font, Component.translatable("gui.fermentation.output_label").getString(),
                x + 128, y + 19, 0xAAAAAA, false);

        // Progress pct in arrow area
        if (menu.isPressing()) {
            String pct = (int)(menu.getPressProgressF() * 100) + "%";
            g.drawCenteredString(font, pct, x + 88, y + 36, 0xFFFFFF);
        }

        // Info rows
        g.drawString(font,
                Component.translatable("gui.hash_press.info_trim").getString()
                + menu.getTrimWeight() + "g §7| " + menu.getStrain().getColoredName(),
                x + 8, y + 66, 0xFFFFFF, false);
        g.drawString(font,
                Component.translatable("gui.hash_press.info_hash").getString()
                + menu.getExpectedHashWeight()
                + Component.translatable("gui.hash_press.info_quality_sep").getString()
                + menu.getBaseQuality().getColoredName(),
                x + 8, y + 76, 0xFFFFFF, false);

        // Status below button
        if (!menu.isPressing() && !menu.hasOutput()
                && menu.getTrimWeight() < HashPressBlockEntity.MIN_TRIM_WEIGHT) {
            String warn = String.format(
                    Component.translatable("gui.hash_press.hint_min_trim").getString(),
                    HashPressBlockEntity.MIN_TRIM_WEIGHT);
            g.drawString(font, warn, x + 8, y + 117, 0xAAAAAA, false);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) { }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int bx = leftPos + BUTTON_X;
            int by = topPos  + BUTTON_Y;
            if (mouseX >= bx && mouseX < bx + BUTTON_W && mouseY >= by && mouseY < by + BUTTON_H) {
                if (menu.canStart()) {
                    java.util.Objects.requireNonNull(this.minecraft).gameMode
                            .handleInventoryButtonClick(this.menu.containerId, HashPressMenu.BUTTON_START);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
