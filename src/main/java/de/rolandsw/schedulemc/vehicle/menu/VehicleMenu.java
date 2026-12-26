package de.rolandsw.schedulemc.vehicle.menu;

import de.rolandsw.schedulemc.vehicle.VehicleMenus;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Fahrzeug-Menü: Zustand, Wartungsfach, Kofferraum und Schnellleiste. */
public class VehicleMenu extends AbstractContainerMenu {
    /** Oberkante der Kofferraum-Plätze im Bildschirm. */
    public static final int TRUNK_Y = 129;

    @Nullable
    private final VehicleEntity vehicle;
    private final int trunkSlots;
    private final int hotbarY;

    public VehicleMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, inventory.player.level().getEntity(data.readVarInt()) instanceof VehicleEntity v ? v : null);
    }

    public VehicleMenu(int id, Inventory inventory, @Nullable VehicleEntity vehicle) {
        super(VehicleMenus.VEHICLE.get(), id);
        this.vehicle = vehicle;
        this.trunkSlots = vehicle == null ? 0 : vehicle.trunk().getContainerSize();
        for (int i = 0; i < trunkSlots; i++) {
            addSlot(new Slot(vehicle.trunk(), i, 8 + i % 9 * 18, TRUNK_Y + i / 9 * 18));
        }
        if (vehicle != null) addSlot(new MaintenanceSlot(vehicle, 150, 97, inventory.player));
        int rows = (trunkSlots + 8) / 9;
        this.hotbarY = TRUNK_Y + rows * 18 + 16;
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, hotbarY));
        }
    }

    @Nullable
    public VehicleEntity getVehicle() {
        return vehicle;
    }

    public int trunkSlots() {
        return trunkSlots;
    }

    public int hotbarY() {
        return hotbarY;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int firstHotbar = trunkSlots + 1;
        if (index < trunkSlots) {
            if (!moveItemStackTo(stack, firstHotbar, slots.size(), false)) return ItemStack.EMPTY;
        } else if (index >= firstHotbar) {
            if (MaintenanceSlot.accepts(stack) && slots.get(trunkSlots).mayPlace(stack)) {
                slots.get(trunkSlots).set(stack);
                slot.setChanged();
                return ItemStack.EMPTY;
            }
            if (!moveItemStackTo(stack, 0, trunkSlots, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return vehicle != null && !vehicle.isRemoved() && player.distanceToSqr(vehicle) < 100;
    }
}
