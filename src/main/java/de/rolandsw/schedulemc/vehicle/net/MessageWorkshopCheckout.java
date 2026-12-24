package de.rolandsw.schedulemc.vehicle.net;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.TransactionType;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.base.EntityGenericVehicle;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.parts.*;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.parts.TireSeasonType;
import de.rolandsw.schedulemc.vehicle.items.InternalVehiclePartItem;
import de.rolandsw.schedulemc.vehicle.items.ModItems;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Processes a complete Workshop checkout: all selected services and upgrades
 * are applied atomically and paid from the player's bank account.
 */
public class MessageWorkshopCheckout implements Message<MessageWorkshopCheckout> {

    private UUID playerUuid;
    private UUID vehicleUuid;
    private List<WorkshopCartItem> cartItems;

    public MessageWorkshopCheckout() {
        this.cartItems = new ArrayList<>();
    }

    public MessageWorkshopCheckout(UUID playerUuid, UUID vehicleUuid, List<WorkshopCartItem> cartItems) {
        this.playerUuid = playerUuid;
        this.vehicleUuid = vehicleUuid;
        this.cartItems = cartItems;
    }

    @Override
    public Dist getExecutingSide() {
        return Dist.DEDICATED_SERVER;
    }

    @Override
    public void executeServerSide(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || !player.getUUID().equals(playerUuid)) {
            return;
        }

        // Find the vehicle
        // nur das Fahrzeug, fuer das die Werkstatt gerade offen ist
        if (!(player.containerMenu instanceof de.rolandsw.schedulemc.vehicle.gui.ContainerWorkshop workshop)
                || workshop.getVehicle() == null || !workshop.getVehicle().getUUID().equals(vehicleUuid)) {
            return;
        }

        double searchRadius = 50.0;
        net.minecraft.world.phys.Vec3 playerPos = player.position();
        net.minecraft.world.phys.AABB searchBox = new net.minecraft.world.phys.AABB(
                playerPos.subtract(searchRadius, searchRadius, searchRadius),
                playerPos.add(searchRadius, searchRadius, searchRadius)
        );

        EntityGenericVehicle vehicle = player.level().getEntitiesOfClass(
                EntityGenericVehicle.class,
                searchBox,
                v -> v.getUUID().equals(vehicleUuid)
        ).stream().findFirst().orElse(null);

        if (vehicle == null) {
            player.displayClientMessage(
                    Component.translatable("message.workshop.vehicle_not_found").withStyle(ChatFormatting.RED),
                    false
            );
            player.closeContainer();
            return;
        }

        // Empty cart = just leave (no inspection fee)
        if (cartItems.isEmpty()) {
            vehicle.unlockFromWorkshop();
            player.closeContainer();
            return;
        }

        // Calculate total cost: inspection fee + all cart items
        double inspectionFee = ModConfigHandler.COMMON.WORKSHOP_BASE_INSPECTION_FEE.get();
        double itemsTotal = 0.0;
        for (WorkshopCartItem item : cartItems) {
            itemsTotal += item.calculateCost(vehicle);
        }
        double totalCost = inspectionFee + itemsTotal;

        // Check balance
        double balance = EconomyManager.getBalance(player.getUUID());
        if (balance < totalCost) {
            player.displayClientMessage(
                    Component.translatable("message.workshop.insufficient_funds",
                            de.rolandsw.schedulemc.util.MoneyText.of(totalCost, 2),
                            de.rolandsw.schedulemc.util.MoneyText.of(balance, 2))
                            .withStyle(ChatFormatting.RED),
                    false
            );
            return;
        }

        // Withdraw from bank account
        if (!EconomyManager.withdraw(player.getUUID(), totalCost, TransactionType.WORKSHOP_FEE,
                de.rolandsw.schedulemc.util.StoredText.of("transaction.workshop_order", cartItems.size()))) {
            player.displayClientMessage(
                    Component.translatable("message.workshop.payment_failed").withStyle(ChatFormatting.RED),
                    false
            );
            return;
        }

        // Apply all cart items
        boolean partsChanged = false;
        for (WorkshopCartItem item : cartItems) {
            switch (item.getType()) {
                case SERVICE_REPAIR -> {
                    vehicle.getDamageComponent().setDamage(0);
                    vehicle.getDamageComponent().setTemperature(20.0F);
                }
                case SERVICE_BATTERY -> {
                    vehicle.getBatteryComponent().setBatteryLevel(
                            vehicle.getBatteryComponent().getMaxBatteryLevel());
                }
                case SERVICE_OIL -> vehicle.getDamageComponent().resetOil();
                case UPGRADE_MOTOR -> {
                    Part newMotor = getMotorByLevel(item.getValue());
                    if (newMotor != null && replacePartInInventory(vehicle, PartEngine.class, newMotor)) {
                        partsChanged = true;
                    }
                }
                case UPGRADE_TANK -> {
                    Part newTank = getTankByLevel(item.getValue());
                    if (newTank != null && replacePartInInventory(vehicle, PartTank.class, newTank)) {
                        partsChanged = true;
                    }
                }
                case UPGRADE_TIRE -> {
                    Part newTire = getTireByIndex(item.getValue(), vehicle);
                    if (newTire != null && replacePartInInventory(vehicle, PartTireBase.class, newTire)) {
                        partsChanged = true;
                    }
                }
                case UPGRADE_FENDER -> {
                    // Fender upgrades not allowed for trucks and sports cars
                    PartBody body = vehicle.getPartByClass(PartBody.class);
                    boolean canHaveFender = !(body instanceof PartTruckChassis) && !(body instanceof PartLuxusChassis);
                    if (canHaveFender) {
                        Part newFender = getFenderByLevel(item.getValue());
                        if (newFender != null && replacePartInInventory(vehicle, PartBumper.class, newFender)) {
                            partsChanged = true;
                        }
                    }
                }
                case PAINT_CHANGE -> {
                    vehicle.setPaintColor(item.getValue());
                }
                case CONTAINER_ITEM -> {
                    if (vehicle.getPartByClass(PartContainer.class) == null) {
                        ItemStack containerItem = InternalVehiclePartItem.create(PartRegistry.CARGO_MODULE);
                        Container partInv = vehicle.getInventoryComponent().getPartInventory();
                        for (int i = 0; i < partInv.getContainerSize(); i++) {
                            if (partInv.getItem(i).isEmpty()) {
                                partInv.setItem(i, containerItem);
                                vehicle.setHasHadItemContainer(true);
                                partsChanged = true;
                                break;
                            }
                        }
                    }
                }
                case CONTAINER_FLUID -> {
                    if (vehicle.getPartByClass(PartTankContainer.class) == null) {
                        ItemStack containerItem = InternalVehiclePartItem.create(PartRegistry.FLUID_MODULE);
                        Container partInv = vehicle.getInventoryComponent().getPartInventory();
                        for (int i = 0; i < partInv.getContainerSize(); i++) {
                            if (partInv.getItem(i).isEmpty()) {
                                partInv.setItem(i, containerItem);
                                vehicle.setHasHadFluidContainer(true);
                                partsChanged = true;
                                break;
                            }
                        }
                    }
                }
                case TIRE_SEASON_SWITCH -> {
                    PartTireBase currentTire = vehicle.getPartByClass(PartTireBase.class);
                    if (currentTire == null || currentTire.getSeasonType() == TireSeasonType.ALL_SEASON) break;

                    Part newTire;
                    if (currentTire.getSeasonType() == TireSeasonType.SUMMER) {
                        // Sommer → Winter: aktuelle Sommer-Stufe merken, Abnutzung erhöhen
                        vehicle.setStoredSummerTireIndex(getCurrentSummerTireIndex(vehicle));
                        vehicle.incrementSummerTireSwapCount();
                        newTire = PartRegistry.WINTER_TIRE;
                    } else {
                        // Winter → Sommer: gespeicherte Sommer-Stufe wiederherstellen
                        vehicle.incrementWinterTireSwapCount();
                        newTire = getSummerTireByIndex(vehicle.getStoredSummerTireIndex());
                    }
                    // Alte Reifen werden direkt entfernt (keine Rückgabe)
                    if (newTire != null && replacePartInInventory(vehicle, PartTireBase.class, newTire)) {
                        partsChanged = true;
                    }
                }
                default -> {}
            }
        }

        // Update vehicle if parts were changed
        if (partsChanged) {
            vehicle.invalidatePartCache();
            vehicle.initParts();
            vehicle.setPartSerializer();
            vehicle.checkInitializing();
        }

        // Success message
        player.displayClientMessage(
                Component.translatable("message.workshop.checkout_success",
                        de.rolandsw.schedulemc.util.MoneyText.of(totalCost, 2))
                        .withStyle(ChatFormatting.GREEN),
                false
        );

        // Unlock vehicle and close GUI
        vehicle.unlockFromWorkshop();
        player.closeContainer();
    }

    // === Part Helper Methods ===

    private boolean replacePartInInventory(EntityGenericVehicle vehicle, Class<? extends Part> partClass, Part newPart) {
        Container partInventory = vehicle.getInventoryComponent().getPartInventory();
        boolean replacedAny = false;

        for (int i = 0; i < partInventory.getContainerSize(); i++) {
            ItemStack stack = partInventory.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof de.rolandsw.schedulemc.vehicle.items.IVehiclePart partItem) {
                Part existingPart = partItem.getPart(stack);
                if (partClass.isInstance(existingPart)) {
                    ItemStack newStack = getItemStackForPart(newPart);
                    if (!newStack.isEmpty()) {
                        partInventory.setItem(i, newStack);
                        replacedAny = true;
                        if (!PartTireBase.class.isAssignableFrom(partClass)) {
                            break;
                        }
                    }
                }
            }
        }

        // If no existing part was found (e.g. vehicle has no fender yet), add to empty slot
        if (!replacedAny && !PartTireBase.class.isAssignableFrom(partClass)) {
            ItemStack newStack = getItemStackForPart(newPart);
            if (!newStack.isEmpty()) {
                for (int i = 0; i < partInventory.getContainerSize(); i++) {
                    if (partInventory.getItem(i).isEmpty()) {
                        partInventory.setItem(i, newStack);
                        replacedAny = true;
                        break;
                    }
                }
            }
        }

        return replacedAny;
    }

    private ItemStack getItemStackForPart(Part part) {
        // Tires remain as dedicated items
        if (part == PartRegistry.STANDARD_TIRE) return new ItemStack(ModItems.STANDARD_TIRE.get());
        if (part == PartRegistry.SPORT_TIRE) return new ItemStack(ModItems.SPORT_TIRE.get());
        if (part == PartRegistry.PREMIUM_TIRE) return new ItemStack(ModItems.PREMIUM_TIRE.get());
        if (part == PartRegistry.OFFROAD_TIRE) return new ItemStack(ModItems.OFFROAD_TIRE.get());
        if (part == PartRegistry.ALLTERRAIN_TIRE) return new ItemStack(ModItems.ALLTERRAIN_TIRE.get());
        if (part == PartRegistry.HEAVY_DUTY_TIRE) return new ItemStack(ModItems.HEAVY_DUTY_TIRE.get());

        // All other parts use the internal part item
        if (part != null && part.getId() != null) {
            return InternalVehiclePartItem.create(part);
        }

        return ItemStack.EMPTY;
    }

    private Part getMotorByLevel(int level) {
        return switch (level) {
            case 1 -> PartRegistry.NORMAL_MOTOR;
            case 2 -> PartRegistry.PERFORMANCE_MOTOR;
            case 3 -> PartRegistry.PERFORMANCE_2_MOTOR;
            default -> null;
        };
    }

    private Part getTankByLevel(int level) {
        return switch (level) {
            case 1 -> PartRegistry.TANK_15L;
            case 2 -> PartRegistry.TANK_30L;
            case 3 -> PartRegistry.TANK_50L;
            default -> null;
        };
    }

    private Part getTireByIndex(int index, EntityGenericVehicle vehicle) {
        PartBody body = vehicle.getPartByClass(PartBody.class);
        boolean isTruck = body != null && (body.getTranslationKey().contains("transporter")
                || body.getTranslationKey().contains("delivery"));
        if (isTruck) {
            return switch (index) {
                case 0 -> PartRegistry.OFFROAD_TIRE;
                case 1 -> PartRegistry.ALLTERRAIN_TIRE;
                case 2 -> PartRegistry.HEAVY_DUTY_TIRE;
                default -> null;
            };
        } else {
            return switch (index) {
                case 0 -> PartRegistry.STANDARD_TIRE;
                case 1 -> PartRegistry.SPORT_TIRE;
                case 2 -> PartRegistry.PREMIUM_TIRE;
                default -> null;
            };
        }
    }

    private Part getFenderByLevel(int level) {
        return switch (level) {
            case 1 -> PartRegistry.FENDER_BASIC;
            case 2 -> PartRegistry.FENDER_CHROME;
            case 3 -> PartRegistry.FENDER_SPORT;
            default -> null;
        };
    }

    private int getCurrentSummerTireIndex(EntityGenericVehicle vehicle) {
        Container partInv = vehicle.getInventoryComponent().getPartInventory();
        for (int i = 0; i < partInv.getContainerSize(); i++) {
            ItemStack stack = partInv.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof de.rolandsw.schedulemc.vehicle.items.IVehiclePart vp) {
                Part part = vp.getPart(stack);
                if (part instanceof PartTireBase) {
                    if (part == PartRegistry.PREMIUM_TIRE) return 2;
                    if (part == PartRegistry.SPORT_TIRE)   return 1;
                    return 0;
                }
            }
        }
        return 0;
    }

    private Part getSummerTireByIndex(int index) {
        return switch (index) {
            case 2  -> PartRegistry.PREMIUM_TIRE;
            case 1  -> PartRegistry.SPORT_TIRE;
            default -> PartRegistry.STANDARD_TIRE;
        };
    }

    @Override
    public MessageWorkshopCheckout fromBytes(FriendlyByteBuf buf) {
        playerUuid = buf.readUUID();
        vehicleUuid = buf.readUUID();
        int count = Math.max(0, Math.min(buf.readInt(), 32)); // Grenze gegen gefaelschte Nachrichten
        cartItems = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            cartItems.add(WorkshopCartItem.fromBytes(buf));
        }
        return this;
    }

    @Override
    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUUID(playerUuid);
        buf.writeUUID(vehicleUuid);
        buf.writeInt(cartItems.size());
        for (WorkshopCartItem item : cartItems) {
            item.toBytes(buf);
        }
    }
}
