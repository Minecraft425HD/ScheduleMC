package de.rolandsw.schedulemc.poppy;

import de.rolandsw.schedulemc.economy.ItemCategory;
import de.rolandsw.schedulemc.production.core.ProductionType;
import de.rolandsw.schedulemc.production.core.ProductionQuality;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Mohn-Sorten mit unterschiedlichen Eigenschaften
 */
public enum PoppyType implements ProductionType {
    AFGHAN("§4", 50.0, 160, 1.2, 6, 1.5),  // Höchste Potenz, langsam
    TURKISH("§6", 35.0, 120, 1.0, 6, 1.0),   // Ausgewogen
    INDIAN("§5", 20.0, 80, 0.8, 6, 0.8);      // Schnell, niedrige Potenz

    private final String colorCode;
    private final double seedPrice;
    private final int growthTicks;
    private final double waterConsumption;
    private final int baseYield;
    private final double potencyMultiplier;

    PoppyType(String colorCode, double seedPrice, int growthTicks,
              double waterConsumption, int baseYield, double potencyMultiplier) {
        this.colorCode = colorCode;
        this.seedPrice = seedPrice;
        this.growthTicks = growthTicks;
        this.waterConsumption = waterConsumption;
        this.baseYield = baseYield;
        this.potencyMultiplier = potencyMultiplier;
    }

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    public net.minecraft.network.chat.Component displayName() {
        return Component.translatable("enum.poppy_type." + this.name().toLowerCase(Locale.ROOT));
    }

    public String getDisplayName() {
        return displayName().getString();
    }

    public String getColorCode() {
        return colorCode;
    }

    public String getColoredName() {
        return colorCode + getDisplayName();
    }

    public net.minecraft.network.chat.Component coloredName() {
        return de.rolandsw.schedulemc.util.Colored.of(colorCode, displayName());
    }

    public double getSeedPrice() {
        return seedPrice;
    }

    public int getGrowthTicks() {
        return growthTicks;
    }

    public double getWaterConsumption() {
        return waterConsumption;
    }

    public int getBaseYield() {
        return baseYield;
    }

    public double getPotencyMultiplier() {
        return potencyMultiplier;
    }

    @Override
    public String getProductId() {
        return "POPPY_" + name();
    }

    @Override
    public ItemCategory getItemCategory() {
        return ItemCategory.HEROIN;
    }

    @Override
    public double getBasePrice() {
        return seedPrice / 10.0;
    }

    @Override
    public double calculatePrice(ProductionQuality quality, int amount) {
        double basePrice = seedPrice * 3.5;
        return basePrice * potencyMultiplier * quality.getPriceMultiplier() * amount;
    }
}
