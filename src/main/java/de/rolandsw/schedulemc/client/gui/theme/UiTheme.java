package de.rolandsw.schedulemc.client.gui.theme;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Shared look of all mod windows: dark flat panels. */
@OnlyIn(Dist.CLIENT)
public final class UiTheme {

    public static final int SLOT = 0xFF101114;
    public static final int SLOT_EDGE = 0xFF555A64;
    public static final int BG = 0xFF1C1E22;
    public static final int SURFACE = 0xFF25282E;
    public static final int SURFACE_HOVER = 0xFF333843;
    public static final int LINE = 0xFF3A3E46;
    public static final int TEXT = 0xFFE8E6E1;
    public static final int MUTED = 0xFF9A9EA6;
    public static final int DISABLED = 0xFF6A6E76;
    public static final int GREEN = 0xFF7FD08A;
    public static final int AMBER = 0xFFE8B45A;
    public static final int RED = 0xFFE87A72;
    public static final int BLUE = 0xFF8AB4FF;

    public static void frame(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF0B0C0E);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF4A4E56);
        g.fill(x, y, x + w, y + h, BG);
    }

    public static String fit(Font font, String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        return font.plainSubstrByWidth(text, maxWidth - font.width("..")) + "..";
    }

    private UiTheme() {
    }
}
