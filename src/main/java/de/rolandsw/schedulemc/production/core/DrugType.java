package de.rolandsw.schedulemc.production.core;

import java.util.Locale;

/**
 * Enum für alle Drogentypen im Mod
 * Wird für das universelle Packaging-System verwendet
 */
public enum DrugType {
    TOBACCO("Tobacco", "§6"),
    COCAINE("Cocaine", "§f"),
    HEROIN("Heroin", "§7"),
    METH("Meth", "§b"),
    MUSHROOM("Mushrooms", "§d"),
    CANNABIS("Cannabis", "§a"),
    LSD("LSD", "§5"),
    MDMA("MDMA", "§9");

    private final String displayName;
    private final String colorCode;

    DrugType(String displayName, String colorCode) {
        this.displayName = displayName;
        this.colorCode = colorCode;
    }

    public String getDisplayName() {
        return de.rolandsw.schedulemc.util.Tx.s(displayName);
    }

    public String getColorCode() {
        return colorCode;
    }

    /** English source text, for messages that each client translates itself. */
    public String getRawName() {
        return displayName;
    }

    public String getColoredName() {
        return colorCode + de.rolandsw.schedulemc.util.Tx.s(displayName);
    }

    /**
     * Parse DrugType from string (case-insensitive)
     */
    public static DrugType fromString(String name) {
        try {
            return valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return TOBACCO; // Fallback
        }
    }
}
