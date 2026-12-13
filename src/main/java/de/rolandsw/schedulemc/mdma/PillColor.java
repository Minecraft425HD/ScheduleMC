package de.rolandsw.schedulemc.mdma;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Pillen-Farben für Ecstasy
 */
public enum PillColor {
    PINK("§d", 0xFFAACC),
    BLUE("§9", 0x5555FF),
    GREEN("§a", 0x55FF55),
    ORANGE("§6", 0xFFAA00),
    YELLOW("§e", 0xFFFF55),
    WHITE("§f", 0xFFFFFF),
    RED("§c", 0xFF5555),
    PURPLE("§5", 0xAA55AA);

    private final String colorCode;
    private final int hexColor;

    PillColor(String colorCode, int hexColor) {
        this.colorCode = colorCode;
        this.hexColor = hexColor;
    }

    public Component getDisplayName() {
        return Component.translatable("enum.pill_color." + this.name().toLowerCase(Locale.ROOT));
    }

    public String getColorCode() { return colorCode; }
    public int getHexColor() { return hexColor; }

    public Component getColoredName() {
        return Component.literal(colorCode).append(getDisplayName());
    }

    public static PillColor fromOrdinal(int ordinal) {
        if (ordinal >= 0 && ordinal < values().length) {
            return values()[ordinal];
        }
        return PINK;
    }
}
