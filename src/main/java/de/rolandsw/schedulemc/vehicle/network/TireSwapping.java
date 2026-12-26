package de.rolandsw.schedulemc.vehicle.network;

import de.rolandsw.schedulemc.vehicle.TireSeasonType;
import de.rolandsw.schedulemc.vehicle.TireType;
import de.rolandsw.schedulemc.vehicle.VehicleUpgrades;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import de.rolandsw.schedulemc.vehicle.items.ModItems;
import de.rolandsw.schedulemc.vehicle.items.TireItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Wechsel zwischen Reifen verschiedener Jahreszeit mit dem Wagenheber. Ein Reifensatz hält nur einen Ausbau aus. */
final class TireSwapping {
    private TireSwapping() {}

    static void swap(ServerPlayer player, int vehicleId, int hotbarSlot) {
        if (player == null || hotbarSlot < 0 || hotbarSlot > 8) return;
        if (!(player.level().getEntity(vehicleId) instanceof VehicleEntity vehicle) || player.distanceToSqr(vehicle) > 100) {
            player.displayClientMessage(Component.translatable("message.workshop.vehicle_not_found").withStyle(ChatFormatting.RED), false);
            return;
        }
        if (vehicle.isLocked()) return;
        ItemStack stack = player.getInventory().getItem(hotbarSlot);
        if (!(stack.getItem() instanceof TireItem item)) return;
        if (!VehicleUpgrades.fits(vehicle.type, item.tire)) {
            player.displayClientMessage(Component.translatable("message.tire_swap.wrong_vehicle").withStyle(ChatFormatting.RED), false);
            return;
        }
        TireType current = vehicle.getTire();
        TireSeasonType season = current.getSeasonType();
        if (item.tire.getSeasonType() == season) {
            player.displayClientMessage(Component.translatable("message.tire_swap.same_season").withStyle(ChatFormatting.RED), false);
            return;
        }

        vehicle.setPaidTireStage(vehicle.getPaidTireStage());
        int removals;
        if (season == TireSeasonType.WINTER) {
            vehicle.addWinterTireSwap();
            removals = vehicle.getWinterTireSwaps();
        } else {
            vehicle.addSummerTireSwap();
            removals = vehicle.getSummerTireSwaps();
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
