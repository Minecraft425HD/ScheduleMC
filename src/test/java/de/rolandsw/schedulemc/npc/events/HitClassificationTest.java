package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.npc.life.witness.CrimeType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Treffer-Klassifizierung (echter Schaden)")
class HitClassificationTest {

    @Test
    void classifiesByRealDamage() {
        assertEquals(CrimeType.THREAT, NPCKnockoutHandler.classifyHit(1.0f, false));
        assertEquals(CrimeType.ASSAULT, NPCKnockoutHandler.classifyHit(3.0f, false));
        assertEquals(CrimeType.AGGRAVATED_ASSAULT, NPCKnockoutHandler.classifyHit(7.0f, false));
    }

    @Test
    void weaponMakesItArmedViolence() {
        assertEquals(CrimeType.ARMED_VIOLENCE, NPCKnockoutHandler.classifyHit(0.5f, true));
    }

    @Test
    void policeAssaultStarsLoweredToFour() {
        assertEquals(4, CrimeType.POLICE_ASSAULT.getWantedStars());
    }
}
