package de.rolandsw.schedulemc.npc.events;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class PoliceSurrenderTest {

    @Test
    void pushedPlayerWithoutInputCountsAsStill() {
        UUID id = UUID.randomUUID();
        PoliceSurrender.trackMovement(id, 0, 0, false);
        PoliceSurrender.trackMovement(id, 0.5, 0, false); // von Polizisten geschoben
        assertThat(ArrestRules.isStill(PoliceSurrender.speedOf(id), false)).isTrue();
        PoliceSurrender.forget(id);
    }

    @Test
    void walkingWithInputIsNotStill() {
        UUID id = UUID.randomUUID();
        PoliceSurrender.trackMovement(id, 0, 0, true);
        PoliceSurrender.trackMovement(id, 0.2, 0, true);
        assertThat(ArrestRules.isStill(PoliceSurrender.speedOf(id), false)).isFalse();
        PoliceSurrender.forget(id);
    }
}
