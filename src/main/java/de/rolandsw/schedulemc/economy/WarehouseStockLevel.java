package de.rolandsw.schedulemc.economy;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Fill-level categories of the warehouse stock of one item type.
 *
 * <p>The fill level influences the shop prices (see {@link WarehouseMarketBridge}):</p>
 * <ul>
 *   <li>EMPTY: prices rise strongly (scarcity)</li>
 *   <li>LOW: prices slightly raised</li>
 *   <li>NORMAL: normal prices</li>
 *   <li>HIGH: prices slightly reduced</li>
 *   <li>OVERFILLED: prices strongly reduced (oversupply)</li>
 * </ul>
 */
public enum WarehouseStockLevel {

    EMPTY("empty", ChatFormatting.DARK_RED, 0.0, 0.2, 1.40),
    LOW("low", ChatFormatting.RED, 0.2, 0.4, 1.15),
    NORMAL("normal", ChatFormatting.GREEN, 0.4, 0.7, 1.00),
    HIGH("high", ChatFormatting.YELLOW, 0.7, 0.9, 0.90),
    OVERFILLED("overfilled", ChatFormatting.GOLD, 0.9, 1.0, 0.75);

    private final String id;
    private final ChatFormatting color;
    private final double minFillPercent;
    private final double maxFillPercent;
    private final double priceMultiplier;

    WarehouseStockLevel(String id, ChatFormatting color,
                        double minFillPercent, double maxFillPercent,
                        double priceMultiplier) {
        this.id = id;
        this.color = color;
        this.minFillPercent = minFillPercent;
        this.maxFillPercent = maxFillPercent;
        this.priceMultiplier = priceMultiplier;
    }

    /** Translation key of the display name. */
    public String getTranslationKey() {
        return "warehouse.stock_level." + id;
    }

    /** Colored, translated display name. */
    public MutableComponent getFormattedName() {
        return Component.translatable(getTranslationKey()).withStyle(color);
    }

    /**
     * @return price multiplier for purchase prices at this fill level
     */
    public double getPriceMultiplier() {
        return priceMultiplier;
    }

    /**
     * Determines the stock level from the fill rate.
     *
     * @param fillPercent fill rate (0.0 = empty, 1.0 = full)
     * @return matching stock level
     */
    public static WarehouseStockLevel fromFillPercent(double fillPercent) {
        double fp = Math.max(0.0, Math.min(1.0, fillPercent));

        for (WarehouseStockLevel level : values()) {
            if (fp >= level.minFillPercent && fp < level.maxFillPercent) {
                return level;
            }
        }
        return OVERFILLED; // >= 0.9
    }
}
