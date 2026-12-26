package de.rolandsw.schedulemc.meth.screen;

import java.util.Objects;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.meth.MethQuality;
import de.rolandsw.schedulemc.meth.blockentity.ReductionKettleBlockEntity;
import de.rolandsw.schedulemc.meth.menu.ReductionKettleMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * Arcade-Style GUI für den ReductionKettle
 * Der Spieler muss den Button gedrückt halten um die Temperatur zu erhöhen
 * Ziel: Temperatur im optimalen Bereich (80-120°C) halten
 */
public class ReductionKettleScreen extends AbstractContainerScreen<ReductionKettleMenu> {

    // GUI Dimensionen
    private static final int GUI_WIDTH = 256;
    private static final int GUI_HEIGHT = 180;

    // Thermometer Position
    private static final int THERMO_X = 20;
    private static final int THERMO_Y = 30;
    private static final int THERMO_WIDTH = 40;
    private static final int THERMO_HEIGHT = 120;

    // Button Position
    private static final int BUTTON_X = 100;
    private static final int BUTTON_Y = 100;
    private static final int BUTTON_WIDTH = 120;
    private static final int BUTTON_HEIGHT = 50;

    // Temperatur-Zonen (relativ zum Thermometer)
    private static final float ZONE_COLD_END = 0.43f;     // 80°C / 140°C range
    private static final float ZONE_OPTIMAL_END = 0.71f;  // 120°C
    private static final float ZONE_DANGER_END = 0.93f;   // 150°C

    private boolean isButtonPressed = false;

    public ReductionKettleScreen(ReductionKettleMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = GUI_WIDTH;
        this.imageHeight = GUI_HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - GUI_WIDTH) / 2;
        this.topPos = (this.height - GUI_HEIGHT) / 2;
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Haupthintergrund (dunkel)
        graphics.fill(x, y, x + GUI_WIDTH, y + GUI_HEIGHT, UiTheme.LINE);

        // Innerer Rahmen
        graphics.fill(x + 4, y + 4, x + GUI_WIDTH - 4, y + GUI_HEIGHT - 4, UiTheme.BG);

        // Header
        graphics.fill(x + 4, y + 4, x + GUI_WIDTH - 4, y + 24, UiTheme.SURFACE);

        // Thermometer rendern
        renderThermometer(graphics, x + THERMO_X, y + THERMO_Y);

        // Heat-Button rendern
        renderHeatButton(graphics, x + BUTTON_X, y + BUTTON_Y, mouseX, mouseY);

        // Progress-Bar rendern
        renderProgressBar(graphics, x + 100, y + 50);

        // Qualitätsanzeige rendern
        renderQualityIndicator(graphics, x + 100, y + 75);
    }

    private void renderThermometer(GuiGraphics graphics, int x, int y) {
        // Thermometer Rahmen
        graphics.fill(x - 2, y - 2, x + THERMO_WIDTH + 2, y + THERMO_HEIGHT + 2, 0xFF555555);
        graphics.fill(x, y, x + THERMO_WIDTH, y + THERMO_HEIGHT, UiTheme.SURFACE);

        // Temperatur-Zonen (von unten nach oben)
        int zoneHeight = THERMO_HEIGHT;

        // Kalt-Zone (blau) - unten
        int coldHeight = (int) (zoneHeight * ZONE_COLD_END);
        graphics.fill(x + 2, y + THERMO_HEIGHT - coldHeight, x + THERMO_WIDTH - 2, y + THERMO_HEIGHT - 2, 0xFF2255AA);

        // Optimal-Zone (grün)
        int optimalStart = THERMO_HEIGHT - (int) (zoneHeight * ZONE_OPTIMAL_END);
        int optimalEnd = THERMO_HEIGHT - coldHeight;
        graphics.fill(x + 2, y + optimalStart, x + THERMO_WIDTH - 2, y + optimalEnd, 0xFF22AA55);

        // Gefahr-Zone (orange)
        int dangerStart = THERMO_HEIGHT - (int) (zoneHeight * ZONE_DANGER_END);
        int dangerEnd = optimalStart;
        graphics.fill(x + 2, y + dangerStart, x + THERMO_WIDTH - 2, y + dangerEnd, 0xFFDD8800);

        // Kritisch-Zone (rot) - oben
        graphics.fill(x + 2, y + 2, x + THERMO_WIDTH - 2, y + dangerStart, 0xFFCC2222);

        // Temperatur-Markierungen
        graphics.fill(x + THERMO_WIDTH - 8, y + THERMO_HEIGHT - coldHeight, x + THERMO_WIDTH - 2, y + THERMO_HEIGHT - coldHeight + 2, 0xFFFFFFFF);
        graphics.fill(x + THERMO_WIDTH - 8, y + optimalStart, x + THERMO_WIDTH - 2, y + optimalStart + 2, 0xFFFFFFFF);
        graphics.fill(x + THERMO_WIDTH - 8, y + dangerStart, x + THERMO_WIDTH - 2, y + dangerStart + 2, 0xFFFFFFFF);

        // Aktuelle Temperatur-Anzeige (horizontaler Balken)
        float thermoPos = menu.getThermometerPosition();
        int indicatorY = y + THERMO_HEIGHT - (int) (thermoPos * (THERMO_HEIGHT - 4)) - 4;

        // Temperatur-Indikator (weißer Balken mit Farbe)
        int tempColor = menu.getTemperatureColor();
        graphics.fill(x - 4, indicatorY - 2, x + THERMO_WIDTH + 4, indicatorY + 4, 0xFFFFFFFF);
        graphics.fill(x, indicatorY, x + THERMO_WIDTH, indicatorY + 2, tempColor | 0xFF000000);

        // Temperatur-Labels
        graphics.drawString(this.font, Component.translatable("gui.reduction_kettle.temp_150").getString(), x + THERMO_WIDTH + 5, y + 2, 0xFF5555, false);
        graphics.drawString(this.font, Component.translatable("gui.reduction_kettle.temp_120").getString(), x + THERMO_WIDTH + 5, y + optimalStart - 4, 0xFFAA00, false);
        graphics.drawString(this.font, Component.translatable("gui.reduction_kettle.temp_80").getString(), x + THERMO_WIDTH + 5, y + optimalEnd - 4, 0x55FF55, false);
        graphics.drawString(this.font, Component.translatable("gui.reduction_kettle.temp_20").getString(), x + THERMO_WIDTH + 5, y + THERMO_HEIGHT - 10, 0x5555FF, false);
    }

    private void renderHeatButton(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX < x + BUTTON_WIDTH &&
                          mouseY >= y && mouseY < y + BUTTON_HEIGHT;

        // Button-Farbe basierend auf Status
        int buttonColor;
        int textColor = 0xFFFFFF;

        if (isButtonPressed) {
            // Gedrückt - rot glühend
            buttonColor = 0xFFCC3333;
            textColor = 0xFFFF55;
        } else if (hovered) {
            // Hover - heller
            buttonColor = 0xFF555555;
        } else {
            // Normal
            buttonColor = 0xFF3D3D3D;
        }

        // Button Schatten
        graphics.fill(x + 3, y + 3, x + BUTTON_WIDTH + 3, y + BUTTON_HEIGHT + 3, 0xFF111111);

        // Button Rahmen
        graphics.fill(x - 2, y - 2, x + BUTTON_WIDTH + 2, y + BUTTON_HEIGHT + 2, 0xFF666666);

        // Button Fläche
        graphics.fill(x, y, x + BUTTON_WIDTH, y + BUTTON_HEIGHT, buttonColor);

        // Button Text
        String buttonText = isButtonPressed ?
            Component.translatable("gui.reduction_kettle.button_heating").getString() :
            Component.translatable("gui.reduction_kettle.button_hold").getString();
        int textWidth = this.font.width(buttonText);
        graphics.drawString(this.font, buttonText, x + (BUTTON_WIDTH - textWidth) / 2, y + 12, textColor, true);

        // Temperatur-Anzeige auf Button
        int temp = menu.getTemperature();
        String zoneStr = menu.getTemperatureZone();
        String tempDisplay = Component.translatable("gui.reduction_kettle.temp_display", temp, zoneStr).getString();
        graphics.drawString(this.font, tempDisplay,
                x + (BUTTON_WIDTH - this.font.width(tempDisplay)) / 2 + 10,
                y + 30, 0xFFFFFF, false);

        // Warnhinweis
        if (temp > ReductionKettleBlockEntity.TEMP_OPTIMAL_MAX) {
            graphics.drawString(this.font, Component.translatable("gui.reduction_kettle.warning").getString(), x + (BUTTON_WIDTH - 70) / 2, y + BUTTON_HEIGHT + 5, 0xFF5555, false);
        }
    }

    private void renderProgressBar(GuiGraphics graphics, int x, int y) {
        int barWidth = 130;
        int barHeight = 16;

        // Hintergrund
        graphics.fill(x, y, x + barWidth, y + barHeight, UiTheme.SURFACE);

        // Rahmen
        graphics.fill(x - 1, y - 1, x + barWidth + 1, y + barHeight + 1, 0xFF555555);
        graphics.fill(x, y, x + barWidth, y + barHeight, UiTheme.SLOT);

        // Progress füllen
        float progress = menu.getProgressPercent();
        int progressWidth = (int) (barWidth * progress);
        if (progressWidth > 0) {
            // Farbverlauf basierend auf Progress
            int progressColor = menu.isProcessing() ? 0xFF55FF55 : 0xFF888888;
            graphics.fill(x + 1, y + 1, x + progressWidth - 1, y + barHeight - 1, progressColor);
        }

        // Progress Text
        int percent = (int) (progress * 100);
        String progressText = menu.isProcessing() ? Component.translatable("gui.progress_percent", percent).getString() : Component.translatable("gui.reduction_kettle.waiting").getString();
        graphics.drawString(this.font, progressText, x + (barWidth - this.font.width(progressText)) / 2, y + 4, 0xFFFFFF, false);

        // Label
        graphics.drawString(this.font, Component.translatable("gui.reduction_kettle.progress").getString(), x, y - 12, 0xAAAAAA, false);
    }

    private void renderQualityIndicator(GuiGraphics graphics, int x, int y) {
        MethQuality expected = menu.getExpectedQuality();

        // Hintergrund
        graphics.fill(x - 1, y - 1, x + 131, y + 17, 0xFF555555);
        graphics.fill(x, y, x + 130, y + 16, UiTheme.SLOT);

        // Qualitäts-Farbe
        int qualityColor = switch (expected) {
            case POOR -> 0xFFFF5555;  // Rot (00a7c)
            case GOOD -> 0xFFFFFF55;       // Gelb
            case VERY_GOOD -> 0xFF55FF55;  // Grün
            case LEGENDARY -> 0xFFFFAA00; // Gold (00a76)
        };

        graphics.fill(x + 2, y + 2, x + 128, y + 14, qualityColor);

        // Qualitäts-Text
        String qualityText = Component.translatable("gui.reduction_kettle.expected_quality", expected.getDisplayName()).getString();
        graphics.drawString(this.font, qualityText, x + 5, y + 4, 0x111111, false);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        int x = this.leftPos;
        int y = this.topPos;

        // Titel
        graphics.drawString(this.font, Component.translatable("gui.reduction_kettle.title").getString(), x + 10, y + 8, 0xFFFFFF, false);

        // Anleitung
        graphics.drawString(this.font, Component.translatable("gui.reduction_kettle.instruction").getString(), x + 100, y + 160, 0xAAAAAA, false);

        // Explosionswarnung bei kritischer Temperatur
        if (menu.getTemperature() > ReductionKettleBlockEntity.TEMP_DANGER_MAX) {
            // Blinkender Text
            if (System.currentTimeMillis() % 500 < 250) {
                graphics.drawString(this.font, Component.translatable("gui.reduction_kettle.explosion_warning").getString(), x + 80, y + 30, 0xFF0000, true);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Leer - wir rendern alles in render()
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) { // Linksklick
            int x = this.leftPos + BUTTON_X;
            int y = this.topPos + BUTTON_Y;

            if (mouseX >= x && mouseX < x + BUTTON_WIDTH &&
                mouseY >= y && mouseY < y + BUTTON_HEIGHT) {
                isButtonPressed = true;
                menu.setHeating(true);
                Objects.requireNonNull(this.minecraft).gameMode.handleInventoryButtonClick(menu.containerId, 1);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && isButtonPressed) {
            isButtonPressed = false;
            menu.setHeating(false);
            Objects.requireNonNull(this.minecraft).gameMode.handleInventoryButtonClick(menu.containerId, 0);
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        // Sicherstellen dass Heizung aus ist
        if (isButtonPressed) {
            isButtonPressed = false;
            menu.setHeating(false);
            Objects.requireNonNull(this.minecraft).gameMode.handleInventoryButtonClick(menu.containerId, 0);
        }
        super.onClose();
    }    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Block E key (inventory key - 69) from closing the screen
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers); // Block E key (GLFW_KEY_E)
    }



    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
