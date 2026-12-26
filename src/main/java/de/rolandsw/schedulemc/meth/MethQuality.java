package de.rolandsw.schedulemc.meth;

import de.rolandsw.schedulemc.production.core.ProductionQuality;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Meth-Qualitätsstufen
 *
 * Einheitliches 4-Stufen-System:
 * - POOR (Level 0)
 * - GOOD (Level 1)
 * - VERY_GOOD (Level 2)
 * - LEGENDARY (Level 3) - Blue Sky
 */
public enum MethQuality implements ProductionQuality {
    POOR("§c", 0, 0.7),
    GOOD("§e", 1, 1.0),
    VERY_GOOD("§a", 2, 2.0),
    LEGENDARY("§6§l", 3, 5.0);  // Gold-Farbe (Blue Sky entfernt für Konsistenz)

    private final String colorCode;
    private final int level;
    private final double priceMultiplier;

    MethQuality(String colorCode, int level, double priceMultiplier) {
        this.colorCode = colorCode;
        this.level = level;
        this.priceMultiplier = priceMultiplier;
    }

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    public net.minecraft.network.chat.Component displayName() {
        return Component.translatable("enum.quality." + this.name().toLowerCase(Locale.ROOT));
    }

    public String getDisplayName() {
        return displayName().getString();
    }

    public String getColorCode() {
        return colorCode;
    }

    public int getLevel() {
        return level;
    }

    public double getPriceMultiplier() {
        return priceMultiplier;
    }

    public String getColoredName() {
        return colorCode + getDisplayName();
    }

    public net.minecraft.network.chat.Component coloredName() {
        return de.rolandsw.schedulemc.util.Colored.of(colorCode, displayName());
    }

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    public net.minecraft.network.chat.Component colorDescription() {
        return Component.translatable("enum.meth_color." + name().toLowerCase(Locale.ROOT));
    }

    public String getColorDescription() {
        return colorDescription().getString();
    }

    /** Text der Temperaturzone im Reduktionskessel. */
    public static String zoneText(String zone, String format) {
        return format + Component.translatable("gui.reduction_kettle.zone_" + zone).getString();
    }

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    public net.minecraft.network.chat.Component description() {
        return Component.translatable("enum.quality.desc." + this.name().toLowerCase(Locale.ROOT));
    }

    @Override
    public String getDescription() {
        return description().getString();
    }

    @Override
    public MethQuality upgrade() {
        return switch (this) {
            case POOR -> GOOD;
            case GOOD -> VERY_GOOD;
            case VERY_GOOD, LEGENDARY -> LEGENDARY;
        };
    }

    @Override
    public MethQuality downgrade() {
        return switch (this) {
            case POOR, GOOD -> POOR;
            case VERY_GOOD -> GOOD;
            case LEGENDARY -> VERY_GOOD;
        };
    }

    public static MethQuality fromLevel(int level) {
        for (MethQuality quality : values()) {
            if (quality.level == level) {
                return quality;
            }
        }
        return POOR;
    }

}
