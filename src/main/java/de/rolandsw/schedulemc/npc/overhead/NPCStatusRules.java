package de.rolandsw.schedulemc.npc.overhead;

import de.rolandsw.schedulemc.npc.life.behavior.BehaviorState;
import de.rolandsw.schedulemc.npc.life.core.EmotionState;

/**
 * Welcher Status ueber einem NPC erscheint (rein). Verhalten: nur Schlafen, Flucht/Verstecken, Alarm und Handel
 * (Arbeit, Warten und Gehen bleiben bewusst ohne Anzeige). Emotionen nur als Text und nur die, die den Spieler
 * betreffen: Wut, Angst, Misstrauen.
 */
public final class NPCStatusRules {

    /** Emotionen werden nur Spielern in dieser Naehe angezeigt (Bloecke). */
    public static final double EMOTION_VIEW_DISTANCE = 8.0;

    private NPCStatusRules() {
    }

    public static OverheadStatus forBehavior(BehaviorState state) {
        if (state == null) return null;
        return switch (state) {
            case SLEEPING -> OverheadStatus.SLEEPING;
            case FLEEING, HIDING -> OverheadStatus.FLEEING;
            case ALERTING -> OverheadStatus.ALERTING;
            case TRADING -> OverheadStatus.TRADING;
            default -> null;
        };
    }

    public static OverheadStatus forEmotion(EmotionState emotion, boolean active, double distanceToViewer) {
        if (emotion == null || !active || distanceToViewer > EMOTION_VIEW_DISTANCE) return null;
        return switch (emotion) {
            case ANGRY -> OverheadStatus.EMOTION_ANGRY;
            case FEARFUL -> OverheadStatus.EMOTION_AFRAID;
            case SUSPICIOUS -> OverheadStatus.EMOTION_SUSPICIOUS;
            default -> null;
        };
    }
}
