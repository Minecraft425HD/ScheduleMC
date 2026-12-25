package de.rolandsw.schedulemc.vehicle.vehicle;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.util.MoneyText;
import de.rolandsw.schedulemc.vehicle.VehicleRegistry;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import de.rolandsw.schedulemc.vehicle.items.ItemKey;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

import java.util.List;
import java.util.UUID;

/** Kauf beim Autohändler: Das Fahrzeug steht danach auf einem freien Stellplatz, mit Kennzeichen und Schlüsseln. */
public class VehiclePurchaseHandler {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Maximum distance (in blocks) a player can be from a parking spot of the dealer to purchase */
    private static final double MAX_DEALER_DISTANCE = 10.0;
    private static final int KEYS_PER_VEHICLE = 2;

    public static boolean purchaseVehicle(Player player, UUID dealerId, VehicleType type, int price) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        if (type.sale == null || type.kind != VehicleType.Kind.LAND) return false; // Boote und Flugzeuge haben eigene Händler

        List<VehicleSpawnRegistry.VehicleSpawnPoint> points = VehicleSpawnRegistry.getSpawnPoints(dealerId);
        if (!points.isEmpty() && points.stream().noneMatch(p -> player.blockPosition().distSqr(p.getPosition()) <= MAX_DEALER_DISTANCE * MAX_DEALER_DISTANCE)) {
            LOGGER.warn("Vehicle purchase rejected: player {} is too far from merchant {}", player.getName().getString(), dealerId);
            fail(player, "vehicle.purchase.too_far");
            return false;
        }

        VehicleSalesLimits limits = VehicleSalesLimits.get(level);
        if (limits.remainingThisWeek(level, dealerId, type) <= 0) {
            fail(player, "vehicle.purchase.sold_out_week");
            return false;
        }
        if (limits.remainingToday(level, dealerId, type) <= 0) {
            fail(player, "vehicle.purchase.sold_out_today");
            return false;
        }

        double balance = EconomyManager.getBalance(player.getUUID());
        if (balance < price) {
            fail(player, "message.common.not_enough_money");
            player.sendSystemMessage(Component.translatable("message.common.price_label").withStyle(ChatFormatting.GRAY)
                    .append(MoneyText.of(price, 0).withStyle(ChatFormatting.GOLD))
                    .append(Component.translatable("vehicle.purchase.your_balance").withStyle(ChatFormatting.GRAY))
                    .append(MoneyText.of(balance, 2).withStyle(ChatFormatting.YELLOW)));
            return false;
        }

        VehicleEntity vehicle = VehicleRegistry.entity(type).create(level);
        if (vehicle == null) {
            fail(player, "message.vehicle.spawn_error");
            return false;
        }
        VehicleSpawnRegistry.VehicleSpawnPoint spot = null;
        for (VehicleSpawnRegistry.VehicleSpawnPoint point : points) {
            if (point.isOccupied()) continue;
            BlockPos pos = point.getPosition();
            vehicle.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, point.getYaw(), 0);
            if (vehicle.hasRoom()) {
                spot = point;
                break;
            }
        }
        if (spot == null) {
            fail(player, "vehicle.purchase.no_parking");
            player.sendSystemMessage(Component.translatable("vehicle.purchase.wait_for_parking").withStyle(ChatFormatting.GRAY));
            return false;
        }
        if (!EconomyManager.withdraw(player.getUUID(), price)) {
            fail(player, "vehicle.purchase.deduction_error");
            return false;
        }

        vehicle.fillNewVehicle();
        vehicle.setOwnerId(player.getUUID());
        vehicle.setPlate(VehicleOwnershipTracker.get(level).nextPlate(player));
        vehicle.setHomeSpawnPoint(spot.getPosition());
        level.addFreshEntity(vehicle);
        VehicleSpawnRegistry.occupySpawnPoint(spot.getPosition(), vehicle.getUUID());
        VehicleSpawnRegistry.saveIfNeeded();
        limits.record(level, dealerId, type);
        giveKeys(player, vehicle);

        LOGGER.info("Vehicle purchase completed: player={}, vehicle={}, plate={}", player.getName().getString(), type.id, vehicle.getPlate());
        Component line = Component.literal("═══════════════════════════════").withStyle(ChatFormatting.GOLD);
        player.sendSystemMessage(line);
        player.sendSystemMessage(Component.literal("🚗 ").withStyle(ChatFormatting.YELLOW)
                .append(Component.translatable("message.vehicle.purchased").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        player.sendSystemMessage(Component.translatable("vehicle.purchase.model_label").withStyle(ChatFormatting.GRAY)
                .append(vehicle.getDisplayName().copy().withStyle(ChatFormatting.AQUA)));
        player.sendSystemMessage(Component.translatable("vehicle.purchase.plate_label").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(vehicle.getPlate()).withStyle(ChatFormatting.AQUA)));
        player.sendSystemMessage(Component.translatable("message.common.price_label").withStyle(ChatFormatting.GRAY)
                .append(MoneyText.of(price, 0).withStyle(ChatFormatting.GOLD)));
        player.sendSystemMessage(Component.translatable("vehicle.purchase.parking_label").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(spot.getPosition().toShortString()).withStyle(ChatFormatting.AQUA)));
        player.sendSystemMessage(Component.translatable("message.bank.remaining_credit_label").withStyle(ChatFormatting.GRAY)
                .append(MoneyText.of(EconomyManager.getBalance(player.getUUID()), 2).withStyle(ChatFormatting.YELLOW)));
        player.sendSystemMessage(line);
        return true;
    }

    private static void giveKeys(Player player, VehicleEntity vehicle) {
        for (int i = 0; i < KEYS_PER_VEHICLE; i++) {
            ItemStack key = ItemKey.getKeyForVehicle(vehicle.getUUID());
            if (!player.getInventory().add(key)) player.drop(key, false);
        }
    }

    private static void fail(Player player, String key) {
        player.sendSystemMessage(Component.translatable(key).withStyle(ChatFormatting.RED));
    }

    public static void onVehicleDestroyed(UUID vehicleUUID) {
        VehicleSpawnRegistry.releaseSpawnPoint(vehicleUUID);
        VehicleSpawnRegistry.saveIfNeeded();
    }
}
