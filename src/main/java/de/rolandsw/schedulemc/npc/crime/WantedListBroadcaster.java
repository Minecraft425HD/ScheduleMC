package de.rolandsw.schedulemc.npc.crime;

import com.mojang.authlib.GameProfile;
import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import de.rolandsw.schedulemc.npc.network.WantedListSyncPacket;
import de.rolandsw.schedulemc.npc.network.WantedListSyncPacket.WantedPlayerInfo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps every client's wanted list (wanted posters in the crime app) up to date.
 *
 * <p>Every {@value #INTERVAL_TICKS} ticks the list of wanted players (wanted level + active bounty) is built;
 * it is only sent when it changed. Players joining receive the current list immediately.</p>
 */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WantedListBroadcaster {

    private static final int INTERVAL_TICKS = 100;

    private static int tickCounter = 0;
    private static Map<UUID, WantedPlayerInfo> lastSent = Map.of();

    private WantedListBroadcaster() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++tickCounter < INTERVAL_TICKS) {
            return;
        }
        tickCounter = 0;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getPlayerList().getPlayerCount() == 0) {
            return;
        }
        Map<UUID, WantedPlayerInfo> current = buildList(server);
        if (current.equals(lastSent)) {
            return;
        }
        lastSent = current;
        WantedListSyncPacket packet = new WantedListSyncPacket(current);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            NPCNetworkHandler.sendToPlayer(packet, player);
        }
    }

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getServer() != null) {
            // lastSent stays untouched so that the periodic broadcast still reaches everyone else on a change
            NPCNetworkHandler.sendToPlayer(new WantedListSyncPacket(buildList(player.getServer())), player);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
        lastSent = Map.of();
        tickCounter = 0;
    }

    private static Map<UUID, WantedPlayerInfo> buildList(MinecraftServer server) {
        Map<UUID, WantedPlayerInfo> result = new HashMap<>();
        BountyManager bounties = BountyManager.getInstance();
        for (Map.Entry<UUID, Integer> e : CrimeManager.getAllWantedPlayers().entrySet()) {
            if (e.getValue() <= 0
                    || e.getValue() < de.rolandsw.schedulemc.config.ModConfigHandler.COMMON.POLICE_WANTED_POSTERS_MIN_LEVEL.get()) {
                continue;
            }
            UUID id = e.getKey();
            String name = server.getProfileCache().get(id).map(GameProfile::getName)
                    .orElseGet(() -> id.toString().substring(0, 8));
            BountyData bounty = bounties != null ? bounties.getActiveBounty(id) : null;
            result.put(id, new WantedPlayerInfo(name, e.getValue(), bounty != null ? bounty.getAmount() : 0.0));
        }
        return result;
    }
}
