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
    void cannabisUpTo10GramsIsLegal() {
        assertFalse(DrugLaw.isIllegal(DrugType.CANNABIS, 5));
        assertFalse(DrugLaw.isIllegal(DrugType.CANNABIS, 10));
        assertTrue(DrugLaw.isIllegal(DrugType.CANNABIS, 11));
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
        assertFalse(DrugLaw.isLarge(DrugType.CANNABIS, 99));
        assertTrue(DrugLaw.isLarge(DrugType.CANNABIS, 100));
        assertFalse(DrugLaw.isLarge(DrugType.COCAINE, 49));
        assertTrue(DrugLaw.isLarge(DrugType.COCAINE, 50));
    }

    @Test
    void cocaAndPoppyPlantsAreAlwaysIllegalTobaccoAndCoffeeNever() {
        assertTrue(DrugLaw.isIllegalPlant("bolivian_coca_plant"));
        assertTrue(DrugLaw.isIllegalPlant("afghan_poppy_plant"));
        assertFalse(DrugLaw.isIllegalPlant("cannabis_indica_plant"));
        assertFalse(DrugLaw.isIllegalPlant("virginia_plant"));
        assertFalse(DrugLaw.isIllegalPlant("arabica_plant"));
        assertFalse(DrugLaw.isIllegalPlant("robusta_plant"));
    }

    @Test
    void cannabisPlantsAreIllegalFromTen() {
        assertTrue(DrugLaw.isCannabisPlant("cannabis_hybrid_plant"));
        assertFalse(DrugLaw.isCannabisPlant("virginia_plant"));
        assertFalse(DrugLaw.cannabisPlantsIllegal(9));
        assertTrue(DrugLaw.cannabisPlantsIllegal(10));
    }

    @Test
    void intermediatesAreLegalUpTo30() {
        assertTrue(DrugLaw.isIntermediate("coca_paste_bolivian"));
        assertTrue(DrugLaw.isIntermediate("raw_opium"));
        assertFalse(DrugLaw.isIntermediate("cocaine"));
        assertFalse(DrugLaw.isIntermediate("packaged_drug"));
        assertFalse(DrugLaw.intermediatesIllegal(30));
        assertTrue(DrugLaw.intermediatesIllegal(31));
    }

    @Test
    void finishedItemsMapToTheirDrug() {
        assertEquals(DrugType.COCAINE, DrugLaw.rawProductDrug("crack_rock"));
        assertEquals(DrugType.LSD, DrugLaw.rawProductDrug("lsd_blotter"));
        assertEquals(DrugType.MDMA, DrugLaw.rawProductDrug("ecstasy_pill"));
        assertEquals(DrugType.CANNABIS, DrugLaw.rawProductDrug("cured_cannabis_bud"));
        assertEquals(DrugType.MUSHROOM, DrugLaw.rawProductDrug("dried_cubensis"));
        assertNull(DrugLaw.rawProductDrug("coca_paste_bolivian"));
    }
}
