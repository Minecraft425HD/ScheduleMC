package de.rolandsw.schedulemc.mission.scenario;

import de.rolandsw.schedulemc.gang.scenario.MissionScenario;
import de.rolandsw.schedulemc.gang.scenario.ObjectiveType;
import de.rolandsw.schedulemc.gang.scenario.ScenarioManager;
import de.rolandsw.schedulemc.gang.scenario.ScenarioObjective;
import de.rolandsw.schedulemc.managers.NPCNameRegistry;
import de.rolandsw.schedulemc.mission.MissionStatus;
import de.rolandsw.schedulemc.mission.PlayerMission;
import de.rolandsw.schedulemc.mission.PlayerMissionManager;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tick-basierter Executor fuer STORY_* Spieler-Missionen.
 *
 * Laeuft alle 20 Server-Ticks (= 1 Sekunde) und prueft fuer jeden Spieler
 * mit aktiver STORY-Mission, ob der aktuell ausstehende Szenario-Block
 * abgeschlossen werden kann. Wird aus {@code ScheduleMC.onServerTick()} aufgerufen.
 *
 * Block-Typen mit passiver Erkennung (kein Event erforderlich):
 * - GOTO_LOCATION: Spieler-Position in Radius
 * - GOTO_NPC / TALK_TO_NPC: Naeherung an NPC (delegiert an NPCProximityChecker)
 * - SURVIVE_TIME: Countdown (Spieler muss am Leben bleiben)
 * - PROTECT_NPC: Ueberwacht NPC-HP
 * - GOTO_PLOT: Spieler in Plot-Bereich
 * - COMMENT / PARALLEL_HINT: sofort ueberspringen
 * - START: sofort ueberspringen
 * - REWARD: Mission automatisch abschliessen
 */
public class PlayerMissionScenarioExecutor {

    /** Tickzaehler pro aktiver Player-Mission (fuer zeitbasierte Objectives). */
    private static final Map<String, Integer> TICK_COUNTERS = new ConcurrentHashMap<>();

    /** Aktuell aktiver Objective-Block pro spieler-missionsId. */
    private static final Map<String, String> CURRENT_OBJECTIVE = new ConcurrentHashMap<>();

    /** Laufende Zeitlimits (MISSION_TIMER): verbleibende Sekunden und Meldung beim Ablauf. */
    private static final Map<String, Integer> DEADLINES = new ConcurrentHashMap<>();
    private static final Map<String, String> DEADLINE_MESSAGES = new ConcurrentHashMap<>();

    // Aufruf-Intervall: alle 20 Ticks (1 Sekunde)
    private static int globalTickCounter = 0;
    private static final int TICK_INTERVAL = 20;

    /**
     * Wird von ScheduleMC.onServerTick() aufgerufen.
     */
    public static void tick(MinecraftServer server) {
        globalTickCounter++;
        if (globalTickCounter < TICK_INTERVAL) return;
        globalTickCounter = 0;

        PlayerMissionManager mgr = PlayerMissionManager.getInstance();
        if (mgr == null) return;

        ScenarioManager scenarioManager = ScenarioManager.getInstance();
        if (scenarioManager == null) return;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            List<PlayerMission> missions = mgr.getPlayerMissions(player.getUUID());
            for (PlayerMission mission : missions) {
                if (mission.getStatus() != MissionStatus.ACTIVE) continue;

                // Nur STORY_*-Missionen haben Szenarien
                MissionScenario scenario = scenarioManager.getScenario(mission.getDefinitionId());
                if (scenario == null) continue;
                if (scenario.getMissionType() == null || !scenario.getMissionType().startsWith("STORY_")) continue;

                tickMission(server, player, mission, scenario, mgr);
            }
        }
    }

    // ───────────────────────────────────────────────────────────
    // MISSION TICK
    // ───────────────────────────────────────────────────────────

    /** Bausteine, die der Ablauf ausfuehren kann; alle anderen halten eine Mission an. */
    private static final java.util.Set<ObjectiveType> SUPPORTED = java.util.EnumSet.of(
        ObjectiveType.START, ObjectiveType.COMMENT, ObjectiveType.PARALLEL_HINT, ObjectiveType.SECRET_BLOCK_LIST,
        ObjectiveType.MISSION_INFO, ObjectiveType.MISSION_PREREQ, ObjectiveType.MISSION_TRACKING,
        ObjectiveType.GOTO_LOCATION, ObjectiveType.GOTO_PLOT, ObjectiveType.GOTO_NPC, ObjectiveType.TALK_TO_NPC,
        ObjectiveType.SURVIVE_TIME, ObjectiveType.MISSION_TIMER, ObjectiveType.PROTECT_NPC, ObjectiveType.REWARD,
        ObjectiveType.CONDITION_BRANCH, ObjectiveType.LOOP_REPEAT);

    public static boolean isSupported(ObjectiveType type) {
        return SUPPORTED.contains(type);
    }

    private static void tickMission(MinecraftServer server, ServerPlayer player,
                                    PlayerMission mission, MissionScenario scenario,
                                    PlayerMissionManager mgr) {
        String stateKey = player.getUUID() + "_" + mission.getMissionId();

        // Das Zeitlimit laeuft neben den folgenden Bausteinen weiter
        if (DEADLINES.containsKey(stateKey) && DEADLINES.merge(stateKey, -1, Integer::sum) <= 0) {
            String message = DEADLINE_MESSAGES.getOrDefault(stateKey, "");
            failMission(player, mission, message.isEmpty()
                    ? de.rolandsw.schedulemc.util.Tx.c("Time is up!")
                    : de.rolandsw.schedulemc.util.Tx.c(message));
            return;
        }

        // Aktuellen Objective-Block bestimmen
        String currentObjId = CURRENT_OBJECTIVE.computeIfAbsent(stateKey,
            k -> findStartObjectiveId(scenario));

        if (currentObjId == null) return;

        ScenarioObjective obj = findObjectiveById(scenario, currentObjId);
        if (obj == null) {
            CURRENT_OBJECTIVE.remove(stateKey);
            return;
        }

        boolean advance = evaluateObjective(server, player, mission, obj, stateKey);
        if (advance) {
            advanceToNext(player, mission, scenario, obj, stateKey, mgr);
        }
    }

    // ───────────────────────────────────────────────────────────
    // OBJECTIVE EVALUATION
    // ───────────────────────────────────────────────────────────

    /**
     * Prueft ob ein Objective abgeschlossen ist.
     * @return true wenn zum naechsten Block weitergeschaltet werden soll
     */
    private static boolean evaluateObjective(MinecraftServer server, ServerPlayer player,
                                              PlayerMission mission, ScenarioObjective obj,
                                              String stateKey) {
        ObjectiveType type = obj.getType();
        switch (type) {
            // ── Sofort-Bloecke ─────────────────────────────────
            case START, COMMENT, PARALLEL_HINT, SECRET_BLOCK_LIST, MISSION_INFO, MISSION_PREREQ, MISSION_TRACKING -> { return true; }

            // ── Position / Naeherung ───────────────────────────
            case GOTO_LOCATION -> {
                return checkPlayerNearLocation(player, obj);
            }
            case GOTO_PLOT -> {
                return checkPlayerOnPlot(player, obj);
            }
            case GOTO_NPC, TALK_TO_NPC -> {
                return checkPlayerNearNpc(server, player, obj);
            }

            // ── Zeit-Bloecke ───────────────────────────────────
            case SURVIVE_TIME -> {
                return tickDown(stateKey, parseDuration(obj.getParam("duration"), 30));
            }
            case MISSION_TIMER -> {
                // Startet die Uhr und geht sofort weiter; ablaufen laesst die Mission scheitern
                DEADLINES.put(stateKey, parseDuration(obj.getParam("time_limit"), 60));
                DEADLINE_MESSAGES.put(stateKey, obj.getParam("fail_message"));
                return true;
            }

            // ── NPC-Schutz ────────────────────────────────────
            case PROTECT_NPC -> {
                return checkProtectNpc(server, player, mission, obj, stateKey);
            }

            // ── Belohnung / Abschluss ─────────────────────────
            case REWARD -> {
                // Automatischer Missions-Abschluss wenn REWARD-Block erreicht
                autoComplete(player, mission);
                return false;
            }

            // ── Logik-Bloecke ─────────────────────────────────
            case CONDITION_BRANCH -> {
                // Vereinfacht: immer if_true-Pfad nehmen (vollstaendige Implementierung via Event-Flags)
                return true;
            }
            case LOOP_REPEAT -> {
                int remaining = TICK_COUNTERS.getOrDefault(stateKey + "_loop", 0);
                if (remaining <= 0) {
                    String countStr = obj.getParam("count");
                    remaining = parseDuration(countStr, 1);
                }
                remaining--;
                TICK_COUNTERS.put(stateKey + "_loop", remaining);
                return remaining <= 0;
            }

            // ── Standard: nicht automatisch auswertbar ─────────
            default -> { return false; }
        }
    }

    // ───────────────────────────────────────────────────────────
    // HELPER: Positionspruefung
    // ───────────────────────────────────────────────────────────

    private static boolean checkPlayerNearLocation(ServerPlayer player, ScenarioObjective obj) {
        try {
            double x = Double.parseDouble(obj.getParam("x"));
            double y = Double.parseDouble(obj.getParam("y"));
            double z = Double.parseDouble(obj.getParam("z"));
            double radius = parseDuration(obj.getParam("radius"), 10);

            double dx = player.getX() - x;
            double dy = player.getY() - y;
            double dz = player.getZ() - z;
            return (dx * dx + dy * dy + dz * dz) <= (radius * radius);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** Auf dem gewaehlten Grundstueck (oder im Radius um dessen Mitte). */
    private static boolean checkPlayerOnPlot(ServerPlayer player, ScenarioObjective obj) {
        de.rolandsw.schedulemc.region.PlotRegion plot =
                de.rolandsw.schedulemc.region.PlotManager.getPlot(obj.getParam("plot_id"));
        if (plot == null) return false;
        double radius = parseDuration(obj.getParam("radius"), 5);
        return plot.contains(player.blockPosition())
                || player.blockPosition().distSqr(plot.getCenter()) <= radius * radius;
    }

    private static boolean checkPlayerNearNpc(MinecraftServer server, ServerPlayer player,
                                               ScenarioObjective obj) {
        String npcName = obj.getParam("npc_name");
        if (npcName == null || npcName.isEmpty()) return false;

        Integer entityId = NPCNameRegistry.getEntityId(npcName);
        if (entityId == null) return false;

        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(entityId);
            if (entity instanceof CustomNPCEntity npc) {
                double radius = parseDuration(obj.getParam("radius"), 5);
                double dist = player.distanceTo(npc);
                return dist <= radius;
            }
        }
        return false;
    }

    private static boolean checkProtectNpc(MinecraftServer server, ServerPlayer player,
            PlayerMission mission, ScenarioObjective obj, String stateKey) {
        String npcName = obj.getParam("npc_name");
        int duration = parseDuration(obj.getParam("duration"), 60);

        if (npcName != null && !npcName.isEmpty()) {
            Integer entityId = NPCNameRegistry.getEntityId(npcName);
            if (entityId != null) {
                Entity protectedNpc = null;
                for (ServerLevel level : server.getAllLevels()) {
                    Entity entity = level.getEntity(entityId);
                    if (entity != null) protectedNpc = entity;
                }
                if (protectedNpc == null) {
                    return false; // Chunk nicht geladen: warten statt scheitern
                }
                if (!protectedNpc.isAlive()) {
                    failMission(player, mission, de.rolandsw.schedulemc.util.Tx.c("The NPC to protect was eliminated!"));
                    return false;
                }
            }
        }
        return tickDown(stateKey, duration);
    }

    // ───────────────────────────────────────────────────────────
    // HELPER: Tick-Counter
    // ───────────────────────────────────────────────────────────

    /** Zaehlt einen Sekunden-Counter herunter; gibt true zurueck wenn 0 erreicht. */
    private static boolean tickDown(String stateKey, int totalSeconds) {
        int remaining = TICK_COUNTERS.getOrDefault(stateKey, totalSeconds);
        remaining--;
        if (remaining <= 0) {
            TICK_COUNTERS.remove(stateKey);
            return true;
        }
        TICK_COUNTERS.put(stateKey, remaining);
        return false;
    }

    // ───────────────────────────────────────────────────────────
    // HELPER: Navigation
    // ───────────────────────────────────────────────────────────

    private static void advanceToNext(ServerPlayer player, PlayerMission mission,
                                       MissionScenario scenario, ScenarioObjective current,
                                       String stateKey, PlayerMissionManager _mgr) {
        String nextId = current.getNextObjectiveId();
        TICK_COUNTERS.remove(stateKey);

        if (nextId == null || nextId.isEmpty()) {
            // Kein Nachfolger → Mission-Ende
            autoComplete(player, mission);
            CURRENT_OBJECTIVE.remove(stateKey);
            return;
        }

        ScenarioObjective next = findObjectiveById(scenario, nextId);
        if (next == null) {
            CURRENT_OBJECTIVE.remove(stateKey);
            return;
        }

        CURRENT_OBJECTIVE.put(stateKey, nextId);

        // Spieler-Nachricht mit Ziel-Information
        String label = de.rolandsw.schedulemc.util.Tx.p(player.getUUID(), next.getType().getRawDisplayName());
        String summary = next.getParamSummary();
        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§e[Mission] §fNext objective: §b%s%s", label, (summary.isEmpty() ? "" : " §7(" + summary + ")")));
    }

    private static void autoComplete(ServerPlayer player, PlayerMission mission) {
        PlayerMissionManager mgr = PlayerMissionManager.getInstance();
        if (mgr == null) return;

        // Ohne Zaehlbedingung ist mit dem Ende der Kette alles erfuellt
        MissionScenario scenario = ScenarioManager.getInstance() == null ? null
                : ScenarioManager.getInstance().getScenario(mission.getDefinitionId());
        if (scenario != null && scenario.getObjectives().stream().noneMatch(o -> o.getType() == ObjectiveType.MISSION_TRACKING)) {
            mission.setProgress(mission.getDefinition().getTargetAmount());
        }
        boolean claimed = mgr.claimMission(player, mission.getMissionId());
        if (claimed) {
            player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§a§l[Mission completed] §r§a%s §f– reward received!", mission.getDefinition().getTitle()));
        }
        TICK_COUNTERS.entrySet().removeIf(e -> e.getKey().startsWith(player.getUUID() + "_" + mission.getMissionId()));
        CURRENT_OBJECTIVE.remove(player.getUUID() + "_" + mission.getMissionId());
        DEADLINES.remove(player.getUUID() + "_" + mission.getMissionId());
        DEADLINE_MESSAGES.remove(player.getUUID() + "_" + mission.getMissionId());
    }

    private static void failMission(ServerPlayer player, PlayerMission mission,
                                    net.minecraft.network.chat.Component reason) {
        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§c[Mission failed] §f%s", reason));
        if (mission != null) {
            TICK_COUNTERS.entrySet().removeIf(e -> e.getKey().startsWith(player.getUUID() + "_" + mission.getMissionId()));
            CURRENT_OBJECTIVE.remove(player.getUUID() + "_" + mission.getMissionId());
            DEADLINES.remove(player.getUUID() + "_" + mission.getMissionId());
            DEADLINE_MESSAGES.remove(player.getUUID() + "_" + mission.getMissionId());
            // Gescheitert heisst beendet (sonst beginnt sie in der naechsten Sekunde von vorn)
            PlayerMissionManager mgr = PlayerMissionManager.getInstance();
            if (mgr != null) mgr.abandonMission(player, mission.getMissionId());
        }
    }

    // ───────────────────────────────────────────────────────────
    // HELPER: Scenario-Traversal
    // ───────────────────────────────────────────────────────────

    private static String findStartObjectiveId(MissionScenario scenario) {
        for (ScenarioObjective obj : scenario.getObjectives()) {
            if (obj.getType() == ObjectiveType.START) return obj.getId();
        }
        // Fallback: erstes Objective
        if (!scenario.getObjectives().isEmpty()) return scenario.getObjectives().get(0).getId();
        return null;
    }

    private static ScenarioObjective findObjectiveById(MissionScenario scenario, String id) {
        for (ScenarioObjective obj : scenario.getObjectives()) {
            if (obj.getId().equals(id)) return obj;
        }
        return null;
    }

    private static int parseDuration(String value, int defaultVal) {
        if (value == null || value.isEmpty()) return defaultVal;
        try { return Integer.parseInt(value); } catch (NumberFormatException e) { return defaultVal; }
    }

    /**
     * Bereinigt State fuer einen Spieler (beim Logout / Mission-Abandon).
     */
    public static void clearPlayerState(UUID playerUUID) {
        String prefix = playerUUID.toString();
        TICK_COUNTERS.entrySet().removeIf(e -> e.getKey().startsWith(prefix));
        CURRENT_OBJECTIVE.entrySet().removeIf(e -> e.getKey().startsWith(prefix));
        DEADLINES.keySet().removeIf(k -> k.startsWith(prefix));
        DEADLINE_MESSAGES.keySet().removeIf(k -> k.startsWith(prefix));
    }

    /**
     * Liefert alle aktuell aktiven Objective-Blöcke eines Spielers.
     * Wird u.a. für temporäre missionsbasierte Zugriffsregeln verwendet.
     */
    public static List<ScenarioObjective> getActiveObjectivesForPlayer(UUID playerUUID) {
        if (playerUUID == null) {
            return Collections.emptyList();
        }

        PlayerMissionManager missionManager = PlayerMissionManager.getInstance();
        ScenarioManager scenarioManager = ScenarioManager.getInstance();
        if (missionManager == null || scenarioManager == null) {
            return Collections.emptyList();
        }

        String prefix = playerUUID + "_";
        List<ScenarioObjective> objectives = new ArrayList<>();

        for (Map.Entry<String, String> entry : CURRENT_OBJECTIVE.entrySet()) {
            String stateKey = entry.getKey();
            if (!stateKey.startsWith(prefix)) continue;

            String missionId = stateKey.substring(prefix.length());
            PlayerMission mission = missionManager.getPlayerMissions(playerUUID).stream()
                .filter(m -> m.getMissionId().equals(missionId) && m.getStatus() == MissionStatus.ACTIVE)
                .findFirst()
                .orElse(null);
            if (mission == null) continue;

            MissionScenario scenario = scenarioManager.getScenario(mission.getDefinitionId());
            if (scenario == null) continue;

            ScenarioObjective objective = findObjectiveById(scenario, entry.getValue());
            if (objective != null) {
                objectives.add(objective);
            }
        }

        return objectives;
    }
}
