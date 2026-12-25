package de.rolandsw.schedulemc.vehicle.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.vehicle.TireSeasonType;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import de.rolandsw.schedulemc.vehicle.menu.VehicleMenu;
import de.rolandsw.schedulemc.vehicle.util.SereneSeasonsCompat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Zustand des Fahrzeugs, Wartungsfach, Kofferraum und Schnellleiste. */
public class VehicleScreen extends AbstractContainerScreen<VehicleMenu> {
    // Frame colors (3D beveled Minecraft style)
    private static final int COL_BLACK = 0xFF000000;
    private static final int COL_WHITE = UiTheme.LINE;
    private static final int COL_SHADOW = 0xFF101114;
    private static final int COL_BG = UiTheme.BG;
    // Card colors
    private static final int COL_CARD_BG = UiTheme.SURFACE;
    private static final int COL_CARD_HEADER = UiTheme.SURFACE_HOVER;
    private static final int COL_SLOT_BG = UiTheme.SLOT;
    // Bar colors
    private static final int COL_BAR_BG = UiTheme.SLOT;
    private static final int COL_GREEN = 0xFF00CC00;
    private static final int COL_YELLOW = 0xFFCCCC00;
    private static final int COL_RED = 0xFFCC0000;
    // Text colors
    private static final int TEXT_DARK = 0xE8E6E1;
    private static final int TEXT_WHITE = 0xFFFFFF;
    private static final int TEXT_LIGHT = 0xDDDDDD;

    private final VehicleEntity vehicle;
    private final int trunkSlots;
    private final int hotbarY;

    public VehicleScreen(VehicleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.vehicle = menu.getVehicle();
        this.trunkSlots = menu.trunkSlots();
        this.hotbarY = menu.hotbarY();
        imageWidth = 176;
        imageHeight = hotbarY + 18 + 6;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int x = leftPos;
        int y = topPos;
        int w = imageWidth;
        drawFrame(g, x, y, w, imageHeight);

        drawInsetPanel(g, x + 5, y + 4, w - 10, 90, COL_CARD_BG);
        g.fill(x + 6, y + 5, x + w - 6, y + 17, COL_CARD_HEADER);
        int barX = x + 68;
        int barW = 42;
        drawBar(g, barX, y + 21, barW, 5, fuelPercent(), false);
        drawBar(g, barX, y + 33, barW, 5, batteryPercent(), false);
        drawBar(g, barX, y + 45, barW, 5, damagePercent(), true);
        drawBar(g, barX, y + 57, barW, 5, temperaturePercent(), true);

        drawInsetPanel(g, x + 5, y + 95, w - 10, 22, COL_CARD_BG);
        drawSlotBg(g, x + 150, y + 97);

        int rows = (trunkSlots + 8) / 9;
        if (rows > 0) {
            drawInsetPanel(g, x + 5, y + 118, w - 10, rows * 18 + 13, COL_BG);
            g.fill(x + 6, y + 119, x + w - 6, y + 129, COL_CARD_HEADER);
            for (int i = 0; i < trunkSlots; i++) {
                drawSlotBg(g, x + 8 + i % 9 * 18, y + VehicleMenu.TRUNK_Y + i / 9 * 18);
            }
        }

        drawInsetPanel(g, x + 5, y + hotbarY - 14, w - 10, 35, COL_BG);
        g.fill(x + 6, y + hotbarY - 13, x + w - 6, y + hotbarY - 2, COL_CARD_HEADER);
        for (int column = 0; column < 9; column++) {
            drawSlotBg(g, x + 8 + column * 18, y + hotbarY);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        if (vehicle == null) return;
        g.drawString(font, Component.translatable("gui.vehicle.status.title"), 8, 6, TEXT_WHITE, false);
        int ly = 19;
        line(g, "gui.vehicle.status.fuel", String.format("%.0f%% %.1fL", fuelPercent(), vehicle.getFuel() / 1000.0F), ly);
        line(g, "gui.vehicle.status.battery", String.format("%.0f%% %.1fV", batteryPercent(), 11.0F + batteryPercent() * 0.015F), ly += 12);
        line(g, "gui.vehicle.status.damage", String.format("%.1f%%", damagePercent()), ly += 12);
        boolean fahrenheit = de.rolandsw.schedulemc.config.ModConfigHandler.VEHICLE_CLIENT.tempInFahrenheit.get();
        line(g, "gui.vehicle.status.temperature", fahrenheit ? String.format("%.0f°F", vehicle.getTemperature() * 9 / 5 + 32)
                : String.format("%.0f°C", vehicle.getTemperature()), ly += 12);
        line(g, "gui.vehicle.status.tire", tireName(), ly += 12);
        line(g, "gui.vehicle.status.season", seasonName(), ly + 12);

        g.drawString(font, Component.translatable("gui.vehicle.maintenance"), 8, 98, TEXT_DARK, false);
        int nameColor = trunkSlots > 0 ? TEXT_WHITE : TEXT_DARK;
        g.drawString(font, vehicle.getDisplayName().getVisualOrderText(), 8, 120, nameColor, false);
        String odometer = String.format("%,d Bl.", vehicle.getOdometer()).replace(',', '.');
        drawRightAligned(g, odometer, 170, 120, trunkSlots > 0 ? TEXT_LIGHT : TEXT_DARK);
        g.drawString(font, Component.translatable("gui.vehicle.hotbar"), 8, hotbarY - 11, TEXT_WHITE, false);
    }

    private void line(GuiGraphics g, String key, String value, int y) {
        g.drawString(font, Component.translatable(key), 9, y, TEXT_DARK, false);
        drawRightAligned(g, value, 168, y, TEXT_DARK);
    }

    private float fuelPercent() {
        return vehicle == null ? 0 : 100F * vehicle.getFuel() / Math.max(1, vehicle.getTankCapacity());
    }

    private float batteryPercent() {
        return vehicle == null ? 0 : 100F * vehicle.getBattery() / VehicleEntity.MAX_BATTERY;
    }

    private float damagePercent() {
        return vehicle == null ? 0 : Math.min(vehicle.getDamage(), 100);
    }

    private float temperaturePercent() {
        return vehicle == null ? 0 : Math.min(100, vehicle.getTemperature() / 120.0F * 100.0F);
    }

    private String tireName() {
        if (vehicle.type.tires == de.rolandsw.schedulemc.vehicle.VehicleType.TireFamily.NONE) return "-";
        TireSeasonType season = vehicle.getTireSeason();
        return Component.translatable(switch (season) {
            case SUMMER -> "gui.vehicle.tire.summer";
            case WINTER -> "gui.vehicle.tire.winter";
            case ALL_SEASON -> "gui.vehicle.tire.allseason";
        }).getString();
    }

    private String seasonName() {
        var level = vehicle.level();
        if (SereneSeasonsCompat.isSereneSeasonsLoaded()) {
            if (SereneSeasonsCompat.isWinterConditions(level)) return Component.translatable("gui.vehicle.season.winter").getString();
            if (SereneSeasonsCompat.isSummerConditions(level)) return Component.translatable("gui.vehicle.season.summer").getString();
            return Component.translatable("gui.vehicle.season.other").getString();
        }
        float temperature = level.getBiome(vehicle.blockPosition()).value().getBaseTemperature();
        return Component.translatable(temperature < 0.15F ? "gui.vehicle.season.cold" : "gui.vehicle.season.warm").getString();
    }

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

    private void drawSlotBg(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 1, COL_SHADOW);
        g.fill(x, y, x + 1, y + 18, COL_SHADOW);
        g.fill(x + 1, y + 17, x + 18, y + 18, COL_WHITE);
        g.fill(x + 17, y + 1, x + 18, y + 18, COL_WHITE);
        g.fill(x + 1, y + 1, x + 17, y + 17, COL_SLOT_BG);
    }

    private void drawBar(GuiGraphics g, int x, int y, int w, int h, float percent, boolean inverted) {
        g.fill(x, y, x + w, y + h, COL_BAR_BG);
        float clamped = Math.max(0, Math.min(100, percent));
        int fillW = (int) (w * clamped / 100.0f);
        if (fillW > 0) {
            g.fill(x, y, x + fillW, y + h, getBarColor(clamped, inverted));
        }
    }

    private int getBarColor(float percent, boolean inverted) {
        float eff = inverted ? percent : (100 - percent);
        if (eff > 75) return COL_RED;
        if (eff > 50) return COL_YELLOW;
        return COL_GREEN;
    }

    private void drawRightAligned(GuiGraphics g, String text, int rightX, int y, int color) {
        g.drawString(font, text, rightX - font.width(text), y, color, false);
    }

}
