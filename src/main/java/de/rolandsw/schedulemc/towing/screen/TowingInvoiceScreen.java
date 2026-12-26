package de.rolandsw.schedulemc.towing.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import com.mojang.blaze3d.systems.RenderSystem;
import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.towing.menu.TowingInvoiceMenu;
import de.rolandsw.schedulemc.towing.network.PayTowingInvoicePacket;
import de.rolandsw.schedulemc.towing.network.TowingNetworkHandler;
import de.rolandsw.schedulemc.util.MoneyFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * GUI Screen for towing invoice payment
 */
public class TowingInvoiceScreen extends AbstractContainerScreen<TowingInvoiceMenu> {
    private static final ResourceLocation TEXTURE =
        new ResourceLocation(ScheduleMC.MOD_ID, "textures/gui/towing_invoice.png");

    private Button payButton;

    public TowingInvoiceScreen(TowingInvoiceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = 166;
        this.imageWidth = 176;
    }

    @Override
    protected void init() {
        super.init();

        // Payment button
        this.payButton = new UiButton(leftPos + 28, topPos + 54, 120, 16, 
            Component.translatable("towing.invoice.pay"), button -> payInvoice(), UiButton.Style.NORMAL);

        addRenderableWidget(payButton);
    }

    private void payInvoice() {
        // Send payment packet to server
        TowingNetworkHandler.sendToServer(new PayTowingInvoicePacket(
            menu.getInvoice().getInvoiceId()
        ));
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        UiTheme.frame(graphics, leftPos, topPos, imageWidth, imageHeight);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 16, UiTheme.SURFACE);
        for (var slot : menu.slots) {
            graphics.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, UiTheme.SLOT_EDGE);
            graphics.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, UiTheme.SLOT);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Title
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xE8E6E1, false);

        // Invoice amount
        String amountText = MoneyFormat.formatNoDecimal(menu.getInvoice().getAmount());
        int amountWidth = this.font.width(amountText);
        graphics.drawString(this.font, amountText, (imageWidth - amountWidth) / 2, 20, 0xE8E6E1, false);

        // Towing yard info
        String yard = menu.getInvoice().getTowingYardPlotId();
        var plot = de.rolandsw.schedulemc.region.PlotManager.getPlot(yard);
        if (plot != null && plot.getPlotName() != null && !plot.getPlotName().isEmpty()) {
            yard = plot.getPlotName();
        }
        String yardText = Component.translatable("towing.invoice.yard", yard).getString();
        // lange Namen ohne Vorsatz, damit sie in eine Zeile passen
        if (this.font.width(yardText) > imageWidth - 16) {
            yardText = UiTheme.fit(this.font, yard, imageWidth - 16);
        }
        graphics.drawString(this.font, yardText, 8, 73, 0xE8E6E1, false);

        // Don't render "Inventory" label - keep it clean
    }
}
