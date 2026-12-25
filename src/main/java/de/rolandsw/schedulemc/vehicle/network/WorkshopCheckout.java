package de.rolandsw.schedulemc.vehicle.network;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.TransactionType;
import de.rolandsw.schedulemc.util.MoneyText;
import de.rolandsw.schedulemc.util.StoredText;
import de.rolandsw.schedulemc.vehicle.TireSeasonType;
import de.rolandsw.schedulemc.vehicle.TireType;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import de.rolandsw.schedulemc.vehicle.VehicleUpgrades;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import de.rolandsw.schedulemc.vehicle.menu.WorkshopMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Bezahlt und erledigt den Werkstatt-Warenkorb; ein leerer Warenkorb gibt nur frei. */
final class WorkshopCheckout {
    private WorkshopCheckout() {}

    static void checkout(ServerPlayer player, List<WorkshopCartItem> items) {
        // nur das Fahrzeug, fuer das die Werkstatt gerade offen ist
        if (player == null || !(player.containerMenu instanceof WorkshopMenu menu) || menu.getVehicle() == null
                || menu.getVehicle().isRemoved()) {
            return;
        }
        VehicleEntity vehicle = menu.getVehicle();
        List<WorkshopCartItem> cart = allowed(vehicle, items);
        if (cart.isEmpty()) {
            vehicle.unlockFromWorkshop();
            player.closeContainer();
            return;
        }
        double total = ModConfigHandler.COMMON.WORKSHOP_BASE_INSPECTION_FEE.get();
        for (WorkshopCartItem item : cart) total += item.calculateCost(vehicle);

        double balance = EconomyManager.getBalance(player.getUUID());
        if (balance < total) {
            player.displayClientMessage(Component.translatable("message.workshop.insufficient_funds",
                    MoneyText.of(total, 2), MoneyText.of(balance, 2)).withStyle(ChatFormatting.RED), false);
            return;
        }
        if (!EconomyManager.withdraw(player.getUUID(), total, TransactionType.WORKSHOP_FEE,
                StoredText.of("transaction.workshop_order", cart.size()))) {
            player.displayClientMessage(Component.translatable("message.workshop.payment_failed").withStyle(ChatFormatting.RED), false);
            return;
        }
        cart.forEach(item -> apply(vehicle, item));
        player.displayClientMessage(Component.translatable("message.workshop.checkout_success", MoneyText.of(total, 2))
                .withStyle(ChatFormatting.GREEN), false);
        vehicle.unlockFromWorkshop();
        player.closeContainer();
    }

    /** Nur Posten, die für dieses Fahrzeug gelten, und je Art nur einer. */
    private static List<WorkshopCartItem> allowed(VehicleEntity vehicle, List<WorkshopCartItem> items) {
        List<WorkshopCartItem> result = new ArrayList<>();
        for (WorkshopCartItem item : items) {
            if (result.stream().anyMatch(other -> other.type() == item.type())) continue;
            boolean ok = switch (item.type()) {
                case SERVICE_REPAIR, SERVICE_BATTERY, SERVICE_OIL -> true;
                case UPGRADE_MOTOR -> item.value() == vehicle.getMotorLevel() + 1 && item.value() <= 3;
                case UPGRADE_TANK -> item.value() == vehicle.getTankLevel() + 1 && item.value() <= 3;
                case UPGRADE_TIRE -> vehicle.type.tires != VehicleType.TireFamily.NONE
                        && item.value() == VehicleUpgrades.tireStage(vehicle) + 1 && item.value() <= 2;
                case PAINT_CHANGE -> vehicle.type.isPaintable() && item.value() >= 0 && item.value() <= 4;
                case TIRE_SEASON_SWITCH -> VehicleUpgrades.canSwitchSeason(vehicle);
            };
            if (ok) result.add(item);
        }
        return result;
    }

    private static void apply(VehicleEntity vehicle, WorkshopCartItem item) {
        switch (item.type()) {
            case SERVICE_REPAIR -> {
                vehicle.condition().setDamage(0);
                vehicle.setTemperature(20.0F);
            }
            case SERVICE_BATTERY -> vehicle.setBattery(VehicleEntity.MAX_BATTERY);
            case SERVICE_OIL -> vehicle.setOil(100);
            case UPGRADE_MOTOR -> vehicle.setMotorLevel(item.value());
            case UPGRADE_TANK -> vehicle.setTankLevel(item.value());
            case UPGRADE_TIRE -> vehicle.setTire(VehicleUpgrades.tire(vehicle.type, item.value()));
            case PAINT_CHANGE -> vehicle.setPaintColor(item.value());
            case TIRE_SEASON_SWITCH -> {
                // Die alten Reifen sind weg (keine Rückgabe), die Sommerstufe wird gemerkt
                if (vehicle.getTireSeason() == TireSeasonType.SUMMER) {
                    vehicle.setStoredSummerTire(VehicleUpgrades.tireStage(vehicle));
                    vehicle.addSummerTireSwap();
                    vehicle.setTire(TireType.WINTER);
                } else {
                    vehicle.addWinterTireSwap();
                    vehicle.setTire(VehicleUpgrades.tire(vehicle.type, vehicle.getStoredSummerTire()));
                }
            }
        }
    }
}
