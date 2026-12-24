package de.rolandsw.schedulemc.chocolate.items;

import de.rolandsw.schedulemc.chocolate.ChocolateAgeLevel;
import de.rolandsw.schedulemc.chocolate.ChocolateProcessingMethod;
import de.rolandsw.schedulemc.chocolate.ChocolateQuality;
import de.rolandsw.schedulemc.chocolate.ChocolateType;
import de.rolandsw.schedulemc.economy.EconomyController;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Schokoladentafel mit vollständigen NBT-Daten:
 * - ChocolateType (Sorte)
 * - ChocolateQuality (Qualität)
 * - ChocolateAgeLevel (Reifegrad)
 * - ChocolateProcessingMethod (Verarbeitungsmethode)
 * - Gewicht in Kilogramm
 * - Produktionsdatum (Ticks)
 */
public class ChocolateBarItem extends Item {
    private static final double WEIGHT_KG = 0.1;

    public ChocolateBarItem(Properties properties) {
        super(properties);
    }

    /**
     * Erstellt Schokoladentafel mit allen Attributen
     */
    public static ItemStack create(ChocolateType type, ChocolateQuality quality, ChocolateAgeLevel ageLevel,
                                   ChocolateProcessingMethod method, double weightKg, long productionDate, int count) {
        ItemStack stack = new ItemStack(ChocolateItems.CHOCOLATE_BAR.get(), count);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("ChocolateType", type.name());
        tag.putString("Quality", quality.name());
        tag.putString("AgeLevel", ageLevel.name());
        tag.putString("ProcessingMethod", method.name());
        tag.putDouble("WeightKg", weightKg);
        tag.putLong("ProductionDate", productionDate);

        return stack;
    }

    // Getter für NBT-Daten
    public static ChocolateType getChocolateType(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("ChocolateType")) {
            try {
                return ChocolateType.valueOf(tag.getString("ChocolateType"));
            } catch (IllegalArgumentException e) {
                return ChocolateType.MILK;
            }
        }
        return ChocolateType.MILK;
    }

    public static ChocolateQuality getQuality(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("Quality")) {
            try {
                return ChocolateQuality.valueOf(tag.getString("Quality"));
            } catch (IllegalArgumentException e) {
                return ChocolateQuality.GOOD;
            }
        }
        return ChocolateQuality.GOOD;
    }

    public static ChocolateAgeLevel getAgeLevel(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("AgeLevel")) {
            try {
                return ChocolateAgeLevel.valueOf(tag.getString("AgeLevel"));
            } catch (IllegalArgumentException e) {
                return ChocolateAgeLevel.FRESH;
            }
        }
        return ChocolateAgeLevel.FRESH;
    }

    public static ChocolateProcessingMethod getProcessingMethod(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("ProcessingMethod")) {
            try {
                return ChocolateProcessingMethod.valueOf(tag.getString("ProcessingMethod"));
            } catch (IllegalArgumentException e) {
                return ChocolateProcessingMethod.PLAIN;
            }
        }
        return ChocolateProcessingMethod.PLAIN;
    }

    public static long getProductionDate(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("ProductionDate")) {
            return tag.getLong("ProductionDate");
        }
        return 0;
    }

    public static double getWeightKg(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("Size")) {
            return tag.getDouble("Size");
        }
        return tag != null && tag.contains("WeightKg") ? tag.getDouble("WeightKg") : WEIGHT_KG;
    }

    /**
     * Berechnet das Alter in Tagen basierend auf aktuellem Zeitpunkt
     */
    public static int calculateAgeDays(ItemStack stack, long currentTick) {
        long productionDate = getProductionDate(stack);
        long ageTicks = currentTick - productionDate;
        return ChocolateAgeLevel.ticksToDays(ageTicks);
    }

    /**
     * Aktualisiert den Reifegrad basierend auf verstrichener Zeit
     */
    public static void updateAgeLevel(ItemStack stack, long currentTick) {
        int ageDays = calculateAgeDays(stack, currentTick);
        ChocolateAgeLevel newAgeLevel = ChocolateAgeLevel.determineAgeLevel(ageDays);

        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("AgeLevel", newAgeLevel.name());
    }

    /**
     * Berechnet Verkaufspreis basierend auf allen Faktoren
     */
    public static double calculatePrice(ItemStack stack) {
        ChocolateType type = getChocolateType(stack);
        ChocolateQuality quality = getQuality(stack);
        ChocolateAgeLevel ageLevel = getAgeLevel(stack);
        ChocolateProcessingMethod method = getProcessingMethod(stack);
        double weight = getWeightKg(stack);

        try {
            // Dynamischer Preis: EconomyController-Basis + produktspezifische Multiplikatoren
            double dynamicBase = EconomyController.getInstance().getSellPrice(
                    type.getProductId(), quality.getPriceMultiplier(), 1, null);
            return dynamicBase * weight * ageLevel.getPriceMultiplier() * method.getPriceMultiplier();
        } catch (Exception e) {
            // Fallback auf alte Formel
            double basePrice = type.getBasePricePerKg();
            double totalPrice = basePrice * weight;
            totalPrice *= quality.getPriceMultiplier();
            totalPrice *= ageLevel.getPriceMultiplier();
            totalPrice *= method.getPriceMultiplier();
            return totalPrice;
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level,
                                @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        ChocolateType type = getChocolateType(stack);
        ChocolateQuality quality = getQuality(stack);
        ChocolateAgeLevel ageLevel = getAgeLevel(stack);
        ChocolateProcessingMethod method = getProcessingMethod(stack);

        tooltip.add(Component.translatable("tooltip.chocolate.type", type.getColorCode(), type.getDisplayName()));
        tooltip.add(Component.translatable("tooltip.chocolate.quality", quality.getColoredName()));
        tooltip.add(Component.translatable("tooltip.chocolate.age", ageLevel.getDisplayName()));
        tooltip.add(Component.translatable("tooltip.chocolate.method", method.getDisplayName()));
        tooltip.add(Component.translatable("tooltip.chocolate.cocoa", type.getCocoaPercentage()));

        // Show age in days if available
        if (level != null && getProductionDate(stack) > 0) {
            int ageDays = calculateAgeDays(stack, level.getGameTime());
            tooltip.add(Component.translatable("tooltip.chocolate.age_days", ageDays));

            // Show days until next age level
            if (ageLevel.canAge()) {
                int daysUntilNext = ageLevel.getDaysUntilNext(ageDays);
                tooltip.add(Component.translatable("tooltip.chocolate.next_stage", daysUntilNext));
            }
        }

        double price = calculatePrice(stack);
        tooltip.add(Component.translatable("tooltip.chocolate.value", de.rolandsw.schedulemc.util.MoneyText.number(price, 2)));
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable("item.schedulemc.chocolate_bar.name");
    }
}
