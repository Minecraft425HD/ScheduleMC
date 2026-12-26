package de.rolandsw.schedulemc.messaging.network;

import de.rolandsw.schedulemc.messaging.MessageManager;
import de.rolandsw.schedulemc.player.PlayerTracker;
import de.rolandsw.schedulemc.region.network.PlotSyncPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps the phone apps of a client up to date: conversations and contacts are checked every two
 * seconds; only what changed is built and sent. Sending or receiving a message requests an immediate refresh.
 */
@Mod.EventBusSubscriber(modid = "schedulemc", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PhoneSyncHandler {

    private static final int INTERVAL = 40;
    /** What a client already has. */
    private record Sent(long conversations, int contacts, Map<UUID, Long> revisions) {
    }

    private static final Map<UUID, Sent> SENT = new ConcurrentHashMap<>();
    private static final Set<UUID> REQUESTED = ConcurrentHashMap.newKeySet();

    private PhoneSyncHandler() {
    }

    /** Forces a sync on the player's next tick; ignored for NPCs and offline players. */
    public static void requestSync(UUID player) {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && server.getPlayerList().getPlayer(player) != null) {
            REQUESTED.add(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        boolean requested = REQUESTED.remove(player.getUUID());
        if (!requested && player.tickCount % INTERVAL != 11) return;
        sync(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
        REQUESTED.remove(event.getEntity().getUUID());
    }

    private static void sync(ServerPlayer player) {
        if (player.getServer() != null && player.getServer().isSingleplayerOwner(player.getGameProfile())) return; // nur der Gastgeber teilt sich den Speicher
        UUID id = player.getUUID();
        long conversationRevision = MessageManager.revisionOf(id);
        int contactRevision = PlayerTracker.getRevision();
        Sent sent = SENT.get(id);
        boolean contactsKnown = sent != null && sent.contacts() == contactRevision;
        // Nothing changed: nothing to build
        if (contactsKnown && sent.conversations() == conversationRevision) return;
        Map<UUID, Long> revisions = new HashMap<>();
        byte[] messages = PlotSyncPacket.compress(
            MessageManager.toSnapshotJson(id, sent == null ? Map.of() : sent.revisions(), revisions));
        byte[] contacts = contactsKnown ? new byte[0] : PlotSyncPacket.compress(PlayerTracker.toSnapshotJson());
        if (messages.length > PlotSyncPacket.MAX_COMPRESSED_BYTES || contacts.length > PlotSyncPacket.MAX_COMPRESSED_BYTES) return;
        SENT.put(id, new Sent(conversationRevision, contactRevision, revisions));
        MessageNetworkHandler.sendToClient(new PhoneSyncPacket(messages, contacts, System.currentTimeMillis()), player);
    }
}
