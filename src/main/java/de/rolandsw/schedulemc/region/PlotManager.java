package de.rolandsw.schedulemc.region;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.economy.ShopAccountManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import de.rolandsw.schedulemc.util.BackupManager;
import de.rolandsw.schedulemc.util.IncrementalSaveManager;
import de.rolandsw.schedulemc.util.InputValidation;
import de.rolandsw.schedulemc.util.ModConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * PlotManager - Verwaltet alle Plots
 *
 * Features:
 * - Laden/Speichern von Plots
 * - Plot-Erstellung aus BlockPos (für Selection Tool)
 * - Plot-Suche nach Position
 * - Auto-Save mit dirty-Flag
 */
public class PlotManager implements IncrementalSaveManager.ISaveable {

    // SICHERHEIT: volatile für Double-Checked Locking Pattern
    private static volatile PlotManager instance;

    private PlotManager() {}

    private static final Logger LOGGER = LogUtils.getLogger();

    // MEMORY LEAK PREVENTION: Size limits for all collections
    /**
     * Maximum plots (50000 entries)
     * Prevents unbounded growth - reasonable limit for plot management system
     */
    private static final int MAX_PLOTS = ModConstants.MAX_PLOTS;

    private static final Map<String, PlotRegion> plots = new ConcurrentHashMap<>();
    private static File dataFile() {
        return de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_plots.json");
    }
    private static final Gson GSON = GsonHelper.get();

    // THREAD-SAFETY: Lock für atomare Multi-Step-Operationen
    // Schützt Konsistenz zwischen plots, spatialIndex, und plotCache
    private static final Object PLOT_LOCK = new Object();

    // Spatial Index für schnelle Lookups
    private static final PlotSpatialIndex spatialIndex = new PlotSpatialIndex();

    // Plot-Cache für Performance-Optimierung
    private static final PlotCache plotCache = new PlotCache(1000);

    // THREAD-SAFETY: AtomicBoolean für atomare dirty flag Operationen
    // Verhindert race conditions bei Check-then-Act Patterns
    private static final AtomicBoolean dirty = new AtomicBoolean(false);
    // SICHERHEIT: AtomicInteger für Thread-safe Plot-ID Inkrement
    private static final AtomicInteger plotCounter = new AtomicInteger(1);
    private static volatile boolean isHealthy = true;
    private static volatile String lastError = null;
    
    // ═══════════════════════════════════════════════════════════
    // PLOT ERSTELLEN
    // ═══════════════════════════════════════════════════════════
    
    /**
     * Erstellt Plot aus zwei BlockPos (für Selection Tool)
     *
     * @param pos1 Erste Position
     * @param pos2 Zweite Position
     * @param price Preis des Plots
     * @return Der erstellte Plot
     */
    public static PlotRegion createPlot(BlockPos pos1, BlockPos pos2, double price) {
        return createPlot(pos1, pos2, null, PlotType.RESIDENTIAL, price);
    }

    /**
     * Erstellt Plot mit Namen und Typ
     *
     * @param pos1 Erste Position
     * @param pos2 Zweite Position
     * @param customName Optionaler Name (wenn null, wird auto-generiert)
     * @param type Plot-Typ
     * @param price Preis des Plots (0 für nicht-kaufbare Typen)
     * @return Der erstellte Plot
     */
    public static PlotRegion createPlot(BlockPos pos1, BlockPos pos2, String customName, PlotType type, double price) {
        // MEMORY LEAK PREVENTION: SIZE CHECK before creating
        if (plots.size() >= MAX_PLOTS) {
            LOGGER.error("Plot limit reached ({}), cannot create new plot", MAX_PLOTS);
            throw new IllegalStateException("Maximum plot limit reached: " + MAX_PLOTS);
        }

        // SICHERHEIT: Validiere Eingaben
        InputValidation.Result regionResult = InputValidation.validatePlotRegion(pos1, pos2);
        if (!regionResult.isValid()) {
            throw new IllegalArgumentException(regionResult.getError());
        }

        if (customName != null && !customName.isEmpty()) {
            InputValidation.Result nameResult = InputValidation.validatePlotName(customName);
            if (!nameResult.isValid()) {
                throw new IllegalArgumentException(nameResult.getError());
            }
        }

        InputValidation.Result priceResult = InputValidation.validateAmount(price);
        if (!priceResult.isValid()) {
            throw new IllegalArgumentException(priceResult.getError());
        }

        // Finde min/max Koordinaten
        BlockPos min = new BlockPos(
            Math.min(pos1.getX(), pos2.getX()),
            Math.min(pos1.getY(), pos2.getY()),
            Math.min(pos1.getZ(), pos2.getZ())
        );

        BlockPos max = new BlockPos(
            Math.max(pos1.getX(), pos2.getX()),
            Math.max(pos1.getY(), pos2.getY()),
            Math.max(pos1.getZ(), pos2.getZ())
        );

        String plotId = generatePlotId();
        PlotRegion plot = new PlotRegion(plotId, min, max, price);
        if (customName != null && !customName.isEmpty()) {
            plot.setPlotName(customName);
        }
        plot.setType(type);

        // THREAD-SAFETY: Atomare Operation für Plot-Hinzufügung
        synchronized (PLOT_LOCK) {
            plots.put(plotId, plot);
            spatialIndex.addPlot(plot);

            // Automatisch ShopAccount erstellen für Shop-Plots
            if (type.isShop()) {
                ShopAccountManager.getOrCreateAccount(plotId);
                LOGGER.info("ShopAccount automatically created for shop plot: {}", plotId);
            }

            dirty.set(true);
        }

        LOGGER.info("Plot created: {} ({}) from {} to {} ({}€)",
            plotId, type.getDisplayName(), min.toShortString(), max.toShortString(), price);

        return plot;
    }
    
    /**
     * Generiert eine eindeutige Plot-ID
     * SICHERHEIT: Thread-safe durch AtomicInteger
     */
    private static String generatePlotId() {
        String id;
        do {
            id = "plot_" + plotCounter.getAndIncrement();
        } while (plots.containsKey(id));
        return id;
    }
    
    // ═══════════════════════════════════════════════════════════
    // PLOT-SUCHE
    // ═══════════════════════════════════════════════════════════
    
    /**
     * Gibt Plot an einer Position zurück
     *
     * OPTIMIERT:
     * 1. LRU-Cache für häufige Positionen (O(1))
     * 2. Spatial Index für Cache-Misses (O(1))
     * 3. Fallback zur linearen Suche als Sicherheitsnetz (O(n))
     *
     * @param pos Die Position
     * @return Der Plot oder null
     */
    public static PlotRegion getPlotAt(BlockPos pos) {
        // 1. Cache-Lookup (schnellster Pfad)
        PlotRegion cached = plotCache.get(pos);
        if (cached != null) {
            return cached;
        }

        // 2. Spatial Index um nur relevante Plots zu prüfen
        Set<String> candidatePlotIds = spatialIndex.getPlotsNear(pos);

        for (String plotId : candidatePlotIds) {
            PlotRegion plot = plots.get(plotId);
            if (plot != null && plot.contains(pos)) {
                // In Cache einfügen für zukünftige Lookups
                plotCache.put(pos, plot);
                return plot;
            }
        }

        // 3. Fallback: Wenn Spatial Index nichts findet, prüfe alle Plots
        // Dies fängt Edge-Cases ab und wird nur selten ausgeführt
        for (PlotRegion plot : plots.values()) {
            if (plot.contains(pos)) {
                LOGGER.warn("Spatial Index Miss - Plot {} not found in index at position {}",
                           plot.getPlotId(), pos);
                // Re-indexiere diesen Plot
                spatialIndex.addPlot(plot);
                // In Cache einfügen
                plotCache.put(pos, plot);
                return plot;
            }
        }

        return null;
    }
    
    /**
     * Gibt Plot nach ID zurück
     * 
     * @param plotId Die Plot-ID
     * @return Der Plot oder null
     */
    public static PlotRegion getPlot(String plotId) {
        return plots.get(plotId);
    }
    
    /**
     * Prüft ob ein Plot mit dieser ID existiert
     */
    public static boolean hasPlot(String plotId) {
        return plots.containsKey(plotId);
    }
    
    /**
     * Gibt alle Plots zurück
     */
    public static List<PlotRegion> getPlots() {
        return new ArrayList<>(plots.values());
    }
    
    /**
     * Gibt alle Plots eines Besitzers zurück
     * OPTIMIERT: Loop statt Stream (vermeidet Stream-Pipeline-Allokation)
     */
    public static List<PlotRegion> getPlotsByOwner(UUID ownerUUID) {
        List<PlotRegion> result = new ArrayList<>();
        for (PlotRegion p : plots.values()) {
            if (p.isOwnedBy(ownerUUID)) {
                result.add(p);
            }
        }
        return result;
    }

    /**
     * Gibt alle verfügbaren (kaufbaren) Plots zurück
     * OPTIMIERT: Loop statt Stream
     */
    public static List<PlotRegion> getAvailablePlots() {
        List<PlotRegion> result = new ArrayList<>();
        for (PlotRegion p : plots.values()) {
            if (!p.hasOwner()) {
                result.add(p);
            }
        }
        return result;
    }

    /**
     * Gibt alle zum Verkauf stehenden Plots zurück
     * OPTIMIERT: Loop statt Stream
     */
    public static List<PlotRegion> getPlotsForSale() {
        List<PlotRegion> result = new ArrayList<>();
        for (PlotRegion p : plots.values()) {
            if (p.isForSale()) {
                result.add(p);
            }
        }
        return result;
    }

    /**
     * Gibt alle zur Miete stehenden Plots zurück
     * OPTIMIERT: Loop statt Stream
     */
    public static List<PlotRegion> getPlotsForRent() {
        List<PlotRegion> result = new ArrayList<>();
        for (PlotRegion p : plots.values()) {
            if (p.isForRent() && !p.isRented()) {
                result.add(p);
            }
        }
        return result;
    }

    /**
     * Gibt Top X Plots nach Rating zurück
     * OPTIMIERT: PriorityQueue für O(n log k) statt O(n log n) Full-Sort
     */
    public static List<PlotRegion> getTopRatedPlots(int limit) {
        // Min-Heap: das schlechteste Element liegt oben, sodass wir es schnell ersetzen können
        PriorityQueue<PlotRegion> topK = new PriorityQueue<>(limit + 1,
            Comparator.comparingDouble(PlotRegion::getAverageRating));

        for (PlotRegion p : plots.values()) {
            if (p.getRatingCount() > 0) {
                topK.offer(p);
                if (topK.size() > limit) {
                    topK.poll(); // Entferne schlechtestes
                }
            }
        }

        // Ergebnis in absteigender Reihenfolge
        List<PlotRegion> result = new ArrayList<>(topK);
        result.sort((p1, p2) -> Double.compare(p2.getAverageRating(), p1.getAverageRating()));
        return result;
    }
    
    // ═══════════════════════════════════════════════════════════
    // PLOT VERWALTUNG
    // ═══════════════════════════════════════════════════════════
    
    /**
     * Fügt einen Plot hinzu
     * THREAD-SAFETY: Synchronized um Atomizität zu gewährleisten
     * MEMORY LEAK PREVENTION: Enforces size limit
     */
    public static void addPlot(PlotRegion plot) {
        synchronized (PLOT_LOCK) {
            // SIZE CHECK before adding
            if (plots.size() >= MAX_PLOTS && !plots.containsKey(plot.getPlotId())) {
                LOGGER.error("Plot limit reached ({}), cannot add plot: {}", MAX_PLOTS, plot.getPlotId());
                throw new IllegalStateException("Maximum plot limit reached: " + MAX_PLOTS);
            }

            plots.put(plot.getPlotId(), plot);
            spatialIndex.addPlot(plot);

            // Invalidiere Cache-Einträge in der Plot-Region
            plotCache.invalidateRegion(plot.getMin(), plot.getMax());

            dirty.set(true);
        }
    }

    /**
     * Entfernt einen Plot
     * THREAD-SAFETY: Synchronized um Atomizität zu gewährleisten
     */
    public static boolean removePlot(String plotId) {
        synchronized (PLOT_LOCK) {
            PlotRegion removed = plots.remove(plotId);
            if (removed != null) {
                spatialIndex.removePlot(plotId);

                // Invalidiere alle Cache-Einträge für diesen Plot
                plotCache.invalidatePlot(plotId);

                dirty.set(true);
                LOGGER.info("Plot removed: {}", plotId);
                return true;
            }
            return false;
        }
    }
    
    /**
     * Entfernt einen Plot an einer Position
     */
    public static boolean removePlotAt(BlockPos pos) {
        PlotRegion plot = getPlotAt(pos);
        return plot != null && removePlot(plot.getPlotId());
    }
    
    /**
     * Gibt die Anzahl aller Plots zurück
     */
    public static int getPlotCount() {
        return plots.size();
    }
    
    /**
     * Gibt die Gesamtfläche aller Plots zurück
     * OPTIMIERT: Loop statt Stream
     */
    public static long getTotalPlotVolume() {
        long total = 0;
        for (PlotRegion p : plots.values()) {
            total += p.getVolume();
        }
        return total;
    }
    
    /**
     * Markiert Daten als geändert
     */
    public static void markDirty() {
        dirty.set(true);
    }

    /**
     * Baut den Spatial Index neu auf (Admin-Funktion)
     */
    public static void rebuildSpatialIndex() {
        spatialIndex.rebuild(plots.values());
        LOGGER.info("Spatial index manually rebuilt");
    }

    // ═══════════════════════════════════════════════════════════
    // LADEN & SPEICHERN
    // ═══════════════════════════════════════════════════════════
    
    /**
     * Lädt alle Plots aus der Datei mit Backup-Wiederherstellung
     */
    public static void loadPlots() {
        if (!dataFile().exists()) {
            LOGGER.info("Plots file does not exist, creating new");
            dataFile().getParentFile().mkdirs();
            savePlots();
            isHealthy = true;
            return;
        }

        try {
            loadPlotsFromFile(dataFile());
            isHealthy = true;
            lastError = null;
            dirty.set(false);
            LOGGER.info("Plots loaded successfully: {} plots", plots.size());
            LOGGER.info("Spatial Index: {}", spatialIndex.getStats());
        } catch (Exception e) {
            LOGGER.error("Error loading plots", e);
            lastError = "Failed to load: " + e.getMessage();

            // Versuch Backup wiederherzustellen
            if (BackupManager.restoreFromBackup(dataFile())) {
                LOGGER.warn("Plots file corrupt, attempting to restore from backup...");
                try {
                    loadPlotsFromFile(dataFile());
                    LOGGER.info("Plots successfully restored from backup: {} plots", plots.size());
                    isHealthy = true;
                    lastError = "Recovered from backup";
                    dirty.set(false);
                } catch (Exception backupError) {
                    LOGGER.error("CRITICAL: Backup restoration failed!", backupError);
                    handleCriticalLoadFailure();
                }
            } else {
                LOGGER.error("CRITICAL: No backup available for restoration!");
                handleCriticalLoadFailure();
            }
        }
    }

    /**
     * Lädt Plots aus einer spezifischen Datei
     * THREAD-SAFETY: Synchronized um Atomizität während des Ladevorgangs zu gewährleisten
     */
    private static void loadPlotsFromFile(File sourceFile) throws IOException {
        Type mapType = new TypeToken<Map<String, PlotRegion>>(){}.getType();

        try (BufferedReader reader = Files.newBufferedReader(sourceFile.toPath(), StandardCharsets.UTF_8)) {
            Map<String, PlotRegion> loaded = GSON.fromJson(reader, mapType);

            if (loaded == null) {
                throw new IOException("Loaded plot data is null");
            }

            // THREAD-SAFETY: Atomare Operation für Plot-Neuladen
            synchronized (PLOT_LOCK) {
                plots.clear();
                plots.putAll(loaded);

                // OPTIMIERT: Loop statt Stream (vermeidet substring + parseInt Allokationen)
                int maxId = 0;
                for (String id : plots.keySet()) {
                    if (id.startsWith("plot_")) {
                        try {
                            int num = Integer.parseInt(id.substring(5));
                            if (num > maxId) maxId = num;
                        } catch (NumberFormatException ex) {
                            LOGGER.debug("Ignoring malformed plot id '{}' while rebuilding plotCounter", id);
                        }
                    }
                }

                plotCounter.set(maxId + 1);

                // Spatial Index neu aufbauen
                spatialIndex.rebuild(plots.values());
            }
        }
    }

    /**
     * Behandelt kritischen Ladefehler mit Graceful Degradation
     * THREAD-SAFETY: Synchronized um Atomizität zu gewährleisten
     */
    private static void handleCriticalLoadFailure() {
        LOGGER.error("CRITICAL: Plot system could not be loaded!");
        LOGGER.error("Starting with empty plot system as fallback");

        synchronized (PLOT_LOCK) {
            plots.clear();
            spatialIndex.clear();
            plotCounter.set(1);
            isHealthy = false;
            lastError = "Critical load failure - running with empty data";
        }

        // Erstelle Notfall-Backup der korrupten Datei (außerhalb Lock - I/O Operation)
        if (dataFile().exists()) {
            File corruptBackup = new File(dataFile().getParent(),
                dataFile().getName() + ".CORRUPT_" + System.currentTimeMillis());
            try {
                java.nio.file.Files.copy(dataFile().toPath(), corruptBackup.toPath());
                LOGGER.info("Corrupt file backed up to: {}", corruptBackup.getName());
            } catch (IOException e) {
                LOGGER.error("Could not backup corrupt file", e);
            }
        }
    }
    
    /**
     * Speichert alle Plots in die Datei mit Backup
     */
    public static void savePlots() {
        try {
            dataFile().getParentFile().mkdirs();

            // Erstelle Backup vor dem Speichern (falls Datei existiert)
            if (dataFile().exists() && dataFile().length() > 0) {
                BackupManager.createBackup(dataFile());
            }

            // Temporäre Datei für atomares Schreiben
            File tempFile = new File(dataFile().getParent(), dataFile().getName() + ".tmp");

            try (BufferedWriter writer = Files.newBufferedWriter(tempFile.toPath(), StandardCharsets.UTF_8)) {
                GSON.toJson(plots, writer);
                writer.flush();
            }

            // Atomares Ersetzen
            java.nio.file.Files.move(tempFile.toPath(), dataFile().toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE);

            dirty.set(false);
            isHealthy = true;
            lastError = null;
            LOGGER.info("Plots saved: {} plots", plots.size());

        } catch (Exception e) {
            LOGGER.error("CRITICAL: Error saving plots", e);
            isHealthy = false;
            lastError = "Save failed: " + e.getMessage();

            // OPTIMIERT: Verzögerter Retry ohne blockierende Sleep-Operation
            CompletableFuture.delayedExecutor(100, TimeUnit.MILLISECONDS, de.rolandsw.schedulemc.util.ThreadPoolManager.getIOPool())
                .execute(PlotManager::retrySavePlots);
        }
    }

    /**
     * Retry-Mechanismus für fehlgeschlagene Saves
     */
    private static void retrySavePlots() {
        LOGGER.warn("Attempting to save plots again...");
        try {
            File tempFile = new File(dataFile().getParent(), dataFile().getName() + ".tmp");

            try (BufferedWriter writer = Files.newBufferedWriter(tempFile.toPath(), StandardCharsets.UTF_8)) {
                GSON.toJson(plots, writer);
                writer.flush();
            }

            java.nio.file.Files.move(tempFile.toPath(), dataFile().toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE);

            LOGGER.info("Retry successful - plots saved");
            isHealthy = true;
            lastError = null;
            dirty.set(false);

        } catch (Exception retryError) {
            LOGGER.error("CRITICAL: Retry failed - plots could not be saved!", retryError);
            dirty.set(true);
        }
    }
    
    /**
     * Speichert nur wenn Änderungen vorhanden (dirty)
     */
    public static void saveIfNeeded() {
        if (dirty.get()) {
            savePlots();
        }
    }
    
    // ═══════════════════════════════════════════════════════════
    // STATISTIKEN
    // ═══════════════════════════════════════════════════════════
    
    /**
     * Gibt Statistiken zurück
     *
     * OPTIMIERT: Ein einzelner Durchlauf statt 6+ separate Streams
     */
    public static PlotStatistics getStatistics() {
        int totalPlots = 0;
        int ownedPlots = 0;
        int availablePlots = 0;
        int forSale = 0;
        int forRent = 0;
        int rented = 0;
        long totalVolume = 0;

        // Ein einzelner Durchlauf für alle Statistiken
        for (PlotRegion plot : plots.values()) {
            totalPlots++;
            totalVolume += plot.getVolume();

            if (plot.hasOwner()) {
                ownedPlots++;
            } else {
                availablePlots++;
            }

            if (plot.isForSale()) {
                forSale++;
            }

            if (plot.isForRent() && !plot.isRented()) {
                forRent++;
            }

            if (plot.isRented()) {
                rented++;
            }
        }

        return new PlotStatistics(
            totalPlots,
            ownedPlots,
            availablePlots,
            forSale,
            forRent,
            rented,
            totalVolume
        );
    }
    
    /**
     * Statistik-Datenklasse
     */
    public static class PlotStatistics {
        public final int totalPlots;
        public final int ownedPlots;
        public final int availablePlots;
        public final int forSale;
        public final int forRent;
        public final int rented;
        public final long totalVolume;
        
        public PlotStatistics(int totalPlots, int ownedPlots, int availablePlots,
                            int forSale, int forRent, int rented, long totalVolume) {
            this.totalPlots = totalPlots;
            this.ownedPlots = ownedPlots;
            this.availablePlots = availablePlots;
            this.forSale = forSale;
            this.forRent = forRent;
            this.rented = rented;
            this.totalVolume = totalVolume;
        }
    }
    
    // ═══════════════════════════════════════════════════════════
    // UTILITY
    // ═══════════════════════════════════════════════════════════
    
    /** Serializes the given plots for the client sync (same format as the save file). */
    public static String toSnapshotJson(java.util.Collection<PlotRegion> snapshot) {
        Map<String, PlotRegion> map = new java.util.LinkedHashMap<>();
        for (PlotRegion plot : snapshot) {
            map.put(plot.getPlotId(), plot);
        }
        return GSON.toJson(map);
    }

    /**
     * Client side (dedicated server): replaces the local plot data with the snapshot received from the server.
     * Never call this on a logical server - it would overwrite the real data.
     */
    public static void applyClientSnapshot(String json) {
        Type mapType = new TypeToken<Map<String, PlotRegion>>(){}.getType();
        Map<String, PlotRegion> received = GSON.fromJson(json, mapType);
        if (received == null) return;
        synchronized (PLOT_LOCK) {
            plots.clear();
            plots.putAll(received);
            spatialIndex.rebuild(plots.values());
            plotCache.clear();
        }
    }

    /**
     * Löscht alle Plots (für Tests/Reset)
     * THREAD-SAFETY: Synchronized um Atomizität zu gewährleisten
     * MEMORY LEAK PREVENTION: Ensures no data persists across sessions.
     * Clears all 3 static collections (plots, spatialIndex, plotCache).
     */
    public static void clearAllPlots() {
        synchronized (PLOT_LOCK) {
            int plotCount = plots.size();
            int cacheCount = plotCache.getStatistics().currentSize;

            plots.clear();
            spatialIndex.clear();
            plotCache.clear();
            dirty.set(true);
            plotCounter.set(1);

            LOGGER.warn("[PlotManager] All plots deleted! Cleared {} plots, {} cache entries",
                plotCount, cacheCount);
        }
    }
    
    /**
     * Gibt Debug-Info aus
     */
    public static void printDebugInfo() {
        LOGGER.info("═══ PlotManager Debug Info ═══");
        LOGGER.info("Total plots: {}", plots.size());
        LOGGER.info("Dirty flag: {}", dirty.get());
        LOGGER.info("Plot counter: {}", plotCounter);
        LOGGER.info("File: {}", dataFile().getAbsolutePath());

        PlotStatistics stats = getStatistics();
        LOGGER.info("Statistics:");
        LOGGER.info("  - Owned: {}", stats.ownedPlots);
        LOGGER.info("  - Available: {}", stats.availablePlots);
        LOGGER.info("  - For sale: {}", stats.forSale);
        LOGGER.info("  - For rent: {}", stats.forRent);
        LOGGER.info("  - Rented: {}", stats.rented);
        LOGGER.info("  - Total volume: {} blocks", stats.totalVolume);
        LOGGER.info("═══════════════════════════════");
    }

    /**
     * Gibt den Health-Status des Plot-Systems zurück
     */
    public static boolean isHealthy() {
        return isHealthy;
    }

    /**
     * Gibt die letzte Fehlermeldung zurück (oder null wenn gesund)
     */
    public static String getLastError() {
        return lastError;
    }

    /**
     * Gibt detaillierte Health-Informationen zurück
     */
    public static String getHealthInfo() {
        if (isHealthy) {
            PlotCache.CacheStatistics cacheStats = plotCache.getStatistics();
            return Component.translatable("health.plot_manager.healthy",
                plots.size(),
                BackupManager.getBackupCount(dataFile()),
                de.rolandsw.schedulemc.util.MoneyText.number(cacheStats.hitRate, 1)).getString();
        } else {
            return Component.translatable("health.plot_manager.unhealthy",
                lastError != null ? lastError : "Unknown",
                plots.size()).getString();
        }
    }

    /**
     * Gibt Cache-Statistiken zurück
     */
    public static PlotCache.CacheStatistics getCacheStatistics() {
        return plotCache.getStatistics();
    }

    /**
     * Setzt Cache-Statistiken zurück
     */
    public static void resetCacheStatistics() {
        plotCache.resetStatistics();
    }

    // ═══════════════════════════════════════════════════════════
    // INCREMENTAL SAVE MANAGER INTEGRATION
    // ═══════════════════════════════════════════════════════════

    @Override
    public boolean isDirty() {
        return dirty.get();
    }

    @Override
    public void save() {
        savePlots();
    }

    @Override
    public String getName() {
        return "PlotManager";
    }

    @Override
    public int getPriority() {
        return 1; // Hohe Priorität - Plot-Daten sind wichtig
    }

    /**
     * Gibt die Singleton-Instanz zurück (für IncrementalSaveManager Registration)
     * SICHERHEIT: Double-Checked Locking für Thread-Safety
     */
    public static PlotManager getInstance() {
        PlotManager localRef = instance;
        if (localRef == null) {
            synchronized (PlotManager.class) {
                localRef = instance;
                if (localRef == null) {
                    instance = localRef = new PlotManager();
                }
            }
        }
        return localRef;
    }

    /** Clears all in-memory data so that the next world does not inherit data of the previous one. */
    public static void resetForNewWorld() {
        synchronized (PLOT_LOCK) {
            plots.clear();
            spatialIndex.clear();
            plotCache.clear();
            dirty.set(false);
            plotCounter.set(1);
        }
    }
}
