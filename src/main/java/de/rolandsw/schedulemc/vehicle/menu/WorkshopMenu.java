package de.rolandsw.schedulemc.vehicle.menu;

import de.rolandsw.schedulemc.vehicle.VehicleMenus;
import de.rolandsw.schedulemc.vehicle.blocks.tileentity.TileEntityWorkshop;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Werkstatt: das festgehaltene Fahrzeug, bezahlt wird mit dem Warenkorb. */
public class WorkshopMenu extends AbstractContainerMenu {
    @Nullable
    private final VehicleEntity vehicle;

    public WorkshopMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        super(VehicleMenus.WORKSHOP.get(), id);
        this.vehicle = inventory.player.level().getEntity(data.readVarInt()) instanceof VehicleEntity v ? v : null;
        addDataSlots(new SimpleContainerData(1));
    }

    public WorkshopMenu(int id, Inventory inventory, VehicleEntity vehicle, TileEntityWorkshop workshop) {
        super(VehicleMenus.WORKSHOP.get(), id);
        this.vehicle = vehicle;
        addDataSlots(workshop.getFields());
    }

    @Nullable
    public VehicleEntity getVehicle() {
        return vehicle;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return vehicle != null && !vehicle.isRemoved() && player.distanceToSqr(vehicle) < 225;
    }
}
