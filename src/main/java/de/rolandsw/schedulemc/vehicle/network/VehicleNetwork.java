package de.rolandsw.schedulemc.vehicle.network;

import de.rolandsw.schedulemc.vehicle.Main;
import de.rolandsw.schedulemc.vehicle.blocks.tileentity.TileEntityFuelStation;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Pakete der Fahrzeuge. */
public final class VehicleNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(Main.MODID, "vehicles"), () -> VERSION, VERSION::equals, VERSION::equals);

    /** Vom Client gesetzt: öffnet das Menü für den Reifenwechsel. */
    public static Consumer<OpenTireChange> tireChangeScreen = message -> {};

    private VehicleNetwork() {}

    /** Anlasser gedrückt oder losgelassen. */
    public record Starter(boolean pressed) {}
    public record Horn() {}
    public record OpenMenu() {}
    public record Crash(float speed) {}
    public record OpenTireChange(int vehicleId, int season, int summerSwaps, int winterSwaps) {}
    public record TireSwap(int vehicleId, int hotbarSlot) {}
    public record Checkout(List<WorkshopCartItem> items) {}
    public record StartFuel(BlockPos pos, boolean start) {}

    public static void register() {
        CHANNEL.registerMessage(0, Starter.class, (m, buf) -> buf.writeBoolean(m.pressed), buf -> new Starter(buf.readBoolean()),
                (m, context) -> {
                    context.get().enqueueWork(() -> driven(context.get().getSender()).ifPresent(v -> {
                        if (m.pressed) v.condition().pressStarter();
                        else v.condition().releaseStarter();
                    }));
                    context.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, Horn.class, (m, buf) -> {}, buf -> new Horn(),
                (m, context) -> {
                    context.get().enqueueWork(() -> driven(context.get().getSender()).ifPresent(VehicleEntity::honk));
                    context.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(2, OpenMenu.class, (m, buf) -> {}, buf -> new OpenMenu(),
                (m, context) -> {
                    context.get().enqueueWork(() -> {
                        ServerPlayer player = context.get().getSender();
                        if (player != null && player.getVehicle() instanceof VehicleEntity vehicle) vehicle.openMenu(player);
                    });
                    context.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(3, Crash.class, (m, buf) -> buf.writeFloat(m.speed), buf -> new Crash(buf.readFloat()),
                (m, context) -> {
                    context.get().enqueueWork(() -> {
                        if (Float.isFinite(m.speed)) driven(context.get().getSender()).ifPresent(v -> v.condition().onCrash(m.speed));
                    });
                    context.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(5, TireSwap.class, (m, buf) -> {
                    buf.writeVarInt(m.vehicleId);
                    buf.writeVarInt(m.hotbarSlot);
                }, buf -> new TireSwap(buf.readVarInt(), buf.readVarInt()),
                (m, context) -> {
                    context.get().enqueueWork(() -> TireSwapping.swap(context.get().getSender(), m.vehicleId, m.hotbarSlot));
                    context.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(6, Checkout.class, (m, buf) -> {
                    buf.writeVarInt(m.items.size());
                    m.items.forEach(item -> item.write(buf));
                }, buf -> {
                    int count = Math.max(0, Math.min(buf.readVarInt(), 16)); // Grenze gegen gefaelschte Nachrichten
                    List<WorkshopCartItem> items = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) items.add(WorkshopCartItem.read(buf));
                    return new Checkout(items);
                },
                (m, context) -> {
                    context.get().enqueueWork(() -> WorkshopCheckout.checkout(context.get().getSender(), m.items));
                    context.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(7, StartFuel.class, (m, buf) -> {
                    buf.writeBlockPos(m.pos);
                    buf.writeBoolean(m.start);
                }, buf -> new StartFuel(buf.readBlockPos(), buf.readBoolean()),
                (m, context) -> {
                    context.get().enqueueWork(() -> startFuel(context.get().getSender(), m));
                    context.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(4, OpenTireChange.class, VehicleNetwork::writeTireChange, VehicleNetwork::readTireChange,
                (m, context) -> {
                    context.get().enqueueWork(() -> tireChangeScreen.accept(m));
                    context.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private static void startFuel(ServerPlayer player, StartFuel message) {
        if (player == null || !(de.rolandsw.schedulemc.util.PacketHandler.loadedBlockEntity(player.level(), message.pos) instanceof TileEntityFuelStation station)
                || player.distanceToSqr(message.pos.getCenter()) > 64) {
            return;
        }
        // Beim Stoppen gleich die Rechnung erstellen
        if (!message.start && station.isFueling()) station.finalizeFuelingSession();
        station.setFueling(message.start);
        station.synchronize();
    }

    private static void writeTireChange(OpenTireChange m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.vehicleId);
        buf.writeVarInt(m.season);
        buf.writeVarInt(m.summerSwaps);
        buf.writeVarInt(m.winterSwaps);
    }

    private static OpenTireChange readTireChange(FriendlyByteBuf buf) {
        return new OpenTireChange(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    /** Das Fahrzeug, das dieser Spieler gerade fährt. */
    private static Optional<VehicleEntity> driven(ServerPlayer player) {
        return player != null && player.getVehicle() instanceof VehicleEntity vehicle && vehicle.getDriver() == player
                ? Optional.of(vehicle) : Optional.empty();
    }

    public static void openTireChange(ServerPlayer player, VehicleEntity vehicle) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenTireChange(vehicle.getId(),
                vehicle.getTireSeason().ordinal(), vehicle.getSummerTireSwaps(), vehicle.getWinterTireSwaps()));
    }
}
