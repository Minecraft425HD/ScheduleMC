package de.rolandsw.schedulemc.warehouse;
import de.rolandsw.schedulemc.util.EventHelper;
import de.rolandsw.schedulemc.util.ConfigCache;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * WarehouseManager - Globaler Manager für alle Warehouses
 *
 * Funktionen:
 * - Trackt alle Warehouse-Positionen weltweit
 * - Führt Auto-Delivery unabhängig von Chunk-Loading durch
 * - Persistiert Warehouse-Positionen beim Server-Stop
 */
@Mod.EventBusSubscriber(modid = "schedulemc")
public class WarehouseManager {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, Set<BlockPos>> warehouses = new ConcurrentHashMap<>();
    // SICHERHEIT: volatile für Memory Visibility zwischen Threads
    private static volatile boolean dirty = false;
    private static final AtomicInteger tickCounter = new AtomicInteger(0);
    private static final int MARKET_UPDATE_INTERVAL = 6000; // 5 minutes: refresh stock levels for the price system
    private static int marketTicks = MARKET_UPDATE_INTERVAL - 200; // first update ~10s after the first player joined
    private static final int CHECK_INTERVAL = 20; // Prüfe jede Sekunde (20 ticks) für schnelle Reaktion

    // OPTIMIERUNG: Cache für letzte Delivery-Tage (vermeidet Block-Entity-Lookups jeden Tick)
    private static final Map<BlockPos, Long> lastDeliveryDayCache = new ConcurrentHashMap<>();

    /**
     * Registriert ein Warehouse
     */
    public static void registerWarehouse(ServerLevel level, BlockPos pos) {
        String levelKey = getLevelKey(level);
        warehouses.computeIfAbsent(levelKey, k -> ConcurrentHashMap.newKeySet()).add(pos);
        dirty = true;
        LOGGER.info("Warehouse registriert: {} in Level {}", pos.toShortString(), levelKey);
    }

    /**
     * Deregistriert ein Warehouse
     */
    public static void unregisterWarehouse(ServerLevel level, BlockPos pos) {
        String levelKey = getLevelKey(level);
        Set<BlockPos> levelWarehouses = warehouses.get(levelKey);
        if (levelWarehouses != null) {
            levelWarehouses.remove(pos);
            lastDeliveryDayCache.remove(pos); // Cache bereinigen
            if (levelWarehouses.isEmpty()) {
                warehouses.remove(levelKey);
            }
            dirty = true;
            LOGGER.info("Warehouse deregistriert: {} in Level {}", pos.toShortString(), levelKey);
        }
    }

    /**
     * Server Tick Event - Prüft alle Warehouses auf Auto-Delivery
     *
     * Verwendet Tag-basierte Logik wie NPCDailySalaryHandler.
     * Funktioniert mit /time add, /time set, Schlafen, etc.
     */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        EventHelper.handleServerTickEnd(event, server -> {
            // Überspringe wenn keine Spieler online sind
            if (server.getPlayerCount() == 0) return;

            // Warehouse stock levels feed the shop price calculation (WarehouseMarketBridge)
            if (++marketTicks >= MARKET_UPDATE_INTERVAL) {
                marketTicks = 0;
                de.rolandsw.schedulemc.economy.WarehouseMarketBridge bridge =
                        de.rolandsw.schedulemc.economy.WarehouseMarketBridge.getInstance();
                bridge.setServer(server);
                bridge.updateWarehouseData();
            }

            // Prüfe nur jede Sekunde (20 ticks) statt jeden Tick
            if (tickCounter.incrementAndGet() < CHECK_INTERVAL) return;
            tickCounter.set(0);

            // Prüfe alle registrierten Warehouses
            for (Map.Entry<String, Set<BlockPos>> entry : warehouses.entrySet()) {
                String levelKey = entry.getKey();
                ServerLevel level = getLevelByKey(server, levelKey);

                if (level == null) {
                    LOGGER.warn("[WarehouseManager] Level {} not found!", levelKey);
                    continue;
                }

                long currentDay = level.getDayTime() / 24000L;

                // OPTIMIERUNG: Direkte Iteration ohne Kopie, ConcurrentHashMap.newKeySet() ist iterationssicher
                for (BlockPos pos : entry.getValue()) {
                    // PERFORMANCE: Nur geladene Chunks prüfen - verhindert Chunk-Loading durch Warehouse-Checks
                    if (!level.isLoaded(pos)) continue;
                    checkWarehouseDelivery(level, pos, currentDay);
                }
            }
        });
    }

    /**
     * Prüft ein einzelnes Warehouse auf notwendige Delivery
     *
     * OPTIMIERT: Verwendet Cache um Block-Entity-Lookups zu minimieren.
     * Block-Entity wird nur abgefragt wenn tatsächlich eine Delivery nötig ist.
     */
    private static void checkWarehouseDelivery(ServerLevel level, BlockPos pos, long currentDay) {
        long intervalDays = ConfigCache.getWarehouseDeliveryIntervalDays();

        // OPTIMIERUNG: Prüfe Cache zuerst - vermeide Block-Entity-Lookup wenn keine Delivery nötig
        Long cachedLastDeliveryDay = lastDeliveryDayCache.get(pos);
        if (cachedLastDeliveryDay != null && currentDay < cachedLastDeliveryDay + intervalDays) {
            // Keine Delivery nötig laut Cache - überspringe Block-Entity-Lookup
            return;
        }

        // Delivery möglicherweise nötig - jetzt Block-Entity laden (nur wenn Chunk geladen)
        if (!level.isLoaded(pos)) {
            return; // Chunk nicht geladen - Delivery beim naechsten Mal wenn Chunk geladen ist
        }

        try {
            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof WarehouseBlockEntity warehouse)) {
                // Warehouse existiert nicht mehr - deregistrieren und aus Cache entfernen
                lastDeliveryDayCache.remove(pos);
                unregisterWarehouse(level, pos);
                return;
            }

            long lastDeliveryDay = warehouse.getLastDeliveryDay();

            // Cache aktualisieren
            lastDeliveryDayCache.put(pos, lastDeliveryDay);

            // Prüfe ob genug Tage vergangen sind
            if (currentDay >= lastDeliveryDay + intervalDays) {
                warehouse.performDelivery(level);
                warehouse.setLastDeliveryDay(currentDay);
                warehouse.setChanged();
                warehouse.syncToClient();

                // Cache mit neuem Wert aktualisieren
                lastDeliveryDayCache.put(pos, currentDay);
            }

        } catch (Exception e) {
            LOGGER.error("Error checking warehouse @ {}", pos.toShortString(), e);
        }
    }

    /**
     * Block Place Event - Auto-registriere neue Warehouses
     */
    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        EventHelper.handleBlockPlace(event, player -> {
            if (!(event.getLevel() instanceof ServerLevel level)) return;

            BlockEntity be = level.getBlockEntity(event.getPos());
            if (be instanceof WarehouseBlockEntity) {
                registerWarehouse(level, event.getPos());
            }
        });
    }

    /**
     * Block Break Event - Auto-deregistriere entfernte Warehouses
     */
    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        EventHelper.handleBlockBreak(event, player -> {
            if (!(event.getLevel() instanceof ServerLevel level)) return;

            BlockEntity be = level.getBlockEntity(event.getPos());
            if (be instanceof WarehouseBlockEntity) {
                unregisterWarehouse(level, event.getPos());
            }
        });
    }

    // ═══════════════════════════════════════════════════════════
    // PERSISTENCE
    // ═══════════════════════════════════════════════════════════

    /**
     * Lädt Warehouse-Positionen beim Server-Start
     */
    public static void load(MinecraftServer server) {
        LOGGER.info("★★★ [WarehouseManager] load() aufgerufen! ★★★");
        File dataFile = getDataFile(server);
        LOGGER.info("[WarehouseManager] Data file: {}, exists: {}", dataFile.getAbsolutePath(), dataFile.exists());

        // Alte Daten leeren um Duplikate bei Reload zu vermeiden
        warehouses.clear();
        lastDeliveryDayCache.clear();

        if (!dataFile.exists()) {
            LOGGER.info("★★★ [WarehouseManager] No warehouse data found - warehouses map is empty! ★★★");
            return;
        }

        try (InputStream fis = Files.newInputStream(dataFile.toPath())) {
            CompoundTag tag = net.minecraft.nbt.NbtIo.readCompressed(fis);

            ListTag levelsList = tag.getList("Levels", Tag.TAG_COMPOUND);
            for (int i = 0; i < levelsList.size(); i++) {
                CompoundTag levelTag = levelsList.getCompound(i);
                String levelKey = levelTag.getString("Key");

                ListTag posList = levelTag.getList("Positions", Tag.TAG_COMPOUND);
                Set<BlockPos> positions = ConcurrentHashMap.newKeySet();

                for (int j = 0; j < posList.size(); j++) {
                    CompoundTag posTag = posList.getCompound(j);
                    BlockPos pos = NbtUtils.readBlockPos(posTag);
                    positions.add(pos);
                }

                warehouses.put(levelKey, positions);
            }

            LOGGER.info("Warehouse data loaded: {} levels, {} total warehouses",
                warehouses.size(), warehouses.values().stream().mapToInt(Set::size).sum());

        } catch (IOException e) {
            LOGGER.error("Error loading warehouse data", e);
        }
    }

    /**
     * Speichert Warehouse-Positionen beim Server-Stop
     */
    public static void save(MinecraftServer server) {
        if (!dirty) return;

        File dataFile = getDataFile(server);
        dataFile.getParentFile().mkdirs();

        try (OutputStream fos = Files.newOutputStream(dataFile.toPath())) {
            CompoundTag tag = new CompoundTag();

            ListTag levelsList = new ListTag();
            for (Map.Entry<String, Set<BlockPos>> entry : warehouses.entrySet()) {
                CompoundTag levelTag = new CompoundTag();
                levelTag.putString("Key", entry.getKey());

                ListTag posList = new ListTag();
                for (BlockPos pos : entry.getValue()) {
                    CompoundTag posTag = NbtUtils.writeBlockPos(pos);
                    posList.add(posTag);
                }

                levelTag.put("Positions", posList);
                levelsList.add(levelTag);
            }

            tag.put("Levels", levelsList);
            net.minecraft.nbt.NbtIo.writeCompressed(tag, fos);

            int totalWarehouses = warehouses.values().stream().mapToInt(Set::size).sum();
            LOGGER.info("Warehouse data saved: {} levels, {} warehouses", warehouses.size(), totalWarehouses);
            dirty = false;

        } catch (IOException e) {
            LOGGER.error("Error saving warehouse data", e);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // UTILITY
    // ═══════════════════════════════════════════════════════════

    private static String getLevelKey(ServerLevel level) {
        return level.dimension().location().toString();
    }

    private static ServerLevel getLevelByKey(MinecraftServer server, String key) {
        for (ServerLevel level : server.getAllLevels()) {
            if (getLevelKey(level).equals(key)) {
                return level;
            }
        }
        return null;
    }

    private static File getDataFile(MinecraftServer server) {
        return new File(server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toFile(),
            "data/schedulemc_warehouses.dat");
    }

    /**
     * Gibt alle registrierten Warehouse-Positionen zurück (für Debugging)
     * SICHERHEIT: Deep Copy verhindert externe Modifikation
     */
    public static Map<String, Set<BlockPos>> getAllWarehouses() {
        Map<String, Set<BlockPos>> copy = new HashMap<>();  // NOPMD
        for (Map.Entry<String, Set<BlockPos>> entry : warehouses.entrySet()) {
            copy.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }
        return Collections.unmodifiableMap(copy);
    }
}
