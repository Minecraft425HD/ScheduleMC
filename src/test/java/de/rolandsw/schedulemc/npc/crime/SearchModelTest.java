package de.rolandsw.schedulemc.npc.crime;

import de.rolandsw.schedulemc.npc.crime.SearchModel.Tuning;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SearchModelTest {

    private static final Tuning D = Tuning.DEFAULT;

    @Test
    void tablesMatchPlan() {
        int[] sight = {20, 30, 45, 60, 90};
        int[] radius = {40, 60, 80, 100, 120};
        int[] max = {60, 90, 120, 150, 180};
        for (int l = 1; l <= 5; l++) {
            assertThat(SearchModel.outOfSightSeconds(l, D)).isEqualTo(sight[l - 1]);
            assertThat(SearchModel.maxRadius(l, D)).isEqualTo(radius[l - 1]);
            assertThat(SearchModel.maxSearchSeconds(l, D)).isEqualTo(max[l - 1]);
        }
    }

    @Test
    void radiusGrowsFromStartToMax() {
        assertThat(SearchModel.radius(3, 0, D)).isEqualTo(15.0);
        assertThat(SearchModel.radius(3, 60, D)).isEqualTo(47.5);
        assertThat(SearchModel.radius(3, 120, D)).isEqualTo(80.0);
        assertThat(SearchModel.radius(3, 9999, D)).isEqualTo(80.0);
        assertThat(SearchModel.radius(3, -5, D)).isEqualTo(15.0);
    }

    @Test
    void needsTimeAndDistance() {
        assertThat(SearchModel.escaped(1, 19, 100, 1.0, D)).isFalse();
        assertThat(SearchModel.escaped(1, 20, 39, 1.0, D)).isFalse();
        assertThat(SearchModel.escaped(1, 20, 40, 1.0, D)).isTrue();
    }

    @Test
    void searchTimeoutEndsSearchRegardlessOfDistance() {
        assertThat(SearchModel.escaped(2, 89, 0, 1.0, D)).isFalse();
        assertThat(SearchModel.escaped(2, 90, 0, 1.0, D)).isTrue();
    }

    @Test
    void noStarsNeverEscapes() {
        assertThat(SearchModel.escaped(0, 999, 999, 1.0, D)).isFalse();
    }

    @Test
    void gangMultiplierScalesTimes() {
        assertThat(SearchModel.escaped(1, 15, 50, 0.75, D)).isTrue();
        assertThat(SearchModel.escaped(1, 15, 50, 1.0, D)).isFalse();
        assertThat(SearchModel.secondsUntilEligible(1, 5, 1.0, D)).isEqualTo(15.0);
        assertThat(SearchModel.secondsUntilEligible(1, 50, 1.0, D)).isEqualTo(0.0);
    }

    @Test
    void tuningScalesTablesAndStartRadius() {
        Tuning t = new Tuning(2.0, 0.5, 1.5, 10.0);
        assertThat(SearchModel.outOfSightSeconds(1, t)).isEqualTo(40.0);
        assertThat(SearchModel.maxRadius(1, t)).isEqualTo(20.0);
        assertThat(SearchModel.maxSearchSeconds(1, t)).isEqualTo(90.0);
        assertThat(SearchModel.radius(1, 0, t)).isEqualTo(10.0);
    }

    @Test
    void maxRadiusNeverBelowStartRadius() {
        Tuning t = new Tuning(1.0, 0.25, 1.0, 50.0);
        assertThat(SearchModel.maxRadius(1, t)).isEqualTo(50.0);
    }

    @Test
    void levelsAreClamped() {
        assertThat(SearchModel.maxRadius(9, D)).isEqualTo(120);
    }
}
