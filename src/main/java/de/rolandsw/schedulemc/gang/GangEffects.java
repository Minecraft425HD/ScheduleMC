package de.rolandsw.schedulemc.gang;

import de.rolandsw.schedulemc.territory.Territory;
import de.rolandsw.schedulemc.territory.TerritoryManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.UUID;

/**
 * Game effects of gang perks and gang XP sources.
 * All methods are safe to call when the gang or territory system is not available.
 */
public final class GangEffects {

    private GangEffects() {}

    /** True if the player is in a gang whose unlocked perks contain the given perk. */
    public static boolean hasPerk(UUID playerUUID, GangPerk perk) {
        GangManager manager = GangManager.getInstance();
        if (manager == null || playerUUID == null) return false;
        Gang gang = manager.getPlayerGang(playerUUID);
        return gang != null && gang.hasPerk(perk);
    }

    /** True if the player's gang has the perk and the position lies in a chunk owned by that gang. */
    public static boolean hasPerkAt(UUID playerUUID, GangPerk perk, BlockPos pos) {
        GangManager manager = GangManager.getInstance();
        TerritoryManager territories = TerritoryManager.getInstance();
        if (manager == null || territories == null || playerUUID == null || pos == null) return false;
        Gang gang = manager.getPlayerGang(playerUUID);
        if (gang == null || !gang.hasPerk(perk)) return false;
        Territory territory = territories.getTerritoryAt(pos);
        return territory != null && gang.getGangId().equals(territory.getOwnerUUID());
    }

    /** Same as {@link #hasPerkAt} but uses the current position of the (online) player. */
    public static boolean hasPerkAtPlayer(UUID playerUUID, GangPerk perk) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || playerUUID == null) return false;
        ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);
        return player != null && hasPerkAt(playerUUID, perk, player.blockPosition());
    }

    /** Multiplier for producer-level XP: XP Boost +15%, Mastery +25%. */
    public static double xpMultiplier(UUID playerUUID) {
        double multiplier = 1.0;
        if (hasPerk(playerUUID, GangPerk.PRODUCTION_XP_BOOST)) multiplier += 0.15;
        if (hasPerk(playerUUID, GangPerk.PRODUCTION_MASTERY)) multiplier += 0.25;
        return multiplier;
    }

    /** Multiplier for sale revenue: Monopoly +15% when selling inside own territory. */
    public static double saleMultiplier(UUID playerUUID) {
        return hasPerkAtPlayer(playerUUID, GangPerk.ECONOMY_MONOPOLY) ? 1.15 : 1.0;
    }

    /** Multiplier for the escape timer: Escape Routes -25%. */
    public static double escapeTimeMultiplier(UUID playerUUID) {
        return hasPerk(playerUUID, GangPerk.CRIME_ESCAPE) ? 0.75 : 1.0;
    }

    /** Multiplier for bribery costs: Bribery -30%. */
    public static double briberyCostMultiplier(UUID playerUUID) {
        return hasPerk(playerUUID, GangPerk.CRIME_BRIBERY) ? 0.70 : 1.0;
    }

    /** Multiplier for the wanted-level decay: Protection +20% inside own territory. */
    public static double decayMultiplier(UUID playerUUID) {
        return hasPerkAtPlayer(playerUUID, GangPerk.CRIME_PROTECTION) ? 1.2 : 1.0;
    }

    /** Multiplier for income tax: Money Laundering -20%. */
    public static double taxMultiplier(UUID playerUUID) {
        return hasPerk(playerUUID, GangPerk.ECONOMY_LAUNDERING) ? 0.80 : 1.0;
    }

    /** Maximum wanted level of the player: Untouchable caps it at 3 inside own territory. */
    public static int maxWantedLevel(UUID playerUUID, int defaultMax) {
        return hasPerkAtPlayer(playerUUID, GangPerk.CRIME_UNTOUCHABLE) ? Math.min(3, defaultMax) : defaultMax;
    }

    /**
     * Gang perk 'Fortress': when a player of another gang (or without a gang) enters a chunk owned by
     * a gang with this perk, the online bosses and underbosses of that gang are alerted.
     */
    public static void onEnterTerritory(ServerPlayer player, Territory territory) {
        GangManager manager = GangManager.getInstance();
        if (manager == null || territory == null || territory.getOwnerUUID() == null) return;
        Gang ownerGang = manager.getGang(territory.getOwnerUUID());
        if (ownerGang == null || !ownerGang.hasPerk(GangPerk.TERRITORY_FORTIFY)) return;
        Gang playerGang = manager.getPlayerGang(player.getUUID());
        if (playerGang != null && playerGang.getGangId().equals(ownerGang.getGangId())) return;

        MinecraftServer server = player.getServer();
        if (server == null) return;
        for (var entry : ownerGang.getMembers().entrySet()) {
            GangRank rank = ownerGang.getRank(entry.getKey());
            if (rank == null || !rank.canInvite()) continue; // boss / underboss
            ServerPlayer officer = server.getPlayerList().getPlayer(entry.getKey());
            if (officer != null) {
                officer.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                        "message.gang.fortify_alert", player.getGameProfile().getName(),
                        territory.getName() == null || territory.getName().isEmpty() ? ownerGang.getName() : territory.getName()));
            }
        }
    }

    /** Gang perk 'Quality Boost' (+10%) and 'Mastery' (+15%): chance to upgrade the quality of a harvest by one tier. */
    public static boolean rollQualityUpgrade(UUID playerUUID) {
        double chance = 0.0;
        if (hasPerk(playerUUID, GangPerk.PRODUCTION_QUALITY)) chance += 0.10;
        if (hasPerk(playerUUID, GangPerk.PRODUCTION_MASTERY)) chance += 0.15;
        return chance > 0.0 && java.util.concurrent.ThreadLocalRandom.current().nextDouble() < chance;
    }

    /**
     * Gang perk Efficiency: processing speed factor (1/0.85, i.e. 15% less processing time, applied as progress
     * boost of 1 / 0.85) for machines on plots owned by a member of a gang with this perk.
     */
    public static double productionSpeedAt(BlockPos machinePos) {
        de.rolandsw.schedulemc.region.PlotRegion plot = de.rolandsw.schedulemc.region.PlotManager.getPlotAt(machinePos);
        if (plot == null || !plot.hasOwner()) return 1.0;
        UUID owner = plot.getOwnerUUIDAsUUID();
        return owner != null && hasPerk(owner, GangPerk.PRODUCTION_EFFICIENCY) ? 1.0 / 0.85 : 1.0;
    }

    /**
     * Applies the Efficiency perk to elapsed machine ticks. Fractional gains are rolled
     * probabilistically so that the average speed-up is exact even for 1-tick steps.
     */
    public static long scaleTicks(BlockPos machinePos, long ticksPassed) {
        if (ticksPassed <= 0) return ticksPassed;
        double factor = productionSpeedAt(machinePos);
        if (factor <= 1.0) return ticksPassed;
        double scaled = ticksPassed * factor;
        long whole = (long) Math.floor(scaled);
        double frac = scaled - whole;
        return whole + (java.util.concurrent.ThreadLocalRandom.current().nextDouble() < frac ? 1L : 0L);
    }

    /** Progress step for machines that advance one unit per tick: 1, or 2 with the probability the perk grants. */
    public static int scaleStep(BlockPos machinePos) {
        return (int) scaleTicks(machinePos, 1L);
    }

    /** Extra elapsed ticks (0 or 1 per tick) for machines that measure progress from a stored start time. */
    public static long bonusTicks(BlockPos machinePos) {
        return scaleTicks(machinePos, 1L) - 1L;
    }

    /** Gang perk 'Shared Storage': members may use menu blocks (chests, warehouses, machines) on plots of fellow members. */
    public static boolean hasSharedStorageAccess(UUID playerUUID, UUID plotOwnerUUID) {
        GangManager manager = GangManager.getInstance();
        if (manager == null || playerUUID == null || plotOwnerUUID == null) return false;
        Gang gang = manager.getPlayerGang(playerUUID);
        if (gang == null || !gang.hasPerk(GangPerk.PRODUCTION_SHARED_STORAGE)) return false;
        Gang ownerGang = manager.getPlayerGang(plotOwnerUUID);
        return ownerGang != null && ownerGang.getGangId().equals(gang.getGangId());
    }

    /** Gang owning the territory chunk at the position, or null. */
    private static Gang territoryGangAt(BlockPos pos) {
        GangManager manager = GangManager.getInstance();
        TerritoryManager territories = TerritoryManager.getInstance();
        if (manager == null || territories == null || pos == null) return null;
        Territory territory = territories.getTerritoryAt(pos);
        return territory == null || territory.getOwnerUUID() == null ? null : manager.getGang(territory.getOwnerUUID());
    }

    /**
     * Gang perk 'Protection Money': 5% of the net revenue of a shop standing in a territory of a gang with this
     * perk goes to the gang bank. Returns the amount taken from the shop's revenue.
     */
    public static int shopProtectionCut(BlockPos shopPos, int netRevenue) {
        Gang gang = territoryGangAt(shopPos);
        if (gang == null || !gang.hasPerk(GangPerk.ECONOMY_TAX) || netRevenue <= 0) return 0;
        int cut = (int) Math.round(netRevenue * 0.05);
        if (cut > 0 && gang.deposit(cut)) {
            GangManager.getInstance().markDirty();
            return cut;
        }
        return 0;
    }

    /** Gang perk 'Trade Routes': -10% warehouse delivery cost for warehouses inside the gang's territory. */
    public static double deliveryCostMultiplierAt(BlockPos warehousePos) {
        Gang gang = territoryGangAt(warehousePos);
        return gang != null && gang.hasPerk(GangPerk.ECONOMY_TRADE) ? 0.90 : 1.0;
    }

    /** Awards gang XP for a sale by a gang member (legal 3 XP, illegal 6 XP per sale). */
    public static void onMemberSale(UUID playerUUID, boolean illegal) {
        GangManager manager = GangManager.getInstance();
        if (manager != null && manager.isInGang(playerUUID)) {
            manager.awardGangXP(playerUUID, illegal ? GangXPSource.MEMBER_SALE_ILLEGAL : GangXPSource.MEMBER_SALE_LEGAL, 1);
        }
    }

    /** Awards gang XP for a simple event of a member (level-up, bribe, raid survived, daily activity ...). */
    public static void award(UUID playerUUID, GangXPSource source) {
        GangManager manager = GangManager.getInstance();
        if (manager != null && manager.isInGang(playerUUID)) {
            manager.awardGangXP(playerUUID, source, 1);
        }
    }
}
