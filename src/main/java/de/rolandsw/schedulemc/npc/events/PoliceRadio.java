package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.npc.crime.CrimeThrottle;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Polizeifunk: kurze, gedrosselte Lagemeldungen an den Gesuchten ("Einheit verfolgt Verdaechtigen"),
 * damit er versteht, was die Polizei gerade tut. Je Spieler und Meldungsart hoechstens einmal je Sperrzeit.
 */
public final class PoliceRadio {

    private static final CrimeThrottle THROTTLE = new CrimeThrottle();
    private static final long COOLDOWN_TICKS = 30 * 20L;

    private PoliceRadio() {
    }

    /** @param key Lang-Schluessel der Meldung (zugleich Drosselschluessel) */
    public static void send(ServerPlayer target, String key) {
        if (THROTTLE.tryAcquire(key + ":" + target.getUUID(), target.level().getGameTime(), COOLDOWN_TICKS)) {
            target.sendSystemMessage(Component.translatable(key));
        }
    }
}
