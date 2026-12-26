package de.rolandsw.schedulemc.npc.crime;

import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.TransactionType;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Verwaltet Kopfgelder (Bounties) auf Spieler
 * Extends AbstractPersistenceManager
 */
public class BountyManager extends AbstractPersistenceManager<BountyManager.BountySaveData> {
    // SICHERHEIT: volatile für Double-Checked Locking Pattern
    private static volatile BountyManager instance;
    private static final Object INSTANCE_LOCK = new Object();

    private static final double AUTO_BOUNTY_PER_STAR = 2000.0; // 2000€ pro Wanted-Star
    private static final int MIN_WANTED_LEVEL_FOR_BOUNTY = 3;  // Ab 3 Stars

    private final Map<UUID, BountyData> activeBounties = new ConcurrentHashMap<>();
    private final Map<UUID, List<BountyData>> bountyHistory = new ConcurrentHashMap<>();
    private volatile MinecraftServer server;

    private BountyManager(MinecraftServer server) {
        super(
            de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_bounties.json"),
            new GsonBuilder().setPrettyPrinting().create()
        );
        this.server = server;
        load();
    }

    /**
     * SICHERHEIT: Thread-safe Singleton mit Double-Checked Locking
     */
    public static BountyManager initialize(MinecraftServer server) {
        BountyManager result = instance;
        if (result == null) {
            synchronized (INSTANCE_LOCK) {
                result = instance;
                if (result == null) {
                    instance = result = new BountyManager(server);
                }
            }
        }
        result.server = server;
        return result;
    }

    @Nullable
    public static BountyManager getInstance() {
        return instance;
    }

    // ═══════════════════════════════════════════════════════════
    // BOUNTY MANAGEMENT
    // ═══════════════════════════════════════════════════════════

    /**
     * Platziert automatisches Bounty bei hohem Wanted-Level
     */
    public void createAutoBounty(UUID criminal, int wantedLevel) {
        if (wantedLevel < MIN_WANTED_LEVEL_FOR_BOUNTY) {
            return; // Zu niedriger Wanted-Level
        }

        // Berechne Kopfgeld
        double bountyAmount = wantedLevel * AUTO_BOUNTY_PER_STAR;

        // Existiert bereits ein Bounty?
        BountyData existing = activeBounties.get(criminal);
        if (existing != null && existing.isActive()) {
            // Erhöhe bestehendes Bounty
            existing.increaseAmount(AUTO_BOUNTY_PER_STAR);
            LOGGER.debug("Increased bounty for {}: +{}", criminal, AUTO_BOUNTY_PER_STAR);
        } else {
            // Erstelle neues Bounty
            BountyData bounty = new BountyData(criminal, bountyAmount, null,
                "Wanted Level: " + wantedLevel + " ⭐");
            activeBounties.put(criminal, bounty);
            LOGGER.debug("Created auto-bounty for {}: {}", criminal, bountyAmount);

            // Benachrichtige Spieler
            ServerPlayer player = server.getPlayerList().getPlayer(criminal);
            if (player != null) {
                player.sendSystemMessage(Component.translatable("manager.bounty.placed", de.rolandsw.schedulemc.util.MoneyText.of(bountyAmount, 2)));
            }
        }

        markDirty(); // no money moves: written with the periodic save
    }

    /**
     * Platziert manuelles Bounty (von Spieler)
     */
    public boolean placeBounty(UUID placerUUID, UUID targetUUID, double amount, String reason) {
        // Validierung
        if (amount <= 0) {
            return false;
        }

        if (placerUUID.equals(targetUUID)) {
            return false; // Kann nicht auf sich selbst bounty platzieren
        }

        // Prüfe Kontostand
        if (!EconomyManager.canCover(placerUUID, amount)
                || !EconomyManager.withdraw(placerUUID, amount, TransactionType.OTHER,
                de.rolandsw.schedulemc.util.StoredText.of("transaction.bounty_placed"))) {
            return false; // Nicht genug Geld
        }

        // Existiert bereits ein Bounty?
        BountyData existing = activeBounties.get(targetUUID);
        if (existing != null && existing.isActive()) {
            // Erhöhe bestehendes Bounty
            existing.increaseByPlayer(amount);
        } else {
            // Erstelle neues Bounty
            BountyData bounty = new BountyData(targetUUID, amount, placerUUID, reason);
            activeBounties.put(targetUUID, bounty);
        }

        // Benachrichtige Target
        ServerPlayer target = server.getPlayerList().getPlayer(targetUUID);
        if (target != null) {
            target.sendSystemMessage(Component.translatable("manager.bounty.increased", de.rolandsw.schedulemc.util.MoneyText.of(amount, 2)));
        }

        LOGGER.info("Player {} placed bounty on {}: {}", placerUUID, targetUUID, amount);
        save();
        return true;
    }

    /**
     * Loest ein Kopfgeld als Spieler-Jaeger ein (Tod des Ziels durch den Jaeger).
     * Selbst-Einloesen ist ausgeschlossen. Ein automatisches Kopfgeld (ohne Aussetzer) wird aus der Staatskasse
     * bezahlt, damit kein Geld aus dem Nichts entsteht; ist die Kasse zu leer, wird nicht eingeloest.
     */
    public boolean claimBounty(UUID hunterUUID, UUID targetUUID) {
        BountyData bounty = activeBounties.get(targetUUID);

        if (bounty == null || !bounty.isActive()) {
            return false; // Kein aktives Bounty
        }
        if (hunterUUID.equals(targetUUID) || hunterUUID.equals(bounty.getPlacedBy())) {
            return false; // Weder selbst noch das eigene Kopfgeld
        }
        double policeShare = bounty.getAmount() - bounty.getPlayerAmount();
        if (policeShare > 0
                && !de.rolandsw.schedulemc.economy.StateAccount.withdraw((int) Math.round(policeShare), "Bounty reward")) {
            return false; // Staatskasse kann das automatische Kopfgeld nicht zahlen
        }

        // Bounty einlösen
        if (!bounty.claim(hunterUUID)) {
            return false;
        }

        // Belohnung auszahlen
        double reward = bounty.getAmount();
        EconomyManager.deposit(hunterUUID, reward, TransactionType.OTHER,
            de.rolandsw.schedulemc.util.StoredText.of("transaction.bounty_collected"));

        // Zu Historie hinzufügen
        bountyHistory.computeIfAbsent(targetUUID, k -> new ArrayList<>()).add(bounty);

        // Aus aktiven Bounties entfernen
        activeBounties.remove(targetUUID);

        // Benachrichtige Hunter
        ServerPlayer hunter = server.getPlayerList().getPlayer(hunterUUID);
        if (hunter != null) {
            hunter.sendSystemMessage(Component.translatable("manager.bounty.claimed", de.rolandsw.schedulemc.util.MoneyText.of(reward, 2)));
        }

        // Benachrichtige Target
        ServerPlayer target = server.getPlayerList().getPlayer(targetUUID);
        if (target != null) {
            target.sendSystemMessage(Component.translatable("manager.bounty.claimed.target"));
        }

        LOGGER.info("Bounty claimed: {} -> {}, amount: {}", targetUUID, hunterUUID, reward);
        save();
        return true;
    }

    /**
     * Schliesst ein Kopfgeld nach einer Festnahme durch die Polizei ab.
     * Ein von einem Spieler ausgesetztes Kopfgeld fliesst in die Staatskasse (der Aussetzer hat es bereits bezahlt);
     * ein automatisches Kopfgeld wird ohne Auszahlung beendet. Der Polizei-NPC bekommt nichts.
     *
     * @return true, wenn ein aktives Kopfgeld abgeschlossen wurde
     */
    /** Die Fahndung ist erledigt: der Anteil der Polizei verfaellt, Geld von Spielern bleibt ausgesetzt. */
    public void cancelAutoBounty(UUID targetUUID) {
        BountyData bounty = activeBounties.get(targetUUID);
        if (bounty == null || !bounty.isActive() || bounty.getAmount() <= bounty.getPlayerAmount()) {
            return;
        }
        if (bounty.getPlayerAmount() > 0) {
            bounty.dropPoliceShare();
        } else {
            activeBounties.remove(targetUUID);
        }
        markDirty();
    }

    public boolean settleByArrest(UUID targetUUID) {
        BountyData bounty = activeBounties.get(targetUUID);
        if (bounty == null || !bounty.isActive()) {
            return false;
        }
        if (!bounty.claim(targetUUID)) {
            return false;
        }
        if (bounty.getPlayerAmount() > 0) {
            de.rolandsw.schedulemc.economy.StateAccount.deposit((int) Math.round(bounty.getPlayerAmount()), "Bounty settled by arrest");
        }
        bountyHistory.computeIfAbsent(targetUUID, k -> new ArrayList<>()).add(bounty);
        activeBounties.remove(targetUUID);
        ServerPlayer target = server.getPlayerList().getPlayer(targetUUID);
        if (target != null) {
            target.sendSystemMessage(Component.translatable("manager.bounty.claimed.target"));
        }
        save();
        return true;
    }

    /**
     * Gibt aktives Bounty für Spieler zurück
     */
    @Nullable
    public BountyData getActiveBounty(UUID playerUUID) {
        BountyData bounty = activeBounties.get(playerUUID);
        if (bounty != null && bounty.isActive()) {
            return bounty;
        }
        return null;
    }

    /**
     * Gibt alle aktiven Bounties zurück
     */
    public List<BountyData> getAllActiveBounties() {
        return activeBounties.values().stream()
            .filter(BountyData::isActive)
            .sorted((a, b) -> Double.compare(b.getAmount(), a.getAmount())) // Höchste zuerst
            .collect(Collectors.toList());
    }

    /**
     * Gibt Top-Bounties zurück
     */
    public List<BountyData> getTopBounties(int limit) {
        return getAllActiveBounties().stream()
            .limit(limit)
            .collect(Collectors.toList());
    }

    /**
     * Gibt Bounty-Historie für Spieler zurück
     */
    public List<BountyData> getBountyHistory(UUID playerUUID) {
        return bountyHistory.getOrDefault(playerUUID, Collections.emptyList());
    }

    /**
     * Entfernt abgelaufene Bounties
     */
    public void cleanupExpiredBounties() {
        int removed = 0;
        Iterator<Map.Entry<UUID, BountyData>> it = activeBounties.entrySet().iterator();

        while (it.hasNext()) {
            Map.Entry<UUID, BountyData> entry = it.next();
            BountyData bounty = entry.getValue();

            if (bounty.isExpired()) {
                bountyHistory.computeIfAbsent(entry.getKey(), k -> new ArrayList<>()).add(bounty);
                it.remove();
                removed++;
            }
        }

        if (removed > 0) {
            LOGGER.info("Removed {} expired bounties", removed);
            markDirty();
        }
    }

    // ═══════════════════════════════════════════════════════════
    // ABSTRACT PERSISTENCE MANAGER IMPLEMENTATION
    // ═══════════════════════════════════════════════════════════

    @Override
    protected Type getDataType() {
        return new TypeToken<BountySaveData>(){}.getType();
    }

    @Override
    protected void onDataLoaded(BountySaveData saved) {
        activeBounties.clear();
        bountyHistory.clear();
        if (saved != null && saved.history != null) {
            saved.history.forEach((player, list) -> {
                if (player != null && list != null) {
                    bountyHistory.put(player, new ArrayList<>(list));
                }
            });
        }
        Map<UUID, BountyData> data = saved == null ? null : saved.active;

        int invalidCount = 0;
        int correctedCount = 0;

        // NULL CHECK
        if (data == null) {
            LOGGER.warn("Null data loaded for bounties");
            return;
        }

        // Check collection size
        if (data.size() > 10000) {
            LOGGER.warn("Bounties map size ({}) exceeds limit, potential corruption",
                data.size());
            correctedCount++;
        }

        for (Map.Entry<UUID, BountyData> entry : data.entrySet()) {
            try {
                UUID targetUUID = entry.getKey();
                BountyData bounty = entry.getValue();

                // NULL CHECK
                if (targetUUID == null) {
                    LOGGER.warn("Null target UUID in bounties, skipping");
                    invalidCount++;
                    continue;
                }
                if (bounty == null) {
                    LOGGER.warn("Null bounty for target {}, skipping", targetUUID);
                    invalidCount++;
                    continue;
                }

                activeBounties.put(targetUUID, bounty);
            } catch (Exception e) {
                LOGGER.error("Error loading bounty for target {}", entry.getKey(), e);
                invalidCount++;
            }
        }

        cleanupExpiredBounties();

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
    protected BountySaveData getCurrentData() {
        BountySaveData data = new BountySaveData();
        data.active = new HashMap<>(activeBounties);
        bountyHistory.forEach((player, list) -> data.history.put(player, new ArrayList<>(list)));
        return data;
    }

    /** Persisted state: open bounties and the per-player bounty history. */
    public static class BountySaveData {
        public Map<UUID, BountyData> active = new HashMap<>();
        public Map<UUID, List<BountyData>> history = new HashMap<>();
    }

    @Override
    protected String getComponentName() {
        return "BountyManager";
    }

    @Override
    protected String getHealthDetails() {
        int active = 0;
        double totalAmount = 0.0;
        for (BountyData bounty : activeBounties.values()) {
            if (bounty.isActive()) {
                active++;
                totalAmount += bounty.getAmount();
            }
        }
        return String.format(java.util.Locale.ROOT, "Active Bounties: %d, Total: %.2f", active, totalAmount);
    }

    @Override
    protected void onCriticalLoadFailure() {
        activeBounties.clear();
        bountyHistory.clear();
    }

    /** Drops the singleton so that the next world starts with fresh state and its own data files. */
    public static synchronized void resetInstance() {
        instance = null;
    }
}
