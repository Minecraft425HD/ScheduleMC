package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.npc.events.PoliceCombatRules.Role;
import de.rolandsw.schedulemc.npc.events.PoliceCombatRules.Weapon;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Befehle an Polizisten: wen sie verfolgen ({@code PolicePursuitGoal}) oder bekaempfen ({@code PoliceCombatGoal}) sollen.
 * Die Befehle werden vom {@code PoliceAIHandler} jede Sekunde neu gesetzt; die Goals fuehren sie jeden Tick aus.
 */
public final class PoliceOrders {

    /**
     * Kampfbefehl.
     *
     * @param target  Spieler, gegen den gekaempft wird
     * @param weapon  Waffenklasse des Polizisten
     * @param role    taktische Rolle (Druck, Deckung, Flanke)
     * @param slot    Platz in der Gruppe (bestimmt die Flankenposition)
     * @param retreat der Polizist zieht sich zurueck statt zu kaempfen
     */
    public record Combat(UUID target, Weapon weapon, Role role, int slot, boolean retreat) {
    }

    private static final Map<UUID, UUID> chase = new ConcurrentHashMap<>();
    private static final Map<UUID, Combat> combat = new ConcurrentHashMap<>();

    private PoliceOrders() {
    }

    public static void chase(UUID policeUUID, UUID targetPlayerUUID) {
        chase.put(policeUUID, targetPlayerUUID);
    }

    public static UUID chaseTarget(UUID policeUUID) {
        return chase.get(policeUUID);
    }

    public static void combat(UUID policeUUID, Combat order) {
        combat.put(policeUUID, order);
    }

    public static Combat combatOrder(UUID policeUUID) {
        return combat.get(policeUUID);
    }

    /** Nimmt alle Befehle (Verfolgen und Kaempfen) zurueck. */
    public static void clear(UUID policeUUID) {
        chase.remove(policeUUID);
        combat.remove(policeUUID);
    }

    public static void clearTarget(UUID targetPlayerUUID) {
        chase.values().removeIf(targetPlayerUUID::equals);
        combat.values().removeIf(c -> targetPlayerUUID.equals(c.target()));
    }
}
