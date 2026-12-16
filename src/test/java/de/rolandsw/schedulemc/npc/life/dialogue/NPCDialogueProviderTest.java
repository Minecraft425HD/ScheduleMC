package de.rolandsw.schedulemc.npc.life.dialogue;

import de.rolandsw.schedulemc.npc.data.NPCType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NPCDialogueProviderTest {

    @Test
    void builtInTreesAreStructurallyValid() {
        NPCDialogueProvider.initialize();
        for (NPCType type : new NPCType[]{NPCType.MERCHANT, NPCType.POLICE, NPCType.CITIZEN}) {
            DialogueTree tree = NPCDialogueProvider.getDialogueForType(type);
            assertNotNull(tree, "tree for " + type);
            assertTrue(tree.validate().isEmpty(), type + ": " + tree.validate());
        }
    }
}
