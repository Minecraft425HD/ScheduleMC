package de.rolandsw.schedulemc.mission.scenario.engine;

import de.rolandsw.schedulemc.gang.scenario.ObjectiveType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Mission engine")
class ScenarioEngineTest {

    @Test
    @DisplayName("executes every block the mission editor offers")
    void everyBlockHasAHandler() {
        List<ObjectiveType> missing = Arrays.stream(ObjectiveType.values())
                .filter(type -> !ScenarioEngine.isSupported(type))
                .toList();
        assertEquals(List.of(), missing);
    }
}
