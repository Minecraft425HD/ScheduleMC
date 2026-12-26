package de.rolandsw.schedulemc.economy;
import de.rolandsw.schedulemc.util.EventHelper;

import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Verwaltet alle Shop-Konten
 * Koordiniert Ticks für 7-Tage-Tracking und Gewinnausschüttungen
 */
@Mod.EventBusSubscriber
public class ShopAccountManager {

    private static final Map<String, ShopAccount> accounts = new ConcurrentHashMap<>();

    /**
     * Holt oder erstellt Shop-Konto
     */
    public static ShopAccount getOrCreateAccount(String shopId) {
        return accounts.computeIfAbsent(shopId, ShopAccount::new);
    }

    /**
     * Gibt Shop-Konto zurück (oder null wenn nicht existiert)
     */
    @Nullable
    public static ShopAccount getAccount(String shopId) {
        return accounts.get(shopId);
    }

    /**
     * Gibt alle Shop-Konten zurück (Read-only View)
     * Optimierung: Keine Kopie mehr, nutzt unmodifiable view
     */
    public static Collection<ShopAccount> getAllAccounts() {
        return Collections.unmodifiableCollection(accounts.values());
    }

    /**
     * Prüft ob Shop-Konto existiert
     */
    public static boolean exists(String shopId) {
        return accounts.containsKey(shopId);
    }

    /**
     * Tickt alle Shop-Konten
     */
    public static void tickAll(Level level) {
        for (ShopAccount account : accounts.values()) {
            account.tick(level);
        }
    }

    /**
     * Server Tick Event - Koordiniert alle Shop-Konten
     */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        EventHelper.handleServerTickEnd(event, server -> {
            if (server.getTickCount() % 20 == 0) {
                // Nur jede Sekunde ticken (20 ticks)
                Level overworld = server.overworld();
                tickAll(overworld);
            }
        });
    }

    /**
     * Gibt Anzahl der Shops zurück
     */
    public static int getShopCount() {
        return accounts.size();
    }

    private static final com.google.gson.Gson GSON = new com.google.gson.Gson();

    private static java.io.File dataFile() {
        return de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_shop_accounts.json");
    }

    @SubscribeEvent
    public static void onServerStarted(net.minecraftforge.event.server.ServerStartedEvent event) {
        java.lang.reflect.Type type = new com.google.gson.reflect.TypeToken<Map<String, ShopAccount>>() {}.getType();
        var loaded = de.rolandsw.schedulemc.util.PersistenceHelper.<Map<String, ShopAccount>>load(dataFile(), GSON, type, "ShopAccounts");
        if (loaded.hasData()) {
            accounts.putAll(loaded.getData());
        }
    }

    /** Sichert mit jedem Welt-Speichern (auch beim Beenden). */
    @SubscribeEvent
    public static void onWorldSave(net.minecraftforge.event.level.LevelEvent.Save event) {
        if (event.getLevel() instanceof Level level && !level.isClientSide() && level.dimension() == Level.OVERWORLD
                && !accounts.isEmpty()) {
            de.rolandsw.schedulemc.util.PersistenceHelper.save(dataFile(), GSON, new java.util.HashMap<>(accounts), "ShopAccounts");
        }
    }

    /** Clears all in-memory data so that the next world does not inherit data of the previous one. */
    public static void resetForNewWorld() {
        accounts.clear();
    }
}
