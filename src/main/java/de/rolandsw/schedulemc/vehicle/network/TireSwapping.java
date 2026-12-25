package de.rolandsw.schedulemc.vehicle.network;

import de.rolandsw.schedulemc.vehicle.TireSeasonType;
import de.rolandsw.schedulemc.vehicle.TireType;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import de.rolandsw.schedulemc.vehicle.items.ModItems;
import de.rolandsw.schedulemc.vehicle.items.TireItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Sommer-/Winterwechsel mit dem Wagenheber. Ein Reifensatz hält nur einen Ausbau aus. */
final class TireSwapping {
    private TireSwapping() {}

    static void swap(ServerPlayer player, int vehicleId, int hotbarSlot) {
        if (player == null || hotbarSlot < 0 || hotbarSlot > 8) return;
        if (!(player.level().getEntity(vehicleId) instanceof VehicleEntity vehicle) || player.distanceToSqr(vehicle) > 100) {
            player.displayClientMessage(Component.translatable("message.workshop.vehicle_not_found").withStyle(ChatFormatting.RED), false);
            return;
        }
        if (vehicle.isLocked()) return;
        TireType current = vehicle.getTire();
        TireSeasonType season = current.getSeasonType();
        if (season == TireSeasonType.ALL_SEASON) {
            player.displayClientMessage(Component.translatable("message.tire_swap.truck_not_supported").withStyle(ChatFormatting.RED), false);
            return;
        }
        ItemStack stack = player.getInventory().getItem(hotbarSlot);
        if (!(stack.getItem() instanceof TireItem item)) return;
        TireSeasonType newSeason = item.tire.getSeasonType();
        if (newSeason == season) {
            player.displayClientMessage(Component.translatable("message.tire_swap.same_season").withStyle(ChatFormatting.RED), false);
            return;
        }
        if (newSeason == TireSeasonType.ALL_SEASON) return;

        int removals;
        if (season == TireSeasonType.SUMMER) {
            vehicle.setStoredSummerTire(de.rolandsw.schedulemc.vehicle.VehicleUpgrades.tireStage(vehicle));
            vehicle.addSummerTireSwap();
            removals = vehicle.getSummerTireSwaps();
        } else {
            vehicle.addWinterTireSwap();
            removals = vehicle.getWinterTireSwaps();
        }
        ItemStack removed = new ItemStack(ModItems.tire(current));
        stack.shrink(1);
        vehicle.setTire(item.tire);
        if (removals <= 1) {
            if (!player.getInventory().add(removed)) player.drop(removed, false);
            player.displayClientMessage(Component.translatable("message.tire_swap.success_returned").withStyle(ChatFormatting.GREEN), false);
        } else {
            player.displayClientMessage(Component.translatable("message.tire_swap.success_worn").withStyle(ChatFormatting.YELLOW), false);
        }
    }
}
