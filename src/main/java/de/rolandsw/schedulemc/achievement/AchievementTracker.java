package de.rolandsw.schedulemc.achievement;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.region.PlotManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.UUID;

/**
 * Trackt automatisch Achievement-Fortschritte
 * @Mod.EventBusSubscriber für automatische Event-Registrierung
 */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID)
public class AchievementTracker {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static AchievementManager achievementManager;
    private static long lastCheckTicks = 0;
    private static final long CHECK_INTERVAL = 1200; // Alle 60 Sekunden (20 ticks/sec * 60)

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        achievementManager = AchievementManager.initialize(server);
    }

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        LOGGER.info("AchievementTracker: Player {} joined, checking achievements (UUID: {})",
            player.getName().getString(), player.getUUID());

        synchronized (AchievementTracker.class) {
            if (achievementManager == null) {
                achievementManager = AchievementManager.initialize(player.getServer());
            }
        }

        checkPlayerAchievements(player);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || achievementManager == null) {
            return;
        }

        MinecraftServer server = event.getServer();
        long currentTicks = server.overworld().getGameTime();

        // Checke alle 60 Sekunden
        if (currentTicks - lastCheckTicks >= CHECK_INTERVAL) {
            lastCheckTicks = currentTicks;

            // Checke alle online Spieler
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                checkPlayerAchievements(player);
            }
        }
    }

    /**
     * Checkt alle Achievements für einen Spieler
     */
    private static void checkPlayerAchievements(ServerPlayer player) {
        UUID uuid = player.getUUID();

        // ========== ECONOMY ACHIEVEMENTS ==========
        double balance = EconomyManager.getBalance(uuid);
        LOGGER.debug("AchievementTracker: balance for {}: {} €", player.getName().getString(), balance);

        // Balance-basierte Achievements
        achievementManager.setProgress(uuid, "FIRST_EURO", balance);
        achievementManager.setProgress(uuid, "RICH", balance);
        achievementManager.setProgress(uuid, "WEALTHY", balance);
        achievementManager.setProgress(uuid, "MILLIONAIRE", balance);

        // ========== CRIME ACHIEVEMENTS ==========
        int wantedLevel = CrimeManager.getWantedLevel(uuid);

        if (wantedLevel > 0) {
            achievementManager.setProgress(uuid, "FIRST_CRIME", 1.0);
        }
        if (wantedLevel >= 3) {
            achievementManager.setProgress(uuid, "WANTED", 3.0);
        }
        if (wantedLevel >= 5) {
            achievementManager.setProgress(uuid, "MOST_WANTED", 5.0);
        }

        // ========== SOCIAL ACHIEVEMENTS ==========
        int plotCount = PlotManager.getPlotsByOwner(uuid).size();

        if (plotCount > 0) {
            achievementManager.setProgress(uuid, "FIRST_PLOT", 1.0);
        }
        achievementManager.setProgress(uuid, "PROPERTY_MOGUL", plotCount);
        achievementManager.setProgress(uuid, "POPULAR", countPositiveRatings(uuid));
        achievementManager.setProgress(uuid, "EMPIRE_BUILDER", countProductionSites(player));

        // ========== CRIME: days without crime ==========
        updateCleanDays(player, wantedLevel);
    }

    private static AchievementManager manager() {
        AchievementManager m = achievementManager;
        return m != null ? m : AchievementManager.getInstance();
    }

    /**
     * Counts the production facilities (machines) on the plots of a player.
     * Pots, lights, fans, water tanks and climate lamps are not counted; only machines of loaded chunks.
     */
    private static int countProductionSites(ServerPlayer player) {
        int count = 0;
        for (var plot : PlotManager.getPlotsByOwner(player.getUUID())) {
            var data = de.rolandsw.schedulemc.utility.PlotUtilityManager.getPlotData(plot.getPlotId());
            if (data.isEmpty()) continue;
            for (var pos : data.get().getConsumerPositions()) {
                String id = data.get().getConsumerBlockId(pos);
                var key = id == null ? null : net.minecraft.resources.ResourceLocation.tryParse(id);
                if (key == null) continue;
                var block = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(key);
                if (block == null) continue;
                var consumption = de.rolandsw.schedulemc.utility.UtilityRegistry.getConsumption(block);
                if (consumption.isEmpty()) continue;
                switch (consumption.get().category()) {
                    case CHEMICAL, FERMENTATION, DRYING, PACKAGING, OTHER -> count++;
                    default -> { }
                }
            }
        }
        return count;
    }

    /** Counts positive (4-5 star) ratings received on the plots of a player. */
    private static int countPositiveRatings(UUID playerUUID) {
        int count = 0;
        for (var plot : PlotManager.getPlotsByOwner(playerUUID)) {
            for (int stars : plot.getRatings().values()) {
                if (stars >= 4) count++;
            }
        }
        return count;
    }

    /** Updates the days without crime (CLEAN_RECORD) from the wanted level. */
    private static void updateCleanDays(ServerPlayer player, int wantedLevel) {
        AchievementManager m = manager();
        if (m == null) return;
        long day = player.level().getDayTime() / 24000L;
        PlayerAchievements pa = m.getPlayerAchievements(player.getUUID());
        if (wantedLevel > 0 || pa.getCleanSinceDay() == 0) {
            pa.setCleanSinceDay(day + 1);
        }
        m.setProgress(player.getUUID(), "CLEAN_RECORD", day + 1 - pa.getCleanSinceDay());
    }

    /**
     * Event-driven tracking hooks (called from the respective game systems).
     */

    /**
     * Loan fully repaid (basic loan or credit loan)
     */
    public static void trackLoanRepayment(UUID playerUUID) {
        AchievementManager m = manager();
        if (m != null) {
            m.addProgress(playerUUID, "LOAN_MASTER", 1.0);
        }
    }

    /**
     * Total balance on all savings accounts of the player changed
     */
    public static void trackSavingsBalance(UUID playerUUID, double totalSavings) {
        AchievementManager m = manager();
        if (m != null) {
            m.setProgress(playerUUID, "SAVINGS_KING", totalSavings);
        }
    }

    /**
     * Total money earned (stock-trading profit)
     */
    public static void trackMoneyEarned(UUID playerUUID, double amount) {
        AchievementManager m = manager();
        if (m != null && amount > 0) {
            m.addProgress(playerUUID, "BIG_SPENDER", amount);
        }
    }

    /**
     * Successful escape from the police
     */
    public static void trackPoliceEscape(UUID playerUUID) {
        AchievementManager m = manager();
        if (m != null) {
            m.addProgress(playerUUID, "ESCAPE_ARTIST", 1.0);
        }
    }

    /**
     * Time served in prison (in Minecraft days, may be fractional)
     */
    public static void trackPrisonTime(UUID playerUUID, double days) {
        AchievementManager m = manager();
        if (m != null && days > 0) {
            m.addProgress(playerUUID, "PRISON_VETERAN", days);
        }
    }

    /**
     * A plant was planted
     */
    public static void trackPlantPlanted(UUID playerUUID) {
        AchievementManager m = manager();
        if (m != null) {
            m.addProgress(playerUUID, "HOBBYIST", 1.0);
        }
    }

    /**
     * Items harvested from plants (pieces)
     */
    /**
     * A machine finished a batch: credits the owner of the plot the machine stands on
     * (machines have no acting player). Counts as production progress like a harvest does.
     */
    public static void trackMachineOutput(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, int batches) {
        if (level == null || level.isClientSide) return;
        de.rolandsw.schedulemc.region.PlotRegion plot = de.rolandsw.schedulemc.region.PlotManager.getPlotAt(pos);
        if (plot == null || !plot.hasOwner()) return;
        UUID owner = plot.getOwnerUUIDAsUUID();
        if (owner == null) return;
        addProductionProgress(owner, batches);
        de.rolandsw.schedulemc.gang.mission.GangMissionHooks.produced(owner, batches);
    }

    /** Plants harvested by a player (also feeds the gang missions HARVEST/PRODUCE/PRODUCE_QUALITY). */
    public static void trackProduction(UUID playerUUID, int items, de.rolandsw.schedulemc.production.core.ProductionQuality quality) {
        addProductionProgress(playerUUID, items);
        de.rolandsw.schedulemc.gang.mission.GangMissionHooks.harvested(playerUUID, items,
                quality == null ? 0 : quality.getLevel());
    }

    private static void addProductionProgress(UUID playerUUID, int items) {
        AchievementManager m = manager();
        if (m != null && items > 0) {
            m.addProgress(playerUUID, "FARMER", items);
            m.addProgress(playerUUID, "PRODUCER", items);
            m.addProgress(playerUUID, "DRUG_LORD", items);
        }
    }

    /**
     * Rent income received by a landlord
     */
    public static void trackRentIncome(UUID playerUUID, double amount) {
        AchievementManager m = manager();
        if (m != null && amount > 0) {
            m.addProgress(playerUUID, "LANDLORD", amount);
        }
    }
}
