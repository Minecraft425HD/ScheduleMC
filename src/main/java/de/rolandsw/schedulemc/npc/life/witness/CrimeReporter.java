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
 * Ohne Zeugen kein Fahndungsstern (GTA-Prinzip):
 * <ul>
 *   <li>Sieht ein Polizist die Tat (Sichtkegel), gibt es Sterne und {@code CrimeRecord} sofort.</li>
 *   <li>Sehen nur Zeugen sie, ruft ein Zeuge die Polizei (3-6 s); erst wenn der Anruf durch ist, kommen Sterne
 *       und Record. Wird der Zeuge vorher ausgeschaltet, bedroht oder bestochen, passiert nichts.</li>
 *   <li>Sieht niemand etwas, hat die Tat keine Folgen.</li>
 *   <li>{@code commitKnown}: Taten, die das System selbst bemerkt (Alarm, Gefaengnisausbruch, Polizei beteiligt).</li>
 * </ul>
 */
public final class CrimeReporter {

    private CrimeReporter() {
    }

    /** Die Tat mit den Standard-Sternen des Typs. */
    public static boolean commit(ServerPlayer player, CrimeType type, BlockPos location, @Nullable UUID victim) {
        return commit(player, type, location, victim, type.getWantedStars());
    }

    /**
     * Die Tat nach Sicht: Polizei sofort, Zeugen per Anruf, sonst nichts.
     *
     * @param stars Sterne dieser Tat; 0 = nur Record
     * @return true, wenn die Sterne sofort vergeben wurden (Polizei hat es gesehen)
     */
    public static boolean commit(ServerPlayer player, CrimeType type, BlockPos location,
                                 @Nullable UUID victim, int stars) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        if (policeSees(player, level)) {
            applyNow(level, player, type, location, victim, stars, true);
            return true;
        }
        WitnessManager witnesses = WitnessManager.getManager(level);
        if (witnesses == null || !witnesses.hasWitnessNear(level, player)) {
            return false; // Niemand hat es gesehen: keine Folgen
        }
        var reports = witnesses.registerCrime(player, type, location, level, victim);
        for (WitnessReport report : reports) {
            if (report.willCall()) {
                report.carryCrime(stars); // nur ein Bericht je Tat liefert Sterne und Record
                break;
            }
        }
        NPCLifeSystemIntegration.get(level).onCrimeWitnessed(player, type, location);
        return false;
    }

    public static void commitKnown(ServerPlayer player, CrimeType type, BlockPos location, @Nullable UUID victim) {
        commitKnown(player, type, location, victim, type.getWantedStars());
    }

    /** Taten, die das System selbst bemerkt (Alarm, Gefaengnisausbruch, Polizei beteiligt): Folgen sofort. */
    public static void commitKnown(ServerPlayer player, CrimeType type, BlockPos location,
                                   @Nullable UUID victim, int stars) {
        if (!(player.level() instanceof ServerLevel level)) return;
        applyNow(level, player, type, location, victim, stars, false);
    }

    /** Sieht ein Polizist den Spieler (Sichtkegel, Sichtlinie, Tageszeit)? */
    public static boolean policeSees(ServerPlayer player, ServerLevel level) {
        java.util.List<de.rolandsw.schedulemc.npc.entity.CustomNPCEntity> police = new java.util.ArrayList<>();
        de.rolandsw.schedulemc.npc.events.PoliceAIHandler.getPoliceInRadius(
            player.position(), PerceptionRules.DAY_RANGE, police);
        for (var officer : police) {
            if (PerceptionService.canSee(officer, player)) return true;
        }
        return false;
    }

    private static void applyNow(ServerLevel level, ServerPlayer player, CrimeType type, BlockPos location,
                                 @Nullable UUID victim, int stars, boolean policeSaw) {
        UUID id = player.getUUID();
        if (stars > 0) {
            CrimeManager.addWantedLevel(id, stars, level.getDayTime() / 24000L);
        }
        CrimeManager.addCrimeRecord(id, type, location);

        WitnessManager witnesses = WitnessManager.getManager(level);
        if (witnesses != null) {
            // Die Polizei weiss es schon: Zeugen muessen nicht mehr anrufen
            for (WitnessReport report : witnesses.registerCrime(player, type, location, level, victim)) {
                report.cancelCall();
            }
        }
        if (policeSaw) {
            de.rolandsw.schedulemc.npc.crime.evidence.EvidenceManager.initialize(level.getServer())
                .addCaughtInAct(id, location, type.name());
        }
        NPCLifeSystemIntegration.get(level).onCrimeWitnessed(player, type, location);
    }
}
