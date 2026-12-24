package de.rolandsw.schedulemc.cannabis.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.cannabis.blockentity.OilExtractorBlockEntity;
import de.rolandsw.schedulemc.cannabis.menu.OilExtractorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class OilExtractorScreen extends AbstractContainerScreen<OilExtractorMenu> {

    private static final int COLOR_PROGRESS = 0xFF44AA44;
    private static final int COLOR_HIGHLIGHT = 0xFF66CC66;
    private static final int COLOR_SEP       = UiTheme.LINE;

    // OilExtractor: 2 input slots side-by-side, then arrow, then output
    private static final int SLOT_MAT_X = 14;   // material
    private static final int SLOT_SOL_X = 36;   // solvent
    private static final int SLOT_OUT_X = 128;  // output
    private static final int SLOT_Y     = 30;
    private static final int ARROW_X1   = 58;
    private static final int ARROW_X2   = 118;
    private static final int ARROW_Y1   = 26;
    private static final int ARROW_Y2   = 52;

    private static final int BUTTON_X = 48;
    private static final int BUTTON_Y = 97;
    private static final int BUTTON_W = 80;
    private static final int BUTTON_H = 16;

    public OilExtractorScreen(OilExtractorMenu menu, Inventory inv, Component title) {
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

        // Machine slots (2 inputs left, 1 output right)
        drawSlot(g, x + SLOT_MAT_X, y + SLOT_Y);
        drawSlot(g, x + SLOT_SOL_X, y + SLOT_Y);
        drawSlot(g, x + SLOT_OUT_X, y + SLOT_Y);

        // Arrow / extraction progress area
        g.fill(x + ARROW_X1, y + ARROW_Y1, x + ARROW_X2, y + ARROW_Y2, UiTheme.SLOT);
        if (menu.isExtracting()) {
            int filled = (int)(menu.getExtractionProgressF() * (ARROW_X2 - ARROW_X1));
            if (filled > 0) {
                g.fill(x + ARROW_X1, y + ARROW_Y1, x + ARROW_X1 + filled, y + ARROW_Y2, COLOR_PROGRESS);
                g.fill(x + ARROW_X1, y + ARROW_Y1, x + ARROW_X1 + filled, y + ARROW_Y1 + 3, COLOR_HIGHLIGHT);
            }
        } else if (menu.hasOutput()) {
            g.fill(x + ARROW_X1, y + ARROW_Y1, x + ARROW_X2, y + ARROW_Y2, COLOR_PROGRESS);
            g.fill(x + ARROW_X1, y + ARROW_Y1, x + ARROW_X2, y + ARROW_Y1 + 3, COLOR_HIGHLIGHT);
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
            text  = Component.translatable("gui.oel_extractor.oil_ready").getString();
        } else if (menu.isExtracting()) {
            text  = Component.translatable("gui.oel_extractor.extracting").getString();
        } else if (menu.canStart()) {
            text  = Component.translatable("gui.oel_extractor.button_start").getString();
        } else {
            text  = Component.translatable("gui.oel_extractor.button_start").getString();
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
        g.drawString(font, Component.translatable("gui.oel_extractor.title").getString(),
                x + 8, y + 6, 0xFFFFFF, false);

        // Slot labels
        g.drawString(font,de.rolandsw.schedulemc.util.Tx.s("Mat"), x + 12, y + 19, 0xAAAAAA, false);
        g.drawString(font,de.rolandsw.schedulemc.util.Tx.s("Sol"), x + 34, y + 19, 0xAAAAAA, false);
        g.drawString(font, Component.translatable("gui.fermentation.output_label").getString(),
                x + 122, y + 19, 0xAAAAAA, false);

        // Progress pct in arrow area
        if (menu.isExtracting()) {
            String pct = (int)(menu.getExtractionProgressF() * 100) + "%";
            g.drawCenteredString(font, pct, x + 88, y + 36, 0xFFFFFF);
        }

        // Info rows
        String typeLabel = menu.isFromBuds()
                ? Component.translatable("gui.oel_extractor.buds").getString()
                : Component.translatable("gui.oel_extractor.trim").getString();
        g.drawString(font,
                Component.translatable("gui.oel_extractor.info_material").getString()
                + menu.getMaterialWeight() + "g " + typeLabel + " §7| " + menu.getStrain().getColoredName(),
                x + 8, y + 66, 0xFFFFFF, false);
        g.drawString(font,
                Component.translatable("gui.oel_extractor.info_solvent").getString()
                + menu.getSolventCount(),
                x + 8, y + 76, 0xFFFFFF, false);
        g.drawString(font,
                Component.translatable("gui.oel_extractor.info_oil").getString()
                + menu.getExpectedOilAmount()
                + Component.translatable("gui.oel_extractor.info_quality_sep").getString()
                + menu.getBaseQuality().getColoredName(),
                x + 8, y + 86, 0xFFFFFF, false);

        // Status hint
        if (!menu.isExtracting() && !menu.hasOutput()) {
            String hint = null;
            if (menu.getSolventCount() < 1) {
                hint = Component.translatable("gui.oel_extractor.hint_solvent_needed").getString();
            } else if (menu.getMaterialWeight() < OilExtractorBlockEntity.MIN_MATERIAL_WEIGHT) {
                hint = String.format(
                        Component.translatable("gui.oel_extractor.hint_min_material").getString(),
                        OilExtractorBlockEntity.MIN_MATERIAL_WEIGHT);
            }
            if (hint != null) g.drawWordWrap(font, Component.literal(hint), x + 8, y + 116, 160, 0xAAAAAA);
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
                            .handleInventoryButtonClick(this.menu.containerId, OilExtractorMenu.BUTTON_START);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
