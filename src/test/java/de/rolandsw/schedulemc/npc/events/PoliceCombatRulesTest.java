package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.npc.events.PoliceCombatRules.FireMode;
import de.rolandsw.schedulemc.npc.events.PoliceCombatRules.Role;
import de.rolandsw.schedulemc.npc.events.PoliceCombatRules.Weapon;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PoliceCombatRulesTest {

    @Test
    void noShootingWithoutResistanceBelowFiveStars() {
        for (int s = 0; s <= 4; s++) {
            assertThat(PoliceCombatRules.fireMode(s, false, true)).isEqualTo(FireMode.NONE);
        }
    }

    @Test
    void oneStarResistanceMeansRubberRoundsOnly() {
        assertThat(PoliceCombatRules.fireMode(1, true, true)).isEqualTo(FireMode.NON_LETHAL);
        assertThat(PoliceCombatRules.weaponFor(FireMode.NON_LETHAL, 1, 0, false)).isEqualTo(Weapon.RUBBER);
    }

    @Test
    void twoToFourStarsArmedResistanceIsLethalAndFiveIsAlways() {
        for (int s = 2; s <= 4; s++) {
            assertThat(PoliceCombatRules.fireMode(s, true, true)).isEqualTo(FireMode.LETHAL);
        }
        assertThat(PoliceCombatRules.fireMode(5, false, false)).isEqualTo(FireMode.LETHAL);
    }

    @Test
    void unarmedResistanceIsRubberUpToThreeStarsThenLethal() {
        assertThat(PoliceCombatRules.fireMode(1, true, false)).isEqualTo(FireMode.NON_LETHAL);
        assertThat(PoliceCombatRules.fireMode(2, true, false)).isEqualTo(FireMode.NON_LETHAL);
        assertThat(PoliceCombatRules.fireMode(3, true, false)).isEqualTo(FireMode.NON_LETHAL);
        assertThat(PoliceCombatRules.fireMode(4, true, false)).isEqualTo(FireMode.LETHAL);
        assertThat(PoliceCombatRules.fireMode(5, true, false)).isEqualTo(FireMode.LETHAL);
    }

    @Test
    void noArrestAtFiveStarsUnlessCombatDisabled() {
        assertThat(PoliceCombatRules.arrestAllowed(4, true, false)).isTrue();
        assertThat(PoliceCombatRules.arrestAllowed(5, true, false)).isFalse();
        assertThat(PoliceCombatRules.arrestAllowed(5, false, false)).isTrue();
        assertThat(PoliceCombatRules.arrestAllowed(5, true, true)).isTrue();
    }

    @Test
    void weaponsFollowStarTable() {
        assertThat(PoliceCombatRules.weaponFor(FireMode.LETHAL, 2, 0, false)).isEqualTo(Weapon.PISTOL);
        assertThat(PoliceCombatRules.weaponFor(FireMode.LETHAL, 3, 1, false)).isEqualTo(Weapon.SMG);
        assertThat(PoliceCombatRules.weaponFor(FireMode.LETHAL, 4, 1, false)).isEqualTo(Weapon.SHOTGUN);
        assertThat(PoliceCombatRules.weaponFor(FireMode.LETHAL, 5, 0, false)).isEqualTo(Weapon.RIFLE);
        assertThat(PoliceCombatRules.weaponFor(FireMode.LETHAL, 5, 1, true)).isEqualTo(Weapon.RIFLE);
        assertThat(PoliceCombatRules.weaponFor(FireMode.NONE, 3, 0, false)).isNull();
    }

    @Test
    void spreadGrowsWithDistanceAndShrinksWithStarsAndAccuracy() {
        double near = PoliceCombatRules.spread(Weapon.PISTOL, 5, 2, 1.0);
        double far = PoliceCombatRules.spread(Weapon.PISTOL, 25, 2, 1.0);
        assertThat(far).isGreaterThan(near);
        assertThat(PoliceCombatRules.spread(Weapon.PISTOL, 25, 5, 1.0)).isLessThan(far);
        assertThat(PoliceCombatRules.spread(Weapon.PISTOL, 25, 2, 1.5)).isLessThan(far);
        assertThat(PoliceCombatRules.spread(Weapon.SMG, 25, 2, 1.0)).isGreaterThan(far);
        assertThat(PoliceCombatRules.spread(Weapon.SHOTGUN, 9999, 1, 0.1)).isEqualTo(0.6);
    }

    @Test
    void retreatHasHysteresis() {
        assertThat(PoliceCombatRules.shouldRetreat(5, 20, false)).isTrue();   // 25 %
        assertThat(PoliceCombatRules.shouldRetreat(8, 20, false)).isFalse();  // 40 %
        assertThat(PoliceCombatRules.shouldRetreat(8, 20, true)).isTrue();    // noch unter 60 %
        assertThat(PoliceCombatRules.shouldRetreat(13, 20, true)).isFalse();  // 65 %
    }

    @Test
    void rolesDependOnRankAndFlankingOption() {
        assertThat(PoliceCombatRules.roleFor(0, true)).isEqualTo(Role.ENGAGE);
        assertThat(PoliceCombatRules.roleFor(1, true)).isEqualTo(Role.FLANK);
        assertThat(PoliceCombatRules.roleFor(2, true)).isEqualTo(Role.COVER);
        assertThat(PoliceCombatRules.roleFor(1, false)).isEqualTo(Role.COVER);
    }

    @Test
    void flankOffsetsHaveRequestedDistanceAndDifferentSides() {
        double[] left = PoliceCombatRules.flankOffset(0, 0, 14);
        double[] right = PoliceCombatRules.flankOffset(0, 1, 14);
        double[] back = PoliceCombatRules.flankOffset(0, 2, 14);
        assertThat(Math.hypot(left[0], left[1])).isBetween(13.999, 14.001);
        assertThat(left[0] * right[0]).isNegative(); // gegenueberliegende Seiten
        assertThat(back[1]).isNegative();            // Ziel blickt nach +z: hinten ist -z
    }

    @Test
    void swatOnlyFromFourStars() {
        assertThat(PoliceCombatRules.swatUnits(3)).isZero();
        assertThat(PoliceCombatRules.swatUnits(4)).isEqualTo(2);
        assertThat(PoliceCombatRules.swatUnits(5)).isEqualTo(4);
    }
}
