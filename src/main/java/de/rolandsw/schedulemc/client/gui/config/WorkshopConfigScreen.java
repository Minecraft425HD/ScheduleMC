package de.rolandsw.schedulemc.client.gui.config;

import de.rolandsw.schedulemc.client.gui.theme.UiSlider;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Workshop/Workshop Config Screen - 12 Vehicle Workshop Options
 */
@OnlyIn(Dist.CLIENT)
public class WorkshopConfigScreen extends Screen {
    private final Screen parent;

    public WorkshopConfigScreen(Screen parent) {
        super(Component.literal(ConfigLabel.t("Workshop/Workshop Settings")));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();

        int leftCol = this.width / 2 - 155;
        int rightCol = this.width / 2 + 5;
        int w = 150;
        int y = 60;
        int s = 25;

        // === BASIC SERVICES ===

        this.addRenderableWidget(new DoubleSlider(leftCol, y, w,
            "Inspection: §e%.0f€",
            ModConfigHandler.COMMON.WORKSHOP_BASE_INSPECTION_FEE, 1, 1000));

        this.addRenderableWidget(new DoubleSlider(rightCol, y, w,
            "Repair/%%: §e%.2f€",
            ModConfigHandler.COMMON.WORKSHOP_REPAIR_COST_PER_PERCENT, 0.1, 100.0));

        this.addRenderableWidget(new DoubleSlider(leftCol, y + s, w,
            "Battery/%%: §e%.2f€",
            ModConfigHandler.COMMON.WORKSHOP_BATTERY_COST_PER_PERCENT, 0.1, 50.0));

        this.addRenderableWidget(new DoubleSlider(rightCol, y + s, w,
            "Oil Change: §e%.0f€",
            ModConfigHandler.COMMON.WORKSHOP_OIL_CHANGE_COST, 1.0, 500.0));

        // === MOTOR UPGRADES ===

        this.addRenderableWidget(new DoubleSlider(leftCol, y + s * 2, w,
            "Motor Lvl2: §e%.0f€",
            ModConfigHandler.COMMON.WORKSHOP_MOTOR_UPGRADE_COST_LVL2, 10.0, 10000.0));

        this.addRenderableWidget(new DoubleSlider(rightCol, y + s * 2, w,
            "Motor Lvl3: §e%.0f€",
            ModConfigHandler.COMMON.WORKSHOP_MOTOR_UPGRADE_COST_LVL3, 10.0, 20000.0));

        // === TANK UPGRADES ===

        this.addRenderableWidget(new DoubleSlider(leftCol, y + s * 3, w,
            "Tank Lvl2: §e%.0f€",
            ModConfigHandler.COMMON.WORKSHOP_TANK_UPGRADE_COST_LVL2, 10.0, 5000.0));

        this.addRenderableWidget(new DoubleSlider(rightCol, y + s * 3, w,
            "Tank Lvl3: §e%.0f€",
            ModConfigHandler.COMMON.WORKSHOP_TANK_UPGRADE_COST_LVL3, 10.0, 10000.0));

        // === OTHER UPGRADES ===

        this.addRenderableWidget(new DoubleSlider(leftCol, y + s * 4, w,
            "Tires: §e%.0f€",
            ModConfigHandler.COMMON.WORKSHOP_TIRE_UPGRADE_COST, 10.0, 5000.0));

        this.addRenderableWidget(new DoubleSlider(rightCol, y + s * 4, w,
            "Paint: §e%.0f€",
            ModConfigHandler.COMMON.WORKSHOP_PAINT_CHANGE_COST, 10.0, 5000.0));

        // === FENDER UPGRADES ===

        this.addRenderableWidget(new DoubleSlider(leftCol, y + s * 5, w,
            "Fender Lvl2: §e%.0f€",
            ModConfigHandler.COMMON.WORKSHOP_FENDER_UPGRADE_COST_LVL2, 10.0, 5000.0));

        this.addRenderableWidget(new DoubleSlider(rightCol, y + s * 5, w,
            "Fender Lvl3: §e%.0f€",
            ModConfigHandler.COMMON.WORKSHOP_FENDER_UPGRADE_COST_LVL3, 10.0, 10000.0));

        // Back Button
        this.addRenderableWidget(new UiButton(this.width / 2 - 100, this.height - 28, 200, 20, 
            Component.literal(ConfigLabel.t("« Back")), button -> this.minecraft.setScreen(parent)
        , UiButton.Style.NORMAL));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFF);
        graphics.drawCenteredString(this.font,
            Component.literal(ConfigLabel.t("§7Vehicle Repair & Upgrade Prices")),
            this.width / 2, 40, 0x808080);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    // === SLIDER CLASS ===

    private static class DoubleSlider extends UiSlider {
        private final net.minecraftforge.common.ForgeConfigSpec.DoubleValue config;
        private final double min, max;
        private final String format;

        public DoubleSlider(int x, int y, int w, String format,
                           net.minecraftforge.common.ForgeConfigSpec.DoubleValue config,
                           double min, double max) {
            super(x, y, w, 20, Component.empty(), (ConfigIO.get(config) - min) / (max - min));
            this.config = config;
            this.min = min;
            this.max = max;
            this.format = format;
            updateMessage();  // NOPMD
        }

        @Override
        protected void updateMessage() {
            double val = min + (value * (max - min));
            this.setMessage(Component.literal(ConfigLabel.render(format, val)));
        }

        @Override
        protected void applyValue() {
            double val = min + (value * (max - min));
            ConfigIO.set(config, val);
            ConfigIO.flush();
        }
    }
}
