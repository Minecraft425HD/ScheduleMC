package de.rolandsw.schedulemc.mushroom.items;

import de.rolandsw.schedulemc.mushroom.MushroomType;
import de.rolandsw.schedulemc.tobacco.TobaccoQuality;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Getrocknete Pilze - verkaufsfertig
 */
public class DriedMushroomItem extends Item {

    private final MushroomType mushroomType;

    public DriedMushroomItem(MushroomType mushroomType) {
        super(new Properties().stacksTo(64));
        this.mushroomType = mushroomType;
    }

    public MushroomType getMushroomType() {
        return mushroomType;
    }

    /**
     * Erstellt getrocknete Pilze mit Qualität und Menge
     */
    public static ItemStack create(MushroomType type, TobaccoQuality quality, int amount) {
        ItemStack stack = new ItemStack(getItemForType(type), amount);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("Quality", quality.name());
        tag.putString("MushroomType", type.name());
        return stack;
    }

    public static TobaccoQuality getQuality(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("Quality")) {
            try {
                return TobaccoQuality.valueOf(tag.getString("Quality"));
            } catch (IllegalArgumentException ex) {
                return TobaccoQuality.GOOD;
            }
        }
        return TobaccoQuality.GOOD;
    }

    private static Item getItemForType(MushroomType type) {
        return switch (type) {
            case CUBENSIS -> MushroomItems.DRIED_CUBENSIS.get();
            case AZURESCENS -> MushroomItems.DRIED_AZURESCENS.get();
            case MEXICANA -> MushroomItems.DRIED_MEXICANA.get();
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        TobaccoQuality quality = getQuality(stack);
        double potency = mushroomType.getPotencyMultiplier() * quality.getYieldMultiplier();

        tooltip.add(Component.translatable("tooltip.mushroom.type_label").append(mushroomType.getColoredName()));
        tooltip.add(Component.translatable("tooltip.quality.label").append(quality.getColoredName()));
        tooltip.add(Component.translatable("tooltip.mushroom.potency").append(Component.translatable("tooltip.mushroom.potency_value", de.rolandsw.schedulemc.util.MoneyText.number(potency * 100, 1))));
        tooltip.add(Component.translatable("tooltip.mushroom.weight").append(Component.translatable("tooltip.mushroom.weight_value", stack.getCount(), stack.getCount())));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.translatable("tooltip.dried_mushroom.durable"));
        tooltip.add(Component.translatable("tooltip.dried_mushroom.ready_to_sell"));
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal(mushroomType.getColorCode())
            .append(Component.translatable("item.dried_mushroom.name"));
    }
}
