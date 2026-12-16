package de.rolandsw.schedulemc.npc.events;

/**
 * Zustandsautomat eines Polizisten (rein, ohne Minecraft-Klassen, damit alle Uebergaenge testbar sind).
 *
 * <pre>
 * PATROL  - kein Ziel, normale Patrouille/Wache
 * WARN    - Ziel mit 1-2 Sternen: Verwarnung, Polizist bleibt stehen
 * PURSUE  - Ziel gesehen: verfolgen
 * ARREST  - Ziel in Reichweite: festnehmen
 * SEARCH  - Ziel verloren oder versteckt: Umgebung absuchen
 * COMBAT  - Gegenwehr/Schiessbefehl: Deckung, Flanke, Feuer (Bewegung und Schuesse im {@code PoliceCombatGoal})
 * RETREAT - schwer verletzt: aus der Schusslinie zurueckziehen
 * </pre>
 */
public final class PoliceStateMachine {

    public enum State { PATROL, WARN, PURSUE, ARREST, SEARCH, COMBAT, RETREAT }

    /**
     * @param hasTarget        ein gesuchter Spieler ist erkannt (sichtbar, nicht versteckt)
     * @param targetHidden     das Ziel ist versteckt (Gebaeude ohne Sichtlinie)
     * @param inArrestRange    das Ziel ist in Festnahme-Reichweite
     * @param warnEligible     Verwarnung statt Verfolgung (1-2 Sterne, Option an)
     * @param fledWarning      der Spieler ist der Verwarnung entflohen
     * @param searching        der Polizist sucht gerade
     * @param lostTarget       der Polizist hatte ein Ziel und sieht es nicht mehr
     * @param engage           Kampf ist erlaubt (Gegenwehr oder Schiessbefehl) und das Ziel in Kampfreichweite
     * @param retreat          der Polizist ist schwer verletzt
     */
    public record Input(boolean hasTarget, boolean targetHidden, boolean inArrestRange, boolean warnEligible,
                        boolean fledWarning, boolean searching, boolean lostTarget,
                        boolean engage, boolean retreat) {
    }

    /** Bis zu dieser Entfernung (Bloecke) spricht ein Polizist eine Verwarnung aus. */
    public static final double WARN_DISTANCE = 12.0;

    private PoliceStateMachine() {
    }

    public static State next(Input in) {
        if (!in.hasTarget()) {
            if (in.lostTarget() || in.searching()) return State.SEARCH;
            return State.PATROL;
        }
        if (in.retreat()) return State.RETREAT;
        if (in.targetHidden()) return State.SEARCH;
        if (in.inArrestRange()) return State.ARREST;
        if (in.engage()) return State.COMBAT;
        if (in.warnEligible() && !in.fledWarning()) return State.WARN;
        return State.PURSUE;
    }

    /** Darf der Polizist in diesem Zustand dem Ziel nachlaufen? */
    public static boolean moves(State state) {
        return state == State.PURSUE;
    }
}
