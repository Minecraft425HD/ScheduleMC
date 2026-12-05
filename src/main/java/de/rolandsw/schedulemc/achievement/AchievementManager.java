package de.rolandsw.schedulemc.achievement;

import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.TransactionType;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import javax.annotation.Nullable;
import java.io.File;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Verwaltet Achievement-System
 * Extends AbstractPersistenceManager für robuste Persistenz
 */
public class AchievementManager extends AbstractPersistenceManager<Map<UUID, PlayerAchievements>> {
    // SICHERHEIT: volatile für Double-Checked Locking Pattern
    private static volatile AchievementManager instance;

    private final Map<String, Achievement> achievements = new LinkedHashMap<>();
    private final Map<UUID, PlayerAchievements> playerData = new ConcurrentHashMap<>();

    private AchievementManager(MinecraftServer server) {
        super(
            de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_achievements.json"),
            GsonHelper.get() // Umgebungsabhängig: kompakt in Produktion
        );
        registerAchievements();
        load();
    }

    /**
     * SICHERHEIT: Double-Checked Locking für Thread-Safety
     */
    public static AchievementManager initialize(MinecraftServer server) {
        AchievementManager localRef = instance;
        if (localRef == null) {
            synchronized (AchievementManager.class) {
                localRef = instance;
                if (localRef == null) {
                    instance = localRef = new AchievementManager(server);
                }
            }
        }
        return localRef;
    }

    @Nullable
    public static AchievementManager getInstance() {
        return instance;
    }

    // ═══════════════════════════════════════════════════════════
    // ACHIEVEMENT REGISTRATION
    // ═══════════════════════════════════════════════════════════

    /**
     * Registriert alle Achievements
     */
    private void registerAchievements() {
        // ========== ECONOMY ACHIEVEMENTS ==========
        register(new Achievement(
            "FIRST_EURO",
            Component.translatable("achievement.first_euro.name").getString(),
            Component.translatable("achievement.first_euro.desc", requirementText("FIRST_EURO")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.BRONZE,
            requirement("FIRST_EURO"),
            false
        ));

        register(new Achievement(
            "RICH",
            Component.translatable("achievement.rich.name").getString(),
            Component.translatable("achievement.rich.desc", requirementText("RICH")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.BRONZE,
            requirement("RICH"),
            false
        ));

        register(new Achievement(
            "WEALTHY",
            Component.translatable("achievement.wealthy.name").getString(),
            Component.translatable("achievement.wealthy.desc", requirementText("WEALTHY")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.SILVER,
            requirement("WEALTHY"),
            false
        ));

        register(new Achievement(
            "MILLIONAIRE",
            Component.translatable("achievement.millionaire.name").getString(),
            Component.translatable("achievement.millionaire.desc", requirementText("MILLIONAIRE")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.GOLD,
            requirement("MILLIONAIRE"),
            false
        ));

        register(new Achievement(
            "LOAN_MASTER",
            Component.translatable("achievement.loan_master.name").getString(),
            Component.translatable("achievement.loan_master.desc", requirementText("LOAN_MASTER")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.SILVER,
            requirement("LOAN_MASTER"),
            false
        ));

        register(new Achievement(
            "SAVINGS_KING",
            Component.translatable("achievement.savings_king.name").getString(),
            Component.translatable("achievement.savings_king.desc", requirementText("SAVINGS_KING")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.GOLD,
            requirement("SAVINGS_KING"),
            false
        ));

        register(new Achievement(
            "BIG_SPENDER",
            Component.translatable("achievement.big_spender.name").getString(),
            Component.translatable("achievement.big_spender.desc", requirementText("BIG_SPENDER")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.DIAMOND,
            requirement("BIG_SPENDER"),
            false
        ));

        // ========== STOCK TRADING ACHIEVEMENTS ==========
        register(new Achievement(
            "FIRST_TRADE",
            Component.translatable("achievement.first_trade.name").getString(),
            Component.translatable("achievement.first_trade.desc", requirementText("FIRST_TRADE")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.BRONZE,
            requirement("FIRST_TRADE"),
            false
        ));

        register(new Achievement(
            "FIRST_PROFIT",
            Component.translatable("achievement.first_profit.name").getString(),
            Component.translatable("achievement.first_profit.desc", requirementText("FIRST_PROFIT")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.BRONZE,
            requirement("FIRST_PROFIT"),
            false
        ));

        register(new Achievement(
            "FIRST_LOSS",
            Component.translatable("achievement.first_loss.name").getString(),
            Component.translatable("achievement.first_loss.desc", requirementText("FIRST_LOSS")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.BRONZE,
            requirement("FIRST_LOSS"),
            false
        ));

        register(new Achievement(
            "PROFIT_100",
            Component.translatable("achievement.profit_100.name").getString(),
            Component.translatable("achievement.profit_100.desc", requirementText("PROFIT_100")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.BRONZE,
            requirement("PROFIT_100"),
            false
        ));

        register(new Achievement(
            "PROFIT_1K",
            Component.translatable("achievement.profit_1k.name").getString(),
            Component.translatable("achievement.profit_1k.desc", requirementText("PROFIT_1K")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.SILVER,
            requirement("PROFIT_1K"),
            false
        ));

        register(new Achievement(
            "PROFIT_10K",
            Component.translatable("achievement.profit_10k.name").getString(),
            Component.translatable("achievement.profit_10k.desc", requirementText("PROFIT_10K")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.GOLD,
            requirement("PROFIT_10K"),
            false
        ));

        register(new Achievement(
            "PROFIT_MASTER",
            Component.translatable("achievement.profit_master.name").getString(),
            Component.translatable("achievement.profit_master.desc", requirementText("PROFIT_MASTER")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.DIAMOND,
            requirement("PROFIT_MASTER"),
            false
        ));

        register(new Achievement(
            "ACTIVE_TRADER",
            Component.translatable("achievement.active_trader.name").getString(),
            Component.translatable("achievement.active_trader.desc", requirementText("ACTIVE_TRADER")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.SILVER,
            requirement("ACTIVE_TRADER"),
            false
        ));

        register(new Achievement(
            "DAY_TRADER",
            Component.translatable("achievement.day_trader.name").getString(),
            Component.translatable("achievement.day_trader.desc", requirementText("DAY_TRADER")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.GOLD,
            requirement("DAY_TRADER"),
            false
        ));

        register(new Achievement(
            "WOLF_OF_MINECRAFT",
            Component.translatable("achievement.wolf_of_minecraft.name").getString(),
            Component.translatable("achievement.wolf_of_minecraft.desc", requirementText("WOLF_OF_MINECRAFT")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.PLATINUM,
            requirement("WOLF_OF_MINECRAFT"),
            false
        ));

        register(new Achievement(
            "TRADING_GENIUS",
            Component.translatable("achievement.trading_genius.name").getString(),
            Component.translatable("achievement.trading_genius.desc", requirementText("TRADING_GENIUS")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.DIAMOND,
            requirement("TRADING_GENIUS"),
            false
        ));

        register(new Achievement(
            "BIG_LOSER",
            Component.translatable("achievement.big_loser.name").getString(),
            Component.translatable("achievement.big_loser.desc", requirementText("BIG_LOSER")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.SILVER,
            requirement("BIG_LOSER"),
            true // Hidden achievement für Verluste
        ));

        register(new Achievement(
            "PATIENT_INVESTOR",
            Component.translatable("achievement.patient_investor.name").getString(),
            Component.translatable("achievement.patient_investor.desc", requirementText("PATIENT_INVESTOR")).getString(),
            AchievementCategory.ECONOMY,
            AchievementTier.GOLD,
            requirement("PATIENT_INVESTOR"),
            false
        ));

        // ========== CRIME ACHIEVEMENTS ==========
        register(new Achievement(
            "FIRST_CRIME",
            Component.translatable("achievement.first_crime.name").getString(),
            Component.translatable("achievement.first_crime.desc", requirementText("FIRST_CRIME")).getString(),
            AchievementCategory.CRIME,
            AchievementTier.BRONZE,
            requirement("FIRST_CRIME"),
            false
        ));

        register(new Achievement(
            "WANTED",
            Component.translatable("achievement.wanted.name").getString(),
            Component.translatable("achievement.wanted.desc", requirementText("WANTED")).getString(),
            AchievementCategory.CRIME,
            AchievementTier.SILVER,
            requirement("WANTED"),
            false
        ));

        register(new Achievement(
            "MOST_WANTED",
            Component.translatable("achievement.most_wanted.name").getString(),
            Component.translatable("achievement.most_wanted.desc", requirementText("MOST_WANTED")).getString(),
            AchievementCategory.CRIME,
            AchievementTier.GOLD,
            requirement("MOST_WANTED"),
            false
        ));

        register(new Achievement(
            "ESCAPE_ARTIST",
            Component.translatable("achievement.escape_artist.name").getString(),
            Component.translatable("achievement.escape_artist.desc", requirementText("ESCAPE_ARTIST")).getString(),
            AchievementCategory.CRIME,
            AchievementTier.SILVER,
            requirement("ESCAPE_ARTIST"),
            false
        ));

        register(new Achievement(
            "PRISON_VETERAN",
            Component.translatable("achievement.prison_veteran.name").getString(),
            Component.translatable("achievement.prison_veteran.desc", requirementText("PRISON_VETERAN")).getString(),
            AchievementCategory.CRIME,
            AchievementTier.GOLD,
            requirement("PRISON_VETERAN"),
            false
        ));

        register(new Achievement(
            "CLEAN_RECORD",
            Component.translatable("achievement.clean_record.name").getString(),
            Component.translatable("achievement.clean_record.desc", requirementText("CLEAN_RECORD")).getString(),
            AchievementCategory.CRIME,
            AchievementTier.DIAMOND,
            requirement("CLEAN_RECORD"),
            false
        ));

        // ========== PRODUCTION ACHIEVEMENTS ==========
        register(new Achievement(
            "HOBBYIST",
            Component.translatable("achievement.hobbyist.name").getString(),
            Component.translatable("achievement.hobbyist.desc", requirementText("HOBBYIST")).getString(),
            AchievementCategory.PRODUCTION,
            AchievementTier.BRONZE,
            requirement("HOBBYIST"),
            false
        ));

        register(new Achievement(
            "FARMER",
            Component.translatable("achievement.farmer.name").getString(),
            Component.translatable("achievement.farmer.desc", requirementText("FARMER")).getString(),
            AchievementCategory.PRODUCTION,
            AchievementTier.SILVER,
            requirement("FARMER"),
            false
        ));

        register(new Achievement(
            "PRODUCER",
            Component.translatable("achievement.producer.name").getString(),
            Component.translatable("achievement.producer.desc", requirementText("PRODUCER")).getString(),
            AchievementCategory.PRODUCTION,
            AchievementTier.GOLD,
            requirement("PRODUCER"),
            false
        ));

        register(new Achievement(
            "DRUG_LORD",
            Component.translatable("achievement.drug_lord.name").getString(),
            Component.translatable("achievement.drug_lord.desc", requirementText("DRUG_LORD")).getString(),
            AchievementCategory.PRODUCTION,
            AchievementTier.DIAMOND,
            requirement("DRUG_LORD"),
            false
        ));

        register(new Achievement(
            "EMPIRE_BUILDER",
            Component.translatable("achievement.empire_builder.name").getString(),
            Component.translatable("achievement.empire_builder.desc", requirementText("EMPIRE_BUILDER")).getString(),
            AchievementCategory.PRODUCTION,
            AchievementTier.PLATINUM,
            requirement("EMPIRE_BUILDER"),
            false
        ));

        // ========== SOCIAL ACHIEVEMENTS ==========
        register(new Achievement(
            "FIRST_PLOT",
            Component.translatable("achievement.first_plot.name").getString(),
            Component.translatable("achievement.first_plot.desc", requirementText("FIRST_PLOT")).getString(),
            AchievementCategory.SOCIAL,
            AchievementTier.BRONZE,
            requirement("FIRST_PLOT"),
            false
        ));

        register(new Achievement(
            "PROPERTY_MOGUL",
            Component.translatable("achievement.property_mogul.name").getString(),
            Component.translatable("achievement.property_mogul.desc", requirementText("PROPERTY_MOGUL")).getString(),
            AchievementCategory.SOCIAL,
            AchievementTier.GOLD,
            requirement("PROPERTY_MOGUL"),
            false
        ));

        register(new Achievement(
            "LANDLORD",
            Component.translatable("achievement.landlord.name").getString(),
            Component.translatable("achievement.landlord.desc", requirementText("LANDLORD")).getString(),
            AchievementCategory.SOCIAL,
            AchievementTier.DIAMOND,
            requirement("LANDLORD"),
            false
        ));

        register(new Achievement(
            "POPULAR",
            Component.translatable("achievement.popular.name").getString(),
            Component.translatable("achievement.popular.desc", requirementText("POPULAR")).getString(),
            AchievementCategory.SOCIAL,
            AchievementTier.GOLD,
            requirement("POPULAR"),
            false
        ));

        LOGGER.info("Registered {} achievements", achievements.size());
    }

    private void register(Achievement achievement) {
        achievements.put(achievement.getId(), achievement);
    }

    /**
     * Configured unlock requirement of an achievement (common config section {@code achievements}).
     * Falls back to the default if the config is not loaded yet.
     */
    private static double requirement(String id) {
        try {
            var value = de.rolandsw.schedulemc.config.ModConfigHandler.COMMON.ACHIEVEMENT_REQUIREMENTS.get(id);
            if (value != null) {
                return value.get();
            }
        } catch (IllegalStateException | NullPointerException e) {
            LOGGER.debug("Achievement config not available for {}, using default", id);
        }
        return AchievementDefaults.getDefault(id);
    }

    /** Requirement formatted for descriptions (whole numbers without decimals). */
    private static String requirementText(String id) {
        double value = requirement(id);
        if (value == Math.floor(value)) {
            return String.format("%,d", (long) value);
        }
        return String.format("%,.2f", value);
    }

    /**
     * Re-reads all requirements from the config and rebuilds the achievement definitions.
     * Player progress and unlocked achievements are kept.
     */
    public synchronized void reloadRequirements() {
        registerAchievements();
        // A lowered requirement may already be met by existing progress: unlock those now
        for (Map.Entry<UUID, PlayerAchievements> entry : playerData.entrySet()) {
            for (Achievement achievement : new ArrayList<>(achievements.values())) {
                String id = achievement.getId();
                if (!entry.getValue().isUnlocked(id)
                        && entry.getValue().getProgress(id) >= achievement.getRequirement()) {
                    unlockAchievement(entry.getKey(), id);
                }
            }
        }
        LOGGER.info("Achievement requirements reloaded from config");
    }

    // ═══════════════════════════════════════════════════════════
    // ACHIEVEMENT MANAGEMENT
    // ═══════════════════════════════════════════════════════════

    /**
     * Gibt PlayerAchievements für Spieler zurück
     */
    public PlayerAchievements getPlayerAchievements(UUID playerUUID) {
        return playerData.computeIfAbsent(playerUUID, PlayerAchievements::new);
    }

    /**
     * Addiert Fortschritt zu Achievement
     */
    public void addProgress(UUID playerUUID, String achievementId, double amount) {
        Achievement achievement = achievements.get(achievementId);
        if (achievement == null) {
            LOGGER.warn("Unknown achievement: {}", achievementId);
            return;
        }

        PlayerAchievements playerAch = getPlayerAchievements(playerUUID);

        // Bereits freigeschaltet?
        if (playerAch.isUnlocked(achievementId)) {
            return;
        }

        // Fortschritt hinzufügen
        playerAch.addProgress(achievementId, amount);
        double currentProgress = playerAch.getProgress(achievementId);

        // Achievement freischalten?
        if (currentProgress >= achievement.getRequirement()) {
            unlockAchievement(playerUUID, achievementId);
        } else {
            // Kein sofortiger Disk-Write pro Call — scheduled save reicht
            markDirty();
        }
    }

    /**
     * Setzt Fortschritt für Achievement (absolut)
     */
    public void setProgress(UUID playerUUID, String achievementId, double value) {
        Achievement achievement = achievements.get(achievementId);
        if (achievement == null) {
            LOGGER.warn("Unknown achievement: {}", achievementId);
            return;
        }

        PlayerAchievements playerAch = getPlayerAchievements(playerUUID);

        // Bereits freigeschaltet?
        if (playerAch.isUnlocked(achievementId)) {
            return;
        }

        // Fortschritt setzen
        playerAch.setProgress(achievementId, value);

        // Achievement freischalten?
        if (value >= achievement.getRequirement()) {
            unlockAchievement(playerUUID, achievementId);
        } else {
            // Kein sofortiger Disk-Write pro Call — scheduled save reicht
            markDirty();
        }
    }

    /**
     * Schaltet Achievement frei
     */
    public boolean unlockAchievement(UUID playerUUID, String achievementId) {
        Achievement achievement = achievements.get(achievementId);
        if (achievement == null) {
            LOGGER.warn("Unknown achievement: {}", achievementId);
            return false;
        }

        PlayerAchievements playerAch = getPlayerAchievements(playerUUID);

        // Bereits freigeschaltet?
        if (playerAch.isUnlocked(achievementId)) {
            return false;
        }

        // Achievement freischalten
        double reward = achievement.getTier().getRewardMoney();
        if (playerAch.unlock(achievementId, reward)) {
            // Belohnung auszahlen
            EconomyManager.deposit(playerUUID, reward, TransactionType.OTHER,
                "Achievement: " + achievement.getName());

            LOGGER.info("Player {} unlocked achievement: {}", playerUUID, achievementId);
            save();
            return true;
        }

        return false;
    }

    /**
     * Gibt Achievement zurück
     */
    @Nullable
    public Achievement getAchievement(String achievementId) {
        return achievements.get(achievementId);
    }

    /**
     * Gibt alle Achievements zurück
     */
    public Collection<Achievement> getAllAchievements() {
        return new ArrayList<>(achievements.values());
    }

    /**
     * Gibt Achievements einer Kategorie zurück
     */
    public List<Achievement> getAchievementsByCategory(AchievementCategory category) {
        return achievements.values().stream()
            .filter(a -> a.getCategory() == category)
            .toList();
    }

    /**
     * Setzt alle Achievements eines Spielers zurück
     */
    public void resetPlayerAchievements(UUID playerUUID) {
        playerData.remove(playerUUID);
        markDirty();
        save();
        LOGGER.info("Reset achievements for player {}", playerUUID);
    }

    /**
     * Gibt alle Spieler-Daten zurück (für Leaderboard)
     */
    public Map<UUID, PlayerAchievements> getAllPlayerData() {
        return Collections.unmodifiableMap(playerData);
    }

    /**
     * Gibt Statistiken zurück
     */
    public String getStatistics(UUID playerUUID) {
        PlayerAchievements playerAch = getPlayerAchievements(playerUUID);
        int total = achievements.size();
        int unlocked = playerAch.getUnlockedCount();
        double percentage = total > 0 ? (double) unlocked / total * 100.0 : 0.0;

        return String.format("Achievements: %d/%d (%.1f%%) - %.2f€ verdient",
            unlocked, total, percentage, playerAch.getTotalPointsEarned());
    }

    // ═══════════════════════════════════════════════════════════
    // ABSTRACT PERSISTENCE MANAGER IMPLEMENTATION
    // ═══════════════════════════════════════════════════════════

    @Override
    protected Type getDataType() {
        return new TypeToken<Map<UUID, PlayerAchievements>>(){}.getType();
    }

    @Override
    protected void onDataLoaded(Map<UUID, PlayerAchievements> data) {
        playerData.clear();

        int invalidCount = 0;
        int correctedCount = 0;

        // NULL CHECK
        if (data == null) {
            LOGGER.warn("Null data loaded for achievements");
            invalidCount++;  // NOPMD
            return;
        }

        // Check collection size
        if (data.size() > 10000) {
            LOGGER.warn("Achievement data map size ({}) exceeds limit, potential corruption",
                data.size());
            // Nur warnen, nicht als "corrected" markieren (nichts wurde geändert)
        }

        for (Map.Entry<UUID, PlayerAchievements> entry : data.entrySet()) {
            try {
                UUID playerUUID = entry.getKey();
                PlayerAchievements achievements = entry.getValue();

                // NULL CHECK
                if (playerUUID == null) {
                    LOGGER.warn("Null player UUID in achievements, skipping");
                    invalidCount++;
                    continue;
                }
                if (achievements == null) {
                    LOGGER.warn("Null player achievements for player {}, skipping", playerUUID);
                    invalidCount++;
                    continue;
                }

                playerData.put(playerUUID, achievements);
            } catch (Exception e) {
                LOGGER.error("Error loading achievements for player {}", entry.getKey(), e);
                invalidCount++;
            }
        }

        // SUMMARY
        if (invalidCount > 0 || correctedCount > 0) {
            LOGGER.warn("Data validation: {} invalid entries, {} corrected entries",
                invalidCount, correctedCount);
            if (correctedCount > 0) {
                markDirty(); // Re-save corrected data
            }
        }
    }

    @Override
    protected Map<UUID, PlayerAchievements> getCurrentData() {
        return new HashMap<>(playerData);
    }

    @Override
    protected String getComponentName() {
        return "AchievementManager";
    }

    @Override
    protected String getHealthDetails() {
        return playerData.size() + " Spieler, " + achievements.size() + " Achievements";
    }

    @Override
    protected void onCriticalLoadFailure() {
        playerData.clear();
    }

    /** Drops the singleton so that the next world starts with fresh state and its own data files. */
    public static synchronized void resetInstance() {
        instance = null;
    }
}
