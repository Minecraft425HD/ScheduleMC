package de.rolandsw.schedulemc.npc.client.screen;

import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Shared look of the NPC windows: dark flat panel with a portrait header. */
@OnlyIn(Dist.CLIENT)
public final class NpcGui {

    public static final int BG = UiTheme.BG;
    public static final int SURFACE = UiTheme.SURFACE;
    public static final int SURFACE_HOVER = UiTheme.SURFACE_HOVER;
    public static final int LINE = UiTheme.LINE;
    public static final int TEXT = UiTheme.TEXT;
    public static final int MUTED = UiTheme.MUTED;
    public static final int DISABLED = UiTheme.DISABLED;
    public static final int GREEN = UiTheme.GREEN;
    public static final int AMBER = UiTheme.AMBER;
    public static final int RED = UiTheme.RED;
    public static final int BLUE = UiTheme.BLUE;

    public static final int HEADER_H = 34;

    public static void frame(GuiGraphics g, int x, int y, int w, int h) {
        UiTheme.frame(g, x, y, w, h);
    }

    public static void header(GuiGraphics g, Font font, int x, int y, int w, CustomNPCEntity npc,
                       Component title, Component subtitle) {
        g.fill(x, y, x + w, y + HEADER_H, SURFACE);
        g.fill(x, y + HEADER_H, x + w, y + HEADER_H + 1, LINE);
        int textX = x + 8;
        if (npc != null) {
            ResourceLocation skin = Minecraft.getInstance().getEntityRenderDispatcher()
                .getRenderer(npc).getTextureLocation(npc);
            PlayerFaceRenderer.draw(g, skin, x + 6, y + 5, 24);
            textX = x + 36;
        }
        g.drawString(font, title, textX, y + 7, 0xFFFFFFFF, false);
        g.drawString(font, subtitle, textX, y + 19, MUTED, false);
    }

    /** Two right-aligned lines in the header. */
    public static void headerRight(GuiGraphics g, Font font, int x, int y, int w,
                            String top, int topColor, String bottom, int bottomColor) {
        g.drawString(font, top, x + w - 8 - font.width(top), y + 7, topColor, false);
        g.drawString(font, bottom, x + w - 8 - font.width(bottom), y + 19, bottomColor, false);
    }

    /** What the NPC does, e.g. "Seller · Hardware Store". */
    public static Component role(CustomNPCEntity npc) {
        if (npc == null) {
            return Component.empty();
        }
        Component type = npc.getNpcType().getDisplayName();
        if (npc.getNpcType() == NPCType.MERCHANT) {
            return type.copy().append(" · ").append(npc.getMerchantCategory().getDisplayName());
        }
        if (npc.getNpcType() == NPCType.BANK) {
            return type.copy().append(" · ").append(npc.getBankCategory().getDisplayName());
        }
        return type;
    }

    public static String fit(Font font, String text, int maxWidth) {
        return UiTheme.fit(font, text, maxWidth);
    }

    /** Game ticks (0 = 6:00) as clock time. */
    public static String clock(long ticks) {
        int minutes = (int) (ticks * 60 / 1000) + 360;
        return String.format("%02d:%02d", (minutes / 60) % 24, minutes % 60);
    }

    private NpcGui() {
    }
}
