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
 * checked; only what changed is serialized and sent. Plot actions request an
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

    /** After this many checks everything is built and sent again, whatever changed. */
    private static final int FULL_EVERY = 10;
    private static final byte[] UNCHANGED = new byte[0];

    /** What a client already has and what it depended on. */
    private static final class Sent {
        private long plotRevision;
        private long chunk;
        private int plots;
        private int utilities;
        private String yards = "";
        private String membership = "";
        private List<String> accessible = List.of();
        private int checks;
    }

    private static final java.util.Map<UUID, Sent> SENT = new ConcurrentHashMap<>();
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
        sync(player, requested);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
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
            boolean mine = plot.isOwnedBy(id) || plot.hasAccess(id) || plot.getRenterUUID().equals(de.rolandsw.schedulemc.util.UuidText.of(id));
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

    private static void sync(ServerPlayer player, boolean requested) {
        // Single player / LAN host: the client reads the server's data directly
        if (player.getServer() != null && player.getServer().isSingleplayerOwner(player.getGameProfile())) return; // nur der Gastgeber teilt sich den Speicher

        UUID id = player.getUUID();
        Sent sent = SENT.computeIfAbsent(id, key -> new Sent());
        boolean full = requested || sent.checks == 0 || sent.checks >= FULL_EVERY;
        sent.checks = full ? 1 : sent.checks + 1;

        long revision = PlotRegion.revision();
        long chunk = player.chunkPosition().toLong();
        String yards = de.rolandsw.schedulemc.towing.TowingYardManager.toSummaryJson();
        boolean plotsDirty = full || revision != sent.plotRevision || !yards.equals(sent.yards);

        // Serializing the plots is the expensive part: only if something they depend on changed
        byte[] data = UNCHANGED;
        if (plotsDirty || chunk != sent.chunk) {
            byte[] built = null;
            for (int radius : new int[]{NEAR_RADIUS, 64, 0}) {
                built = PlotSyncPacket.compress(PlotManager.toSnapshotJson(relevantPlots(player, radius)));
                if (built.length <= PlotSyncPacket.MAX_COMPRESSED_BYTES) break;
            }
            if (built == null || built.length > PlotSyncPacket.MAX_COMPRESSED_BYTES) return;
            int hash = java.util.Arrays.hashCode(built);
            if (full || hash != sent.plots) data = built;
            sent.plots = hash;
            sent.chunk = chunk;
        }

        // Utility data (bills, consumption) only for plots the player owns, rents or may access
        if (plotsDirty) {
            List<String> accessible = new ArrayList<>();
            for (PlotRegion plot : relevantPlots(player, 0)) {
                if (plot.isOwnedBy(id) || plot.hasAccess(id)) accessible.add(plot.getPlotId());
            }
            sent.accessible = accessible;
        }
        String utilityJson = de.rolandsw.schedulemc.utility.PlotUtilityManager.toSnapshotJson(sent.accessible);
        byte[] utilities = UNCHANGED;
        if (full || utilityJson.hashCode() != sent.utilities) {
            utilities = PlotSyncPacket.compress(utilityJson);
            if (utilities.length > PlotSyncPacket.MAX_COMPRESSED_BYTES) return;
            sent.utilities = utilityJson.hashCode();
        }

        // The membership is sent relative to the server clock, so compare what it is made of
        var member = de.rolandsw.schedulemc.towing.MembershipManager.getMembership(id);
        String membership = member.getTier() + ":" + member.isActive() + ":" + member.getSubscriptionStartDate() + ":"
            + member.getNextPaymentDate() + ":" + member.getTowsThisPeriod();
        byte[] towing = UNCHANGED;
        if (full || !yards.equals(sent.yards) || !membership.equals(sent.membership)) {
            com.google.gson.JsonObject towingJson = new com.google.gson.JsonObject();
            towingJson.add("yards", com.google.gson.JsonParser.parseString(yards));
            towingJson.add("membership", com.google.gson.JsonParser.parseString(
                de.rolandsw.schedulemc.towing.MembershipManager.toSnapshotJson(id)));
            towing = PlotSyncPacket.compress(towingJson.toString());
        }

        sent.plotRevision = revision;
        sent.yards = yards;
        sent.membership = membership;
        if (data.length == 0 && utilities.length == 0 && towing.length == 0) return;
        PlotNetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new PlotSyncPacket(data, utilities, towing));
    }
}
