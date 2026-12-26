package de.rolandsw.schedulemc.vehicle.client.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import com.mojang.blaze3d.systems.RenderSystem;
import de.rolandsw.schedulemc.vehicle.blocks.tileentity.TileEntityFuelStation;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import de.rolandsw.schedulemc.vehicle.menu.FuelStationMenu;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * Card-based fuel station GUI - fully programmatic rendering.
 * 3 cards: Vehicle Info, Prices (day/night), Fueling Session.
 * No slots, no player inventory.
 */
public class FuelStationScreen extends AbstractContainerScreen<FuelStationMenu> {


    // Frame colors
    private static final int COL_BLACK = 0xFF000000;
    private static final int COL_WHITE = UiTheme.LINE;
    private static final int COL_SHADOW = 0xFF101114;
    private static final int COL_BG = UiTheme.BG;

    // Card colors
    private static final int COL_CARD_BG = UiTheme.SURFACE;
    private static final int COL_CARD_HEADER = UiTheme.SURFACE_HOVER;

    // Bar colors
    private static final int COL_BAR_BG = UiTheme.SLOT;
    private static final int COL_BAR_FILL = 0xFF00AA00;

    // Text colors
    private static final int TEXT_DARK = 0xE8E6E1;
    private static final int TEXT_WHITE = 0xFFFFFF;
    private static final int TEXT_GREEN = 0x55FF55;
    private static final int TEXT_GRAY = 0x888888;

    private final TileEntityFuelStation fuelStation;

    protected Button buttonStart;
    protected Button buttonStop;

    public FuelStationScreen(FuelStationMenu container, Inventory playerInventory, Component title) {
        super(container, playerInventory, title);
        this.fuelStation = container.getFuelStation();

        imageWidth = 176;
        imageHeight = 178;
    }

    @Override
    protected void init() {
        super.init();

        // START button: left half
        buttonStart = addRenderableWidget(new UiButton(leftPos + 8, topPos + 150, 75, 20, Component.translatable("button.vehicle.start"), button -> {
            fuelStation.setFueling(true);
            fuelStation.sendStartFuelPacket(true);
        }, UiButton.Style.NORMAL));

        // STOP button: right half
        buttonStop = addRenderableWidget(new UiButton(leftPos + 93, topPos + 150, 75, 20, Component.translatable("button.vehicle.stop"), button -> {
            fuelStation.setFueling(false);
            fuelStation.sendStartFuelPacket(false);
            minecraft.setScreen(null);
        }, UiButton.Style.NORMAL));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTicks, int mouseX, int mouseY) {
        // Fully programmatic - do NOT call super
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        int x = leftPos;
        int y = topPos;
        int w = imageWidth;
        int h = imageHeight;

        // === Main GUI frame (3D beveled) ===
        drawFrame(g, x, y, w, h);

        // === CARD 1: Vehicle Info (Y=4, h=60) ===
        drawInsetPanel(g, x + 5, y + 4, w - 10, 60, COL_CARD_BG);
        g.fill(x + 6, y + 5, x + w - 6, y + 17, COL_CARD_HEADER);

        // Tank fill bar (only when vehicle present)
        IFluidHandler handler = fuelStation.getFluidHandlerInFront();
        if (handler != null && fuelStation.getEntityInFront() != null) {
            int barX = x + 8;
            int barY = y + 55;
            int barW = 120;
            int barH = 5;
            g.fill(barX, barY, barX + barW, barY + barH, COL_BAR_BG);
            float percent = getTankPercent(handler);
            int fillW = (int) (barW * percent);
            if (fillW > 0) {
                g.fill(barX, barY, barX + fillW, barY + barH, COL_BAR_FILL);
            }
        }

        // === CARD 2: Prices (Y=66, h=40) ===
        drawInsetPanel(g, x + 5, y + 66, w - 10, 40, COL_CARD_BG);
        g.fill(x + 6, y + 67, x + w - 6, y + 79, COL_CARD_HEADER);

        // === CARD 3: Fueling Session (Y=108, h=66) ===
        drawInsetPanel(g, x + 5, y + 108, w - 10, 66, COL_CARD_BG);
        g.fill(x + 6, y + 109, x + w - 6, y + 121, COL_CARD_HEADER);

        // Button state
        buttonStart.active = !fuelStation.isFueling() && fuelStation.getFluidHandlerInFront() != null;
        buttonStop.active = fuelStation.isFueling();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // Do NOT call super - fully custom

        // === CARD 1: Vehicle Info ===
        g.drawString(font, Component.translatable("gui.fuel_station").getString(), 8, 6, TEXT_WHITE, false);

        Entity entity = fuelStation.getEntityInFront();
        IFluidHandler handler = fuelStation.getFluidHandlerInFront();
        if (entity != null && handler != null) {
            // Vehicle name
            String name;
            if (entity instanceof VehicleEntity vehicle) {
                name = vehicle.getDisplayName().getString();
            } else {
                name = entity.getDisplayName().getString();
            }
            g.drawString(font, Component.translatable("fuel_station.vehicle_info",
                    Component.literal(name).withStyle(ChatFormatting.WHITE)).getVisualOrderText(),
                    8, 19, TEXT_DARK, false);

            // Odometer
            if (entity instanceof VehicleEntity vehicle) {
                long odo = vehicle.getOdometer();
                String sep = Component.translatable("workshop.gui.thousand_sep").getString();
                String odometerText = Component.translatable("fuel_station.odometer_format",
                        String.format("%,d", odo).replace(",", sep)).getString();
                g.drawString(font, Component.translatable("fuel_station.odometer",
                        Component.literal(odometerText).withStyle(ChatFormatting.WHITE)).getVisualOrderText(),
                        8, 31, TEXT_DARK, false);
            }

            // Tank level text
            if (handler.getTanks() > 0) {
                FluidStack tank = handler.getFluidInTank(0);
                int cur = tank.getAmount();
                int max = handler.getTankCapacity(0);
                g.drawString(font, Component.translatable("fuel_station.vehicle_fuel_amount",
                        Component.literal(String.valueOf(cur)).withStyle(ChatFormatting.WHITE),
                        Component.literal(String.valueOf(max)).withStyle(ChatFormatting.WHITE)).getVisualOrderText(),
                        8, 43, TEXT_DARK, false);

                // Percentage text after bar
                int pct = max > 0 ? (int) (100f * cur / max) : 0;
                drawRightAligned(g, Component.translatable("gui.progress_percent", pct).getString(), 168, 54, TEXT_DARK);
            }
        } else {
            // No vehicle
            g.drawString(font, Component.translatable("fuel_station.no_vehicle").getVisualOrderText(),
                    8, 19, TEXT_DARK, false);
        }

        // === CARD 2: Prices ===
        g.drawString(font, Component.translatable("gui.fuel_station.prices").getString(), 8, 68, TEXT_WHITE, false);

        boolean isDay = isDaytime();
        int morningPrice = fuelStation.getMorningPrice();
        int eveningPrice = fuelStation.getEveningPrice();

        // Day price line (highlighted green if active)
        // morningPrice = Cent pro 10mB → pro 1000mB = morningPrice Euro
        String dayText = String.format(Component.translatable("fuel_station.day_price_format").getString(), String.format("%.2f", (double) morningPrice));
        g.drawString(font, dayText, 8, 81, isDay ? TEXT_GREEN : TEXT_GRAY, false);
        if (isDay) {
            drawRightAligned(g, "\u25C0", 168, 81, TEXT_GREEN);
        }

        // Night price line
        String nightText = String.format(Component.translatable("fuel_station.night_price_format").getString(), String.format("%.2f", (double) eveningPrice));
        g.drawString(font, nightText, 8, 93, !isDay ? TEXT_GREEN : TEXT_GRAY, false);
        if (!isDay) {
            drawRightAligned(g, "\u25C0", 168, 93, TEXT_GREEN);
        }

        // === CARD 3: Fueling Session ===
        g.drawString(font, Component.translatable("gui.fuel_station.fueling").getString(), 8, 110, TEXT_WHITE, false);

        // Fueled amount
        int fueled = fuelStation.getFuelCounter();
        g.drawString(font, Component.translatable("fuel_station.refueled",
                Component.literal(String.valueOf(fueled)).withStyle(ChatFormatting.WHITE)).getVisualOrderText(),
                8, 123, TEXT_DARK, false);

        // Session cost (in cents, formatted as euros incl. MwSt)
        int costCents = fuelStation.getTotalCostThisSessionCents();
        String costText = de.rolandsw.schedulemc.util.MoneyFormat.format(costCents / 100.0);
        Component costLine = Component.translatable("gui.fuel_station.session_cost",
                Component.literal(costText).withStyle(ChatFormatting.GOLD))
                .append(Component.translatable("fuel_station.tax_label").withStyle(ChatFormatting.GRAY));
        g.drawString(font, costLine.getVisualOrderText(), 8, 135, TEXT_DARK, false);
    }

    // ==================== Helpers ====================

    private float getTankPercent(IFluidHandler handler) {
        if (handler.getTanks() <= 0) return 0f;
        int cur = handler.getFluidInTank(0).getAmount();
        int max = handler.getTankCapacity(0);
        return max > 0 ? (float) cur / max : 0f;
    }

    private boolean isDaytime() {
        if (minecraft != null && minecraft.level != null) {  // NOPMD
            return minecraft.level.getDayTime() % 24000 < 12000;
        }
        return true;
    }

    private void drawRightAligned(GuiGraphics g, String text, int rightX, int y, int color) {
        int textW = font.width(text);
        g.drawString(font, text, rightX - textW, y, color, false);
    }

    // ==================== Drawing Helpers ====================

    private void drawFrame(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + 1, COL_BLACK);
        g.fill(x, y + h - 1, x + w, y + h, COL_BLACK);
        g.fill(x, y, x + 1, y + h, COL_BLACK);
        g.fill(x + w - 1, y, x + w, y + h, COL_BLACK);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, COL_WHITE);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, COL_WHITE);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, COL_SHADOW);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, COL_SHADOW);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, COL_BG);
    }

    private void drawInsetPanel(GuiGraphics g, int x, int y, int w, int h, int bgColor) {
        g.fill(x, y, x + w, y + 1, COL_SHADOW);
        g.fill(x, y, x + 1, y + h, COL_SHADOW);
        g.fill(x, y + h - 1, x + w, y + h, COL_WHITE);
        g.fill(x + w - 1, y, x + w, y + h, COL_WHITE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, bgColor);
    }

    // ==================== Overrides ====================

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (fuelStation.isFueling()) {
            if (keyCode == 256 || keyCode == 69) {
                if (minecraft.player != null) {
                    minecraft.player.displayClientMessage(
                        Component.translatable("message.fuel_station.stop_refueling")
                            .withStyle(ChatFormatting.RED),
                        true
                    );
                }
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (fuelStation.isFueling()) {
            fuelStation.setFueling(false);
            fuelStation.sendStartFuelPacket(false);
        }
        super.onClose();
    }
}
