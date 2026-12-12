package de.rolandsw.schedulemc.region.network;

import de.rolandsw.schedulemc.region.PlotManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Server → client: the plots relevant to the player (own, rented, trusted and nearby ones) plus the
 * utility data (consumption, bills) of the plots the player has access to.
 * Needed on dedicated servers, where the client has no plot data of its own; the plot app,
 * plot HUD and rent/buy buttons read it through {@link PlotManager}.
 */
public class PlotSyncPacket {

    /** Hard limit for the compressed payload (vanilla custom payloads are capped at 1 MiB). */
    public static final int MAX_COMPRESSED_BYTES = 900_000;

    private final byte[] compressedJson;
    private final byte[] compressedUtilities;

    public PlotSyncPacket(byte[] compressedJson, byte[] compressedUtilities) {
        this.compressedJson = compressedJson;
        this.compressedUtilities = compressedUtilities;
    }

    public static byte[] compress(String json) {
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
             GZIPOutputStream gz = new GZIPOutputStream(bos)) {
            gz.write(json.getBytes(StandardCharsets.UTF_8));
            gz.finish();
            return bos.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("gzip failed", e);
        }
    }

    public static String decompress(byte[] data) throws IOException {
        try (GZIPInputStream gz = new GZIPInputStream(new ByteArrayInputStream(data))) {
            return new String(gz.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    public static void encode(PlotSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeByteArray(msg.compressedJson);
        buf.writeByteArray(msg.compressedUtilities);
    }

    public static PlotSyncPacket decode(FriendlyByteBuf buf) {
        byte[] plots = buf.readByteArray(MAX_COMPRESSED_BYTES + 1024);
        byte[] utilities = buf.readByteArray(MAX_COMPRESSED_BYTES + 1024);
        return new PlotSyncPacket(plots, utilities);
    }

    public static void handle(PlotSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.apply(msg.compressedJson, msg.compressedUtilities)));
        ctx.get().setPacketHandled(true);
    }

    private static final class ClientHandler {
        static void apply(byte[] data, byte[] utilities) {
            // In single player / LAN host the client shares the server's PlotManager - never overwrite it
            if (Minecraft.getInstance().getSingleplayerServer() != null) return;
            try {
                PlotManager.applyClientSnapshot(decompress(data));
                de.rolandsw.schedulemc.utility.PlotUtilityManager.applyClientSnapshot(decompress(utilities));
            } catch (IOException | RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger(PlotSyncPacket.class).warn("Invalid plot sync payload", e);
            }
        }
    }
}
