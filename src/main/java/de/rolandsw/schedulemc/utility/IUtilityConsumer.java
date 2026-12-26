package de.rolandsw.schedulemc.utility;

/**
 * Interface für BlockEntities die Strom/Wasser verbrauchen
 *
 * BlockEntities die dieses Interface implementieren, melden ihren
 * Aktivitätsstatus an das Utility-System, welches dann den korrekten
 * Verbrauch (aktiv vs. idle) berechnet.
 */
public interface IUtilityConsumer {

    /**
     * Gibt zurück ob dieses BlockEntity gerade aktiv arbeitet.
     *
     * Beispiele:
     * - Grow Light: aktiv wenn eingeschaltet
     * - Trocknungsgestell: aktiv wenn Items zum Trocknen drin sind
     * - Meth-Kessel: aktiv wenn Reaktion läuft
     * - Topf: immer aktiv (konstanter Wasserverbrauch)
     *
     * @return true wenn aktiv (100% Verbrauch), false wenn idle (50% Verbrauch)
     */
    boolean isActivelyConsuming();
}
