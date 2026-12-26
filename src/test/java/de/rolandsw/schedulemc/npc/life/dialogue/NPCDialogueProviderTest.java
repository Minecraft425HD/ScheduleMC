package de.rolandsw.schedulemc.npc.life.dialogue;

import de.rolandsw.schedulemc.npc.data.NPCType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NPCDialogueProviderTest {

    @Test
    void typeTreesAreReachableAndHaveNoDeadLinks() {
        for (NPCType type : List.of(NPCType.MERCHANT, NPCType.POLICE, NPCType.CITIZEN, NPCType.DRUG_DEALER)) {
            DialogueTree tree = NPCDialogueProvider.getDialogueForType(type);
            assertTrue(tree.hasTag("global"), type + ": only global trees are offered to NPCs");
            assertEquals(List.of(), tree.validate(), type.toString());
        }
    }
}
