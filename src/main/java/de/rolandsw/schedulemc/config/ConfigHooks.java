package de.rolandsw.schedulemc.config;

import de.rolandsw.schedulemc.achievement.AchievementManager;
import de.rolandsw.schedulemc.npc.pathfinding.NPCPathNavigation;
import de.rolandsw.schedulemc.util.ConfigCache;

/**
 * Re-applies everything that is derived from the (per-world) server config.
 * Called after the config was loaded, reloaded or changed by an operator.
 */
public final class ConfigHooks {

    private ConfigHooks() {
    }

    /** Applies all derived values; safe to call whenever the server config is available. */
    public static void apply() {
        ConfigCache.invalidate();
        NPCPathNavigation.reloadConfig();
        DeliveryPriceConfig.setDefaultPrice(ModConfigHandler.COMMON.WAREHOUSE_DEFAULT_DELIVERY_PRICE.get());
        AchievementManager achievements = AchievementManager.getInstance();
        if (achievements != null) {
            achievements.reloadRequirements();
        }
    }
}
