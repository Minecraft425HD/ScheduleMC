package de.rolandsw.schedulemc.client.gui.config;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Client Config Screen - Vehicle & Debug Settings
 */
@OnlyIn(Dist.CLIENT)
public class ClientConfigScreen extends Screen {

    private final Screen parent;
    private Button thirdPersonButton;
    private Button tempUnitButton;
    private Button debugLoggingButton;
    private VolumeSlider volumeSlider;
    private ZoomSlider zoomSlider;

    public ClientConfigScreen(Screen parent) {
        super(Component.literal(ConfigLabel.t("Client Settings")));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();

        int leftColumn = this.width / 2 - 155;
        int rightColumn = this.width / 2 + 5;
        int buttonWidth = 150;
        int startY = 60;
        int spacing = 25;

        // === VEHICLE SETTINGS ===

        boolean thirdPerson = ModConfigHandler.VEHICLE_CLIENT.thirdPersonEnter.get();
        thirdPersonButton = Button.builder(
            Component.literal(ConfigLabel.t("Third Person: ") + (thirdPerson ? ConfigLabel.t("§aON") : ConfigLabel.t("§cOFF"))),
            button -> {
                boolean current = ModConfigHandler.VEHICLE_CLIENT.thirdPersonEnter.get();
                ModConfigHandler.VEHICLE_CLIENT.thirdPersonEnter.set(!current);
                ModConfigHandler.CLIENT_SPEC.save();
                button.setMessage(Component.literal(ConfigLabel.t("Third Person: ") + (!current ? ConfigLabel.t("§aON") : ConfigLabel.t("§cOFF"))));
            }
        )
        .bounds(leftColumn, startY, buttonWidth, 20)
        .build();
        this.addRenderableWidget(thirdPersonButton);

        boolean fahrenheit = ModConfigHandler.VEHICLE_CLIENT.tempInFahrenheit.get();
        tempUnitButton = Button.builder(
            Component.literal(ConfigLabel.t("Temp: ") + (fahrenheit ? "§e°F" : "§b°C")),
            button -> {
                boolean current = ModConfigHandler.VEHICLE_CLIENT.tempInFahrenheit.get();
                ModConfigHandler.VEHICLE_CLIENT.tempInFahrenheit.set(!current);
                ModConfigHandler.CLIENT_SPEC.save();
                button.setMessage(Component.literal(ConfigLabel.t("Temp: ") + (!current ? "§e°F" : "§b°C")));
            }
        )
        .bounds(rightColumn, startY, buttonWidth, 20)
        .build();
        this.addRenderableWidget(tempUnitButton);

        volumeSlider = new VolumeSlider(leftColumn, startY + spacing, buttonWidth);
        this.addRenderableWidget(volumeSlider);

        zoomSlider = new ZoomSlider(rightColumn, startY + spacing, buttonWidth);
        this.addRenderableWidget(zoomSlider);

        // === DEBUG SETTINGS ===

        boolean debugEnabled = ModConfigHandler.VEHICLE_CLIENT.debugLogging.get();
        debugLoggingButton = Button.builder(
            Component.literal(ConfigLabel.t("Debug Log: ") + (debugEnabled ? ConfigLabel.t("§aON") : ConfigLabel.t("§cOFF"))),
            button -> {
                boolean current = ModConfigHandler.VEHICLE_CLIENT.debugLogging.get();
                ModConfigHandler.VEHICLE_CLIENT.debugLogging.set(!current);
                ModConfigHandler.CLIENT_SPEC.save();
                button.setMessage(Component.literal(ConfigLabel.t("Debug Log: ") + (!current ? ConfigLabel.t("§aON") : ConfigLabel.t("§cOFF"))));
            }
        )
        .bounds(this.width / 2 - 75, startY + spacing * 2, 150, 20)
        .build();
        this.addRenderableWidget(debugLoggingButton);

        // Back Button
        this.addRenderableWidget(Button.builder(
            Component.literal(ConfigLabel.t("« Back")),
            button -> this.minecraft.setScreen(parent)
        )
        .bounds(this.width / 2 - 100, this.height - 28, 200, 20)
        .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFF);
        graphics.drawCenteredString(this.font,
            Component.literal(ConfigLabel.t("§6§lVehicle Settings")),
            this.width / 2, 45, 0xFFFFFF);
        graphics.drawCenteredString(this.font,
            Component.literal(ConfigLabel.t("§c§lDebug Settings")),
            this.width / 2, 45 + 50, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    private static class VolumeSlider extends AbstractSliderButton {
        public VolumeSlider(int x, int y, int width) {
            super(x, y, width, 20, Component.empty(),
                ModConfigHandler.VEHICLE_CLIENT.vehicleVolume.get());
            updateMessage();  // NOPMD
        }

        @Override
        protected void updateMessage() {
            int percent = (int)(this.value * 100);
            this.setMessage(Component.literal(ConfigLabel.t("Volume: §e") + percent + "%"));
        }

        @Override
        protected void applyValue() {
            ModConfigHandler.VEHICLE_CLIENT.vehicleVolume.set(this.value);
            ModConfigHandler.CLIENT_SPEC.save();
        }
    }

    private static class ZoomSlider extends AbstractSliderButton {
        public ZoomSlider(int x, int y, int width) {
            super(x, y, width, 20, Component.empty(),
                (ModConfigHandler.VEHICLE_CLIENT.vehicleZoom.get() - 1.0) / 19.0);
            updateMessage();  // NOPMD
        }

        @Override
        protected void updateMessage() {
            double zoom = 1.0 + (this.value * 19.0);
            this.setMessage(Component.literal(ConfigLabel.t("Zoom: §e") + String.format("%.1f", zoom)));
        }

        @Override
        protected void applyValue() {
            double zoom = 1.0 + (this.value * 19.0);
            ModConfigHandler.VEHICLE_CLIENT.vehicleZoom.set(zoom);
            ModConfigHandler.CLIENT_SPEC.save();
        }
    }
}
