package de.rolandsw.schedulemc.economy;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.util.GsonHelper;
import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Verwaltet die Transaktionshistorie aller Spieler
 * Thread-safe mit ConcurrentHashMap
 */
public class TransactionHistory {
    private static final Logger LOGGER = LogUtils.getLogger();
    // SICHERHEIT: volatile für Double-Checked Locking Pattern
    private static volatile TransactionHistory instance;

    private static final String FILE_NAME = "schedulemc_transactions.json";
    private static final int MAX_TRANSACTIONS_PER_PLAYER = 1000; // Verhindert unbegrenztes Wachstum

    private final Map<UUID, List<Transaction>> transactions = new ConcurrentHashMap<>();
    private final Gson gson = GsonHelper.get(); // Umgebungsabhängig: kompakt in Produktion
    private final Path savePath;

    private boolean needsSave = false;

    private TransactionHistory(MinecraftServer server) {
        this.savePath = de.rolandsw.schedulemc.util.WorldPaths.path(FILE_NAME);
        // PERFORMANCE: load() wird nicht im Konstruktor aufgerufen, sondern separat nach Konstruktion.
        // Dies vermeidet File-I/O während der Objekterstellung und ermöglicht paralleles Laden.
    }

    /**
     * SICHERHEIT: Double-Checked Locking für Thread-Safety
     * PERFORMANCE: load() wird nach Konstruktion aufgerufen statt im Konstruktor
     */
    public static TransactionHistory initialize(MinecraftServer server) {
        TransactionHistory localRef = instance;
        if (localRef == null) {
            synchronized (TransactionHistory.class) {
                localRef = instance;
                if (localRef == null) {
                    localRef = new TransactionHistory(server);
                    localRef.load();
                    instance = localRef;
                }
            }
        }
        return localRef;
    }

    @Nullable
    public static TransactionHistory getInstance() {
        return instance;
    }

    /**
     * Fügt eine neue Transaktion hinzu
     */
    public void addTransaction(UUID playerUUID, Transaction transaction) {
        // compute() ist atomar: Hinzufügen + Trimmen geschehen ohne Race Condition.
        // Wir erstellen eine neue Liste (defensive copy), damit parallele Leser
        // (getRecentTransactions / getAllTransactions) stets eine konsistente Snapshot-Ansicht haben.
        transactions.compute(playerUUID, (k, existing) -> {
            List<Transaction> updated = existing == null ? new ArrayList<>() : new ArrayList<>(existing);
            updated.add(transaction);
            if (updated.size() > MAX_TRANSACTIONS_PER_PLAYER) {
                updated.subList(0, updated.size() - MAX_TRANSACTIONS_PER_PLAYER).clear();
            }
            return updated;
        });

        needsSave = true;
    }

    /**
     * Holt die letzten N Transaktionen eines Spielers
     *
     * OPTIMIERT: Da Transaktionen chronologisch hinzugefügt werden,
     * nehmen wir einfach die letzten N Elemente (O(n) -> O(limit))
     * statt die gesamte Liste zu sortieren (O(n log n))
     */
    public List<Transaction> getRecentTransactions(UUID playerUUID, int limit) {
        List<Transaction> playerTransactions = transactions.get(playerUUID);
        if (playerTransactions == null || playerTransactions.isEmpty()) {
            return Collections.emptyList();
        }

        int size = playerTransactions.size();
        int startIndex = Math.max(0, size - limit);

        // Erstelle Ergebnisliste mit umgekehrter Reihenfolge (neueste zuerst)
        List<Transaction> result = new ArrayList<>(Math.min(limit, size));
        for (int i = size - 1; i >= startIndex; i--) {
            result.add(playerTransactions.get(i));
        }

        return result;
    }

    /**
     * Holt alle Transaktionen eines Spielers
     */
    public List<Transaction> getAllTransactions(UUID playerUUID) {
        List<Transaction> playerTransactions = transactions.get(playerUUID);
        if (playerTransactions == null) {
            return Collections.emptyList();
        }
        return new ArrayList<>(playerTransactions);
    }

    /**
     * Holt Transaktionen eines Typs
     * OPTIMIERT: Loop statt Stream (vermeidet Stream + Collectors.toList() Allokation)
     */
    public List<Transaction> getTransactionsByType(UUID playerUUID, TransactionType type) {
        List<Transaction> playerTransactions = transactions.get(playerUUID);
        if (playerTransactions == null) {
            return Collections.emptyList();
        }

        List<Transaction> result = new ArrayList<>();
        for (Transaction t : playerTransactions) {
            if (t.getType() == type) {
                result.add(t);
            }
        }
        return result;
    }

    /**
     * Holt Transaktionen in einem Zeitraum
     * OPTIMIERT: Loop statt Stream (vermeidet Stream + Collectors.toList() Allokation)
     */
    public List<Transaction> getTransactionsBetween(UUID playerUUID, long startTime, long endTime) {
        List<Transaction> playerTransactions = transactions.get(playerUUID);
        if (playerTransactions == null) {
            return Collections.emptyList();
        }

        List<Transaction> result = new ArrayList<>();
        for (Transaction t : playerTransactions) {
            long ts = t.getTimestamp();
            if (ts >= startTime && ts <= endTime) {
                result.add(t);
            }
        }
        return result;
    }

    /**
     * Berechnet Gesamteinnahmen eines Spielers
     * OPTIMIERT: Loop statt Stream (vermeidet Stream-Pipeline-Allokation)
     */
    public double getTotalIncome(UUID playerUUID) {
        List<Transaction> playerTransactions = transactions.get(playerUUID);
        if (playerTransactions == null) {
            return 0.0;
        }

        double sum = 0.0;
        for (Transaction t : playerTransactions) {
            double amount = t.getAmount();
            if (amount > 0) {
                sum += amount;
            }
        }
        return sum;
    }

    /**
     * Berechnet Gesamtausgaben eines Spielers
     * OPTIMIERT: Loop statt Stream (vermeidet Stream-Pipeline-Allokation)
     */
    public double getTotalExpenses(UUID playerUUID) {
        List<Transaction> playerTransactions = transactions.get(playerUUID);
        if (playerTransactions == null) {
            return 0.0;
        }

        double sum = 0.0;
        for (Transaction t : playerTransactions) {
            double amount = t.getAmount();
            if (amount < 0) {
                sum += -amount;
            }
        }
        return sum;
    }

    /**
     * Anzahl Transaktionen eines Spielers
     */
    public int getTransactionCount(UUID playerUUID) {
        List<Transaction> playerTransactions = transactions.get(playerUUID);
        return playerTransactions == null ? 0 : playerTransactions.size();
    }

    /**
     * Löscht alle Transaktionen eines Spielers
     */
    public void clearTransactions(UUID playerUUID) {
        transactions.remove(playerUUID);
        needsSave = true;
        LOGGER.info("Cleared transaction history for player {}", playerUUID);
    }

    // ═══════════════════════════════════════════════════════════
    // PERSISTENCE
    // ═══════════════════════════════════════════════════════════

    private void load() {
        if (!Files.exists(savePath)) {
            LOGGER.info("No transaction history file found, starting fresh");
            return;
        }

        try (Reader reader = Files.newBufferedReader(savePath)) {
            Type type = new TypeToken<Map<UUID, List<Transaction>>>(){}.getType();
            Map<UUID, List<Transaction>> loaded = gson.fromJson(reader, type);

            if (loaded != null) {
                transactions.putAll(loaded);
                LOGGER.info("Loaded {} transactions for {} players",
                    countTotalTransactions(), transactions.size());
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load transaction history", e);
        }
    }

    public void save() {
        if (!needsSave) {
            return;
        }

        try {
            // Erstelle config Verzeichnis falls nicht vorhanden
            Files.createDirectories(savePath.getParent());

            java.nio.file.Path temp = savePath.resolveSibling(savePath.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(temp)) {
                gson.toJson(transactions, writer);
            }
            // Erst ersetzen, wenn vollstaendig geschrieben (Absturz mitten im Speichern)
            Files.move(temp, savePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            needsSave = false;

            LOGGER.debug("Saved {} transactions for {} players",
                countTotalTransactions(), transactions.size());
        } catch (Exception e) {
            LOGGER.error("Failed to save transaction history", e);
        }
    }

    /**
     * Berechnet die Gesamtanzahl aller Transaktionen.
     * OPTIMIERT: Extrahierte Hilfsmethode (war vorher 3x dupliziert)
     */
    private int countTotalTransactions() {
        int total = 0;
        for (List<Transaction> list : transactions.values()) {
            total += list.size();
        }
        return total;
    }

    /**
     * Gibt Statistiken zurück
     */
    public String getStatistics() {
        return String.format("Transaction History: %d players, %d total transactions",
            transactions.size(), countTotalTransactions());
    }

    /** Drops the singleton so that the next world starts with fresh state and its own data files. */
    public static synchronized void resetInstance() {
        instance = null;
    }
}
