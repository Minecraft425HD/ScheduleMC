package de.rolandsw.schedulemc.npc.events;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ArrestRulesTest {

    @Test
    void stillOrSurrenderedPlayersAreCuffedWithinThreeSeconds() {
        long config = 5 * 20L;
        assertThat(ArrestRules.cuffTicks(config, false, false)).isEqualTo(config);
        assertThat(ArrestRules.cuffTicks(config, true, false)).isEqualTo(60);
        assertThat(ArrestRules.cuffTicks(config, false, true)).isEqualTo(60);
        assertThat(ArrestRules.cuffTicks(40, true, false)).isEqualTo(40); // nie laenger als die Config
    }

    @Test
    void stillnessUsesSpeedThresholdOrSlowness() {
        assertThat(ArrestRules.isStill(0.0, false)).isTrue();
        assertThat(ArrestRules.isStill(0.065, false)).isTrue();   // Schleichen
        assertThat(ArrestRules.isStill(0.215, false)).isFalse();  // Gehen
        assertThat(ArrestRules.isStill(0.28, true)).isTrue();     // verlangsamt (Gummimunition)
    }

    @Test
    void surrenderGivesQuarterOffSentence() {
        assertThat(ArrestRules.fineAfterSurrender(1000, true)).isEqualTo(750.0);
        assertThat(ArrestRules.fineAfterSurrender(1000, false)).isEqualTo(1000.0);
        assertThat(ArrestRules.jailAfterSurrender(200, true)).isEqualTo(150);
        assertThat(ArrestRules.jailAfterSurrender(200, false)).isEqualTo(200);
    }

    @Test
    void surrenderExpiresAndCanBeCancelled() {
        UUID id = UUID.randomUUID();
        assertThat(PoliceSurrender.isSurrendered(id, 0)).isFalse();
        PoliceSurrender.surrender(id, 100);
        assertThat(PoliceSurrender.isSurrendered(id, 100 + ArrestRules.SURRENDER_TICKS - 1)).isTrue();
        assertThat(PoliceSurrender.isSurrendered(id, 100 + ArrestRules.SURRENDER_TICKS)).isFalse();
        PoliceSurrender.surrender(id, 0);
        assertThat(PoliceSurrender.cancel(id)).isTrue();
        assertThat(PoliceSurrender.cancel(id)).isFalse();
    }

    @Test
    void surrenderReportsRemainingTicksAndTracksSpeed() {
        UUID id = UUID.randomUUID();
        assertThat(PoliceSurrender.remainingTicks(id, 0)).isZero();
        PoliceSurrender.surrender(id, 100);
        assertThat(PoliceSurrender.remainingTicks(id, 160)).isEqualTo(ArrestRules.SURRENDER_TICKS - 60);
        PoliceSurrender.trackMovement(id, 0, 0, true);
        PoliceSurrender.trackMovement(id, 3, 4, true);
        assertThat(PoliceSurrender.speedOf(id)).isEqualTo(5.0);
        PoliceSurrender.forget(id);
        assertThat(PoliceSurrender.speedOf(id)).isZero();
        assertThat(PoliceSurrender.remainingTicks(id, 160)).isZero();
    }

    @Test
    void confiscatesAmmoButNotAttachmentsOrFood() {
        assertThat(ConfiscationRules.isAmmoPath("pistol_magazine")).isTrue();
        assertThat(ConfiscationRules.isAmmoPath("shotgun_shells")).isTrue();
        assertThat(ConfiscationRules.isAmmoPath("rifle_ammo")).isTrue();
        assertThat(ConfiscationRules.isAmmoPath("ammo_rubber")).isTrue();
        assertThat(ConfiscationRules.isAmmoPath("silencer")).isFalse();
        assertThat(ConfiscationRules.isAmmoPath("scope")).isFalse();
    }
}
