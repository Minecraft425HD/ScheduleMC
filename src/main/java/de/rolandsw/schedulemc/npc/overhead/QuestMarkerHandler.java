package de.rolandsw.schedulemc.npc.overhead;

import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.quest.QuestManager;
import net.minecraft.server.level.ServerPlayer;

/** Ermittelt den Quest-Marker ("!" annehmen, "?" abgeben) eines NPCs fuer einen Spieler; Regeln: {@link QuestMarkerRules}. */
final class QuestMarkerHandler {

    private QuestMarkerHandler() {
    }

    static OverheadStatus markerFor(ServerPlayer player, CustomNPCEntity npc, QuestManager questManager) {
        if (!QuestMarkerRules.hasQuestDialogue(npc.getNpcType())) return null;
        boolean ready = !questManager.getProgress(player)
            .getQuestsReadyToCompleteAt(npc.getNpcData().getNpcUUID()).isEmpty();
        boolean offer = !ready && questManager.hasAvailableOffer(npc, player);
        return QuestMarkerRules.marker(npc.getNpcType(), ready, offer);
    }
}
