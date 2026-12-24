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

@OnlyIn(Dist.CLIENT)
public class DynamicPricingConfigScreen extends Screen {
    private final Screen parent;

    public DynamicPricingConfigScreen(Screen parent) {
        super(Component.literal(ConfigLabel.t("Dynamic Pricing (UDPS)")));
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

        boolean enabled = ConfigIO.get(ModConfigHandler.COMMON.DYNAMIC_PRICING_ENABLED);
        this.addRenderableWidget(new UiButton(this.width / 2 - 75, y, 150, 20, 
            Component.literal(ConfigLabel.t("UDPS: ") + (enabled ? ConfigLabel.t("§aENABLED") : ConfigLabel.t("§cDISABLED"))), button -> {
                boolean c = ConfigIO.get(ModConfigHandler.COMMON.DYNAMIC_PRICING_ENABLED);
                ConfigIO.set(ModConfigHandler.COMMON.DYNAMIC_PRICING_ENABLED, !c);
                ConfigIO.flush();
                button.setMessage(Component.literal(ConfigLabel.t("UDPS: ") + (!c ? ConfigLabel.t("§aENABLED") : ConfigLabel.t("§cDISABLED"))));
            }, UiButton.Style.NORMAL));

        this.addRenderableWidget(new DoubleSlider(leftCol, y + s, w,
            "SD Factor: §e%.1f",
            ModConfigHandler.COMMON.DYNAMIC_PRICING_SD_FACTOR, 0, 1.0));

        this.addRenderableWidget(new DoubleSlider(rightCol, y + s, w,
            "Min Mult: §e%.1fx",
            ModConfigHandler.COMMON.DYNAMIC_PRICING_MIN_MULTIPLIER, 0.1, 1.0));

        this.addRenderableWidget(new DoubleSlider(leftCol, y + s * 2, w,
            "Max Mult: §e%.1fx",
            ModConfigHandler.COMMON.DYNAMIC_PRICING_MAX_MULTIPLIER, 1.0, 20.0));

        this.addRenderableWidget(new IntSlider(rightCol, y + s * 2, w,
            "Update: §e%dmin",
            ModConfigHandler.COMMON.DYNAMIC_PRICING_UPDATE_INTERVAL_MINUTES, 1, 30));

        this.addRenderableWidget(new DoubleSlider(leftCol, y + s * 3, w,
            "SD Decay: §e%.3f",
            ModConfigHandler.COMMON.DYNAMIC_PRICING_SD_DECAY_RATE, 0.001, 0.1));

        this.addRenderableWidget(new DoubleSlider(rightCol, y + s * 3, w,
            "Food Cost: §e%.0f€",
            ModConfigHandler.COMMON.DYNAMIC_PRICING_DAILY_FOOD_COST, 5, 200));

        this.addRenderableWidget(new DoubleSlider(leftCol, y + s * 4, w,
            "Ref Income: §e%.0f€",
            ModConfigHandler.COMMON.DYNAMIC_PRICING_DAILY_REFERENCE_INCOME, 50, 1000));

        this.addRenderableWidget(new UiButton(this.width / 2 - 100, this.height - 28, 200, 20, Component.literal(ConfigLabel.t("« Back")), button -> this.minecraft.setScreen(parent), UiButton.Style.NORMAL));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.literal(ConfigLabel.t("§7Unified Dynamic Pricing System - 8 Options")),
            this.width / 2, 40, 0x808080);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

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

    private static class IntSlider extends UiSlider {
        private final net.minecraftforge.common.ForgeConfigSpec.IntValue config;
        private final int min, max;
        private final String format;

        public IntSlider(int x, int y, int w, String format,
                        net.minecraftforge.common.ForgeConfigSpec.IntValue config,
                        int min, int max) {
            super(x, y, w, 20, Component.empty(), (double)(ConfigIO.get(config) - min) / (max - min));
            this.config = config;
            this.min = min;
            this.max = max;
            this.format = format;
            updateMessage();  // NOPMD
        }

        @Override
        protected void updateMessage() {
            int val = min + (int) Math.round(value * (max - min));
            this.setMessage(Component.literal(ConfigLabel.render(format, val)));
        }

        @Override
        protected void applyValue() {
            int val = min + (int) Math.round(value * (max - min));
            ConfigIO.set(config, val);
            ConfigIO.flush();
        }
    }
}
