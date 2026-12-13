package de.rolandsw.schedulemc.production.core;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("DrugLaw")
class DrugLawTest {

    @Test
    void tobaccoIsIllegalFrom50Grams() {
        assertFalse(DrugLaw.isIllegal(DrugType.TOBACCO, 49));
        assertTrue(DrugLaw.isIllegal(DrugType.TOBACCO, 50));
    }

    @Test
    void cannabisIsIllegalFrom5Grams() {
        assertFalse(DrugLaw.isIllegal(DrugType.CANNABIS, 4));
        assertTrue(DrugLaw.isIllegal(DrugType.CANNABIS, 5));
    }

    @Test
    void hardDrugsAreIllegalInAnyAmount() {
        for (DrugType t : new DrugType[]{DrugType.COCAINE, DrugType.HEROIN, DrugType.MUSHROOM}) {
            assertTrue(DrugLaw.isIllegal(t, 1), t.name());
        }
    }

    @Test
    void nothingIsIllegalWithZeroGrams() {
        for (DrugType t : DrugType.values()) {
            assertFalse(DrugLaw.isIllegal(t, 0), t.name());
        }
    }

    @Test
    void methLsdAndMdmaAreIllegalInAnyAmount() {
        for (DrugType t : new DrugType[]{DrugType.METH, DrugType.LSD, DrugType.MDMA}) {
            assertTrue(DrugLaw.isIllegal(t, 1), t.name());
            assertFalse(DrugLaw.isLarge(t, 49), t.name());
            assertTrue(DrugLaw.isLarge(t, 50), t.name());
        }
    }

    @Test
    void largeDealsStartAtTenTimesTheLimitButAtLeast50Grams() {
        assertFalse(DrugLaw.isLarge(DrugType.TOBACCO, 499));
        assertTrue(DrugLaw.isLarge(DrugType.TOBACCO, 500));
        assertFalse(DrugLaw.isLarge(DrugType.CANNABIS, 49));
        assertTrue(DrugLaw.isLarge(DrugType.CANNABIS, 50));
        assertFalse(DrugLaw.isLarge(DrugType.COCAINE, 49));
        assertTrue(DrugLaw.isLarge(DrugType.COCAINE, 50));
    }

    @Test
    void onlyCannabisCocaAndPoppyPlantsAreIllegal() {
        assertTrue(DrugLaw.isIllegalPlant("cannabis_indica_plant"));
        assertTrue(DrugLaw.isIllegalPlant("bolivian_coca_plant"));
        assertTrue(DrugLaw.isIllegalPlant("afghan_poppy_plant"));
        assertFalse(DrugLaw.isIllegalPlant("virginia_plant"));
        assertFalse(DrugLaw.isIllegalPlant("arabica_plant"));
        assertFalse(DrugLaw.isIllegalPlant("robusta_plant"));
    }
}
