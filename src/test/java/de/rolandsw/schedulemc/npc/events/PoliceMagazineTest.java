package de.rolandsw.schedulemc.npc.events;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PoliceMagazineTest {

    @Test
    void emptyMagazineTriggersReloadAndBlocksFiring() {
        PoliceMagazine m = new PoliceMagazine(PoliceCombatRules.Weapon.PISTOL, 3);
        assertThat(m.canFire(0)).isTrue();
        assertThat(m.shot(0)).isFalse();
        assertThat(m.shot(1)).isFalse();
        assertThat(m.shot(2)).isTrue(); // letzte Patrone: Nachladen beginnt
        long reload = PoliceCombatRules.Weapon.PISTOL.reloadTicks;
        assertThat(m.isReloading(2)).isTrue();
        assertThat(m.canFire(2 + reload - 1)).isFalse();
    }

    @Test
    void reloadRefillsMagazine() {
        PoliceMagazine m = new PoliceMagazine(PoliceCombatRules.Weapon.SMG, 2);
        m.shot(0);
        m.shot(1);
        long done = 1 + PoliceCombatRules.Weapon.SMG.reloadTicks;
        assertThat(m.canFire(done)).isTrue();
        assertThat(m.ammo()).isEqualTo(2);
        assertThat(m.isReloading(done)).isFalse();
    }

    @Test
    void reloadTimesArePositiveForAllWeapons() {
        for (PoliceCombatRules.Weapon w : PoliceCombatRules.Weapon.values()) {
            assertThat(w.reloadTicks).isPositive();
        }
    }
}
