package de.rolandsw.schedulemc.towing;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.File;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages player memberships for the towing service
 */
public class MembershipManager {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<UUID, MembershipData> memberships = new ConcurrentHashMap<>();
    private static final Gson gson = GsonHelper.get();

    private static final MembershipPersistenceManager persistence =
        new MembershipPersistenceManager(() -> de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_towing_memberships.json"), gson);

    /** Server side: the player's own membership for the client sync. */
    public static String toSnapshotJson(UUID playerId) {
        MembershipData d = getMembership(playerId);
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        o.addProperty("tier", d.getTier().name());
        o.addProperty("active", d.isActive());
        // Relative to the server clock so the client clock does not matter
        long now = System.currentTimeMillis();
        o.addProperty("sinceStart", now - d.getSubscriptionStartDate());
        o.addProperty("untilNext", d.getNextPaymentDate() == 0 ? 0 : d.getNextPaymentDate() - now);
        o.addProperty("tows", d.getTowsThisPeriod());
        return o.toString();
    }

    /** Client side: stores the membership received from a dedicated server. */
    public static void applyClientSnapshot(UUID playerId, String json) {
        com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
        MembershipData d = new MembershipData(playerId, MembershipTier.valueOf(o.get("tier").getAsString()));
        long now = System.currentTimeMillis();
        long untilNext = o.get("untilNext").getAsLong();
        d.restore(o.get("active").getAsBoolean(), now - o.get("sinceStart").getAsLong(),
            untilNext == 0 ? 0 : now + untilNext, o.get("tows").getAsInt());
        memberships.put(playerId, d);
    }

    public static void load() {
        persistence.load();
    }

    public static void save() {
        persistence.save();
    }

    public static void saveIfNeeded() {
        persistence.saveIfNeeded();
    }

    private static void markDirty() {
        persistence.markDirty();
    }

    /**
     * Gets membership for player (or NONE if no membership)
     */
    public static MembershipData getMembership(UUID playerId) {
        return memberships.computeIfAbsent(playerId, uuid -> new MembershipData(uuid, MembershipTier.NONE));
    }

    /**
     * Changes membership tier for player (wrapper for setMembershipTier)
     */
    public static boolean changeMembership(UUID playerId, MembershipTier tier, @Nullable net.minecraft.server.MinecraftServer server) {
        ServerPlayer player = null;
        if (server != null) {
            player = server.getPlayerList().getPlayer(playerId);
        }
        return setMembershipTier(playerId, tier, player);
    }

    /**
     * Sets membership tier for player
     */
    public static boolean setMembershipTier(UUID playerId, MembershipTier tier, ServerPlayer player) {
        MembershipData data = getMembership(playerId);

        // If upgrading/changing to paid tier, charge immediately
        if (tier != MembershipTier.NONE) {
            double fee = tier.getMonthlyFee();
            if (EconomyManager.getBalance(playerId) < fee) {
                if (player != null) {
                    player.sendSystemMessage(Component.translatable("towing.membership.insufficient_funds",
                        de.rolandsw.schedulemc.util.MoneyText.number(fee, 2)));
                }
                return false;
            }

            EconomyManager.withdraw(playerId, fee);
            if (player != null) {
                player.sendSystemMessage(Component.translatable("towing.membership.activated",
                    Component.translatable(tier.getTranslationKey()),
                    de.rolandsw.schedulemc.util.MoneyText.number(fee, 2)));
            }
        } else {
            if (player != null) {
                player.sendSystemMessage(Component.translatable("towing.membership.cancelled"));
            }
        }

        data.setTier(tier);
        markDirty();
        LOGGER.info("Player {} membership changed to {}", playerId, tier);
        return true;
    }

    /**
     * Process membership payments for all players
     * Called daily by server tick
     */
    public static void processPayments(long currentTime, net.minecraft.server.MinecraftServer server) {
        for (MembershipData data : memberships.values()) {
            if (!data.isActive() || data.getTier() == MembershipTier.NONE) {
                continue;
            }

            if (currentTime >= data.getNextPaymentDate()) {
                processSinglePayment(data, server);
            }
        }
    }

    private static void processSinglePayment(MembershipData data, net.minecraft.server.MinecraftServer server) {
        UUID playerId = data.getPlayerId();
        MembershipTier tier = data.getTier();
        double fee = tier.getMonthlyFee();

        if (EconomyManager.getBalance(playerId) >= fee) {
            EconomyManager.withdraw(playerId, fee);
            data.renew();
            markDirty();
            LOGGER.info("Membership renewed for player {}: {} ({}€)", playerId, tier, fee);

            // Verteile Gebühren an alle Towing Yards
            distributeFeeToTowingYards(fee, server, "Membership Fee (" + tier.name() + ")");
        } else {
            data.cancel();
            markDirty();
            LOGGER.info("Membership cancelled for player {} (insufficient funds: {}€)", playerId, fee);
        }
    }

    /**
     * Verteilt Mitgliedschaftsgebühren gleichmäßig an alle Towing Yards
     * 19% MwSt werden automatisch durch ShopAccount.addRevenue() an Staatskasse abgeführt
     */
    private static void distributeFeeToTowingYards(double fee, net.minecraft.server.MinecraftServer server, String source) {
        java.util.List<String> towingYards = de.rolandsw.schedulemc.towing.TowingYardManager.getAllTowingYards();

        if (towingYards.isEmpty()) {
            // Keine Towing Yards vorhanden - Brutto-Betrag inkl. MwSt geht an Staatskasse
            de.rolandsw.schedulemc.economy.StateAccount.getInstance(server).deposit((int) fee, source);
            LOGGER.debug("No towing yards found - gross fee goes to state: {}€", fee);
            return;
        }

        // Verteile Brutto-Gebühr gleichmäßig auf alle Towing Yards
        // addRevenue() zieht automatisch 19% MwSt ab und führt diese an Staatskasse ab
        int feePerYard = (int) Math.round(fee / towingYards.size());
        net.minecraft.world.level.Level level = server.overworld();

        for (String yardPlotId : towingYards) {
            de.rolandsw.schedulemc.economy.ShopAccount shopAccount =
                de.rolandsw.schedulemc.economy.ShopAccountManager.getOrCreateAccount(yardPlotId);

            // addRevenue berechnet: Netto = feePerYard * (1 - 0.19) = feePerYard * 0.81
            // MwSt = feePerYard * 0.19 → wird an StateAccount abgeführt
            shopAccount.addRevenue(level, feePerYard, source);
            LOGGER.debug("Distributed {}€ (gross) to towing yard {} from {} (19% sales tax will be deducted)",
                feePerYard, yardPlotId, source);
        }
    }

    /**
     * Sends warning to player if payment is due soon
     */
    public static void sendPaymentWarnings(ServerPlayer player) {
        MembershipData data = getMembership(player.getUUID());
        if (!data.isActive() || data.getTier() == MembershipTier.NONE) {
            return;
        }

        int daysLeft = data.getDaysUntilPayment();
        double fee = data.getTier().getMonthlyFee();

        if (daysLeft == 3) {
            player.sendSystemMessage(Component.translatable("towing.membership.warning.3days",
                Component.translatable(data.getTier().getTranslationKey()),
                de.rolandsw.schedulemc.util.MoneyText.number(fee, 2)));
        } else if (daysLeft == 1) {
            player.sendSystemMessage(Component.translatable("towing.membership.warning.1day",
                Component.translatable(data.getTier().getTranslationKey()),
                de.rolandsw.schedulemc.util.MoneyText.number(fee, 2)));
        }
    }

    /**
     * Calculates towing cost after membership discount
     */
    public static double calculateTowingCost(UUID playerId, double baseCost) {
        MembershipData data = getMembership(playerId);
        return data.getTier().calculatePlayerCost(baseCost);
    }

    /**
     * Records a tow for statistics
     */
    public static void recordTow(UUID playerId) {
        MembershipData data = getMembership(playerId);
        data.incrementTows();
        markDirty();
    }

    @Nullable
    public static String getLastError() {
        return persistence.getLastError();
    }

    public static boolean isHealthy() {
        return persistence.isHealthy();
    }

    /**
     * Data class for JSON serialization
     */
    private static class MembershipSaveData {
        int tierOrdinal;
        long subscriptionStartDate;
        long nextPaymentDate;
        boolean active;
        int towsThisPeriod;
    }

    /**
     * Persistence manager
     */
    private static class MembershipPersistenceManager extends AbstractPersistenceManager<Map<String, MembershipSaveData>> {

        public MembershipPersistenceManager(java.util.function.Supplier<File> dataFile, Gson gson) {
            super(dataFile, gson);
        }

        @Override
        protected Type getDataType() {
            return new TypeToken<Map<String, MembershipSaveData>>(){}.getType();
        }

        @Override
        protected void onDataLoaded(Map<String, MembershipSaveData> data) {
            int invalidCount = 0;
            int correctedCount = 0;

            // BUG FIX: NULL CHECK vor clear(), damit bei null-Daten die vorhandenen
            // Mitgliedschaften im Speicher erhalten bleiben statt gelöscht zu werden.
            if (data == null) {
                LOGGER.warn("Null data loaded for memberships");
                invalidCount++;  // NOPMD
                return;
            }

            memberships.clear();

            // Check collection size
            if (data.size() > 10000) {
                LOGGER.warn("Memberships map size ({}) exceeds limit, potential corruption",
                    data.size());
                correctedCount++;
            }

            data.forEach((uuidStr, saveData) -> {
                try {
                    // VALIDATE UUID STRING
                    if (uuidStr == null || uuidStr.isEmpty()) {
                        LOGGER.warn("Null/empty UUID string in memberships, skipping");
                        return;
                    }

                    // NULL CHECK
                    if (saveData == null) {
                        LOGGER.warn("Null membership data for UUID {}, skipping", uuidStr);
                        return;
                    }

                    UUID playerId;
                    try {
                        playerId = UUID.fromString(uuidStr);
                    } catch (IllegalArgumentException e) {
                        LOGGER.error("Invalid player UUID in memberships: {}", uuidStr, e);
                        return;
                    }

                    // VALIDATE TIER ORDINAL
                    if (saveData.tierOrdinal < 0 || saveData.tierOrdinal >= MembershipTier.values().length) {
                        LOGGER.warn("Player {} has invalid tier ordinal {}, resetting to 0",
                            playerId, saveData.tierOrdinal);
                        saveData.tierOrdinal = 0;
                    }

                    MembershipTier tier = MembershipTier.fromOrdinal(saveData.tierOrdinal);

                    // VALIDATE TOWS THIS PERIOD (>= 0)
                    if (saveData.towsThisPeriod < 0) {
                        LOGGER.warn("Player {} has negative tows this period {}, resetting to 0",
                            playerId, saveData.towsThisPeriod);
                        saveData.towsThisPeriod = 0;
                    }

                    // VALIDATE DATES (>= 0)
                    if (saveData.subscriptionStartDate < 0) {
                        LOGGER.warn("Player {} has negative subscription start date {}, resetting to 0",
                            playerId, saveData.subscriptionStartDate);
                        saveData.subscriptionStartDate = 0;
                    }
                    if (saveData.nextPaymentDate < 0) {
                        LOGGER.warn("Player {} has negative next payment date {}, resetting to 0",
                            playerId, saveData.nextPaymentDate);
                        saveData.nextPaymentDate = 0;
                    }

                    MembershipData membershipData = new MembershipData(playerId, tier);
                    membershipData.setActive(saveData.active);
                    membershipData.setNextPaymentDate(saveData.nextPaymentDate);

                    // Restore tow count directly (O(1) instead of an O(n) increment loop)
                    membershipData.setTowsThisPeriod(saveData.towsThisPeriod);

                    memberships.put(playerId, membershipData);
                } catch (IllegalArgumentException e) {
                    LOGGER.error("Invalid player UUID in memberships: {}", uuidStr, e);
                }
            });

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
        protected Map<String, MembershipSaveData> getCurrentData() {
            Map<String, MembershipSaveData> saveMap = new HashMap<>();  // NOPMD

            memberships.forEach((playerId, data) -> {
                // Only save if player has an active membership or had one
                if (data.getTier() != MembershipTier.NONE || data.getTowsThisPeriod() > 0) {
                    MembershipSaveData saveData = new MembershipSaveData();
                    saveData.tierOrdinal = data.getTier().ordinal();
                    saveData.subscriptionStartDate = data.getSubscriptionStartDate();
                    saveData.nextPaymentDate = data.getNextPaymentDate();
                    saveData.active = data.isActive();
                    saveData.towsThisPeriod = data.getTowsThisPeriod();

                    saveMap.put(playerId.toString(), saveData);
                }
            });

            return saveMap;
        }

        @Override
        protected String getComponentName() {
            return "Towing Membership System";
        }

        @Override
        protected String getHealthDetails() {
            long activeCount = memberships.values().stream()
                .filter(MembershipData::isActive)
                .count();
            return String.format("%d total, %d active", memberships.size(), activeCount);
        }

        @Override
        protected void onCriticalLoadFailure() {
            memberships.clear();
        }
    }

    /** Clears all in-memory data so that the next world does not inherit data of the previous one. */
    public static void resetForNewWorld() {
        memberships.clear();
        persistence.resetPersistenceState();
    }
}
