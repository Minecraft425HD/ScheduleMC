package de.rolandsw.schedulemc.npc.crime;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SearchModelTest {

    @Test
    void tablesMatchPlan() {
        int[] sight = {20, 30, 45, 60, 90};
        int[] radius = {40, 60, 80, 100, 120};
        int[] max = {60, 90, 120, 150, 180};
        for (int l = 1; l <= 5; l++) {
            assertThat(SearchModel.outOfSightSeconds(l)).isEqualTo(sight[l - 1]);
            assertThat(SearchModel.maxRadius(l)).isEqualTo(radius[l - 1]);
            assertThat(SearchModel.maxSearchSeconds(l)).isEqualTo(max[l - 1]);
        }
    }

    @Test
    void radiusGrowsFromStartToMax() {
        assertThat(SearchModel.radius(3, 0)).isEqualTo(15.0);
        assertThat(SearchModel.radius(3, 60)).isEqualTo(47.5);
        assertThat(SearchModel.radius(3, 120)).isEqualTo(80.0);
        assertThat(SearchModel.radius(3, 9999)).isEqualTo(80.0);
        assertThat(SearchModel.radius(3, -5)).isEqualTo(15.0);
    }

    @Test
    void needsTimeAndDistance() {
        assertThat(SearchModel.escaped(1, 19, 100, 1.0)).isFalse();
        assertThat(SearchModel.escaped(1, 20, 39, 1.0)).isFalse();
        assertThat(SearchModel.escaped(1, 20, 40, 1.0)).isTrue();
    }

    @Test
    void searchTimeoutEndsSearchRegardlessOfDistance() {
        assertThat(SearchModel.escaped(2, 89, 0, 1.0)).isFalse();
        assertThat(SearchModel.escaped(2, 90, 0, 1.0)).isTrue();
    }

    @Test
    void noStarsNeverEscapes() {
        assertThat(SearchModel.escaped(0, 999, 999, 1.0)).isFalse();
    }

    @Test
    void multiplierScalesTimes() {
        assertThat(SearchModel.escaped(1, 15, 50, 0.75)).isTrue();
        assertThat(SearchModel.escaped(1, 15, 50, 1.0)).isFalse();
        assertThat(SearchModel.secondsUntilEligible(1, 5, 1.0)).isEqualTo(15.0);
        assertThat(SearchModel.secondsUntilEligible(1, 50, 1.0)).isEqualTo(0.0);
    }

    @Test
    void levelsAreClamped() {
        assertThat(SearchModel.maxRadius(9)).isEqualTo(120);
    }
}
