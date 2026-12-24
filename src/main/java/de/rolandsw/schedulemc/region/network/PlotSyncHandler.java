package de.rolandsw.schedulemc.region.network;

import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps the client's plot view up to date: every few seconds the plots relevant to a player are
 * serialized and sent if (and only if) they changed since the last packet. Plot actions request an
 * immediate refresh through {@link #requestSync(UUID)}.
 */
@Mod.EventBusSubscriber(modid = "schedulemc", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PlotSyncHandler {

    /** Check interval in ticks (3 seconds). */
    private static final int INTERVAL = 60;
    /** Plots closer than this many blocks to the player are included. */
    private static final int NEAR_RADIUS = 256;

    /** At most this many offered plots (nearest first) are sent in addition to the nearby ones. */
    static final int MAX_MARKET_PLOTS = 200;

    private static final java.util.Map<UUID, Integer> LAST_HASH = new ConcurrentHashMap<>();
    private static final Set<UUID> REQUESTED = ConcurrentHashMap.newKeySet();

    private PlotSyncHandler() {
    }

    /** Forces a sync for the player on their next tick (e.g. after buying or renting). */
    public static void requestSync(UUID player) {
        REQUESTED.add(player);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        boolean requested = REQUESTED.remove(player.getUUID());
        if (!requested && player.tickCount % INTERVAL != 5) return;
        sync(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_HASH.remove(event.getEntity().getUUID());
        REQUESTED.remove(event.getEntity().getUUID());
    }

    /** Selects the plots a client needs to see. */
    static List<PlotRegion> relevantPlots(ServerPlayer player, int radius) {
        UUID id = player.getUUID();
        BlockPos pos = player.blockPosition();
        List<PlotRegion> result = new ArrayList<>();
        Set<String> towingYards = new java.util.HashSet<>(de.rolandsw.schedulemc.towing.TowingYardManager.getAllTowingYards());
        List<PlotRegion> market = new ArrayList<>();
        for (PlotRegion plot : PlotManager.getPlots()) {
            boolean mine = plot.isOwnedBy(id) || plot.hasAccess(id) || plot.getRenterUUID().equals(id.toString());
            if (mine || towingYards.contains(plot.getPlotId()) || (radius > 0 && isNear(plot, pos, radius))) {
                result.add(plot);
            } else if (radius > 0 && isMarketPlot(plot)) {
                market.add(plot);
            }
        }
        // Plots on offer (buy / rent / sale) are shown in the plot app regardless of distance
        market.sort(java.util.Comparator.comparingDouble(p -> p.getCenter().distSqr(pos)));
        result.addAll(market.subList(0, Math.min(market.size(), MAX_MARKET_PLOTS)));
        return result;
    }

    private static boolean isMarketPlot(PlotRegion plot) {
        return (!plot.hasOwner() && plot.isPurchasable()) || plot.isForSale() || plot.isForRent();
    }

    private static boolean isNear(PlotRegion plot, BlockPos pos, int radius) {
        BlockPos min = plot.getMin();
        BlockPos max = plot.getMax();
        return pos.getX() >= min.getX() - radius && pos.getX() <= max.getX() + radius
            && pos.getZ() >= min.getZ() - radius && pos.getZ() <= max.getZ() + radius;
    }

    private static void sync(ServerPlayer player) {
        // Single player / LAN host: the client reads the server's data directly
        if (player.getServer() != null && player.getServer().isSingleplayerOwner(player.getGameProfile())) return; // nur der Gastgeber teilt sich den Speicher

        byte[] data = null;
        for (int radius : new int[]{NEAR_RADIUS, 64, 0}) {
            String json = PlotManager.toSnapshotJson(relevantPlots(player, radius));
            data = PlotSyncPacket.compress(json);
            if (data.length <= PlotSyncPacket.MAX_COMPRESSED_BYTES) break;
        }
        if (data == null || data.length > PlotSyncPacket.MAX_COMPRESSED_BYTES) return;

        // Utility data (bills, consumption) only for plots the player owns, rents or may access
        UUID id = player.getUUID();
        List<String> accessible = new ArrayList<>();
        for (PlotRegion plot : relevantPlots(player, 0)) {
            if (plot.isOwnedBy(id) || plot.hasAccess(id)) accessible.add(plot.getPlotId());
        }
        byte[] utilities = PlotSyncPacket.compress(
            de.rolandsw.schedulemc.utility.PlotUtilityManager.toSnapshotJson(accessible));
        if (utilities.length > PlotSyncPacket.MAX_COMPRESSED_BYTES) return;

        com.google.gson.JsonObject towingJson = new com.google.gson.JsonObject();
        towingJson.add("yards", com.google.gson.JsonParser.parseString(
            de.rolandsw.schedulemc.towing.TowingYardManager.toSummaryJson()));
        towingJson.add("membership", com.google.gson.JsonParser.parseString(
            de.rolandsw.schedulemc.towing.MembershipManager.toSnapshotJson(id)));
        byte[] towing = PlotSyncPacket.compress(towingJson.toString());

        int hash = 31 * (31 * java.util.Arrays.hashCode(data) + java.util.Arrays.hashCode(utilities))
            + java.util.Arrays.hashCode(towing);
        Integer previous = LAST_HASH.put(player.getUUID(), hash);
        if (previous != null && previous == hash) return;
        PlotNetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new PlotSyncPacket(data, utilities, towing));
    }
}
