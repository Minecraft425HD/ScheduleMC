package de.rolandsw.schedulemc.poppy.items;

import de.rolandsw.schedulemc.poppy.PoppyType;
import de.rolandsw.schedulemc.tobacco.TobaccoQuality;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Mohnbrocken: der Inhalt geoeffneter Kapseln. Ritzmaschine liefert sie, die Opium-Presse presst sie. */
public class PoppyChunkItem extends Item {

    public PoppyChunkItem() {
        super(new Properties().stacksTo(64));
    }

    public static ItemStack create(PoppyType type, TobaccoQuality quality, int count) {
        ItemStack stack = new ItemStack(PoppyItems.POPPY_CHUNKS.get(), count);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("PoppyType", type.name());
        tag.putString("Quality", quality.name());
        return stack;
    }

    public static PoppyType getType(ItemStack stack) {
        return PoppyPodItem.getType(stack);
    }

    public static TobaccoQuality getQuality(ItemStack stack) {
        return PoppyPodItem.getQuality(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.poppy.type_label").append(getType(stack).getColoredName()));
        tooltip.add(Component.translatable("tooltip.quality.label").append(getQuality(stack).getColoredName()));
        tooltip.add(Component.translatable("tooltip.poppy_chunks.press"));
    }
}
