package de.rolandsw.schedulemc.delivery.network;

import de.rolandsw.schedulemc.ScheduleMC;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Bestell-App, Laden-Verwaltung und Personalvermittlung. */
public final class DeliveryNetworkHandler {

    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(ScheduleMC.MOD_ID, "delivery_network"),
            () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);

    private DeliveryNetworkHandler() {
    }

    public static void register() {
        INSTANCE.messageBuilder(DeliveryRequestPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DeliveryRequestPacket::encode)
                .decoder(DeliveryRequestPacket::decode)
                .consumerMainThread(DeliveryRequestPacket::handle)
                .add();
        INSTANCE.messageBuilder(DeliveryDataPacket.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DeliveryDataPacket::encode)
                .decoder(DeliveryDataPacket::decode)
                .consumerMainThread(DeliveryDataPacket::handle)
                .add();
    }

    public static void sendRequest(String action, CompoundTag data) {
        INSTANCE.sendToServer(new DeliveryRequestPacket(action, data));
    }

    public static void sendData(ServerPlayer player, String kind, CompoundTag data) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new DeliveryDataPacket(kind, data));
    }
}
