package de.rolandsw.schedulemc.client.gui.config;

import de.rolandsw.schedulemc.client.gui.theme.UiSlider;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Police Config Screen - 36 Police System Options (SCROLLABLE!)
 * Organized into logical categories with headers
 */
@OnlyIn(Dist.CLIENT)
public class PoliceConfigScreen extends Screen {
    private final Screen parent;
    private ConfigList configList;

    public PoliceConfigScreen(Screen parent) {
        super(Component.literal(ConfigLabel.t("Police Settings")));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();

        // Create scrollable config list
        this.configList = new ConfigList(this.minecraft, this.width, this.height, 55, this.height - 55, 25);
        this.configList.setRenderBackground(false);
        this.configList.setRenderTopAndBottom(false);
        this.addWidget(this.configList);

        // === DETECTION & ARREST ===
        configList.addHeader(ConfigLabel.t("§c👮 DETECTION & ARREST"));
        configList.addRow(
            new IntSlider(0, 0, 180, "Arrest Cooldown: %ds",
                ModConfigHandler.COMMON.POLICE_ARREST_COOLDOWN_SECONDS, 1, 60),
            new IntSlider(0, 0, 180, "Detection Radius: %d blocks",
                ModConfigHandler.COMMON.POLICE_DETECTION_RADIUS, 8, 128)
        );
        configList.addRow(
            new DoubleSlider(0, 0, 180, "Arrest Distance: %.1f blocks",
                ModConfigHandler.COMMON.POLICE_ARREST_DISTANCE, 1, 10),
            new BoolButton(0, 0, 180, ConfigLabel.t("Evidence Multiplier"),
                ModConfigHandler.COMMON.POLICE_EVIDENCE_MULTIPLIER_ENABLED)
        );

        // === SEARCH & PURSUIT ===
        configList.addHeader(ConfigLabel.t("§e🔍 SEARCH & PURSUIT"));
        configList.addRow(
            new IntSlider(0, 0, 180, "Start Search Radius: %d blocks",
                ModConfigHandler.COMMON.POLICE_SEARCH_RADIUS, 5, 60),
            new DoubleSlider(0, 0, 180, "Out-of-Sight Time: x%.2f",
                ModConfigHandler.COMMON.POLICE_SEARCH_OUT_OF_SIGHT_FACTOR, 0.25, 4.0)
        );
        configList.addRow(
            new DoubleSlider(0, 0, 180, "Final Search Radius: x%.2f",
                ModConfigHandler.COMMON.POLICE_SEARCH_MAX_RADIUS_FACTOR, 0.25, 4.0),
            new DoubleSlider(0, 0, 180, "Search Give-Up Time: x%.2f",
                ModConfigHandler.COMMON.POLICE_SEARCH_MAX_DURATION_FACTOR, 0.25, 4.0)
        );
        configList.addRow(
            new IntSlider(0, 0, 180, "Target Update: %ds",
                ModConfigHandler.COMMON.POLICE_SEARCH_TARGET_UPDATE_SECONDS, 5, 60),
            new IntSlider(0, 0, 180, "Backup Radius: %d blocks",
                ModConfigHandler.COMMON.POLICE_BACKUP_SEARCH_RADIUS, 20, 100)
        );
        configList.addRow(
            new BoolButton(0, 0, 180, ConfigLabel.t("Indoor Hiding"),
                ModConfigHandler.COMMON.POLICE_INDOOR_HIDING_ENABLED),
            new BoolButton(0, 0, 180, ConfigLabel.t("Block Doors"),
                ModConfigHandler.COMMON.POLICE_BLOCK_DOORS_DURING_PURSUIT)
        );
        configList.addRow(
            new BoolButton(0, 0, 180, ConfigLabel.t("Flanking AI"),
                ModConfigHandler.COMMON.POLICE_FLANKING_ENABLED),
            null
        );

        // === RAIDS & SCANNING ===
        configList.addHeader(ConfigLabel.t("§4🏠 RAIDS & SCANNING"));
        configList.addRow(
            new DoubleSlider(0, 0, 180, "Illegal Cash: %.0f€",
                ModConfigHandler.COMMON.POLICE_ILLEGAL_CASH_THRESHOLD, 1000.0, 100000.0),
            null
        );
        configList.addRow(
            new DoubleSlider(0, 0, 180, "Account Fine: %.0f%%",
                ModConfigHandler.COMMON.POLICE_RAID_ACCOUNT_PERCENTAGE, 0.01, 0.5, 100),
            new DoubleSlider(0, 0, 180, "Min Fine: %.0f€",
                ModConfigHandler.COMMON.POLICE_RAID_MIN_FINE, 100.0, 50000.0)
        );
        configList.addRow(
            new IntSlider(0, 0, 180, "Max Room Size: %d",
                ModConfigHandler.COMMON.POLICE_ROOM_SCAN_MAX_SIZE, 50, 2000),
            null
        );
        configList.addRow(
            new IntSlider(0, 0, 180, "Scan Depth: %d",
                ModConfigHandler.COMMON.POLICE_ROOM_SCAN_MAX_DEPTH, 10, 100),
            new IntSlider(0, 0, 180, "Extra Rooms: %d",
                ModConfigHandler.COMMON.POLICE_ROOM_SCAN_MAX_ADDITIONAL_ROOMS, 0, 10)
        );
        configList.addRow(
            new IntSlider(0, 0, 180, "Container Depth: %d",
                ModConfigHandler.COMMON.POLICE_CONTAINER_SCAN_DEPTH, 0, 5),
            null
        );

        // === STATION & PATROL ===
        configList.addHeader(ConfigLabel.t("§9🏢 STATION & PATROL"));
        configList.addRow(
            new IntSlider(0, 0, 180, "Station Wait: %d min",
                ModConfigHandler.COMMON.POLICE_STATION_WAIT_MINUTES, 1, 60),
            new IntSlider(0, 0, 180, "Station Radius: %d blocks",
                ModConfigHandler.COMMON.POLICE_STATION_RADIUS, 3, 50)
        );
        configList.addRow(
            new IntSlider(0, 0, 180, "Patrol Wait: %d min",
                ModConfigHandler.COMMON.POLICE_PATROL_WAIT_MINUTES, 1, 30),
            new IntSlider(0, 0, 180, "Patrol Radius: %d blocks",
                ModConfigHandler.COMMON.POLICE_PATROL_RADIUS, 1, 20)
        );

        // === VEHICLES & PURSUIT ===
        configList.addHeader(ConfigLabel.t("§b🚓 VEHICLES & PURSUIT"));
        configList.addRow(
            new BoolButton(0, 0, 180, ConfigLabel.t("Vehicle Chase"),
                ModConfigHandler.COMMON.POLICE_VEHICLE_PURSUIT_ENABLED),
            new DoubleSlider(0, 0, 180, "Speed: %.1fx",
                ModConfigHandler.COMMON.POLICE_VEHICLE_SPEED_MULTIPLIER, 1.0, 3.0)
        );
        configList.addRow(
            new BoolButton(0, 0, 180, ConfigLabel.t("Siren Enabled"),
                ModConfigHandler.COMMON.POLICE_SIREN_ENABLED),
            new IntSlider(0, 0, 180, "Siren Radius: %d blocks",
                ModConfigHandler.COMMON.POLICE_SIREN_SOUND_RADIUS, 10, 200)
        );

        // === ROADBLOCKS ===
        configList.addHeader(ConfigLabel.t("§6🚧 ROADBLOCKS"));
        configList.addRow(
            new BoolButton(0, 0, 180, ConfigLabel.t("Roadblocks"),
                ModConfigHandler.COMMON.POLICE_ROADBLOCK_ENABLED),
            new IntSlider(0, 0, 180, "Max Roadblocks: %d",
                ModConfigHandler.COMMON.POLICE_MAX_ROADBLOCKS, 1, 5)
        );
        configList.addRow(
            new IntSlider(0, 0, 180, "Duration: %ds",
                ModConfigHandler.COMMON.POLICE_ROADBLOCK_DURATION_SECONDS, 60, 1200),
            null
        );

        // === TRAFFIC & VIOLATIONS ===
        configList.addHeader(ConfigLabel.t("§a🚦 TRAFFIC & VIOLATIONS"));
        configList.addRow(
            new BoolButton(0, 0, 180, ConfigLabel.t("Traffic Violations"),
                ModConfigHandler.COMMON.POLICE_TRAFFIC_VIOLATIONS_ENABLED),
            new DoubleSlider(0, 0, 180, "Speed Limit: %.2f",
                ModConfigHandler.COMMON.POLICE_SPEED_LIMIT_DEFAULT, 0.1, 2.0)
        );

        // === WARNINGS & WANTED ===
        configList.addHeader(ConfigLabel.t("§d⚠ WARNINGS & WANTED"));
        configList.addRow(
            new BoolButton(0, 0, 180, ConfigLabel.t("Warnings"),
                ModConfigHandler.COMMON.POLICE_WARNING_ENABLED),
            new IntSlider(0, 0, 180, "Warning Timeout: %ds",
                ModConfigHandler.COMMON.POLICE_WARNING_TIMEOUT_SECONDS, 5, 60)
        );
        configList.addRow(
            new IntSlider(0, 0, 180, "Poster Min Level: %d",
                ModConfigHandler.COMMON.POLICE_WANTED_POSTERS_MIN_LEVEL, 1, 5),
            null
        );

        // === COMBAT ===
        configList.addHeader(ConfigLabel.t("§c🔫 POLICE COMBAT"));
        configList.addRow(
            new BoolButton(0, 0, 180, ConfigLabel.t("Combat"),
                ModConfigHandler.COMMON.POLICE_COMBAT_ENABLED),
            new BoolButton(0, 0, 180, ConfigLabel.t("SWAT Units"),
                ModConfigHandler.COMMON.POLICE_SWAT_ENABLED)
        );
        configList.addRow(
            new DoubleSlider(0, 0, 180, "Damage: x%.2f",
                ModConfigHandler.COMMON.POLICE_COMBAT_DAMAGE_MULTIPLIER, 0.1, 3.0),
            new DoubleSlider(0, 0, 180, "Accuracy: x%.2f",
                ModConfigHandler.COMMON.POLICE_COMBAT_ACCURACY_MULTIPLIER, 0.25, 1.5)
        );

        // === DIRECTOR ===
        configList.addHeader(ConfigLabel.t("§b🚓 POLICE DIRECTOR"));
        configList.addRow(
            new BoolButton(0, 0, 180, ConfigLabel.t("Director"),
                ModConfigHandler.COMMON.POLICE_DIRECTOR_ENABLED),
            new IntSlider(0, 0, 180, "Max Units: %d",
                ModConfigHandler.COMMON.POLICE_DIRECTOR_MAX_UNITS, 4, 64)
        );
        configList.addRow(
            new DoubleSlider(0, 0, 180, "Unit Multiplier: %.2f",
                ModConfigHandler.COMMON.POLICE_DIRECTOR_UNITS_MULTIPLIER, 0.25, 3.0),
            null
        );
        configList.addRow(
            new IntSlider(0, 0, 180, "Spawn Min: %d",
                ModConfigHandler.COMMON.POLICE_DIRECTOR_SPAWN_MIN_DISTANCE, 30, 120),
            new IntSlider(0, 0, 180, "Spawn Max: %d",
                ModConfigHandler.COMMON.POLICE_DIRECTOR_SPAWN_MAX_DISTANCE, 40, 160)
        );

        // Back Button
        this.addRenderableWidget(new UiButton(this.width / 2 - 100, this.height - 28, 200, 20, 
            Component.literal(ConfigLabel.t("« Back")), button -> this.minecraft.setScreen(parent)
        , UiButton.Style.NORMAL));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);

        // Render scrollable list
        this.configList.render(graphics, mouseX, mouseY, partialTick);

        super.render(graphics, mouseX, mouseY, partialTick);

        // Title
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFF);

        // Subtitle
        graphics.drawCenteredString(this.font,
            Component.literal(ConfigLabel.t("§c36 Police Options - Now Scrollable & Organized!")),
            this.width / 2, 22, 0xFFFF55);

        // Info
        graphics.drawCenteredString(this.font,
            Component.literal(ConfigLabel.t("§8Scroll to see all police features")),
            this.width / 2, this.height - 45, 0x808080);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    // === SCROLLABLE CONFIG LIST ===

    private class ConfigList extends ContainerObjectSelectionList<ConfigList.Entry> {

        public ConfigList(net.minecraft.client.Minecraft mc, int width, int height, int top, int bottom, int itemHeight) {
            super(mc, width, height, top, bottom, itemHeight);
        }

        @Override
        public int getRowWidth() {
            return 400;
        }

        @Override
        protected int getScrollbarPosition() {
            return this.width / 2 + 210;
        }

        public void addHeader(String text) {
            this.addEntry(new HeaderEntry(text));
        }

        public void addRow(@Nullable GuiEventListener left, @Nullable GuiEventListener right) {
            this.addEntry(new WidgetRowEntry(left, right));
        }

        // === HEADER ENTRY ===

        public class HeaderEntry extends Entry {
            private final String text;

            public HeaderEntry(String text) {
                this.text = text;
            }

            @Override
            public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                             int mouseX, int mouseY, boolean hovering, float partialTick) {
                graphics.drawCenteredString(
                    PoliceConfigScreen.this.font,
                    Component.literal(text),
                    PoliceConfigScreen.this.width / 2,
                    top + 5,
                    0xFFFFAA
                );
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return List.of();
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return List.of();
            }
        }

        // === WIDGET ROW ENTRY ===

        public class WidgetRowEntry extends Entry {
            private final List<GuiEventListener> children = new ArrayList<>();
            @Nullable private final GuiEventListener leftWidget;
            @Nullable private final GuiEventListener rightWidget;

            public WidgetRowEntry(@Nullable GuiEventListener left, @Nullable GuiEventListener right) {
                this.leftWidget = left;
                this.rightWidget = right;
                if (left != null) children.add(left);
                if (right != null) children.add(right);
            }

            @Override
            public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                             int mouseX, int mouseY, boolean hovering, float partialTick) {
                int centerX = PoliceConfigScreen.this.width / 2;
                int leftCol = centerX - 190;
                int rightCol = centerX + 10;

                // Render left widget
                if (leftWidget instanceof AbstractSliderButton slider) {
                    slider.setY(top);
                    slider.setX(leftCol);
                    slider.render(graphics, mouseX, mouseY, partialTick);
                } else if (leftWidget instanceof Button button) {
                    button.setY(top);
                    button.setX(leftCol);
                    button.render(graphics, mouseX, mouseY, partialTick);
                }

                // Render right widget
                if (rightWidget instanceof AbstractSliderButton slider) {
                    slider.setY(top);
                    slider.setX(rightCol);
                    slider.render(graphics, mouseX, mouseY, partialTick);
                } else if (rightWidget instanceof Button button) {
                    button.setY(top);
                    button.setX(rightCol);
                    button.render(graphics, mouseX, mouseY, partialTick);
                }
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return children;
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                List<NarratableEntry> list = new ArrayList<>();
                if (leftWidget instanceof NarratableEntry ne) list.add(ne);
                if (rightWidget instanceof NarratableEntry ne) list.add(ne);
                return list;
            }

            @Override
            public boolean mouseClicked(double mouseX, double mouseY, int button) {
                for (GuiEventListener child : children) {
                    if (child.mouseClicked(mouseX, mouseY, button)) {
                        return true;
                    }
                }
                return false;
            }
        }

        public abstract class Entry extends ContainerObjectSelectionList.Entry<Entry> {
        }
    }

    // === SLIDER & BUTTON CLASSES ===

    private static class DoubleSlider extends UiSlider {
        private final net.minecraftforge.common.ForgeConfigSpec.DoubleValue config;
        private final double min, max, multiplier;
        private final String format;

        public DoubleSlider(int x, int y, int w, String format,
                           net.minecraftforge.common.ForgeConfigSpec.DoubleValue config,
                           double min, double max) {
            this(x, y, w, format, config, min, max, 1.0);
        }

        public DoubleSlider(int x, int y, int w, String format,
                           net.minecraftforge.common.ForgeConfigSpec.DoubleValue config,
                           double min, double max, double multiplier) {
            super(x, y, w, 20, Component.empty(), (ConfigIO.get(config) - min) / (max - min));
            this.config = config;
            this.min = min;
            this.max = max;
            this.multiplier = multiplier;
            this.format = format;
            updateMessage();  // NOPMD
        }

        @Override
        protected void updateMessage() {
            double val = min + (value * (max - min));
            this.setMessage(Component.literal(ConfigLabel.render(format, val * multiplier)));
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

    private static class BoolButton extends UiButton {
        private final net.minecraftforge.common.ForgeConfigSpec.BooleanValue config;
        private final String label;

        public BoolButton(int x, int y, int w, String label,
                         net.minecraftforge.common.ForgeConfigSpec.BooleanValue config) {
            super(x, y, w, 20, Component.empty(), btn -> {}, UiButton.Style.NORMAL);
            this.config = config;
            this.label = label;
            updateMessage();
        }

        private void updateMessage() {
            boolean val = ConfigIO.get(config);
            this.setMessage(Component.literal(label + ": " + (val ? ConfigLabel.t("§aON") : ConfigLabel.t("§cOFF"))));
        }

        @Override
        public void onPress() {
            ConfigIO.set(config, !ConfigIO.get(config));
            ConfigIO.flush();
            updateMessage();
        }
    }
}
