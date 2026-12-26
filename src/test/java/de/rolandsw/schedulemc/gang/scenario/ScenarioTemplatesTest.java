package de.rolandsw.schedulemc.gang.scenario;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Mission editor templates")
class ScenarioTemplatesTest {

    private static List<MissionScenario> all() {
        return Stream.concat(ScenarioTemplates.getAll().stream(), ScenarioTemplates.getPlayerTemplates().stream()).toList();
    }

    @Test
    @DisplayName("only set parameters their blocks know")
    void parametersExist() {
        List<String> wrong = new ArrayList<>();
        for (MissionScenario scenario : all()) {
            for (ScenarioObjective objective : scenario.getObjectives()) {
                Set<String> known = Stream.of(objective.getType().getParamDefs())
                        .map(ObjectiveType.ParamDef::key).collect(Collectors.toSet());
                for (String key : objective.getParams().keySet()) {
                    if (!known.contains(key)) wrong.add(scenario.getName() + " " + objective.getType() + "." + key);
                }
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    @DisplayName("only refer to blocks that exist")
    void linksResolve() {
        List<String> wrong = new ArrayList<>();
        for (MissionScenario scenario : all()) {
            for (ScenarioObjective objective : scenario.getObjectives()) {
                String next = objective.getNextObjectiveId();
                if (next != null && !next.isEmpty() && scenario.getObjective(next) == null) {
                    wrong.add(scenario.getName() + " " + objective.getId() + " -> " + next);
                }
            }
        }
        assertEquals(List.of(), wrong);
    }
}
