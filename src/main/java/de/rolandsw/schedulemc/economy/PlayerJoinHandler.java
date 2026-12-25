package de.rolandsw.schedulemc.economy;

import de.rolandsw.schedulemc.player.PlayerSettingsManager;
import de.rolandsw.schedulemc.player.PlayerTracker;
import de.rolandsw.schedulemc.player.network.PlayerSettingsNetworkHandler;
import de.rolandsw.schedulemc.player.network.SyncPlayerSettingsPacket;
import de.rolandsw.schedulemc.util.EventHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.util.UUID;

/**
 * Handler für Spieler-Events (Join, Leave)
 *
 * WICHTIG: Verwaltet das VOLLSTÄNDIGE Einfrieren der Welt
 *
 * Wenn kein Spieler online - ALLES friert ein:
 * - Zeit stoppt (doDaylightCycle = false)
 * - Pflanzen wachsen nicht (randomTickSpeed = 0)
 * - Wetter ändert sich nicht (doWeatherCycle = false)
 * - Entities ticken nicht
 *
 * Ist wieder jemand online, gelten die Spielregeln von vorher (siehe {@link WorldFreezeData}).
 */
public class PlayerJoinHandler {

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Erstellt automatisch ein Konto für neue Spieler beim ersten Join
     * Startet auch die Minecraft-Zeit wenn der erste Spieler joined
     *
     * WICHTIG: Verwendet EventPriority.HIGHEST um sicherzustellen, dass Konten
     * erstellt werden BEVOR andere Handler (wie AchievementTracker) darauf zugreifen!
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        EventHelper.handlePlayerJoin(event, player -> {
            UUID uuid = player.getUUID();

            LOGGER.info("=== PLAYER JOIN: {} (UUID: {}) ===", player.getName().getString(), uuid);

            // ✅ MEMORY LEAK PREVENTION: Entferne Offline-Markierung bei Reconnect
            MemoryCleanupManager.markPlayerOnline(uuid);

            // Tutorial: greet new players with their progress
            de.rolandsw.schedulemc.managers.TutorialManager tutorial = de.rolandsw.schedulemc.managers.TutorialManager.getInstance();
            if (tutorial != null) {
                tutorial.onPlayerJoin(player);
            }

            // Konto erstellen falls noch nicht vorhanden
            // createAccount setzt bereits das Startguthaben - kein zusätzlicher deposit nötig!
            boolean hadAccount = EconomyManager.hasAccount(uuid);
            LOGGER.info("Player {} has existing account: {}", player.getName().getString(), hadAccount);

            if (!hadAccount) {
                LOGGER.info("Creating new account for player {} with start balance of {} €",
                    player.getName().getString(), EconomyManager.getStartBalance());
                EconomyManager.createAccount(uuid);
                LOGGER.info("Account created! New balance: {} €", EconomyManager.getBalance(uuid));
            } else {
                LOGGER.info("Player {} already has account with balance: {} €",
                    player.getName().getString(), EconomyManager.getBalance(uuid));
            }

            // Register player in contact tracker for Contacts App
            PlayerTracker.registerPlayer(uuid, player.getName().getString());

            // Synchronisiere Spieler-Einstellungen zum Client
            var settings = PlayerSettingsManager.getSettings(uuid);
            PlayerSettingsNetworkHandler.sendToClient(player, new SyncPlayerSettingsPacket(settings));
            LOGGER.info("Synced player settings to client: Warnings={}, Electricity={} kWh, Water={} L",
                settings.isUtilityWarningsEnabled(),
                settings.getElectricityWarningThreshold(),
                settings.getWaterWarningThreshold());

            // Prüfe ob das der erste Spieler ist
            ServerLevel level = (ServerLevel) player.level();
            int playerCount = level.getServer().getPlayerCount();

            // Wenn das der erste Spieler ist, ENTFRIER die Welt komplett
            if (playerCount == 1) {
                unfreezeWorld(level);
            }

            LOGGER.info("=== PLAYER JOIN COMPLETE: {} ===", player.getName().getString());
        });
    }

    /**
     * Speichert Economy-Daten beim Logout
     * Stoppt auch die Minecraft-Zeit wenn der letzte Spieler den Server verlässt
     */
    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        EventHelper.handlePlayerLogout(event, player -> {
            UUID uuid = player.getUUID();

            // ✅ MEMORY LEAK PREVENTION: Markiere Spieler für Cleanup
            MemoryCleanupManager.markPlayerOffline(uuid);

            // Prüfe ob das der letzte Spieler war
            ServerLevel level = (ServerLevel) player.level();
            int playerCount = level.getServer().getPlayerCount();

            // playerCount ist noch der alte Wert (bevor der Spieler entfernt wird)
            // Wenn nur noch 1 Spieler da ist, ist nach dem Logout keiner mehr da
            if (playerCount == 1) {
                freezeWorld(level);
            }

            // PERFORMANCE: Kein synchrones Speichern beim Logout - IncrementalSaveManager
            // übernimmt die Persistierung über Dirty-Flags automatisch.
            // Vorher: EconomyManager.saveAccounts() blockierte den Main Thread bei jedem Disconnect.
            EconomyManager.markDirty();
        });
    }

    /**
     * Friert die GESAMTE Welt ein wenn keine Spieler online sind
     */
    private void freezeWorld(ServerLevel level) {
        WorldFreezeData.get(level).freeze(level);
        LOGGER.info("World frozen: the last player left (day time {})", level.getDayTime());
    }

    /**
     * Entfriert die Welt wenn der erste Spieler joined
     */
    private void unfreezeWorld(ServerLevel level) {
        WorldFreezeData.get(level).unfreeze(level);
        LOGGER.info("World running: first player joined (day time {})", level.getDayTime());
    }
}
