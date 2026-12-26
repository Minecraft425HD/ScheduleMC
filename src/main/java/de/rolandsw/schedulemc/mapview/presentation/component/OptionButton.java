package de.rolandsw.schedulemc.mapview.presentation.component;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import net.minecraft.client.gui.GuiGraphics;
import de.rolandsw.schedulemc.mapview.config.MapOption;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class OptionButton extends Button {
    private final MapOption enumOptions;

    public OptionButton(int x, int y, MapOption par4EnumOptions, Component message, OnPress onPress) {
        super (x, y, 150, 20, message, onPress, DEFAULT_NARRATION);
        this.enumOptions = par4EnumOptions;
    }

    public MapOption returnEnumOptions() { return this.enumOptions; }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        UiButton.draw(g, getX(), getY(), width, height, getMessage().getString(), isHoveredOrFocused(), active, false);
    }
}
