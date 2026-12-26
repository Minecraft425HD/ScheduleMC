package de.rolandsw.schedulemc.npc.overhead;

import de.rolandsw.schedulemc.npc.data.NPCType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class QuestMarkerRulesTest {

    @Test
    void turnInGoesBeforeNewOffer() {
        assertThat(QuestMarkerRules.marker(NPCType.MERCHANT, true, true)).isEqualTo(OverheadStatus.QUEST_READY);
        assertThat(QuestMarkerRules.marker(NPCType.MERCHANT, false, true)).isEqualTo(OverheadStatus.QUEST_AVAILABLE);
        assertThat(QuestMarkerRules.marker(NPCType.MERCHANT, false, false)).isNull();
    }

    @Test
    void npcsWithoutDialogueTreeNeverShowMarkers() {
        assertThat(QuestMarkerRules.marker(NPCType.BANK, true, true)).isNull();
        assertThat(QuestMarkerRules.hasQuestDialogue(NPCType.POLICE)).isTrue();
        assertThat(QuestMarkerRules.hasQuestDialogue(NPCType.CITIZEN)).isTrue();
        assertThat(QuestMarkerRules.hasQuestDialogue(NPCType.DRUG_DEALER)).isTrue();
    }

    @Test
    void shortenCutsAtWordEndAndAddsEllipsis() {
        assertThat(OverheadRules.shorten("Hello there", 50)).isEqualTo("Hello there");
        String cut = OverheadRules.shorten("one two three four five six seven", 15);
        assertThat(cut).endsWith("…").hasSizeLessThanOrEqualTo(15);
        assertThat(cut).isEqualTo("one two three…");
        assertThat(OverheadRules.shorten("x".repeat(300), 20)).hasSize(20).endsWith("…");
        assertThat(OverheadRules.shorten(null, 10)).isEmpty();
    }
}
