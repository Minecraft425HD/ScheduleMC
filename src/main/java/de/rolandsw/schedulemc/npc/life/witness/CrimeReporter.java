package de.rolandsw.schedulemc.npc.life.witness;

import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.life.NPCLifeSystemIntegration;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Einziger Einstieg fuer Verbrechen eines Spielers.
 *
 * Pro Tat passiert genau einmal:
 * <ul>
 *   <li>ein {@code CrimeRecord} (Grundlage fuer Geldstrafe und Haft),</li>
 *   <li>die Fahndungssterne,</li>
 *   <li>Zeugenberichte, Geruecht und Ruf (Fraktionen) ueber den {@link WitnessManager}.</li>
 * </ul>
 * Zeugenmeldungen vergeben keine zusaetzlichen Sterne mehr.
 */
public final class CrimeReporter {

    private CrimeReporter() {
    }

    /** Meldet die Tat mit den Standard-Sternen des Typs. */
    public static void commit(ServerPlayer player, CrimeType type, BlockPos location, @Nullable UUID victim) {
        commit(player, type, location, victim, type.getWantedStars());
    }

    /** Radius, in dem ein Polizist die Tat selbst sieht. */
    public static final double POLICE_SIGHT_RADIUS = 20.0;

    /**
     * Fuer Taten, die nur auffallen, wenn jemand hinsieht (Einbruch, Drogenverkauf, Vandalismus ...):
     * Ist Polizei in {@link #POLICE_SIGHT_RADIUS}, gibt es die Sterne sofort. Sonst gibt es nur Record und Zeugen,
     * und die Sterne kommen erst, wenn ein Zeuge die Tat meldet. Ohne Polizei und ohne Zeugen passiert nichts.
     *
     * @return true, wenn die Sterne sofort vergeben wurden
     */
    public static boolean commitIfSeen(ServerPlayer player, CrimeType type, BlockPos location,
                                       @Nullable UUID victim, int stars) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        java.util.List<de.rolandsw.schedulemc.npc.entity.CustomNPCEntity> police = new java.util.ArrayList<>();
        de.rolandsw.schedulemc.npc.events.PoliceAIHandler.getPoliceInRadius(
            location.getCenter(), POLICE_SIGHT_RADIUS, police);
        if (!police.isEmpty()) {
            commit(player, type, location, victim, stars);
            return true;
        }
        WitnessManager witnesses = WitnessManager.getManager(level);
        if (witnesses == null || !witnesses.hasWitnessNear(level, location)) {
            return false; // Niemand hat es gesehen: keine Folgen
        }
        UUID id = player.getUUID();
        CrimeManager.addCrimeRecord(id, type, location);
        if (witnesses != null) {
            var reports = witnesses.registerCrime(player, type, location, level, victim);
            if (!reports.isEmpty()) {
                reports.get(0).setPendingStars(stars);
            }
        }
        NPCLifeSystemIntegration.get(level).onCrimeWitnessed(player, type, location);
        return false;
    }

    /**
     * Meldet die Tat mit eigener Sternzahl (z. B. ein einzelner Schlag = 1 Stern, obwohl der Typ ASSAULT 2 hat).
     *
     * @param stars Sterne, die diese Tat bringt; 0 = nur Record und Zeugen
     */
    public static void commit(ServerPlayer player, CrimeType type, BlockPos location,
                              @Nullable UUID victim, int stars) {
        if (!(player.level() instanceof ServerLevel level)) return;
        UUID id = player.getUUID();
        if (stars > 0) {
            CrimeManager.addWantedLevel(id, stars, level.getDayTime() / 24000L);
        }
        CrimeManager.addCrimeRecord(id, type, location);

        WitnessManager witnesses = WitnessManager.getManager(level);
        if (witnesses != null) {
            witnesses.registerCrime(player, type, location, level, victim);
        }
        NPCLifeSystemIntegration.get(level).onCrimeWitnessed(player, type, location);
    }
}
