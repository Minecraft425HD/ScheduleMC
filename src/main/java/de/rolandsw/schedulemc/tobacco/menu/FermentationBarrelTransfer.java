package de.rolandsw.schedulemc.tobacco.menu;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

import java.util.List;

/**
 * Shift-Klick fuer das Fermentationsfass. Sein Handler liefert nur Kopien, deshalb darf
 * {@code moveItemStackTo} nicht in diese Kopien schreiben (Blaetter gingen verloren oder verdoppelten sich).
 */
final class FermentationBarrelTransfer {

    private static final int BARREL_SLOTS = 2;

    static ItemStack quickMove(List<Slot> slots, IItemHandler handler, Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        if (index < BARREL_SLOTS) {
            ItemStack moving = handler.getStackInSlot(index).copy();
            moving.setCount(Math.min(moving.getCount(), moving.getMaxStackSize()));
            int before = moving.getCount();
            player.getInventory().add(moving);
            int moved = before - moving.getCount();
            if (moved > 0) {
                handler.extractItem(index, moved, false);
            }
        } else {
            ItemStack stack = slot.getItem();
            ItemStack rest = handler.insertItem(0, stack.copy(), false);
            if (rest.getCount() != stack.getCount()) {
                slot.set(rest);
            }
        }
        // EMPTY: kein automatisches Wiederholen des Klicks
        return ItemStack.EMPTY;
    }

    private FermentationBarrelTransfer() {
    }
}
