package de.rolandsw.schedulemc.npc.overhead;

import de.rolandsw.schedulemc.npc.life.behavior.BehaviorState;
import de.rolandsw.schedulemc.npc.life.core.EmotionState;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NPCStatusRulesTest {

    @Test
    void onlyRelevantBehaviorsShowAStatus() {
        assertThat(NPCStatusRules.forBehavior(BehaviorState.SLEEPING)).isEqualTo(OverheadStatus.SLEEPING);
        assertThat(NPCStatusRules.forBehavior(BehaviorState.FLEEING)).isEqualTo(OverheadStatus.FLEEING);
        assertThat(NPCStatusRules.forBehavior(BehaviorState.HIDING)).isEqualTo(OverheadStatus.FLEEING);
        assertThat(NPCStatusRules.forBehavior(BehaviorState.ALERTING)).isEqualTo(OverheadStatus.ALERTING);
        assertThat(NPCStatusRules.forBehavior(BehaviorState.TRADING)).isEqualTo(OverheadStatus.TRADING);
        // Arbeit, Warten, Gehen: bewusst keine Anzeige
        assertThat(NPCStatusRules.forBehavior(BehaviorState.WORKING)).isNull();
        assertThat(NPCStatusRules.forBehavior(BehaviorState.WAITING)).isNull();
        assertThat(NPCStatusRules.forBehavior(BehaviorState.TRAVELING)).isNull();
        assertThat(NPCStatusRules.forBehavior(null)).isNull();
    }

    @Test
    void emotionsShowOnlyWhenNegativeActiveAndClose() {
        assertThat(NPCStatusRules.forEmotion(EmotionState.ANGRY, true, 3)).isEqualTo(OverheadStatus.EMOTION_ANGRY);
        assertThat(NPCStatusRules.forEmotion(EmotionState.FEARFUL, true, 3)).isEqualTo(OverheadStatus.EMOTION_AFRAID);
        assertThat(NPCStatusRules.forEmotion(EmotionState.SUSPICIOUS, true, 3)).isEqualTo(OverheadStatus.EMOTION_SUSPICIOUS);
        assertThat(NPCStatusRules.forEmotion(EmotionState.HAPPY, true, 3)).isNull();
        assertThat(NPCStatusRules.forEmotion(EmotionState.SAD, true, 3)).isNull();
        assertThat(NPCStatusRules.forEmotion(EmotionState.ANGRY, false, 3)).isNull();
        assertThat(NPCStatusRules.forEmotion(EmotionState.ANGRY, true, NPCStatusRules.EMOTION_VIEW_DISTANCE + 1)).isNull();
    }
}
