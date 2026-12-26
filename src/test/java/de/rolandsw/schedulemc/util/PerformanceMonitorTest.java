package de.rolandsw.schedulemc.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit tests for PerformanceMonitor (backs the /perf command). */
class PerformanceMonitorTest {

    @BeforeEach
    void setUp() {
        PerformanceMonitor.setEnabled(true);
        PerformanceMonitor.resetAll();
    }

    @AfterEach
    void tearDown() {
        PerformanceMonitor.resetAll();
        PerformanceMonitor.setEnabled(true);
    }

    @Test
    void recordsCountAverageMinMax() {
        PerformanceMonitor.recordOperation("op", 2_000_000L);
        PerformanceMonitor.recordOperation("op", 4_000_000L);

        PerformanceMonitor.OperationStats s = PerformanceMonitor.getStats("op");
        assertThat(s.getCount()).isEqualTo(2);
        assertThat(s.getAverageMs()).isEqualTo(3.0);
        assertThat(s.getMinMs()).isEqualTo(2.0);
        assertThat(s.getMaxMs()).isEqualTo(4.0);
        assertThat(s.getTotalMs()).isEqualTo(6.0);
    }

    @Test
    void disabledMonitorRecordsNothing() {
        PerformanceMonitor.setEnabled(false);
        PerformanceMonitor.recordOperation("op", 1_000_000L);
        assertThat(PerformanceMonitor.getStats("op")).isNull();
    }

    @Test
    void timerRecordsDurationAndResetClears() throws Exception {
        try (AutoCloseable ignored = PerformanceMonitor.startTimer("timed")) {
            Thread.sleep(2);
        }
        assertThat(PerformanceMonitor.getStats("timed").getCount()).isEqualTo(1);

        PerformanceMonitor.resetAll();
        assertThat(PerformanceMonitor.getAllStats()).isEmpty();
    }
}
