package de.rolandsw.schedulemc.npc.events;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Recognising the wanted vehicle")
class RecognitionRulesTest {

    @Test
    void plateAndPaintDecideHowFarThePoliceSee() {
        assertEquals(RecognitionRules.KNOWN, RecognitionRules.factor(true, true));
        assertEquals(RecognitionRules.DOUBTFUL, RecognitionRules.factor(true, false));
        assertEquals(RecognitionRules.DOUBTFUL, RecognitionRules.factor(false, true));
        assertEquals(RecognitionRules.DISGUISED, RecognitionRules.factor(false, false));
    }
}
