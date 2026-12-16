package de.rolandsw.schedulemc.gang.mission;

import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.gang.GangEffects;
import de.rolandsw.schedulemc.gang.GangManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * Bridges game events of a gang member to the gang mission system.
 *
 * All methods are server-side, null-safe and do nothing for players without a gang.
 * Tracking keys: SELL, SELL_VARIETY, EARN, TIPS, TRADE, TRADE_VOLUME, DELIVER,
 * HARVEST, PRODUCE, PRODUCE_QUALITY, COLLECT (UNLOCK_PERK is tracked directly by the manager).
 */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GangMissionHooks {

    /** Quality level from which harvested items count as "quality items" (2 = good). */
    public static final int QUALITY_ITEM_MIN_LEVEL = 2;

    private GangMissionHooks() {}

    private static UUID gangOf(UUID player) {
        if (player == null) return null;
        GangManager gm = GangManager.getInstance();
        return gm == null ? null : gm.getPlayerGangId(player);
    }

    private static void track(UUID player, String key, int amount) {
        if (amount <= 0) return;
        UUID gangId = gangOf(player);
        GangMissionManager mm = GangMissionManager.getInstance();
        if (gangId != null && mm != null) mm.trackProgress(gangId, key, amount);
    }

    /** A member sold {@code count} items of {@code productKey} (also awards the gang sale XP). */
    public static void sold(UUID player, String productKey, int count, boolean illegal) {
        UUID gangId = gangOf(player);
        GangMissionManager mm = GangMissionManager.getInstance();
        if (gangId == null || mm == null) return;
        mm.trackProgress(gangId, "SELL", count);
        if (productKey != null) mm.trackDistinct(gangId, "SELL_VARIETY", productKey);
        GangEffects.onMemberSale(player, illegal);
    }

    /** A member earned money (sale, loot). */
    public static void earned(UUID player, int amount) {
        UUID gangId = gangOf(player);
        GangMissionManager mm = GangMissionManager.getInstance();
        if (gangId != null && mm != null) mm.onMoneyEarned(gangId, amount);
    }

    /** A member earned a tip (price above the fair price). */
    public static void tip(UUID player, int amount) {
        track(player, "TIPS", amount);
    }

    /** A member completed a trade worth {@code volume}. */
    public static void traded(UUID player, int volume) {
        track(player, "TRADE", 1);
        track(player, "TRADE_VOLUME", volume);
    }

    /** A member delivered goods. */
    public static void delivered(UUID player, int count) {
        track(player, "DELIVER", count);
    }

    /** A member harvested plants (counts as harvest and production). */
    public static void harvested(UUID player, int items, int qualityLevel) {
        track(player, "HARVEST", items);
        track(player, "PRODUCE", items);
        if (qualityLevel >= QUALITY_ITEM_MIN_LEVEL) track(player, "PRODUCE_QUALITY", items);
    }

    /** A machine of a member finished {@code batches} batches. */
    public static void produced(UUID owner, int batches) {
        track(owner, "PRODUCE", batches);
    }

    /** A member collected natural resources (ores, logs). */
    public static void collected(UUID player, int count) {
        track(player, "COLLECT", count);
    }

    /** Breaking natural resource blocks (ores, logs) counts as collecting resources. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onResourceBlockBroken(BlockEvent.BreakEvent event) {
        if (event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player)) return;
        var state = event.getState();
        if (state.is(Tags.Blocks.ORES) || state.is(BlockTags.LOGS)) {
            collected(player.getUUID(), 1);
        }
    }
}
