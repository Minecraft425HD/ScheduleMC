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
