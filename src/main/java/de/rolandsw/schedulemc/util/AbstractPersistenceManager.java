package de.rolandsw.schedulemc.util;

import com.google.gson.Gson;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Abstrakte Basisklasse für alle Manager mit Datenpersistenz
 *
 * Features:
 * - Automatische Backup-Rotation
 * - Atomic file writes
 * - Backup-Wiederherstellung bei Korruption
 * - Health-Status-Tracking
 * - Graceful degradation
 * - IncrementalSaveManager Integration (ISaveable)
 *
 * Eliminiert ~165 Zeilen duplizierter Code pro Manager
 *
 * @param <T> Der Datentyp, der persistiert werden soll
 */
public abstract class AbstractPersistenceManager<T> implements IncrementalSaveManager.ISaveable {

    protected static final Logger LOGGER = LogUtils.getLogger();

    private final java.util.function.Supplier<File> fileSupplier;
    private final Gson gson;
    private volatile boolean needsSave = false;
    private volatile byte[] lastSavedDigest;
    private boolean isHealthy = true;
    private String lastError = null;

    /**
     * Konstruktor für Persistence-Manager
     *
     * @param dataFile Die Datei, in der die Daten gespeichert werden
     * @param gson Die Gson-Instanz für Serialisierung
     */
    protected AbstractPersistenceManager(File dataFile, Gson gson) {
        this(() -> dataFile, gson);
    }

    /**
     * Konstruktor mit dynamisch aufgeloester Datei (z. B. Datei im Weltordner, der sich pro Welt aendert).
     *
     * @param fileSupplier Liefert bei jedem Zugriff die aktuelle Datei
     * @param gson Die Gson-Instanz für Serialisierung
     */
    protected AbstractPersistenceManager(java.util.function.Supplier<File> fileSupplier, Gson gson) {
        this.fileSupplier = fileSupplier;
        this.gson = gson;
    }

    /** Resets save flags and health state (called when the world changes). */
    public void resetPersistenceState() {
        needsSave = false;
        lastSavedDigest = null;
        isHealthy = true;
        lastError = null;
    }

    private File dataFile() {
        return fileSupplier.get();
    }

    /**
     * Wird aufgerufen, wenn keine Datendatei existiert: leert die im Speicher gehaltenen Daten, damit eine
     * neue Welt keine Daten der vorherigen Welt erbt (Standard: wie bei kritischem Ladefehler leeren).
     */
    protected void clearDataForMissingFile() {
        onCriticalLoadFailure();
    }

    /**
     * Lädt die Daten mit Backup-Wiederherstellung
     */
    public void load() {
        if (!dataFile().exists()) {
            LOGGER.info("{}: no file found, starting with empty data", getComponentName());
            isHealthy = true;
            clearDataForMissingFile();
            onNoDataFileFound();
            return;
        }

        try {
            T data = loadFromFile(dataFile());
            onDataLoaded(data);
            isHealthy = true;  // NOPMD
            lastError = null;  // NOPMD – success-state; only overwritten in catch-path, not in success-path
            LOGGER.info("{}: data loaded successfully", getComponentName());
        } catch (Exception e) {
            LOGGER.error("{}: error loading data", getComponentName(), e);
            lastError = "Failed to load: " + e.getMessage();  // NOPMD

            // Backup-Wiederherstellung
            if (BackupManager.restoreFromBackup(dataFile())) {
                LOGGER.warn("{}: Datei korrupt, versuche Backup wiederherzustellen...", getComponentName());
                try {
                    T data = loadFromFile(dataFile());
                    onDataLoaded(data);
                    LOGGER.info("{}: Erfolgreich von Backup wiederhergestellt", getComponentName());
                    isHealthy = true;
                    lastError = "Recovered from backup";
                } catch (Exception backupError) {
                    LOGGER.error("{}: KRITISCH: Backup-Wiederherstellung fehlgeschlagen!", getComponentName(), backupError);
                    handleCriticalLoadFailure();
                }
            } else {
                LOGGER.error("{}: CRITICAL: No backup available!", getComponentName());
                handleCriticalLoadFailure();
            }
        }
    }

    /**
     * Lädt Daten aus einer Datei
     */
    private T loadFromFile(File file) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            T data = gson.fromJson(reader, getDataType());

            if (data == null) {
                throw new IOException("Geladene Daten sind null");
            }

            return data;
        }
    }

    /**
     * Behandelt kritische Ladefehler mit Graceful Degradation
     */
    private void handleCriticalLoadFailure() {
        LOGGER.error("{}: CRITICAL: system could not be loaded!", getComponentName());
        LOGGER.error("{}: Starte mit leeren Daten als Fallback", getComponentName());

        onCriticalLoadFailure();

        isHealthy = false;
        lastError = "Critical load failure - running with empty data";

        // Preserve corrupt file for forensics
        if (dataFile().exists()) {
            File corruptBackup = new File(dataFile().getParent(),
                dataFile().getName() + ".CORRUPT_" + System.currentTimeMillis());
            try {
                java.nio.file.Files.copy(dataFile().toPath(), corruptBackup.toPath());
                LOGGER.info("{}: Korrupte Datei gesichert nach: {}", getComponentName(), corruptBackup.getName());
            } catch (IOException e) {
                LOGGER.error("{}: could not back up corrupted file", getComponentName(), e);
            }
        }
    }

    /**
     * Speichert die Daten mit Backup und atomic writes
     */
    public void save() {
        try {
            // Clear the flag BEFORE serializing: a change made while writing re-sets it and is saved next time
            needsSave = false;

            String json = gson.toJson(getCurrentData());
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(bytes);

            // Forced/periodic saves of unchanged data: no rewrite and no new backup
            if (lastSavedDigest != null && java.util.Arrays.equals(lastSavedDigest, digest) && dataFile().exists()) {
                isHealthy = true;
                lastError = null;
                return;
            }

            dataFile().getParentFile().mkdirs();

            // Create backup before overwriting
            if (dataFile().exists() && dataFile().length() > 0) {
                BackupManager.createBackup(dataFile());
            }

            // Temporary file for atomic writing
            File tempFile = new File(dataFile().getParent(), dataFile().getName() + ".tmp");
            Files.write(tempFile.toPath(), bytes);

            // Atomic replace
            java.nio.file.Files.move(tempFile.toPath(), dataFile().toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE);

            lastSavedDigest = digest;
            isHealthy = true;  // NOPMD
            lastError = null;  // NOPMD – success-state; only overwritten in catch-path, not in success-path
            LOGGER.info("{}: data saved successfully", getComponentName());

        } catch (Exception e) {
            LOGGER.error("{}: CRITICAL: error while saving!", getComponentName(), e);
            isHealthy = false;
            lastError = "Save failed: " + e.getMessage();
            needsSave = true; // Keep dirty flag for retry
        }
    }

    /**
     * Speichert nur wenn Änderungen vorhanden sind
     */
    public void saveIfNeeded() {
        if (needsSave) {
            save();
        }
    }

    /**
     * Markiert die Daten als geändert
     */
    public void markDirty() {
        needsSave = true;
    }

    /**
     * Gibt den Health-Status zurück
     */
    public boolean isHealthy() {
        return isHealthy;
    }

    /**
     * Gibt die letzte Fehlermeldung zurück
     */
    @Nullable
    public String getLastError() {
        return lastError;
    }

    /**
     * Gibt Health-Info für Monitoring zurück
     */
    public String getHealthInfo() {
        if (isHealthy) {
            return Component.translatable("health.persistence.healthy",
                getHealthDetails(),
                BackupManager.getBackupCount(dataFile())).getString();
        } else {
            return Component.translatable("health.persistence.unhealthy",
                lastError != null ? lastError : "Unknown",
                getHealthDetails()).getString();
        }
    }

    // ========== Abstract Methods (zu implementieren von Subklassen) ==========

    /**
     * Gibt den Typ der Daten zurück (für Gson Deserialisierung)
     */
    protected abstract Type getDataType();

    /**
     * Wird aufgerufen, wenn Daten erfolgreich geladen wurden
     */
    protected abstract void onDataLoaded(T data);

    /**
     * Gibt die aktuellen Daten zum Speichern zurück
     */
    protected abstract T getCurrentData();

    /**
     * Gibt den Namen der Komponente zurück (für Logging)
     */
    protected abstract String getComponentName();

    /**
     * Gibt detaillierte Health-Informationen zurück (z.B. Anzahl Einträge)
     */
    protected abstract String getHealthDetails();

    /**
     * Wird aufgerufen, wenn keine Datendatei existiert
     * (Standard: nichts tun)
     */
    protected void onNoDataFileFound() {
        // Optional override
    }

    /**
     * Wird aufgerufen bei kritischem Ladefehler
     * (Subklassen sollten hier Daten clearen)
     */
    protected abstract void onCriticalLoadFailure();

    // ========== Getter für Subklassen ==========

    protected File getDataFile() {
        return dataFile();
    }

    protected Gson getGson() {
        return gson;
    }

    protected boolean needsSave() {
        return needsSave;
    }

    // ========== ISaveable Implementation for IncrementalSaveManager ==========

    /**
     * Prüft ob Daten geändert wurden (für IncrementalSaveManager)
     */
    @Override
    public boolean isDirty() {
        return needsSave;
    }

    /**
     * Gibt den Namen für Logging zurück (delegiert an getComponentName)
     */
    @Override
    public String getName() {
        return getComponentName();
    }

    /**
     * Standard-Priorität für IncrementalSaveManager
     * Subklassen können dies überschreiben für höhere/niedrigere Priorität
     */
    @Override
    public int getPriority() {
        return 5; // Default: mittlere Priorität
    }
}
