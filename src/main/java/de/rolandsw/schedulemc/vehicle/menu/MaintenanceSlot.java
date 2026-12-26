package de.rolandsw.schedulemc.vehicle.menu;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import de.rolandsw.schedulemc.vehicle.items.ItemDieselCanister;
import de.rolandsw.schedulemc.vehicle.items.ModItems;
import de.rolandsw.schedulemc.vehicle.sounds.ModSounds;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Wartungsfach: Kanister tanken, Starterbatterie lädt die Batterie, Reparaturset ab 90 % Schaden.
 * Der Rest geht sofort zurück ins Inventar.
 */
public class MaintenanceSlot extends Slot {
    private final VehicleEntity vehicle;
    private final Player player;

    public MaintenanceSlot(VehicleEntity vehicle, int x, int y, Player player) {
        super(new SimpleContainer(1), 0, x, y);
        this.vehicle = vehicle;
        this.player = player;
    }

    public static boolean accepts(ItemStack stack) {
        return stack.is(ModItems.DIESEL_CANISTER.get()) || stack.is(ModItems.BATTERY.get()) || stack.is(ModItems.REPAIR_KIT.get());
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return accepts(stack);
    }

    @Override
    public void set(ItemStack stack) {
        if (!accepts(stack) || vehicle.level().isClientSide) return;
        ItemStack rest = stack.copy();
        stack.setCount(0);
        if (rest.is(ModItems.DIESEL_CANISTER.get())) refuel(rest);
        else if (rest.is(ModItems.BATTERY.get())) charge(rest);
        else repair(rest);
        if (!rest.isEmpty() && !player.getInventory().add(rest)) player.drop(rest, false);
    }

    private void refuel(ItemStack canister) {
        if (ItemDieselCanister.fuelFluidHandler(canister, vehicle.tank())) {
            ModSounds.playSound(SoundEvents.BREWING_STAND_BREW, vehicle.level(), vehicle.blockPosition(), null, SoundSource.MASTER);
        }
    }

    private void charge(ItemStack battery) {
        int energy = battery.getMaxDamage() - battery.getDamageValue();
        int fill = Math.min(energy, VehicleEntity.MAX_BATTERY - vehicle.getBattery());
        battery.setDamageValue(battery.getMaxDamage() - (energy - fill));
        vehicle.setBattery(vehicle.getBattery() + fill);
    }

    private void repair(ItemStack kit) {
        if (vehicle.getDamage() < 90) return;
        kit.shrink(1);
        vehicle.condition().setDamage(vehicle.getDamage() - ModConfigHandler.VEHICLE_SERVER.repairKitRepairAmount.get().floatValue());
        ModSounds.playSound(ModSounds.RATCHET.get(), vehicle.level(), vehicle.blockPosition(), null, SoundSource.BLOCKS);
    }
}
