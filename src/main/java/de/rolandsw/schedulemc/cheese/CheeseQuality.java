package de.rolandsw.schedulemc.cheese;

import de.rolandsw.schedulemc.production.core.ProductionQuality;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Käse-Qualitätsstufen
 *
 * Einheitliches 4-Stufen-System:
 * - POOR (Level 0)
 * - GOOD (Level 1)
 * - VERY_GOOD (Level 2)
 * - LEGENDARY (Level 3)
 */
public enum CheeseQuality implements ProductionQuality {
    POOR("§c", 0, 0.7),
    GOOD("§e", 1, 1.0),
    VERY_GOOD("§a", 2, 2.0),
    LEGENDARY("§6§l", 3, 4.0);

    private final String colorCode;
    private final int level;
    private final double priceMultiplier;

    CheeseQuality(String colorCode, int level, double priceMultiplier) {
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

    @Override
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
    public net.minecraft.network.chat.Component description() {
        return Component.translatable("enum.quality.desc." + this.name().toLowerCase(Locale.ROOT));
    }

    @Override
    public String getDescription() {
        return description().getString();
    }

    @Override
    public CheeseQuality upgrade() {
        return switch (this) {
            case POOR -> GOOD;
            case GOOD -> VERY_GOOD;
            case VERY_GOOD, LEGENDARY -> LEGENDARY;
        };
    }

    @Override
    public CheeseQuality downgrade() {
        return switch (this) {
            case POOR, GOOD -> POOR;
            case VERY_GOOD -> GOOD;
            case LEGENDARY -> VERY_GOOD;
        };
    }

    /**
     * Ermittelt Qualität basierend auf Random-Roll und Quality-Factor
     */
    public static CheeseQuality determineQuality(double qualityFactor, java.util.Random random) {
        double roll = random.nextDouble() * qualityFactor;

        if (roll >= 0.95) return LEGENDARY;
        if (roll >= 0.75) return VERY_GOOD;
        if (roll >= 0.45) return GOOD;
        return POOR;
    }

    public static CheeseQuality fromLevel(int level) {
        for (CheeseQuality quality : values()) {
            if (quality.level == level) {
                return quality;
            }
        }
        return POOR;
    }
}
