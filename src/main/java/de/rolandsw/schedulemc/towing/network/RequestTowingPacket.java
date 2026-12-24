package de.rolandsw.schedulemc.towing.network;

import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.towing.MembershipData;
import de.rolandsw.schedulemc.towing.MembershipManager;
import de.rolandsw.schedulemc.towing.TowingYardManager;
import de.rolandsw.schedulemc.towing.TowingYardParkingSpot;
import de.rolandsw.schedulemc.util.PacketHandler;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.base.EntityGenericVehicle;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Packet sent from client to server to request vehicle towing
 */
public class RequestTowingPacket {
    private final UUID vehicleEntityId;
    private final String towingYardPlotId;

    public RequestTowingPacket(UUID vehicleEntityId, String towingYardPlotId) {
        this.vehicleEntityId = vehicleEntityId;
        this.towingYardPlotId = towingYardPlotId;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(vehicleEntityId);
        buf.writeUtf(towingYardPlotId);
    }

    public static RequestTowingPacket decode(FriendlyByteBuf buf) {
        return new RequestTowingPacket(buf.readUUID(), buf.readUtf(256));
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, sender -> {
            de.rolandsw.schedulemc.region.network.PlotSyncHandler.requestSync(sender.getUUID());
            ServerLevel level = sender.serverLevel();

            // Find vehicle entity
            Entity entity = level.getEntity(vehicleEntityId);
            if (!(entity instanceof EntityGenericVehicle vehicle)) {
                sender.displayClientMessage(
                    Component.translatable("towing.error.vehicle_not_found"),
                    false
                );
                return;
            }

            // Check ownership
            if (!sender.getUUID().equals(vehicle.getOwnerId())) {
                sender.displayClientMessage(
                    Component.translatable("towing.error.not_your_vehicle"),
                    false
                );
                return;
            }

            // Check if vehicle has passengers
            if (!vehicle.getPassengers().isEmpty()) {
                sender.displayClientMessage(
                    Component.translatable("towing.error.vehicle_has_passengers"),
                    false
                );
                return;
            }

            if (vehicle.isOnTowingYard()) {
                sender.displayClientMessage(Component.translatable("towing.error.already_on_yard"), false);
                return;
            }

            // Get towing yard plot
            PlotRegion towingYard = PlotManager.getPlot(towingYardPlotId);
            if (towingYard == null || !towingYard.getType().isTowingYard()) {
                sender.displayClientMessage(
                    Component.translatable("towing.error.invalid_yard"),
                    false
                );
                return;
            }

            // Find free parking spot
            TowingYardParkingSpot freeSpot = TowingYardManager.findFreeSpot(towingYardPlotId);
            if (freeSpot == null) {
                sender.displayClientMessage(
                    Component.translatable("towing.error.no_free_spots"),
                    false
                );
                return;
            }

            // Calculate cost
            BlockPos vehiclePos = vehicle.blockPosition();
            BlockPos yardPos = freeSpot.getLocation();
            // Bis zur Hofmitte, damit die Rechnung dem in der App angezeigten Preis entspricht
            double distance = Math.sqrt(vehiclePos.distSqr(towingYard.getCenter()));
            double totalCost = TowingYardManager.calculateTowingCost(distance);

            // Apply membership discount
            MembershipData membership = MembershipManager.getMembership(sender.getUUID());
            if (membership != null && membership.isActive()) {
                totalCost = membership.getTier().calculatePlayerCost(totalCost);
            }

            // Save current vehicle state
            float currentDamage = vehicle.getDamageComponent().getDamage();
            boolean engineWasRunning = vehicle.getPhysicsComponent().isStarted();

            // Apply -10% damage reduction
            float newDamage = Math.max(0, currentDamage - 10f);
            vehicle.getDamageComponent().setDamage(newDamage);

            // Park vehicle at towing yard
            freeSpot.parkVehicle(
                vehicle.getUUID(),
                sender.getUUID(),
                totalCost,
                (int) currentDamage,
                engineWasRunning
            );

            // Teleport vehicle to parking spot
            vehicle.teleportTo(
                yardPos.getX() + 0.5,
                yardPos.getY(),
                yardPos.getZ() + 0.5
            );

            // Mark vehicle as on towing yard to disable fuel consumption
            vehicle.setIsOnTowingYard(true);

            // Keep engine running when parked at towing yard
            de.rolandsw.schedulemc.vehicle.entity.vehicle.components.PhysicsComponent physics = vehicle.getPhysicsComponent();
            if (physics != null && !physics.isStarted()) {
                physics.setStarted(true, false, false); // Start without playing sound
            }

            // Membership statistics: count this tow
            de.rolandsw.schedulemc.towing.MembershipManager.recordTow(sender.getUUID());

            // Record transaction for revenue tracking
            TowingYardManager.recordTransaction(
                level.getGameTime(),
                sender.getUUID(),
                vehicle.getUUID(),
                towingYardPlotId,
                TowingYardManager.calculateTowingCost(distance), // Original cost before discount
                totalCost, // Amount player actually paid
                membership != null ? membership.getTier() : de.rolandsw.schedulemc.towing.MembershipTier.NONE
            );

            // Create invoice for the player to pay at TOW_TRUCK_DRIVER NPC
            TowingYardManager.createInvoice(
                sender.getUUID(),
                vehicle.getUUID(),
                towingYardPlotId,
                totalCost,
                level.getGameTime()
            );

            TowingYardManager.save();
            MembershipManager.save();

            // Send success message
            sender.displayClientMessage(
                Component.translatable("towing.success.vehicle_towed",
                    de.rolandsw.schedulemc.util.MoneyText.number(distance, 0),
                    de.rolandsw.schedulemc.util.MoneyText.number(totalCost, 0)),
                false
            );

            ScheduleMC.LOGGER.info("Player {} towed vehicle {} to towing yard {} (distance: {}, cost: {})",
                sender.getName().getString(),
                vehicle.getDisplayName().getString(),
                towingYardPlotId,
                String.format("%.1f", distance),
                String.format("%.2f", totalCost));
        });
    }
}
