package de.rolandsw.schedulemc.messaging.network;

import de.rolandsw.schedulemc.messaging.MessageManager;
import de.rolandsw.schedulemc.player.PlayerTracker;
import de.rolandsw.schedulemc.region.network.PlotSyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.io.IOException;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Server → client: the player's conversations and the contact list.
 * On dedicated servers the client has no message or contact data of its own; the phone apps
 * (messages, chat, contacts) read it through {@link MessageManager} and {@link PlayerTracker}.
 */
public class PhoneSyncPacket {

    private final byte[] compressedMessages;
    private final byte[] compressedContacts;

    public PhoneSyncPacket(byte[] compressedMessages, byte[] compressedContacts) {
        this.compressedMessages = compressedMessages;
        this.compressedContacts = compressedContacts;
    }

    public static void encode(PhoneSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeByteArray(msg.compressedMessages);
        buf.writeByteArray(msg.compressedContacts);
    }

    public static PhoneSyncPacket decode(FriendlyByteBuf buf) {
        int max = PlotSyncPacket.MAX_COMPRESSED_BYTES + 1024;
        return new PhoneSyncPacket(buf.readByteArray(max), buf.readByteArray(max));
    }

    public static void handle(PhoneSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.apply(msg)));
        ctx.get().setPacketHandled(true);
    }

    private static final class ClientHandler {
        static void apply(PhoneSyncPacket msg) {
            Minecraft mc = Minecraft.getInstance();
            // Single player / LAN host: client and server share the managers - never overwrite them
            if (mc.getSingleplayerServer() != null || mc.player == null) return;
            UUID self = mc.player.getUUID();
            try {
                MessageManager.applyClientSnapshot(self, PlotSyncPacket.decompress(msg.compressedMessages));
                PlayerTracker.applyClientSnapshot(PlotSyncPacket.decompress(msg.compressedContacts));
            } catch (IOException | RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger(PhoneSyncPacket.class).warn("Invalid phone sync payload", e);
            }
        }
    }
}
