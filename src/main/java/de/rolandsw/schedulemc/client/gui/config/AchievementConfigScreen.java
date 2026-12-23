package de.rolandsw.schedulemc.client.gui.config;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.achievement.AchievementCategory;
import de.rolandsw.schedulemc.achievement.AchievementDefaults;
import de.rolandsw.schedulemc.achievement.network.AchievementNetworkHandler;
import de.rolandsw.schedulemc.achievement.network.RequestAchievementConfigPacket;
import de.rolandsw.schedulemc.achievement.network.SaveAchievementConfigPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In-game config screen for the unlock requirements of all achievements.
 * Every achievement has a numeric field (euros, counts, percent, stars or days - see the hint line).
 */
@OnlyIn(Dist.CLIENT)
public class AchievementConfigScreen extends Screen {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final int START_Y = 58;
    private static final int ROW_HEIGHT = 20;
    private static final int HEADER_HEIGHT = 18;
    private static final int BOTTOM_RESERVE = 52;
    private static final int LABEL_X = 30;
    private static final int FIELD_WIDTH = 110;

    private final Screen parent;
    private final List<Row> rows = new ArrayList<>();
    private final Map<String, EditBox> editBoxes = new LinkedHashMap<>();

    /** The currently open screen (receives the server values asynchronously). */
    private static AchievementConfigScreen open;

    private boolean synced = false;
    private boolean allowed = true;
    private int scrollOffset = 0;
    private int listHeight;
    private int fieldX;

    public AchievementConfigScreen(Screen parent) {
        super(Component.translatable("gui.achievement_config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        listHeight = this.height - START_Y - BOTTOM_RESERVE;
        fieldX = this.width - FIELD_WIDTH - 30;
        rows.clear();
        editBoxes.clear();
        open = this;

        AchievementCategory lastCategory = null;
        for (String id : AchievementDefaults.all().keySet()) {
            AchievementCategory category = AchievementDefaults.getCategory(id);
            if (category != lastCategory) {
                rows.add(new Row(Component.literal("§e■ ").append(
                        Component.translatable("gui.achievement_config.cat." + category.name().toLowerCase(java.util.Locale.ROOT)))));
                lastCategory = category;
            }
            EditBox box = new EditBox(this.font, fieldX, 0, FIELD_WIDTH, 18, Component.empty());
            box.setMaxLength(14);
            box.setFilter(s -> s.matches("[0-9]*\\.?[0-9]*"));
            box.setValue(format(AchievementDefaults.getDefault(id)));
            box.setEditable(false); // enabled when the server values arrive
            this.addRenderableWidget(box);
            rows.add(new Row(id, box));
            editBoxes.put(id, box);
        }
        refreshLayout();

        if (ConfigIO.isTemplateMode()) {
            // No world loaded: edit the template for new worlds (defaultconfigs/schedulemc-server.toml)
            for (Map.Entry<String, EditBox> e : editBoxes.entrySet()) {
                var config = de.rolandsw.schedulemc.config.ModConfigHandler.COMMON.ACHIEVEMENT_REQUIREMENTS.get(e.getKey());
                if (config != null) {
                    e.getValue().setValue(format(ConfigIO.get(config)));
                }
                e.getValue().setEditable(true);
            }
            allowed = true;
            synced = true;
        } else {
            // Ask the server for its current values (works on dedicated servers; operators only)
            synced = false;
            AchievementNetworkHandler.sendToServer(new RequestAchievementConfigPacket());
        }

        int btnY = this.height - BOTTOM_RESERVE + 16;
        this.addRenderableWidget(new UiButton(this.width / 2 - 152, btnY, 100, 20, Component.translatable("gui.achievement_config.btn_save"), btn -> saveAll(), UiButton.Style.NORMAL));
        this.addRenderableWidget(new UiButton(this.width / 2 - 50, btnY, 100, 20, Component.translatable("gui.achievement_config.btn_reset"), btn -> resetToDefaults(), UiButton.Style.NORMAL));
        this.addRenderableWidget(new UiButton(this.width / 2 + 52, btnY, 100, 20, Component.translatable("gui.achievement_config.btn_back"), btn -> minecraft.setScreen(parent), UiButton.Style.NORMAL));
    }

    // ── Layout / scroll ───────────────────────────────────────────────────────

    private void refreshLayout() {
        scrollOffset = Math.max(0, Math.min(scrollOffset, getMaxScroll()));
        int contentY = START_Y - scrollOffset;
        for (Row row : rows) {
            int rowH = row.isHeader ? HEADER_HEIGHT : ROW_HEIGHT;
            if (!row.isHeader && row.editBox != null) {
                int boxY = contentY + (rowH - 18) / 2;
                boolean vis = boxY >= START_Y && boxY + 18 <= START_Y + listHeight;
                row.editBox.setY(boxY);
                row.editBox.setX(fieldX);
                row.editBox.visible = vis;
                row.editBox.active = vis;
            }
            row.renderY = contentY;
            contentY += rowH;
        }
    }

    private int getMaxScroll() {
        int h = 0;
        for (Row row : rows) h += row.isHeader ? HEADER_HEIGHT : ROW_HEIGHT;
        return Math.max(0, h - listHeight + 4);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta == 0) return false;
        scrollOffset -= (int) (delta * 18);
        refreshLayout();
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int listBottom = START_Y + listHeight;
        g.fill(10, START_Y - 4, this.width - 10, listBottom + 4, 0x22000000);
        g.enableScissor(10, START_Y, this.width - 10, listBottom);
        for (Row row : rows) {
            int y = row.renderY;
            if (y + ROW_HEIGHT < START_Y || y > listBottom) continue;
            if (row.isHeader) {
                g.drawString(this.font, row.headerLabel, LABEL_X, y + 3, 0xFFFFAA, false);
            } else {
                g.drawString(this.font, Component.translatable("achievement." + row.id.toLowerCase(java.util.Locale.ROOT) + ".name"),
                        LABEL_X + 10, y + 5, 0xDDDDDD, false);
                g.drawString(this.font, Component.translatable("gui.achievement_config.unit." + unitKey(row.id)),
                        fieldX + FIELD_WIDTH + 3, y + 5, 0xAAAAAA, false);
            }
        }
        g.disableScissor();

        int maxScroll = getMaxScroll();
        if (maxScroll > 0) {
            int trackX = this.width - 14;
            int trackH = listBottom - START_Y;
            g.fill(trackX, START_Y, trackX + 4, listBottom, 0x44FFFFFF);
            int thumbH = Math.max(12, trackH * listHeight / (listHeight + maxScroll));
            int thumbY = START_Y + (trackH - thumbH) * scrollOffset / Math.max(1, maxScroll);
            g.fill(trackX, thumbY, trackX + 4, thumbY + thumbH, 0xAAFFFFFF);
        }

        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFF);
        g.drawCenteredString(this.font, Component.translatable("gui.achievement_config.subtitle"),
                this.width / 2, 22, 0xAAAA55);
        Component hint = !synced ? Component.translatable("gui.achievement_config.loading")
                : !allowed ? Component.translatable("gui.achievement_config.no_permission")
                : Component.translatable("gui.achievement_config.hint");
        g.drawCenteredString(this.font, hint, this.width / 2, 35, allowed ? 0x666666 : 0xFF5555);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        if (open == this) {
            open = null;
        }
        super.removed();
    }

    /** Called when the server answers the request: fills the fields with the server's values. */
    public static void onServerValues(boolean allowed, Map<String, Double> values) {
        AchievementConfigScreen screen = open;
        if (screen == null) return;
        screen.allowed = allowed;
        screen.synced = true;
        for (Map.Entry<String, EditBox> e : screen.editBoxes.entrySet()) {
            Double value = values.get(e.getKey());
            if (value != null) {
                e.getValue().setValue(format(value));
            }
            e.getValue().setEditable(allowed);
        }
    }

    // ── Save / reset ──────────────────────────────────────────────────────────

    private void saveAll() {
        if (!synced || !allowed) {
            minecraft.setScreen(parent);
            return;
        }
        Map<String, Double> values = new LinkedHashMap<>();
        for (Map.Entry<String, EditBox> e : editBoxes.entrySet()) {
            try {
                double value = Double.parseDouble(e.getValue().getValue().trim());
                values.put(e.getKey(), Math.max(1.0D, Math.min(AchievementDefaults.getMax(e.getKey()), value)));
            } catch (NumberFormatException ex) {
                LOGGER.debug("Skipping invalid achievement requirement for {}: '{}'", e.getKey(), e.getValue().getValue());
            }
        }
        if (ConfigIO.isTemplateMode()) {
            for (Map.Entry<String, Double> e : values.entrySet()) {
                var config = de.rolandsw.schedulemc.config.ModConfigHandler.COMMON.ACHIEVEMENT_REQUIREMENTS.get(e.getKey());
                if (config != null) {
                    ConfigIO.set(config, e.getValue());
                }
            }
            ConfigIO.flush();
            minecraft.setScreen(parent);
            return;
        }
        // The server validates, writes its own config file and reloads the achievements
        AchievementNetworkHandler.sendToServer(new SaveAchievementConfigPacket(values));
        minecraft.setScreen(parent);
    }

    private void resetToDefaults() {
        if (!synced || !allowed) return;
        for (Map.Entry<String, EditBox> e : editBoxes.entrySet()) {
            e.getValue().setValue(format(AchievementDefaults.getDefault(e.getKey())));
        }
    }

    private static String format(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    /** Unit label key of the requirement of an achievement. */
    private static String unitKey(String id) {
        return switch (id) {
            case "FIRST_EURO", "RICH", "WEALTHY", "MILLIONAIRE", "SAVINGS_KING", "BIG_SPENDER", "PROFIT_100",
                 "PROFIT_1K", "PROFIT_10K", "PROFIT_MASTER", "BIG_LOSER", "LANDLORD" -> "euro";
            case "TRADING_GENIUS" -> "percent";
            case "WANTED", "MOST_WANTED" -> "stars";
            case "PRISON_VETERAN", "CLEAN_RECORD" -> "days";
            default -> "count";
        };
    }

    private static class Row {
        final boolean isHeader;
        final Component headerLabel;
        final String id;
        final EditBox editBox;
        int renderY;

        Row(Component headerLabel) {
            this.isHeader = true;
            this.headerLabel = headerLabel;
            this.id = null;
            this.editBox = null;
        }

        Row(String id, EditBox editBox) {
            this.isHeader = false;
            this.headerLabel = null;
            this.id = id;
            this.editBox = editBox;
        }
    }
}
