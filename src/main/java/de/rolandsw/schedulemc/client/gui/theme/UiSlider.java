package de.rolandsw.schedulemc.client.gui.theme;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

/** Slider in the same flat look as {@link UiButton}. */
public abstract class UiSlider extends AbstractSliderButton {

    protected UiSlider(int x, int y, int width, int height, Component message, double value) {
        super(x, y, width, height, message, value);
    }

    @Override
    public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        var font = Minecraft.getInstance().font;
        boolean hover = isHoveredOrFocused();
        g.fill(getX(), getY(), getX() + width, getY() + height, hover ? UiTheme.BLUE : UiTheme.SLOT_EDGE);
        g.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, UiTheme.SLOT);
        int knob = getX() + 1 + (int) (value * (width - 7));
        g.fill(knob, getY() + 1, knob + 5, getY() + height - 1, hover ? UiTheme.SURFACE_HOVER : UiTheme.LINE);
        String text = ChatFormatting.stripFormatting(getMessage().getString());
        g.drawCenteredString(font, UiTheme.fit(font, text, width - 8), getX() + width / 2,
                getY() + (height - 8) / 2, UiTheme.TEXT);
    }
}
