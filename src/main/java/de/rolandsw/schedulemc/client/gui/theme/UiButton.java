package de.rolandsw.schedulemc.client.gui.theme;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Flat button of the mod windows. */
@OnlyIn(Dist.CLIENT)
public class UiButton extends Button {

    public enum Style {
        NORMAL, PRIMARY, TAB, ROW
    }

    private final Style style;
    private boolean selected;
    private int accent = UiTheme.BLUE;
    private Component description = Component.empty();
    private String hint = "";

    public UiButton(int x, int y, int width, int height, Component message, OnPress onPress, Style style) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.style = style;
    }

    /** Second line, stripe color and key hint of a {@link Style#ROW}. */
    public UiButton row(Component description, int accent, String hint) {
        this.description = description;
        this.accent = accent;
        this.hint = hint;
        return this;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    /** Buttons share one text colour, so formatting codes in labels are dropped. */
    private String plain() {
        return ChatFormatting.stripFormatting(getMessage().getString());
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;
        boolean hover = active && isHoveredOrFocused();
        int x = getX();
        int y = getY();
        int textColor = active ? UiTheme.TEXT : UiTheme.DISABLED;
        switch (style) {
            case ROW -> {
                g.fill(x, y, x + width, y + height, hover ? UiTheme.SURFACE_HOVER : UiTheme.SURFACE);
                g.fill(x, y, x + 3, y + height, active ? accent : UiTheme.LINE);
                g.drawString(font, getMessage(), x + 10, y + 4, textColor, false);
                g.drawString(font, UiTheme.fit(font, description.getString(), width - 24), x + 10, y + height - 11,
                    UiTheme.MUTED, false);
                g.drawString(font, hint, x + width - 6 - font.width(hint), y + 4, UiTheme.MUTED, false);
            }
            case TAB -> {
                if (selected || hover) {
                    g.fill(x, y, x + width, y + height, selected ? 0xFF2B3A4E : UiTheme.SURFACE_HOVER);
                }
                g.drawString(font, UiTheme.fit(font, plain(), width - 8), x + 6,
                    y + (height - 8) / 2, selected ? 0xFFFFFFFF : textColor, false);
            }
            case NORMAL, PRIMARY -> draw(g, x, y, width, height, plain(), hover, active, style == Style.PRIMARY);
        }
    }

    /** The standard button look, also used by buttons that have to extend another class. */
    public static void draw(GuiGraphics g, int x, int y, int width, int height, String text,
                            boolean hover, boolean active, boolean primaryStyle) {
        Font font = Minecraft.getInstance().font;
        boolean primary = primaryStyle && active;
        int fill = primary ? (hover ? 0xFF379659 : 0xFF2F7D4A) : (hover ? 0xFF434853 : 0xFF33373F);
        g.fill(x, y, x + width, y + height, primary ? 0xFF4FAE6E : 0xFF555A64);
        g.fill(x + 1, y + 1, x + width - 1, y + height - 1, fill);
        String label = UiTheme.fit(font, ChatFormatting.stripFormatting(text), width - 4);
        g.drawString(font, label, x + (width - font.width(label)) / 2, y + (height - 8) / 2,
            active ? UiTheme.TEXT : UiTheme.DISABLED, false);
    }
}
