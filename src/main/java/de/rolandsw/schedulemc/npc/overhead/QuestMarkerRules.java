package de.rolandsw.schedulemc.npc.overhead;

import de.rolandsw.schedulemc.npc.data.NPCType;

/** Welcher Quest-Marker ueber einem NPC erscheint (rein). "?" (abgeben) geht vor "!" (annehmen). */
public final class QuestMarkerRules {

    private QuestMarkerRules() {
    }

    /** Nur diese Typen haben einen Dialogbaum und koennen deshalb Quests vergeben (siehe CLAUDE.md: Bank bewusst ohne). */
    public static boolean hasQuestDialogue(NPCType type) {
        return type == NPCType.MERCHANT || type == NPCType.POLICE || type == NPCType.CITIZEN || type == NPCType.DRUG_DEALER;
    }

    /** @return {@code QUEST_READY}, {@code QUEST_AVAILABLE} oder {@code null} */
    public static OverheadStatus marker(NPCType type, boolean questReadyToTurnIn, boolean offerAvailable) {
        if (!hasQuestDialogue(type)) return null;
        if (questReadyToTurnIn) return OverheadStatus.QUEST_READY;
        return offerAvailable ? OverheadStatus.QUEST_AVAILABLE : null;
    }
}
