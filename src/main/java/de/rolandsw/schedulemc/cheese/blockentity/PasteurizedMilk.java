package de.rolandsw.schedulemc.cheese.blockentity;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Pasteurisierte Milch: ein Milcheimer mit Kennzeichen. Bleibt ein gewoehnlicher Milcheimer
 * (trinkbar, stapelt nicht), ergibt im Kaeseferment-Bottich aber nie schlechten Kaese.
 */
public final class PasteurizedMilk {

    private static final String TAG = "Pasteurized";

    private PasteurizedMilk() {
    }

    public static ItemStack create(int count) {
        ItemStack milk = new ItemStack(Items.MILK_BUCKET, count);
        milk.getOrCreateTag().putBoolean(TAG, true);
        milk.setHoverName(Component.translatable("item.schedulemc.pasteurized_milk")
                .withStyle(style -> style.withItalic(false)));
        return milk;
    }

    public static boolean is(ItemStack stack) {
        return stack.is(Items.MILK_BUCKET) && stack.getTag() != null && stack.getTag().getBoolean(TAG);
    }
}
