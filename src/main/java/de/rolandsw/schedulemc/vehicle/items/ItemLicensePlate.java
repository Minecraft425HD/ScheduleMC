package de.rolandsw.schedulemc.vehicle.items;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A loose license plate. Right-click a vehicle you own to mount it; the old plate comes back as an item.
 * Plates from the black market are forged and contraband; a genuine plate taken off a car is not.
 * A plate without a number gets one when it is mounted.
 */
public class ItemLicensePlate extends Item {

    private static final String PLATE = "Plate";
    private static final String GENUINE = "Genuine";
    private static final String LETTERS = "ABCDEFGHJKLMNPRSTUVWXYZ";

    public ItemLicensePlate() {
        super(new Item.Properties().stacksTo(1));
    }

    public static ItemStack create(String number, boolean fake) {
        ItemStack stack = new ItemStack(ModItems.LICENSE_PLATE.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(PLATE, number);
        tag.putBoolean(GENUINE, !fake);
        return stack;
    }

    /** Everything that did not come off a car is forged. */
    public static boolean isFake(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null || !tag.getBoolean(GENUINE);
    }

    public static String numberOf(ItemStack stack, RandomSource random) {
        CompoundTag tag = stack.getTag();
        if (tag != null && !tag.getString(PLATE).isEmpty()) {
            return tag.getString(PLATE);
        }
        String letters = "" + LETTERS.charAt(random.nextInt(LETTERS.length())) + LETTERS.charAt(random.nextInt(LETTERS.length()));
        return String.format("%s-%03d", letters, random.nextInt(1000));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag != null && !tag.getString(PLATE).isEmpty()) {
            tooltip.add(Component.literal(tag.getString(PLATE)));
        }
        tooltip.add(Component.translatable(isFake(stack) ? "tooltip.license_plate.fake" : "tooltip.license_plate.genuine"));
    }
}
