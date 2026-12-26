package de.rolandsw.schedulemc.mission.scenario.engine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Laufzustand eines Szenarios (Story-Mission eines Spielers oder Auftrag einer Gang).
 * Reine Daten, wird als JSON gespeichert.
 */
public class ScenarioRun {

    /** Zustand eines gerade aktiven Blocks. */
    public static class BlockState {
        public String blockId;
        /** Ticks seit dem Start des Blocks bzw. seit der ersten Aktion. */
        public int elapsed;
        /** Fortschritt in Ticks, Treffern oder Stueck. */
        public int progress;
        public boolean started;
        public Map<String, String> data = new HashMap<>();

        public BlockState() {
        }

        public BlockState(String blockId) {
            this.blockId = blockId;
        }
    }

    public String key;
    public String scenarioId;
    /** true: Auftrag einer Gang (alle Online-Mitglieder nehmen teil). */
    public boolean gang;
    /** Spieler- oder Gang-UUID. */
    public String ownerId;
    /** ID der Spieler- bzw. Gang-Mission. */
    public String missionId;

    public List<BlockState> active = new ArrayList<>();
    /** Ereigniszaehler seit Beginn (Schluessel wie bei MISSION_TRACKING). */
    public Map<String, Integer> counters = new HashMap<>();
    public Map<String, String> flags = new HashMap<>();
    public Map<String, Integer> loops = new HashMap<>();
    /** Abbruchbedingungen: Schluessel -> Schwelle. */
    public Map<String, Integer> failConditions = new LinkedHashMap<>();
    /** Block, ab dem nach einem Fehlschlag neu begonnen wird. */
    public String checkpoint;
    public int retries;
    /** Restzeit des Missions-Timers in Ticks, -1 = keiner. */
    public int deadline = -1;
    public String deadlineMessage = "";

    /** Laufende Parallel-Aufgabe: ID des PARALLEL_HINT-Blocks. */
    public String parallelBlock;
    public boolean parallelWaitAll = true;

    /** Gespawnte Entities (UUIDs), die mit dem Lauf wieder verschwinden. */
    public List<String> spawned = new ArrayList<>();

    /** Alle Bloecke sind durch, die Mission wartet noch auf ihr Zaehlziel. */
    public boolean finished;
    public int stepsDone;

    public ScenarioRun() {
    }

    public ScenarioRun(String key, String scenarioId, boolean gang, String ownerId, String missionId) {
        this.key = key;
        this.scenarioId = scenarioId;
        this.gang = gang;
        this.ownerId = ownerId;
        this.missionId = missionId;
    }
}
