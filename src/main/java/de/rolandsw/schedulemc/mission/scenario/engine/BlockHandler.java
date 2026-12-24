package de.rolandsw.schedulemc.mission.scenario.engine;

import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Verhalten eines Szenario-Bausteins. Jede Methode hat eine leere Standardvariante;
 * ein Block schliesst sich ab, indem er {@link BlockContext#done()} aufruft.
 */
public interface BlockHandler {

    /** Was der Spieler tun muss (null: nichts anzuzeigen). */
    default net.minecraft.network.chat.MutableComponent hint(BlockContext c) {
        return null;
    }

    /** Einmalig, wenn der Block aktiv wird und mindestens ein Teilnehmer online ist. */
    default void start(BlockContext c) {
    }

    /** Wenn der Block verlassen wird (erledigt, gescheitert oder abgebrochen). */
    default void end(BlockContext c) {
    }

    /** Alle {@link ScenarioEngine#STEP_TICKS} Ticks. */
    default void tick(BlockContext c) {
    }

    /** Rechtsklick auf einen NPC. @return true, wenn der Block den Klick verbraucht hat. */
    default boolean npc(BlockContext c, ServerPlayer player, CustomNPCEntity npc) {
        return false;
    }

    /** Ein Teilnehmer hat ein Lebewesen getoetet. */
    default void kill(BlockContext c, ServerPlayer player, LivingEntity victim, DamageSource source) {
    }

    /** Ein Teilnehmer hat ein Lebewesen verletzt. */
    default void hurt(BlockContext c, ServerPlayer player, LivingEntity victim, DamageSource source) {
    }

    /**
     * Spielereignis eines Teilnehmers.
     *
     * @param key    Art (z.B. "money_earned", "purchase", "phone_message")
     * @param amount Menge
     * @param detail Item-ID, NPC-Name, Schloss-ID o.ae. (kann leer sein)
     */
    default void event(BlockContext c, ServerPlayer player, String key, int amount, String detail) {
    }

    /** Der Spieler hat eine der angebotenen Antworten (0-basiert) angeklickt. */
    default void choose(BlockContext c, ServerPlayer player, int option) {
    }
}
