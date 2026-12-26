package de.rolandsw.schedulemc.economy;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.util.GsonHelper;
import de.rolandsw.schedulemc.util.IncrementalSaveManager;
import de.rolandsw.schedulemc.util.PersistenceHelper;
import de.rolandsw.schedulemc.util.ModConstants;
import de.rolandsw.schedulemc.util.RateLimiter;
import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.*;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Zentrales Economy-System für ScheduleMC
 * Verwaltet Spieler-Guthaben mit Thread-Safety und Batch-Saving
 */
public class EconomyManager implements IncrementalSaveManager.ISaveable {

    private static final Logger LOGGER = LogUtils.getLogger();
    // SICHERHEIT: volatile für Double-Checked Locking Pattern
    private static volatile EconomyManager instance;
    private static final Map<UUID, Double> balances = new ConcurrentHashMap<>();

    // SICHERHEIT: Maximales Guthaben um Overflow zu verhindern
    private static final double MAX_BALANCE = ModConstants.MAX_ECONOMY_BALANCE;
    // SICHERHEIT: volatile für Memory Visibility zwischen Threads (IncrementalSaveManager)
    private static volatile File fileOverride = null; // tests only
    private static File file() {
        File override = fileOverride;
        return override != null ? override : de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_economy.json");
    }
    private static final Gson gson = GsonHelper.get();
    private static volatile boolean needsSave = false;
    private static volatile boolean isHealthy = true;
    private static volatile String lastError = null;

    // SICHERHEIT: Rate Limiting für DoS-Protection
    private static final RateLimiter transferLimiter = new RateLimiter("money_transfer", 10, 1000L);
    private static final RateLimiter withdrawLimiter = new RateLimiter("money_withdraw", 20, 1000L);
    private static final RateLimiter depositLimiter = new RateLimiter("money_deposit", 20, 1000L);

    /**
     * Set the file location for economy data. Package-private for testing.
     * @param newFile the new file location
     */
    static void setFile(File newFile) {
        fileOverride = newFile;
    }

    /**
     * Get the current file location. Package-private for testing.
     * @return the current file location
     */
    static File getFile() {
        return fileOverride;
    }

    @Nullable
    private MinecraftServer server;

    private EconomyManager() {}

    /**
     * Initialisiert den EconomyManager mit dem Server
     */
    public static void initialize(MinecraftServer server) {
        synchronized (EconomyManager.class) {
            if (instance == null) {
                instance = new EconomyManager();
            }
            instance.server = server;
        }

        // RateLimiter Auto-Cleanup aktivieren (verhindert Memory Leak bei Spieler-Fluktuation)
        transferLimiter.startAutoCleanup();
        withdrawLimiter.startAutoCleanup();
        depositLimiter.startAutoCleanup();
    }

    /**
     * Gibt die Singleton-Instanz zurück
     * SICHERHEIT: Double-Checked Locking für Thread-Safety
     */
    public static EconomyManager getInstance() {
        EconomyManager localRef = instance;
        if (localRef == null) {
            synchronized (EconomyManager.class) {
                localRef = instance;
                if (localRef == null) {
                    instance = localRef = new EconomyManager();
                }
            }
        }
        return localRef;
    }

    // Typ für Gson-Deserialisierung
    private static final Type BALANCE_MAP_TYPE = new TypeToken<Map<String, Double>>(){}.getType();

    /**
     * Lädt alle Konten aus der JSON-Datei mit Backup-Wiederherstellung
     * OPTIMIERT: Nutzt PersistenceHelper für reduzierte Code-Duplikation
     */
    public static void loadAccounts() {
        PersistenceHelper.LoadResult<Map<String, Double>> result =
            PersistenceHelper.load(file(), gson, BALANCE_MAP_TYPE, "EconomyManager");

        if (!result.isSuccess()) {
            // Kritischer Fehler - starte mit leeren Daten
            balances.clear();
            isHealthy = false;
            lastError = result.getError();
            LOGGER.error("CRITICAL: Economy system starting with empty data!");
            return;
        }

        if (!result.hasData()) {
            // Keine Datei gefunden - normaler Start
            isHealthy = true;
            lastError = null;
            return;
        }

        // Daten verarbeiten
        Map<String, Double> loaded = result.getData();
        processLoadedData(loaded);

        isHealthy = true;
        lastError = result.isRecoveredFromBackup() ? "Recovered from backup" : null;  // NOPMD
        LOGGER.info("Economy data loaded: {} accounts", balances.size());
    }

    /**
     * Verarbeitet geladene Daten mit Validierung
     */
    private static void processLoadedData(Map<String, Double> loaded) {
        LOGGER.info("=== LOADING ECONOMY DATA ===");
        LOGGER.info("Loading {} accounts from file", loaded.size());

        balances.clear();
        int invalidUUIDs = 0;
        int zeroBalanceAccounts = 0;

        for (Map.Entry<String, Double> entry : loaded.entrySet()) {
            try {
                UUID uuid = UUID.fromString(entry.getKey());
                Double balance = entry.getValue();

                if (balance == null) {
                    LOGGER.warn("Null balance for UUID {}, skipping", entry.getKey());
                    invalidUUIDs++;
                    continue;
                }

                if (Math.abs(balance) < 0.001) {
                    zeroBalanceAccounts++;
                }

                balances.put(uuid, balance);
            } catch (IllegalArgumentException e) {
                LOGGER.error("Invalid UUID in economy file: {}", entry.getKey());
                invalidUUIDs++;
            }
        }

        if (invalidUUIDs > 0) {
            LOGGER.warn("{} invalid entries skipped during loading", invalidUUIDs);
        }
        if (zeroBalanceAccounts > 0) {
            LOGGER.warn("⚠ {} accounts with 0€ balance found!", zeroBalanceAccounts);
        }
        LOGGER.info("=== ECONOMY DATA LOADED: {} accounts ===", balances.size());
    }

    /**
     * Speichert alle Konten in die JSON-Datei mit Backup
     * OPTIMIERT: Nutzt PersistenceHelper für reduzierte Code-Duplikation
     */
    public static void saveAccounts() {
        // OPTIMIERT: Direkte Serialisierung mit vorallokierter HashMap
        // statt balances.forEach() mit Lambda-Overhead bei 1000+ Spielern
        Map<String, Double> saveMap = new HashMap<>((int)(balances.size() / 0.75) + 1);  // NOPMD
        for (Map.Entry<UUID, Double> entry : balances.entrySet()) {
            saveMap.put(entry.getKey().toString(), entry.getValue());
        }

        PersistenceHelper.SaveResult result =
            PersistenceHelper.save(file(), gson, saveMap, "EconomyManager");

        if (result.isSuccess()) {
            needsSave = false;
            isHealthy = true;
            lastError = null;
            LOGGER.debug("Economy data saved: {} accounts", balances.size());
        } else {
            isHealthy = false;
            lastError = result.getError();
            needsSave = true; // Für nächsten Versuch markieren
        }
    }

    /**
     * Speichert nur wenn Änderungen vorliegen (für periodisches Speichern)
     */
    public static void saveIfNeeded() {
        if (needsSave) {
            saveAccounts();
        }
        // Speichere auch Transaction History
        if (instance != null && instance.server != null) {
            TransactionHistory history = TransactionHistory.initialize(instance.server);
            if (history != null) {
                history.save();
            }
        }
    }

    /**
     * Markiert, dass Änderungen vorliegen
     */
    public static void markDirty() {
        needsSave = true;
    }

    /**
     * Erstellt ein neues Konto mit Startguthaben aus der Config
     */
    public static void createAccount(UUID uuid) {
        double startBalance = getStartBalance();
        balances.put(uuid, startBalance);
        markDirty();
        LOGGER.info("New account created for {} with {} €", uuid, startBalance);
    }

    /**
     * Prüft ob ein Konto existiert
     */
    public static boolean hasAccount(UUID uuid) {
        return balances.containsKey(uuid);
    }

    /**
     * Gibt das Guthaben eines Spielers zurück
     */
    public static double getBalance(UUID uuid) {
        return balances.getOrDefault(uuid, 0.0);
    }

    /**
     * Reicht das Guthaben (ohne Dispo)? Vor Zahlungen pruefen, die bei anderen Spielern
     * oder auf Zinskonten landen.
     */
    public static boolean canCover(UUID uuid, double amount) {
        return Double.isFinite(amount) && amount >= 0 && getBalance(uuid) >= amount;
    }

    /**
     * Zahlt Geld auf ein Konto ein
     */
    public static void deposit(UUID uuid, double amount) {
        deposit(uuid, amount, TransactionType.OTHER, null);
    }

    /**
     * Zahlt Geld auf ein Konto ein mit Transaktions-Logging
     * SICHERHEIT: Atomare Operation für Thread-Sicherheit + Rate Limiting
     */
    public static void deposit(UUID uuid, double amount, TransactionType type, @Nullable String description) {
        if (!Double.isFinite(amount) || amount < 0) {
            LOGGER.warn("Attempt to deposit invalid amount: {}", amount);
            return;
        }

        // Rate Limiting (nur für Spieler-initiierte Deposits, nicht System)
        if (type == TransactionType.OTHER || type == TransactionType.TRANSFER) {
            if (!depositLimiter.allowOperation(uuid)) {
                LOGGER.warn("Rate limit exceeded for deposit by player {}", uuid);
                return;
            }
        }

        // SICHERHEIT: Atomare Operation mit merge() — vermeidet Array-Allokation für Lambda-Capture
        // SICHERHEIT: Overflow-Prüfung mit MAX_BALANCE
        double newBalance = balances.merge(uuid, amount, (oldVal, addVal) -> {
            double sum = oldVal + addVal;
            return sum > MAX_BALANCE ? MAX_BALANCE : sum;
        });

        markDirty();
        LOGGER.debug("Deposit: {} € for {} ({})", amount, uuid, type);

        // Transaction History
        logTransaction(uuid, type, null, uuid, amount, description, newBalance);
    }

    /**
     * Hebt Geld von einem Konto ab
     * @return true wenn erfolgreich, false wenn nicht genug Guthaben
     */
    public static boolean withdraw(UUID uuid, double amount) {
        return withdraw(uuid, amount, TransactionType.OTHER, null);
    }

    /**
     * Charges the account even past the overdraft limit: interest, taxes and admin corrections are owed, not bought.
     */
    public static void charge(UUID uuid, double amount, TransactionType type, @Nullable String description) {
        if (!Double.isFinite(amount) || amount < 0) {
            LOGGER.warn("Attempt to charge invalid amount: {}", amount);
            return;
        }
        double resultBalance = balances.merge(uuid, -amount, Double::sum);
        markDirty();
        logTransaction(uuid, type, uuid, null, -amount, description, resultBalance);
    }

    /**
     * Hebt Geld von einem Konto ab mit Transaktions-Logging
     * SICHERHEIT: Atomare Operation verhindert Race Conditions + Rate Limiting
     * @return true wenn erfolgreich, false wenn nicht genug Guthaben (oder Dispo-Limit erreicht)
     */
    public static boolean withdraw(UUID uuid, double amount, TransactionType type, @Nullable String description) {
        if (!Double.isFinite(amount) || amount < 0) {
            LOGGER.warn("Attempt to withdraw invalid amount: {}", amount);
            return false;
        }

        // Rate Limiting (nur für Spieler-initiierte Withdrawals)
        if (type == TransactionType.OTHER || type == TransactionType.TRANSFER) {
            if (!withdrawLimiter.allowOperation(uuid)) {
                LOGGER.warn("Rate limit exceeded for withdrawal by player {}", uuid);
                return false;
            }
        }

        // SICHERHEIT: Atomare read-modify-write Operation mit merge()
        // OPTIMIERT: Kein Array-Wrapper mehr für Lambda-Capture
        // Dispo bis zum Limit; OverdraftManager regelt die Folgen (Tag 7: Auto-Repay, Tag 28: Gefängnis)
        double limit = ModConfigHandler.COMMON.OVERDRAFT_LIMIT.get();
        boolean[] refused = {false};
        double resultBalance = balances.compute(uuid, (id, balance) -> {
            double current = balance == null ? 0.0 : balance;
            if (current - amount < -limit) {
                refused[0] = true;
                return current;
            }
            return current - amount;
        });
        if (refused[0]) {
            return false;
        }

        markDirty();
        LOGGER.debug("Withdrawal: {} € from {} ({}) - New balance: {}", amount, uuid, type, resultBalance);

        // Transaction History
        logTransaction(uuid, type, uuid, null, -amount, description, resultBalance);
        return true;
    }

    /**
     * Setzt das Guthaben eines Spielers (Admin-Funktion)
     */
    public static void setBalance(UUID uuid, double amount) {
        setBalance(uuid, amount, TransactionType.ADMIN_SET, null);
    }

    /**
     * Setzt das Guthaben eines Spielers mit Transaktions-Logging
     */
    public static void setBalance(UUID uuid, double amount, TransactionType type, @Nullable String description) {
        final double setAmount = Math.max(0, Math.min(MAX_BALANCE, amount));
        Double oldBalance = balances.put(uuid, setAmount);
        double difference = setAmount - (oldBalance != null ? oldBalance : 0.0);
        markDirty();
        LOGGER.info("Balance set: {} to {} € ({})", uuid, setAmount, type);

        // Transaction History
        logTransaction(uuid, type, null, uuid, difference, description, setAmount);
    }

    /**
     * Gibt das Startguthaben aus der Config zurück
     */
    public static double getStartBalance() {
        return ModConfigHandler.COMMON.START_BALANCE.get();
    }

    /**
     * Gibt alle Konten zurück (für Admin-Befehle)
     * Gibt eine unmodifiable View zurück - keine Kopie nötig
     */
    public static Map<UUID, Double> getAllAccounts() {
        return Collections.unmodifiableMap(balances);
    }

    /**
     * Löscht ein Konto (Admin-Funktion)
     */
    public static void deleteAccount(UUID uuid) {
        balances.remove(uuid);
        markDirty();
        LOGGER.info("Account deleted: {}", uuid);
    }

    /**
     * Loggt eine Transaktion in die History
     */
    /** Spielername fuer den Buchungstext; ohne Server oder Eintrag die gekuerzte Kennung. */
    private static String nameOf(UUID player) {
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null && server.getProfileCache() != null) {
            var profile = server.getProfileCache().get(player);
            if (profile.isPresent()) return profile.get().getName();
        }
        return player.toString().substring(0, 8);
    }

    private static void logTransaction(UUID playerUUID, TransactionType type,
                                      @Nullable UUID from, @Nullable UUID to,
                                      double amount, @Nullable String description,
                                      double balanceAfter) {
        if (instance != null && instance.server != null) {
            TransactionHistory history = TransactionHistory.initialize(instance.server);
            if (history != null) {
                Transaction transaction = new Transaction(type, from, to, amount, description, balanceAfter);
                history.addTransaction(playerUUID, transaction);
            }
        }
    }

    /**
     * Transfer zwischen zwei Spielern
     * SICHERHEIT: Rate Limiting gegen Spam
     * Hinweis: Debit und Credit sind separate ConcurrentHashMap-Operationen (nicht gesamtatomare Einheit).
     */
    public static boolean transfer(UUID from, UUID to, double amount, @Nullable String description) {
        if (!Double.isFinite(amount) || amount < 0) {
            LOGGER.warn("Attempt to transfer invalid amount: {}", amount);
            return false;
        }

        // Rate Limiting für Transfers
        if (!transferLimiter.allowOperation(from)) {
            LOGGER.warn("Rate limit exceeded for transfer by player {}", from);
            return false;
        }

        // Beide Balance-Änderungen als getrennte atomare ConcurrentHashMap-Operationen.
        // Hinweis: deposit() und withdraw() verwenden ebenfalls merge() ohne synchronized(balances),
        // daher sind die beiden Operationen nicht als eine atomare Einheit garantiert.
        double fromBalance = balances.merge(from, -amount, Double::sum);
        double toBalance = balances.merge(to, amount, Double::sum);

        markDirty();
        LOGGER.debug("Transfer: {} € from {} to {}", amount, from, to);

        // Transaction History für beide Seiten
        logTransaction(from, TransactionType.TRANSFER, from, to, -amount,
            description != null ? de.rolandsw.schedulemc.util.StoredText.of("transaction.transfer_to", nameOf(to)) : null, fromBalance);
        logTransaction(to, TransactionType.TRANSFER, from, to, amount,
            description != null ? de.rolandsw.schedulemc.util.StoredText.of("transaction.transfer_from", nameOf(from)) : null, toBalance);

        return true;
    }

    /**
     * Gibt den Health-Status des Economy-Systems zurück
     */
    public static boolean isHealthy() {
        return isHealthy;
    }

    /**
     * Gibt die letzte Fehlermeldung zurück (oder null wenn gesund)
     */
    @Nullable
    public static String getLastError() {
        return lastError;
    }

    /**
     * Gibt detaillierte Health-Informationen zurück
     * OPTIMIERT: Nutzt PersistenceHelper
     */
    public static String getHealthInfo() {
        return PersistenceHelper.getHealthInfo(file(), isHealthy, lastError,
            balances.size() + " Konten");
    }

    // ═══════════════════════════════════════════════════════════
    // INCREMENTAL SAVE MANAGER INTEGRATION
    // ═══════════════════════════════════════════════════════════

    @Override
    public boolean isDirty() {
        return needsSave;
    }

    @Override
    public void save() {
        saveAccounts();
    }

    @Override
    public String getName() {
        return "EconomyManager";
    }

    @Override
    public int getPriority() {
        return 0; // Höchste Priorität - Economy-Daten sind kritisch
    }

    /** Clears all in-memory data so that the next world does not inherit data of the previous one. */
    public static synchronized void resetForNewWorld() {
        balances.clear();
        needsSave = false;
        isHealthy = true;
        lastError = null;
        instance = null;
    }
}
