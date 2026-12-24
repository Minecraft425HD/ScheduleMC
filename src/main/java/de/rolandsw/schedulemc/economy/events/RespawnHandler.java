package de.rolandsw.schedulemc.economy.events;

import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.economy.WalletManager;
import de.rolandsw.schedulemc.util.EventHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Respawn-System mit Krankenhausrechnung
 */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID)
public class RespawnHandler {
    
    /** Krankenhaus der Welt; ohne gesetzten Spawn (x == null) bleibt der normale Respawn. */
    private static final class Settings {
        private Integer x;
        private Integer y;
        private Integer z;
        private double fee = 500.0;
    }

    private static final com.google.gson.Gson GSON = new com.google.gson.Gson();
    private static Settings settings;
    private static java.io.File settingsFile;

    private static synchronized Settings settings() {
        java.io.File file = de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_hospital.json");
        if (settings == null || !file.equals(settingsFile)) {
            var loaded = de.rolandsw.schedulemc.util.PersistenceHelper.<Settings>load(file, GSON, Settings.class, "Hospital");
            settings = loaded.hasData() ? loaded.getData() : new Settings();
            settingsFile = file;
        }
        return settings;
    }

    private static void save() {
        de.rolandsw.schedulemc.util.PersistenceHelper.save(settingsFile, GSON, settings, "Hospital");
    }

    /**
     * Setzt Respawn-Position
     */
    public static void setHospitalSpawn(BlockPos pos) {
        Settings current = settings();
        current.x = pos.getX();
        current.y = pos.getY();
        current.z = pos.getZ();
        save();
    }

    /**
     * Gibt die Respawn-Position zurueck, null wenn keine gesetzt ist
     */
    @javax.annotation.Nullable
    public static BlockPos getHospitalSpawn() {
        Settings current = settings();
        return current.x == null || current.y == null || current.z == null
            ? null : new BlockPos(current.x, current.y, current.z);
    }
    
    /**
     * Setzt Krankenhausrechnung
     */
    public static void setHospitalFee(double fee) {
        settings().fee = Math.max(0, fee);
        save();
    }
    
    /**
     * Gibt Krankenhausrechnung zurück
     */
    public static double getHospitalFee() {
        return settings().fee;
    }
    
    /**
     * Bei Tod: Markiere für Krankenhausrechnung
     */
    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        EventHelper.handleServerPlayerLivingEvent(event, player -> {
            // Bargeld überlebt Tod automatisch (ist im WalletManager gespeichert!)
            // Keine Aktion nötig - WalletManager ist UUID-basiert und persistent

            player.displayClientMessage(Component.translatable(
                "event.respawn.death_message"
            ), false);
        });
    }
    
    /**
     * Bei Respawn: Krankenhausrechnung abziehen
     */
    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        EventHelper.handleServerPlayerOnly(event, player -> {
            if (event.isEndConquered()) return; // Nicht bei End-Sieg
        
        // Teleportiere zum Krankenhaus (1 Tick später damit Welt geladen ist)
        BlockPos hospital = getHospitalSpawn();
        if (hospital != null) {
            player.getServer().execute(() -> player.teleportTo(player.serverLevel(),
                hospital.getX() + 0.5, hospital.getY(), hospital.getZ() + 0.5,
                player.getYRot(), player.getXRot()));
        }

        // Hole aktuelles Bargeld aus WalletManager
        double savedBalance = WalletManager.getBalance(player.getUUID());

        // Ziehe Krankenhausrechnung ab
        double newBalance = Math.max(0, savedBalance - getHospitalFee());
        double actualFee = savedBalance - newBalance;

        // Update WalletManager (Geldbörse im Inventar zeigt Wert automatisch in GUI)
        WalletManager.setBalance(player.getUUID(), newBalance);
        
        // Nachricht an Spieler
        if (actualFee > 0) {
            player.displayClientMessage(Component.translatable(
                "event.respawn.hospital_bill",
                de.rolandsw.schedulemc.util.MoneyText.of(getHospitalFee(), 0),
                de.rolandsw.schedulemc.util.MoneyText.of(actualFee, 0),
                de.rolandsw.schedulemc.util.MoneyText.of(newBalance, 0)), false);
        } else {
            player.displayClientMessage(Component.translatable(
                "event.respawn.no_money_treatment",
                de.rolandsw.schedulemc.util.MoneyText.of(getHospitalFee(), 0)), false);
        }

            player.playSound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, 1.0f, 0.5f);
        });
    }
}
