package de.rolandsw.schedulemc.npc.network;

import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Wanted posters: synchronises the list of wanted players from the server to the client
 * for the "Wanted" tab of the crime app on the smartphone.
 */
public class WantedListSyncPacket {

    /** Upper bound for a decoded list (protects the client against malformed packets). */
    private static final int MAX_ENTRIES = 256;

    /** Wanted players: UUID -> info. */
    private final Map<UUID, WantedPlayerInfo> wantedPlayers;

    public record WantedPlayerInfo(String playerName, int wantedLevel, double bountyAmount) {
    }

    public WantedListSyncPacket(Map<UUID, WantedPlayerInfo> wantedPlayers) {
        this.wantedPlayers = wantedPlayers;
    }

    public Map<UUID, WantedPlayerInfo> getWantedPlayers() {
        return wantedPlayers;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(wantedPlayers.size());
        for (Map.Entry<UUID, WantedPlayerInfo> entry : wantedPlayers.entrySet()) {
            buf.writeUUID(entry.getKey());
            buf.writeUtf(entry.getValue().playerName(), 64);
            buf.writeVarInt(entry.getValue().wantedLevel());
            buf.writeDouble(entry.getValue().bountyAmount());
        }
    }

    public static WantedListSyncPacket decode(FriendlyByteBuf buf) {
        int count = Math.min(buf.readVarInt(), MAX_ENTRIES);
        Map<UUID, WantedPlayerInfo> map = new HashMap<>(count);
        for (int i = 0; i < count; i++) {
            UUID uuid = buf.readUUID();
            String name = buf.readUtf(64);
            int level = buf.readVarInt();
            double bounty = buf.readDouble();
            map.put(uuid, new WantedPlayerInfo(name, level, bounty));
        }
        return new WantedListSyncPacket(map);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleClientPacket(ctx, () -> WantedListClientCache.updateCache(wantedPlayers));
    }

    /** Client-side cache of the wanted list (read by the smartphone crime app). */
    public static class WantedListClientCache {
        private static volatile Map<UUID, WantedPlayerInfo> cachedList = Map.of();

        private WantedListClientCache() {
        }

        public static void updateCache(Map<UUID, WantedPlayerInfo> newList) {
            cachedList = Map.copyOf(newList);
        }

        public static Map<UUID, WantedPlayerInfo> getCache() {
            return cachedList;
        }

        public static int getWantedCount() {
            return cachedList.size();
        }
    }
}
