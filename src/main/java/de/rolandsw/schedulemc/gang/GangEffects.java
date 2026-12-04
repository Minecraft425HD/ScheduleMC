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
