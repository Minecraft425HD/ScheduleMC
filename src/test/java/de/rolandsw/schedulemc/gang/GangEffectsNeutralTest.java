package de.rolandsw.schedulemc.gang;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GangEffectsNeutralTest {

    private final UUID loner = UUID.randomUUID();

    @BeforeEach
    void noGangs() {
        GangManager.resetInstance();
    }

    @Test
    void aPlayerWithoutGangHasNoBonus() {
        assertFalse(GangEffects.hasPerk(loner, GangPerk.CRIME_INTIMIDATION));
        assertEquals(1.0, GangEffects.xpMultiplier(loner));
        assertEquals(1.0, GangEffects.saleMultiplier(loner));
        assertEquals(1.0, GangEffects.taxMultiplier(loner));
        assertEquals(5, GangEffects.maxWantedLevel(loner, 5));
    }
}
