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
 * NPC & Navigation Config Screen
 */
@OnlyIn(Dist.CLIENT)
public class NPCConfigScreen extends Screen {
    private final Screen parent;

    public NPCConfigScreen(Screen parent) {
        super(Component.literal(ConfigLabel.t("NPC & Navigation Settings")));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();

        int centerX = this.width / 2;
        int y = 52;
        int s = 22;
        int w = 200;

        // NAVIGATION SETTINGS
        this.addRenderableWidget(new IntSlider(centerX - w/2, y, w,
            "Scan Radius: §e%d blocks",
            ModConfigHandler.COMMON.NAVIGATION_SCAN_RADIUS, 100, 2000));

        this.addRenderableWidget(new IntSlider(centerX - w/2, y + s, w,
            "Path Update: §e%d ms",
            ModConfigHandler.COMMON.NAVIGATION_PATH_UPDATE_INTERVAL, 500, 10000));

        this.addRenderableWidget(new DoubleSlider(centerX - w/2, y + s * 2, w,
            "Arrival Distance: §e%.1f blocks",
            ModConfigHandler.COMMON.NAVIGATION_ARRIVAL_DISTANCE, 1.0, 50.0));

        // TEXT ABOVE THE HEADS
        this.addRenderableWidget(toggle(centerX - w/2, y + s * 3, w / 2 - 2, "Overhead Text", ModConfigHandler.COMMON.OVERHEAD_ENABLED));
        this.addRenderableWidget(toggle(centerX + 2, y + s * 3, w / 2 - 2, "Speech", ModConfigHandler.COMMON.OVERHEAD_SPEECH_ENABLED));
        this.addRenderableWidget(new IntSlider(centerX - w/2, y + s * 4, w,
            "Overhead Distance: §e%d blocks",
            ModConfigHandler.COMMON.OVERHEAD_MAX_DISTANCE, 8, 64));

        // Block Lists Button
        this.addRenderableWidget(new UiButton(centerX - w / 2, y + s * 5, w, 20,
            Component.literal(ConfigLabel.t("§e⬛ NPC & Road Block Lists...")), button -> this.minecraft.setScreen(new NPCBlockListConfigScreen(this))
        , UiButton.Style.NORMAL));

        // Back Button
        this.addRenderableWidget(new UiButton(this.width / 2 - 100, this.height - 28, 200, 20, 
            Component.literal(ConfigLabel.t("« Back")), button -> this.minecraft.setScreen(parent)
        , UiButton.Style.NORMAL));
    }

    private Button toggle(int x, int y, int w, String name, net.minecraftforge.common.ForgeConfigSpec.BooleanValue config) {
        return new UiButton(x, y, w, 20, toggleText(name, ConfigIO.get(config)), button -> {
            ConfigIO.set(config, !ConfigIO.get(config));
            ConfigIO.flush();
            button.setMessage(toggleText(name, ConfigIO.get(config)));
        }, UiButton.Style.NORMAL);
    }

    private static Component toggleText(String name, boolean on) {
        return Component.literal(ConfigLabel.t(name) + ": " + (on ? "§a✔" : "§c✘"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, 18, 0xFFFFFF);
        graphics.drawCenteredString(this.font,
            Component.literal(ConfigLabel.t("§7NPC Pathfinding & Navigation")),
            this.width / 2, 36, 0x808080);

    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    // === SLIDER CLASSES ===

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
