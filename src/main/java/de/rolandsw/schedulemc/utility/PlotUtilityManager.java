package de.rolandsw.schedulemc.utility;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.StateAccount;
import de.rolandsw.schedulemc.economy.TransactionType;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.slf4j.Logger;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Verwaltet Utility-Verbrauch für alle Plots
 *
 * Features:
 * - Tracking von Strom/Wasser pro Plot
 * - 7-Tage-Durchschnitt
 * - Aktiv/Idle-Erkennung via BlockEntity-Callbacks
 * - Persistenz via JSON
 */
public class PlotUtilityManager {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static File dataFile() {
        return de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_utilities.json");
    }
    private static final Gson GSON = new Gson();

    // Plot-ID -> UtilityData
    private static final Map<String, PlotUtilityData> plotData = new ConcurrentHashMap<>();

    // BlockPos -> Plot-ID (Cache für schnelle Lookups)
    private static final Map<BlockPos, String> positionCache = new ConcurrentHashMap<>();

    private static volatile boolean dirty = false;
    private static volatile long lastTickDay = -1;
    private static final double ELECTRICITY_PRICE_PER_KWH = 0.35;
    private static final double WATER_PRICE_PER_LITER = 0.005;
    private static final double ELECTRICITY_TAX_PER_KWH = 0.08;
    private static final double WATER_TAX_PER_LITER = 0.0015;

    // ═══════════════════════════════════════════════════════════════════════════
    // INITIALISIERUNG
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Lädt Utility-Daten beim Server-Start
     */
    public static void load() {
        plotData.clear();
        positionCache.clear();

        if (!dataFile().exists()) {
            LOGGER.info("No utility data found, starting with empty data");
            return;
        }

        try (BufferedReader reader = Files.newBufferedReader(dataFile().toPath(), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray plotsArray = root.getAsJsonArray("plots");

            for (int i = 0; i < plotsArray.size(); i++) {
                PlotUtilityData data = PlotUtilityData.fromJson(plotsArray.get(i).getAsJsonObject());
                plotData.put(data.getPlotId(), data);
            }

            LOGGER.info("Utility data loaded: {} plots", plotData.size());
        } catch (Exception e) {
            LOGGER.error("Error loading utility data", e);
        }

        // Position-Cache rebuilden
        rebuildPositionCache();
    }

    /**
     * Speichert Utility-Daten
     */
    public static void save() {
        if (!dirty) return;

        try {
            dataFile().getParentFile().mkdirs();

            JsonObject root = new JsonObject();
            JsonArray plotsArray = new JsonArray();

            for (PlotUtilityData data : plotData.values()) {
                plotsArray.add(data.toJson());
            }

            root.add("plots", plotsArray);

            // Atomic write: temp file + move
            File tempFile = new File(dataFile().getParent(), dataFile().getName() + ".tmp");
            try (BufferedWriter writer = Files.newBufferedWriter(tempFile.toPath(), StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
                writer.flush();
            }
            Files.move(tempFile.toPath(), dataFile().toPath(),
                StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);

            dirty = false;
            LOGGER.debug("Utility data saved: {} plots", plotData.size());
        } catch (Exception e) {
            LOGGER.error("Error saving utility data", e);
        }
    }

    /**
     * Speichert wenn nötig (für periodisches Auto-Save)
     */
    public static void saveIfNeeded() {
        if (dirty) {
            save();
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // BLOCK-EVENTS
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Wird aufgerufen wenn ein Block platziert wird
     */
    public static void onBlockPlaced(BlockPos pos, Block block, Level level) {
        // Prüfe ob der Block ein Utility-Verbraucher ist
        if (!UtilityRegistry.isConsumer(block)) {
            return;
        }

        // Finde den Plot
        PlotRegion plot = PlotManager.getPlotAt(pos);
        if (plot == null) {
            return; // Block nicht in einem Plot
        }

        String plotId = plot.getPlotId();

        // Erstelle oder hole PlotUtilityData
        PlotUtilityData data = plotData.computeIfAbsent(plotId, PlotUtilityData::new);

        // Füge Verbraucher hinzu
        data.addConsumer(pos, block);
        positionCache.put(pos, plotId);

        // Berechne neuen Verbrauch
        data.calculateCurrentConsumption();

        dirty = true;

        LOGGER.debug("Consumer added: {} at {} in plot {}",
                block.getDescriptionId(), pos.toShortString(), plotId);
    }

    /**
     * Wird aufgerufen wenn ein Block entfernt wird
     */
    public static void onBlockRemoved(BlockPos pos, Block block) {
        String plotId = positionCache.remove(pos);
        if (plotId == null) {
            // Versuche Plot direkt zu finden
            PlotRegion plot = PlotManager.getPlotAt(pos);
            if (plot != null) {
                plotId = plot.getPlotId();
            }
        }

        if (plotId == null) return;

        PlotUtilityData data = plotData.get(plotId);
        if (data != null) {
            data.removeConsumer(pos);
            data.calculateCurrentConsumption();
            dirty = true;

            LOGGER.debug("Consumer removed at {} in plot {}", pos.toShortString(), plotId);
        }
    }

    /**
     * Aktualisiert den Aktivitätsstatus eines Blocks
     * Wird von BlockEntities aufgerufen die IUtilityConsumer implementieren
     */
    public static void updateActiveStatus(BlockPos pos, boolean isActive) {
        String plotId = positionCache.get(pos);
        if (plotId == null) {
            // Versuche Plot zu finden und cache zu updaten
            PlotRegion plot = PlotManager.getPlotAt(pos);
            if (plot != null) {
                plotId = plot.getPlotId();
                positionCache.put(pos, plotId);
            }
        }

        if (plotId == null) return;

        PlotUtilityData data = plotData.get(plotId);
        if (data != null && data.hasConsumer(pos)) {
            boolean wasActive = data.isActive(pos);
            if (wasActive != isActive) {
                data.setActiveStatus(pos, isActive);
                dirty = true;
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // TICK UPDATE
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Wird jeden Server-Tick aufgerufen
     * Prüft ob ein neuer Minecraft-Tag begonnen hat
     */
    public static void onServerTick(ServerLevel level) {
        long currentDay = level.getDayTime() / 24000L;

        // Neuer Tag?
        if (currentDay != lastTickDay && lastTickDay >= 0) {
            int daysPassed = (int) Math.max(1L, currentDay - lastTickDay);
            // Tageswechsel - Rollover für alle Plots
            for (PlotUtilityData data : plotData.values()) {
                data.rolloverDay(currentDay);
                processDailyBilling(data, daysPassed);
            }
            dirty = true;
            LOGGER.info("Utility-Tageswechsel: Tag {} -> {}", lastTickDay, currentDay);
            alertSuspiciousPlots(level);
        }

        lastTickDay = currentDay;
    }

    /**
     * Daily audit: plots whose 7-day average consumption exceeds the configured thresholds are reported
     * (log + message to all online operators).
     */
    private static void alertSuspiciousPlots(ServerLevel level) {
        if (!de.rolandsw.schedulemc.config.ModConfigHandler.COMMON.UTILITY_ALERT_ENABLED.get()) return;
        double electricityLimit = de.rolandsw.schedulemc.config.ModConfigHandler.COMMON.UTILITY_ALERT_ELECTRICITY_THRESHOLD.get();
        double waterLimit = de.rolandsw.schedulemc.config.ModConfigHandler.COMMON.UTILITY_ALERT_WATER_THRESHOLD.get();
        for (PlotUtilityData data : plotData.values()) {
            if (!isSuspiciousConsumption(data.getPlotId(), electricityLimit, waterLimit)) continue;
            PlotRegion plot = PlotManager.getPlot(data.getPlotId());
            String owner = plot != null && plot.getOwnerName() != null ? plot.getOwnerName() : "?";
            LOGGER.warn("Suspicious utility consumption on plot {} (owner {}): {} kWh/day, {} L/day",
                    data.getPlotId(), owner, data.get7DayAverageElectricity(), data.get7DayAverageWater());
            int stars = de.rolandsw.schedulemc.config.ModConfigHandler.COMMON.UTILITY_ALERT_WANTED_STARS.get();
            if (stars > 0 && plot != null && plot.getOwnerUUIDAsUUID() != null) {
                de.rolandsw.schedulemc.npc.crime.CrimeManager.addWantedLevel(plot.getOwnerUUIDAsUUID(), stars,
                        level.getDayTime() / 24000L);
            }
            for (net.minecraft.server.level.ServerPlayer operator : level.getServer().getPlayerList().getPlayers()) {
                if (operator.hasPermissions(2)) {
                    operator.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                            "message.utility.suspicious", data.getPlotId(), owner,
                            de.rolandsw.schedulemc.util.MoneyText.number(data.get7DayAverageElectricity(), 0),
                            de.rolandsw.schedulemc.util.MoneyText.number(data.get7DayAverageWater(), 0)));
                }
            }
        }
    }

    /**
     * Aktualisiert den Verbrauch für alle Plots
     * Sollte periodisch aufgerufen werden (z.B. alle 1000 Ticks)
     */
    public static void updateAllConsumption(ServerLevel level) {
        for (Map.Entry<String, PlotUtilityData> entry : plotData.entrySet()) {
            PlotUtilityData data = entry.getValue();

            // Aktualisiere Aktivitätsstatus von allen BlockEntities
            // Dies ermöglicht dynamische Erkennung ohne explizite Callbacks
            updateConsumerStatus(level, data);

            // Berechne Verbrauch neu
            data.calculateCurrentConsumption();
        }

        dirty = true;
    }

    /**
     * Aktualisiert den Status aller Verbraucher in einem Plot
     */
    private static void updateConsumerStatus(ServerLevel level, PlotUtilityData data) {
        for (BlockPos pos : new ArrayList<>(data.getConsumerPositions())) {
            if (!level.isLoaded(pos)) continue; // keine Chunks nur fuer die Statistik laden

            // durch Explosion, Befehl o.ae. verschwundene Verbraucher austragen
            var key = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos).getBlock());
            if (key == null || !key.toString().equals(data.getConsumerBlockId(pos))) {
                data.removeConsumer(pos);
                positionCache.remove(pos);
                continue;
            }

            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof IUtilityConsumer consumer) {
                data.setActiveStatus(pos, consumer.isActivelyConsuming());
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // ABFRAGEN
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Holt Utility-Daten für einen Plot
     */
    public static Optional<PlotUtilityData> getPlotData(String plotId) {
        return Optional.ofNullable(plotData.get(plotId));
    }

    /**
     * Prüft ob die Utilities für den Plot an der gegebenen Position aktiv sind.
     *
     * Gibt {@code true} zurück wenn:
     *  - Die Position in keinem Plot liegt (kein Plot = keine Einschränkung)
     *  - Der Plot existiert, aber noch keine Daten hat
     *  - Die Rechnungen bezahlt sind (utilitiesEnabled == true)
     *
     * Gibt {@code false} zurück wenn der Plot seit ≥ 28 Tagen unbezahlte
     * Rechnungen hat und dadurch gesperrt wurde.
     *
     * Wird von Produktionsblöcken in ihrem tick() aufgerufen, bevor sie
     * verarbeiten — so stoppen Maschinen automatisch bei Zahlungsrückstand.
     */
    public static boolean areUtilitiesEnabled(BlockPos pos) {
        // Schneller Cache-Lookup (O(1))
        String plotId = positionCache.get(pos);
        if (plotId == null) {
            // Position nicht im Cache → kein Plot oder nicht registriert → erlaubt
            return true;
        }
        PlotUtilityData data = plotData.get(plotId);
        // Keine Daten = noch nicht initialisiert → erlaubt
        return data == null || data.isUtilitiesEnabled();
    }

    /**
     * Gibt den aktuellen Stromverbrauch eines Plots zurück
     */
    public static double getCurrentElectricity(String plotId) {
        PlotUtilityData data = plotData.get(plotId);
        return data != null ? data.getCurrentElectricity() : 0;
    }

    /**
     * Gibt den aktuellen Wasserverbrauch eines Plots zurück
     */
    public static double getCurrentWater(String plotId) {
        PlotUtilityData data = plotData.get(plotId);
        return data != null ? data.getCurrentWater() : 0;
    }

    /**
     * Gibt den 7-Tage-Durchschnitt für Strom zurück
     */
    public static double get7DayAverageElectricity(String plotId) {
        PlotUtilityData data = plotData.get(plotId);
        return data != null ? data.get7DayAverageElectricity() : 0;
    }

    /**
     * Gibt den 7-Tage-Durchschnitt für Wasser zurück
     */
    public static double get7DayAverageWater(String plotId) {
        PlotUtilityData data = plotData.get(plotId);
        return data != null ? data.get7DayAverageWater() : 0;
    }

    /**
     * Gibt alle Plots mit ihrem Verbrauch zurück
     * Sortiert nach 7-Tage-Durchschnitt (höchster zuerst)
     */
    public static List<PlotUtilityData> getAllPlotsSortedByConsumption() {
        List<PlotUtilityData> result = new ArrayList<>(plotData.values());
        result.sort((a, b) -> Double.compare(
                b.get7DayAverageElectricity() + b.get7DayAverageWater(),
                a.get7DayAverageElectricity() + a.get7DayAverageWater()
        ));
        return result;
    }

    /**
     * Gibt die Top N Plots nach Verbrauch zurück
     * Nützlich für Polizei-Heat-System
     */
    public static List<PlotUtilityData> getTopConsumers(int limit) {
        List<PlotUtilityData> sorted = getAllPlotsSortedByConsumption();
        return sorted.subList(0, Math.min(limit, sorted.size()));
    }

    /**
     * Prüft ob ein Plot einen verdächtig hohen Verbrauch hat
     * Kann für Polizei-Integration verwendet werden
     *
     * @param plotId Plot-ID
     * @param electricityThreshold Schwellwert für Strom (kWh)
     * @param waterThreshold Schwellwert für Wasser (L)
     * @return true wenn einer der Schwellwerte überschritten wird
     */
    public static boolean isSuspiciousConsumption(String plotId, double electricityThreshold, double waterThreshold) {
        PlotUtilityData data = plotData.get(plotId);
        if (data == null) return false;

        return data.get7DayAverageElectricity() > electricityThreshold ||
                data.get7DayAverageWater() > waterThreshold;
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // HELPER
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Rebuild des Position-Cache nach dem Laden
     */
    private static void rebuildPositionCache() {
        positionCache.clear();

        for (Map.Entry<String, PlotUtilityData> entry : plotData.entrySet()) {
            String plotId = entry.getKey();
            for (BlockPos pos : entry.getValue().getConsumerPositions()) {
                positionCache.put(pos, plotId);
            }
        }
    }

    /**
     * Scannt einen Plot nach bestehenden Verbrauchern
     * Nützlich beim ersten Setup oder nach Welt-Migration
     *
     * OPTIMIERT: Chunk-basierte Batch-Verarbeitung für bessere Cache-Lokalität
     * und Überspringen von ungeladenen Chunks
     */
    public static void scanPlotForConsumers(ServerLevel level, PlotRegion plot) {
        String plotId = plot.getPlotId();
        PlotUtilityData data = plotData.computeIfAbsent(plotId, PlotUtilityData::new);

        BlockPos min = plot.getMin();
        BlockPos max = plot.getMax();

        int found = 0;

        // OPTIMIERT: Chunk-basierte Iteration statt Block-für-Block
        int minChunkX = min.getX() >> 4;
        int maxChunkX = max.getX() >> 4;
        int minChunkZ = min.getZ() >> 4;
        int maxChunkZ = max.getZ() >> 4;

        // Batch-Verarbeitung: Sammle erst alle Positionen, dann füge in Batch hinzu
        List<Map.Entry<BlockPos, Block>> foundConsumers = new ArrayList<>();

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                // OPTIMIERT: Überspringe ungeladene Chunks
                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }

                // Berechne Chunk-lokale Grenzen
                int startX = Math.max(min.getX(), chunkX << 4);
                int endX = Math.min(max.getX(), (chunkX << 4) + 15);
                int startZ = Math.max(min.getZ(), chunkZ << 4);
                int endZ = Math.min(max.getZ(), (chunkZ << 4) + 15);

                // OPTIMIERT: Iteriere nur über relevante Y-Levels (typisch -64 bis 320)
                int startY = Math.max(min.getY(), level.getMinBuildHeight());
                int endY = Math.min(max.getY(), level.getMaxBuildHeight() - 1);

                for (int x = startX; x <= endX; x++) {
                    for (int z = startZ; z <= endZ; z++) {
                        for (int y = startY; y <= endY; y++) {
                            BlockPos pos = new BlockPos(x, y, z);
                            Block block = level.getBlockState(pos).getBlock();

                            if (UtilityRegistry.isConsumer(block)) {
                                foundConsumers.add(Map.entry(pos, block));
                            }
                        }
                    }
                }
            }
        }

        // OPTIMIERT: Batch-Einfügung
        for (var entry : foundConsumers) {
            data.addConsumer(entry.getKey(), entry.getValue());
            positionCache.put(entry.getKey(), plotId);
            found++;
        }

        if (found > 0) {
            data.calculateCurrentConsumption();
            dirty = true;
            LOGGER.info("Plot {} scanned: {} consumers found", plotId, found);
        }
    }

    /**
     * Formatiert Verbrauchswerte für Anzeige
     */
    public static String formatElectricity(double kWh) {
        if (kWh >= 1000) {
            return String.format("%.1f MWh", kWh / 1000);
        }
        return String.format("%.1f kWh", kWh);
    }

    public static String formatWater(double liters) {
        if (liters >= 1000) {
            return String.format("%.1f m³", liters / 1000);
        }
        return String.format("%.0f L", liters);
    }

    /**
     * Gibt Statistik-Zusammenfassung zurück
     */
    public static String getStatsSummary() {
        double totalElec = 0;
        double totalWater = 0;
        for (PlotUtilityData data : plotData.values()) {
            totalElec += data.get7DayAverageElectricity();
            totalWater += data.get7DayAverageWater();
        }

        return String.format("Utility stats: %d plots, %s power, %s water (7-day avg)",
                plotData.size(), formatElectricity(totalElec), formatWater(totalWater));
    }

    public static double getOutstandingBillsForOwner(UUID ownerUUID) {
        double total = 0.0;
        for (PlotRegion plot : PlotManager.getPlotsByOwner(ownerUUID)) {
            PlotUtilityData data = plotData.get(plot.getPlotId());
            if (data != null) {
                total += data.getOutstandingBill();
            }
        }
        return total;
    }

    public static double payOutstandingBillsForOwner(UUID ownerUUID) {
        double totalOutstanding = getOutstandingBillsForOwner(ownerUUID);
        if (totalOutstanding <= 0.0) {
            return 0.0;
        }

        if (!EconomyManager.withdraw(ownerUUID, totalOutstanding, TransactionType.OTHER, de.rolandsw.schedulemc.util.StoredText.of("transaction.utility_bill"))) {
            return 0.0;
        }

        transferUtilityPaymentToState(ownerUUID, totalOutstanding);

        double paid = 0.0;
        for (PlotRegion plot : PlotManager.getPlotsByOwner(ownerUUID)) {
            PlotUtilityData data = plotData.get(plot.getPlotId());
            if (data == null) {
                continue;
            }
            paid += data.payOutstandingBill(data.getOutstandingBill());
        }
        dirty = true;
        return paid;
    }

    /**
     * Besitzerwechsel: Der alte Besitzer zahlt offene Nebenkosten (soweit sein Konto reicht),
     * der neue faengt bei null an.
     */
    public static void settleOnOwnerChange(String plotId, @javax.annotation.Nullable UUID oldOwner) {
        PlotUtilityData data = plotData.get(plotId);
        if (data == null) {
            return;
        }
        if (oldOwner != null && data.getOutstandingBill() > 0.0) {
            double payable = Math.min(data.getOutstandingBill(), Math.max(0.0, EconomyManager.getBalance(oldOwner)));
            if (payable > 0.0 && EconomyManager.withdraw(oldOwner, payable, TransactionType.OTHER,
                    de.rolandsw.schedulemc.util.StoredText.of("transaction.utility_owner_change", plotId))) {
                transferUtilityPaymentToState(oldOwner, payable);
            }
        }
        data.resetBilling();
        dirty = true;
    }

    public static void setAutoPayForOwner(UUID ownerUUID, boolean enabled) {
        for (PlotRegion plot : PlotManager.getPlotsByOwner(ownerUUID)) {
            PlotUtilityData data = plotData.computeIfAbsent(plot.getPlotId(), PlotUtilityData::new);
            data.setAutoPayEnabled(enabled);
        }
        dirty = true;
    }

    public static boolean isAutoPayEnabledForOwner(UUID ownerUUID) {
        List<PlotRegion> ownedPlots = PlotManager.getPlotsByOwner(ownerUUID);
        if (ownedPlots.isEmpty()) {
            return false;
        }

        for (PlotRegion plot : ownedPlots) {
            PlotUtilityData data = plotData.get(plot.getPlotId());
            if (data == null || !data.isAutoPayEnabled()) {
                return false;
            }
        }
        return true;
    }

    private static void processDailyBilling(PlotUtilityData data, int daysPassed) {
        PlotRegion plot = PlotManager.getPlot(data.getPlotId());
        if (plot == null || !plot.hasOwner()) {
            return;
        }

        UUID ownerUUID;
        try {
            ownerUUID = UUID.fromString(plot.getOwnerUUID());
        } catch (IllegalArgumentException ex) {
            LOGGER.warn("Invalid owner UUID for plot {}: {}", plot.getPlotId(), plot.getOwnerUUID());
            return;
        }

        double dayElectricity = Math.max(0.0, data.getCurrentElectricity());
        double dayWater = Math.max(0.0, data.getCurrentWater());
        double dayBaseCost = (dayElectricity * ELECTRICITY_PRICE_PER_KWH)
            + (dayWater * WATER_PRICE_PER_LITER);
        double dayTax = (dayElectricity * ELECTRICITY_TAX_PER_KWH)
            + (dayWater * WATER_TAX_PER_LITER);
        double totalToAccrue = (dayBaseCost + dayTax) * daysPassed;

        if (totalToAccrue > 0) {
            data.accrueDailyBill(totalToAccrue, dayElectricity * daysPassed, dayWater * daysPassed, daysPassed);
            dirty = true;
        }

        if (data.isAutoPayEnabled() && data.getOutstandingBill() > 0.0) {
            double bill = data.getOutstandingBill();
            if (EconomyManager.withdraw(ownerUUID, bill, TransactionType.OTHER,
                de.rolandsw.schedulemc.util.StoredText.of("transaction.utility_auto", plot.getPlotId()))) {
                transferUtilityPaymentToState(ownerUUID, bill);
                data.payOutstandingBill(bill);
                dirty = true;
            }
        }
    }

    private static void transferUtilityPaymentToState(UUID ownerUUID, double amount) {
        int rounded = (int) Math.round(amount);
        if (rounded <= 0) {
            return;
        }
        StateAccount.deposit(rounded, "Utility payment by " + ownerUUID);
    }

    /** Serializes the utility data of the given plots for the client sync. */
    public static String toSnapshotJson(Collection<String> plotIds) {
        com.google.gson.JsonArray array = new com.google.gson.JsonArray();
        for (String id : plotIds) {
            PlotUtilityData data = plotData.get(id);
            if (data != null) {
                array.add(data.toJson());
            }
        }
        return array.toString();
    }

    /**
     * Client side (dedicated server): replaces the local utility data with the snapshot from the server.
     * Never call this on a logical server - it would overwrite the real data.
     */
    public static void applyClientSnapshot(String json) {
        com.google.gson.JsonArray array = com.google.gson.JsonParser.parseString(json).getAsJsonArray();
        Map<String, PlotUtilityData> received = new java.util.HashMap<>();
        for (com.google.gson.JsonElement element : array) {
            PlotUtilityData data = PlotUtilityData.fromJson(element.getAsJsonObject());
            received.put(data.getPlotId(), data);
        }
        plotData.clear();
        plotData.putAll(received);
    }

    /** Clears all in-memory data so that the next world does not inherit data of the previous one. */
    public static void resetForNewWorld() {
        plotData.clear();
        positionCache.clear();
        dirty = false;
    }
}
