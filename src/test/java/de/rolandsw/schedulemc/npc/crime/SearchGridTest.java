package de.rolandsw.schedulemc.npc.crime;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SearchGridTest {

    @Test
    void offsetsStayWithinRadiusAndAboveMinimum() {
        for (int i = 0; i < 100; i++) {
            double[] o = SearchGrid.offset(i % 4, 4, 50, (i * 7 % 100) / 100.0, (i * 13 % 100) / 100.0);
            double d = Math.hypot(o[0], o[1]);
            assertThat(d).isBetween(15.0 - 1e-6, 50.0);
        }
    }

    @Test
    void differentSlotsGetDifferentSectors() {
        // 4 Einheiten, Mitte des Sektors: Winkel 45°, 135°, 225°, 315°
        double[] a = SearchGrid.offset(0, 4, 100, 0.5, 0.999);
        double[] b = SearchGrid.offset(2, 4, 100, 0.5, 0.999);
        assertThat(a[0]).isPositive();
        assertThat(a[1]).isPositive();
        assertThat(b[0]).isNegative();
        assertThat(b[1]).isNegative();
    }

    @Test
    void singleUnitCoversFullCircleAndSlotWraps() {
        double[] o = SearchGrid.offset(5, 1, 40, 0.5, 0.0);
        assertThat(Math.hypot(o[0], o[1])).isEqualTo(12.0, org.assertj.core.data.Offset.offset(1e-9));
        double[] w = SearchGrid.offset(4, 4, 100, 0.5, 0.5);
        double[] z = SearchGrid.offset(0, 4, 100, 0.5, 0.5);
        assertThat(w[0]).isEqualTo(z[0], org.assertj.core.data.Offset.offset(1e-9));
    }
}
