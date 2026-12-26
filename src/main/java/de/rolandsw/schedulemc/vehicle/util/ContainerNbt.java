package de.rolandsw.schedulemc.vehicle.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Inventare als Liste mit Platznummer speichern. */
public final class ContainerNbt {
    private ContainerNbt() {}

    public static void save(CompoundTag tag, String key, Container container) {
        ListTag list = new ListTag();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) continue;
            CompoundTag entry = stack.save(new CompoundTag());
            entry.putInt("Slot", i);
            list.add(entry);
        }
        tag.put(key, list);
    }

    public static void read(CompoundTag tag, String key, Container container) {
        container.clearContent();
        ListTag list = tag.getList(key, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getInt("Slot");
            if (slot >= 0 && slot < container.getContainerSize()) container.setItem(slot, ItemStack.of(entry));
        }
    }
}
