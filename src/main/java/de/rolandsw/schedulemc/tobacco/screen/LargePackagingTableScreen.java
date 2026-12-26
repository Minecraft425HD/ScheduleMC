package de.rolandsw.schedulemc.tobacco.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.tobacco.menu.LargePackagingTableMenu;
import de.rolandsw.schedulemc.tobacco.network.ModNetworking;
import de.rolandsw.schedulemc.tobacco.network.LargePackageRequestPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * GUI für den Large Packaging Table (20g Pakete).
 *
 * Design orientiert sich an SmallPackagingTableScreen:
 *  - Gleiche Abmessungen (176 × 190)
 *  - Input-Slot oben Mitte (80, 20)
 *  - Pakete-Grid links (2 × 5), wie Schachteln-Seite bei Medium
 *  - Info-Panel rechts mit Gewichtsanzeige + "No material required"-Hinweis
 *  - Buttons zentriert auf y = 145, Hotbar auf y = 168
 */
public class LargePackagingTableScreen extends AbstractContainerScreen<LargePackagingTableMenu> {

    public LargePackagingTableScreen(LargePackagingTableMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = 240;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    // ─────────────────────────────────────────────────────────────
    // Buttons
    // ─────────────────────────────────────────────────────────────

    @Override
    protected void init() {
        super.init();

        int bw      = 50;
        int bh      = 18;
        int centerX = this.leftPos + this.imageWidth / 2;
        int bY      = this.topPos + 135;

        // 20g Button
        this.addRenderableWidget(
            new UiButton(centerX - 55, bY, bw, bh, 
                Component.translatable("gui.packaging_table.weight_20g"), btn -> onPackageButton(20), UiButton.Style.NORMAL)
        );

        // Entpacken Button
        this.addRenderableWidget(
            new UiButton(centerX + 5, bY, bw, bh, 
                Component.translatable("gui.common.unpack"), btn -> onPackageButton(-1), UiButton.Style.NORMAL)
        );
    }

    private void onPackageButton(int weight) {
        ModNetworking.sendToServer(new LargePackageRequestPacket(menu.blockEntity.getBlockPos(), weight));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers);
    }

    // ─────────────────────────────────────────────────────────────
    // Hintergrund
    // ─────────────────────────────────────────────────────────────

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Rahmen / Panel / Header – identisch zu Small
        g.fill(x,     y,     x + this.imageWidth,     y + this.imageHeight,     UiTheme.LINE);
        g.fill(x + 2, y + 2, x + this.imageWidth - 2, y + this.imageHeight - 2, UiTheme.BG);
        g.fill(x + 2, y + 2, x + this.imageWidth - 2, y + 18,                   UiTheme.SURFACE);

        renderSlotBorders(g, x, y);

    }

    private void renderSlotBorders(GuiGraphics g, int x, int y) {
        // Input-Slot – Mitte oben, wie Small + Medium

        // Pakete-Output (2 × 5 Grid) links, wie Schachteln in Medium
        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 2; col++) {
                drawSlot(g, x + 8 + col * 18, y + 40 + row * 18);
            }
        }

        // Hotbar
        for (var slot : menu.slots) {
            drawSlot(g, x + slot.x, y + slot.y);
        }
    }

    private void drawSlot(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, UiTheme.SLOT_EDGE);
        g.fill(x,     y,     x + 16, y + 16,  UiTheme.SLOT);
    }

    // ─────────────────────────────────────────────────────────────
    // Texte
    // ─────────────────────────────────────────────────────────────

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);

        int x = this.leftPos;
        int y = this.topPos;

        // Titel
        g.drawString(font,
            Component.translatable("block.schedulemc.large_packaging_table").getString(),
            x + 8, y + 6, 0xFFFFFF, false);

    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // Alle Labels werden in render() gezeichnet
    }
}
