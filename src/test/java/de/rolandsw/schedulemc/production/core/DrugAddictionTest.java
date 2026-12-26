package de.rolandsw.schedulemc.production.core;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("DrugAddiction")
class DrugAddictionTest {

    @Test
    void everyDrugCanAddict() {
        for (DrugType t : DrugType.values()) {
            assertTrue(DrugAddiction.gainPerGram(t) > 0, t.name());
            assertTrue(DrugAddiction.maxPreference(t) > 0, t.name());
            assertTrue(DrugAddiction.prevalence(t) > 0, t.name());
            assertTrue(DrugAddiction.afterPurchase(t, 0, 5) > 0, t.name());
        }
    }

    @Test
    void hardDrugsAddictFasterAndHarderThanSoftOnes() {
        assertTrue(DrugAddiction.gainPerGram(DrugType.HEROIN) > DrugAddiction.gainPerGram(DrugType.CANNABIS));
        assertTrue(DrugAddiction.gainPerGram(DrugType.METH) > DrugAddiction.gainPerGram(DrugType.TOBACCO));
        assertTrue(DrugAddiction.maxPreference(DrugType.HEROIN) > DrugAddiction.maxPreference(DrugType.LSD));
        assertEquals(100, DrugAddiction.maxPreference(DrugType.COCAINE));
    }

    @Test
    void purchaseNeverExceedsMaxAndNeverLowers() {
        assertEquals(45, DrugAddiction.afterPurchase(DrugType.LSD, 44, 100));
        assertEquals(45, DrugAddiction.afterPurchase(DrugType.LSD, 45, 100));
        assertEquals(100, DrugAddiction.afterPurchase(DrugType.HEROIN, 99, 1));
        assertEquals(30, DrugAddiction.afterPurchase(DrugType.TOBACCO, 30, 0));
    }

    @Test
    void singleSaleGainIsCapped() {
        assertEquals(DrugAddiction.MAX_GAIN_PER_SALE, DrugAddiction.afterPurchase(DrugType.HEROIN, 0, 100));
    }

    @Test
    void weightedPickCoversAllDrugsAndStaysInRange() {
        java.util.Set<DrugType> seen = java.util.EnumSet.noneOf(DrugType.class);
        for (int i = 0; i < 1000; i++) seen.add(DrugAddiction.pickWeighted(i / 1000.0));
        assertEquals(DrugType.values().length, seen.size());
        assertNotNull(DrugAddiction.pickWeighted(0.9999999));
    }
}
