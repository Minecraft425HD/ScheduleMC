package de.rolandsw.schedulemc.economy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("RecurringPayment pause / resume")
class RecurringPaymentPauseTest {

    private RecurringPayment payment(long day) {
        return new RecurringPayment(UUID.randomUUID(), UUID.randomUUID(), 50.0, 7, "rent", day);
    }

    @Test
    @DisplayName("new payment is active and due after one interval")
    void newPaymentIsActive() {
        RecurringPayment p = payment(10);
        assertThat(p.isActive()).isTrue();
        assertThat(p.getNextExecutionDay()).isEqualTo(17);
    }

    @Test
    @DisplayName("pause deactivates, resume reactivates and restarts the interval")
    void pauseAndResume() {
        RecurringPayment p = payment(10);
        p.pause();
        assertThat(p.isActive()).isFalse();

        p.resume(30);
        assertThat(p.isActive()).isTrue();
        assertThat(p.getFailureCount()).isZero();
        assertThat(p.getNextExecutionDay()).isEqualTo(37);
    }
}
