package de.rolandsw.schedulemc.vehicle.menu;

import de.rolandsw.schedulemc.vehicle.VehicleMenus;
import de.rolandsw.schedulemc.vehicle.blocks.tileentity.TileEntityFuelStation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Zapfsäule: nur Anzeige und Start/Stopp, keine Item-Plätze. */
public class FuelStationMenu extends AbstractContainerMenu {
    @Nullable
    private final TileEntityFuelStation station;

    public FuelStationMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, inventory.player.level().getBlockEntity(data.readBlockPos()) instanceof TileEntityFuelStation s ? s : null);
    }

    public FuelStationMenu(int id, Inventory inventory, @Nullable TileEntityFuelStation station) {
        super(VehicleMenus.FUEL_STATION.get(), id);
        this.station = station;
        if (station != null) addDataSlots(station.getFields());
    }

    @Nullable
    public TileEntityFuelStation getFuelStation() {
        return station;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return station != null && !station.isRemoved() && player.distanceToSqr(station.getBlockPos().getCenter()) < 64;
    }
}
