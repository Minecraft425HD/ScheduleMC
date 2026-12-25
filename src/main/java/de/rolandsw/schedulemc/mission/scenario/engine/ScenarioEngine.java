package de.rolandsw.schedulemc.mission.scenario.engine;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.gang.Gang;
import de.rolandsw.schedulemc.gang.GangManager;
import de.rolandsw.schedulemc.gang.mission.GangMissionManager;
import de.rolandsw.schedulemc.gang.scenario.MissionScenario;
import de.rolandsw.schedulemc.gang.scenario.ObjectiveType;
import de.rolandsw.schedulemc.gang.scenario.ScenarioManager;
import de.rolandsw.schedulemc.gang.scenario.ScenarioObjective;
import de.rolandsw.schedulemc.mission.MissionStatus;
import de.rolandsw.schedulemc.mission.PlayerMission;
import de.rolandsw.schedulemc.mission.PlayerMissionManager;
import de.rolandsw.schedulemc.mission.network.MissionNetworkHandler;
import de.rolandsw.schedulemc.mission.network.MissionWaypointPacket;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nullable;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Fuehrt Szenarien aus dem Missionseditor aus, fuer Story-Missionen einzelner Spieler und
 * fuer Gang-Auftraege. Jeder {@link ObjectiveType} hat einen {@link BlockHandler}.
 */
public final class ScenarioEngine {

    /** Alle wieviel Ticks die aktiven Bloecke geprueft werden. */
    public static final int STEP_TICKS = 10;
    private static final int MAX_CHAIN = 64;
    private static final int MAX_RETRIES = 3;

    private static final Logger LOGGER = LoggerFactory.getLogger(ScenarioEngine.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<ObjectiveType, BlockHandler> HANDLERS = createHandlers();
    private static final Map<String, ScenarioRun> RUNS = new LinkedHashMap<>();

    private static Path saveFile;
    private static boolean dirty;
    private static int tickCounter;

    private ScenarioEngine() {
    }

    private static Map<ObjectiveType, BlockHandler> createHandlers() {
        Map<ObjectiveType, BlockHandler> map = new EnumMap<>(ObjectiveType.class);
        TravelBlocks.register(map);
        InteractionBlocks.register(map);
        CrimeBlocks.register(map);
        CombatBlocks.register(map);
        SocialBlocks.register(map);
        StoryBlocks.register(map);
        return map;
    }

    public static boolean isSupported(ObjectiveType type) {
        return HANDLERS.containsKey(type);
    }

    // ═══════════════════════════════════════════════════════════
    // LEBENSZYKLUS
    // ═══════════════════════════════════════════════════════════

    public static void initialize(Path configDir) {
        RUNS.clear();
        saveFile = configDir.resolve("schedulemc_scenario_runs.json");
        if (!Files.exists(saveFile)) return;
        try {
            Type type = new TypeToken<List<ScenarioRun>>() { }.getType();
            List<ScenarioRun> saved = GSON.fromJson(Files.readString(saveFile), type);
            if (saved != null) saved.forEach(run -> RUNS.put(run.key, run));
        } catch (IOException | com.google.gson.JsonParseException e) {
            LOGGER.error("Failed to load scenario runs", e);
        }
    }

    public static void save() {
        if (saveFile == null) return;
        try {
            dirty = false;
            de.rolandsw.schedulemc.util.DiskWriter.write(saveFile.toFile(),
                    GSON.toJson(new ArrayList<>(RUNS.values())).getBytes(java.nio.charset.StandardCharsets.UTF_8), false,
                    e -> {
                        dirty = true;
                        LOGGER.error("Failed to save scenario runs", e);
                    });
        } catch (IOException e) {
            dirty = true;
            LOGGER.error("Failed to save scenario runs", e);
        }
    }

    public static void shutdown() {
        save();
        RUNS.clear();
        saveFile = null;
    }

    // ═══════════════════════════════════════════════════════════
    // TICK
    // ═══════════════════════════════════════════════════════════

    public static void tick(MinecraftServer server) {
        tickCounter++;
        if (tickCounter % STEP_TICKS != 0) return;
        if (PlayerMissionManager.getInstance() == null || ScenarioManager.getInstance() == null) return;

        syncStoryRuns(server);
        for (ScenarioRun run : new ArrayList<>(RUNS.values())) {
            if (!RUNS.containsKey(run.key) || run.finished) continue;
            MissionScenario scenario = scenario(run);
            if (scenario == null) {
                remove(server, run);
                continue;
            }
            List<ServerPlayer> players = participants(server, run, null);
            if (players.isEmpty()) continue;
            if (run.deadline >= 0) {
                run.deadline -= STEP_TICKS;
                if (run.deadline <= 0) {
                    run.deadline = -1;
                    fail(server, run, scenario, run.deadlineMessage == null || run.deadlineMessage.isEmpty()
                            ? Tx.c("Time is up!") : Tx.c(run.deadlineMessage));
                    continue;
                }
                int seconds = run.deadline / 20;
                if (seconds % 30 == 0 || seconds <= 10) {
                    players.forEach(p -> p.displayClientMessage(Tx.c("Time left: %s s", seconds), true));
                }
            }
            process(server, run, scenario, players, true);
        }
        if (dirty && tickCounter % 1200 < STEP_TICKS) save();
    }

    /** Fuer jede aktive Story-Mission eines Spielers gibt es genau einen Lauf. */
    private static void syncStoryRuns(MinecraftServer server) {
        PlayerMissionManager missions = PlayerMissionManager.getInstance();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            String uuid = player.getStringUUID();
            List<PlayerMission> own = missions.getPlayerMissions(player.getUUID());
            for (ScenarioRun run : new ArrayList<>(RUNS.values())) {
                if (run.gang || !run.ownerId.equals(uuid)) continue;
                PlayerMission mission = find(own, run.missionId);
                if (mission != null && run.finished && mission.getStatus() == MissionStatus.COMPLETED) {
                    claim(player, mission);
                    remove(server, run);
                } else if (mission == null || mission.getStatus() != MissionStatus.ACTIVE) {
                    remove(server, run);
                }
            }
            for (PlayerMission mission : own) {
                if (mission.getStatus() != MissionStatus.ACTIVE) continue;
                MissionScenario scenario = ScenarioManager.getInstance().getScenario(mission.getDefinitionId());
                if (scenario == null || scenario.getMissionType() == null
                        || !scenario.getMissionType().startsWith("STORY_")) continue;
                String key = uuid + "_" + mission.getMissionId();
                if (!RUNS.containsKey(key)) {
                    begin(new ScenarioRun(key, scenario.getId(), false, uuid, mission.getMissionId()), scenario);
                }
            }
        }
    }

    @Nullable
    private static PlayerMission find(List<PlayerMission> missions, String missionId) {
        for (PlayerMission mission : missions) {
            if (mission.getMissionId().equals(missionId)) return mission;
        }
        return null;
    }

    private static void begin(ScenarioRun run, MissionScenario scenario) {
        String start = null;
        for (ScenarioObjective objective : scenario.getObjectives()) {
            if (objective.getType() == ObjectiveType.START) {
                start = objective.getId();
                break;
            }
        }
        if (start == null && !scenario.getObjectives().isEmpty()) start = scenario.getObjectives().get(0).getId();
        if (start != null) run.active.add(new ScenarioRun.BlockState(start));
        RUNS.put(run.key, run);
        dirty = true;
    }

    // ═══════════════════════════════════════════════════════════
    // GANG-AUFTRAEGE
    // ═══════════════════════════════════════════════════════════

    private static String gangKey(UUID gangId, String missionId) {
        return "gang_" + gangId + "_" + missionId;
    }

    public static boolean isGangJobRunning(UUID gangId, String missionId) {
        return RUNS.containsKey(gangKey(gangId, missionId));
    }

    /** Startet den Auftrag. @return false, wenn er schon laeuft oder das Szenario fehlt. */
    public static boolean startGangJob(ServerPlayer starter, UUID gangId, String missionId, String scenarioId) {
        ScenarioManager manager = ScenarioManager.getInstance();
        MissionScenario scenario = manager == null ? null : manager.getScenario(scenarioId);
        if (scenario == null || isGangJobRunning(gangId, missionId)) return false;
        ScenarioRun run = new ScenarioRun(gangKey(gangId, missionId), scenarioId, true, gangId.toString(), missionId);
        run.flags.put("starter", starter.getStringUUID());
        begin(run, scenario);
        List<ServerPlayer> players = participants(starter.server, run, starter);
        players.forEach(p -> p.sendSystemMessage(Tx.c("§6[Gang] %s started the job \"%s\".",
                starter.getGameProfile().getName(), Tx.c(scenario.getName()))));
        process(starter.server, run, scenario, players, false);
        return true;
    }

    /** Verwirft die Laeufe einer Gang, deren Auftrag nicht mehr existiert. */
    public static void stopGangJob(UUID gangId, String missionId) {
        ScenarioRun run = RUNS.get(gangKey(gangId, missionId));
        if (run != null) remove(ServerLifecycleHooks.getCurrentServer(), run);
    }

    // ═══════════════════════════════════════════════════════════
    // ABLAUF
    // ═══════════════════════════════════════════════════════════

    @Nullable
    private static MissionScenario scenario(ScenarioRun run) {
        return ScenarioManager.getInstance().getScenario(run.scenarioId);
    }

    private static List<ServerPlayer> participants(MinecraftServer server, ScenarioRun run,
                                                   @Nullable ServerPlayer first) {
        List<ServerPlayer> result = new ArrayList<>();
        if (first != null) result.add(first);
        if (!run.gang) {
            ServerPlayer owner = server.getPlayerList().getPlayer(UUID.fromString(run.ownerId));
            if (owner != null && owner != first) result.add(owner);
            return result;
        }
        GangManager manager = GangManager.getInstance();
        Gang gang = manager == null ? null : manager.getGang(UUID.fromString(run.ownerId));
        if (gang == null) return result;
        String starter = run.flags.get("starter");
        for (UUID member : gang.getMembers().keySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(member);
            if (player == null || player == first) continue;
            if (member.toString().equals(starter) && first == null) result.add(0, player);
            else result.add(player);
        }
        return result;
    }

    private static boolean takesPart(ScenarioRun run, ServerPlayer player) {
        if (!run.gang) return run.ownerId.equals(player.getStringUUID());
        GangManager manager = GangManager.getInstance();
        UUID gangId = manager == null ? null : manager.getPlayerGangId(player.getUUID());
        return gangId != null && gangId.toString().equals(run.ownerId);
    }

    /** Startet neue Bloecke (und bei {@code tick} die laufenden), bis sich nichts mehr aendert. */
    private static void process(MinecraftServer server, ScenarioRun run, MissionScenario scenario,
                                List<ServerPlayer> players, boolean tick) {
        if (players.isEmpty()) return;
        for (int round = 0; round < MAX_CHAIN; round++) {
            boolean changed = false;
            for (ScenarioRun.BlockState state : new ArrayList<>(run.active)) {
                if (!RUNS.containsKey(run.key) || run.finished || !run.active.contains(state)) continue;
                ScenarioObjective block = scenario.getObjective(state.blockId);
                BlockHandler handler = block == null ? null : HANDLERS.get(block.getType());
                if (handler == null) {
                    run.active.remove(state);
                    changed = true;
                    continue;
                }
                BlockContext context = new BlockContext(server, run, state, block, players);
                try {
                    if (!state.started) {
                        state.started = true;
                        announce(handler, context);
                        handler.start(context);
                    } else if (tick && round == 0) {
                        handler.tick(context);
                    }
                } catch (RuntimeException e) {
                    LOGGER.error("Scenario block {} ({}) failed", block.getType(), state.blockId, e);
                    context.done();
                }
                changed |= apply(context, handler, scenario);
            }
            if (!changed) break;
        }
        if (RUNS.containsKey(run.key) && !run.finished && run.active.isEmpty()) finish(server, run, scenario, players);
        dirty = true;
    }

    private static void announce(BlockHandler handler, BlockContext context) {
        MutableComponent hint = handler.hint(context);
        if (hint == null) return;
        context.players.forEach(p -> p.sendSystemMessage(Tx.c("§e[Mission] §fNext objective: §b%s%s",
                Tx.c(context.block.getType().getRawDisplayName()), Component.literal(" §7- ").append(hint))));
    }

    /** Wertet aus, was der Block in diesem Aufruf beschlossen hat. */
    private static boolean apply(BlockContext context, BlockHandler handler, MissionScenario scenario) {
        ScenarioRun run = context.run;
        switch (context.result) {
            case DONE -> {
                handler.end(context);
                complete(context, scenario);
                return true;
            }
            case JUMP -> {
                handler.end(context);
                endAll(context, scenario);
                run.parallelBlock = null;
                if (context.jumpTarget != null && scenario.getObjective(context.jumpTarget) != null) {
                    run.active.add(new ScenarioRun.BlockState(context.jumpTarget));
                } else {
                    finish(context.server, run, scenario, context.players);
                }
                return true;
            }
            case FAIL -> {
                handler.end(context);
                fail(context.server, run, scenario, context.failReason);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private static void complete(BlockContext context, MissionScenario scenario) {
        ScenarioRun run = context.run;
        ScenarioObjective block = context.block;
        run.active.remove(context.state);
        run.stepsDone++;
        if (run.gang) {
            GangMissionManager manager = GangMissionManager.getInstance();
            if (manager != null) manager.setScenarioProgress(UUID.fromString(run.ownerId), run.missionId, run.stepsDone);
        }

        // Teil einer parallelen Aufgabe?
        if (run.parallelBlock != null) {
            if (run.parallelWaitAll && !run.active.isEmpty()) return;
            endAll(context, scenario);
            block = scenario.getObjective(run.parallelBlock);
            run.parallelBlock = null;
        } else if (block.getType() == ObjectiveType.PARALLEL_HINT) {
            for (String id : block.getParam("parallel_ids").split(",")) {
                if (scenario.getObjective(id.trim()) != null) run.active.add(new ScenarioRun.BlockState(id.trim()));
            }
            if (!run.active.isEmpty()) {
                run.parallelBlock = block.getId();
                run.parallelWaitAll = !"0".equals(block.getParam("wait_all"));
                return;
            }
        }

        String next = block == null ? null : block.getNextObjectiveId();
        if (next != null && !next.isEmpty() && scenario.getObjective(next) != null) {
            run.active.add(new ScenarioRun.BlockState(next));
        } else {
            finish(context.server, run, scenario, context.players);
        }
    }

    private static void endAll(BlockContext context, MissionScenario scenario) {
        for (ScenarioRun.BlockState state : context.run.active) {
            if (state == context.state || !state.started) continue;
            ScenarioObjective block = scenario.getObjective(state.blockId);
            if (block == null) continue;
            BlockHandler handler = HANDLERS.get(block.getType());
            handler.end(new BlockContext(context.server, context.run, state, block, context.players));
        }
        context.run.active.clear();
    }

    private static void fail(MinecraftServer server, ScenarioRun run, MissionScenario scenario,
                             Component reason) {
        List<ServerPlayer> players = participants(server, run, null);
        discardSpawned(server, run);
        run.active.clear();
        run.parallelBlock = null;
        run.deadline = -1;
        if (run.checkpoint != null && run.retries < MAX_RETRIES && scenario.getObjective(run.checkpoint) != null) {
            run.retries++;
            run.active.add(new ScenarioRun.BlockState(run.checkpoint));
            players.forEach(p -> p.sendSystemMessage(Tx.c("§e[Mission] §f%s Back to the checkpoint (%s of %s).",
                    reason, run.retries, MAX_RETRIES)));
            return;
        }
        players.forEach(p -> p.sendSystemMessage(Tx.c("§c[Mission failed] §f%s", reason)));
        RUNS.remove(run.key);
        dirty = true;
        if (run.gang) {
            GangMissionManager manager = GangMissionManager.getInstance();
            if (manager != null) manager.setScenarioProgress(UUID.fromString(run.ownerId), run.missionId, 0);
        } else {
            // Gescheitert heisst beendet (sonst beginnt sie in der naechsten Sekunde von vorn)
            PlayerMissionManager missions = PlayerMissionManager.getInstance();
            for (ServerPlayer player : players) {
                missions.abandonMission(player, run.missionId);
            }
        }
    }

    private static void finish(MinecraftServer server, ScenarioRun run, MissionScenario scenario,
                               List<ServerPlayer> players) {
        discardSpawned(server, run);
        run.active.clear();
        run.parallelBlock = null;
        run.finished = true;
        dirty = true;
        if (run.gang) {
            RUNS.remove(run.key);
            GangMissionManager manager = GangMissionManager.getInstance();
            if (manager != null) manager.completeScenarioJob(UUID.fromString(run.ownerId), run.missionId);
            players.forEach(p -> p.sendSystemMessage(Tx.c(
                    "§a§l[Gang] Job \"%s\" done! §r§fClaim the reward in the gang app.", Tx.c(scenario.getName()))));
            return;
        }
        PlayerMissionManager missions = PlayerMissionManager.getInstance();
        for (ServerPlayer player : players) {
            PlayerMission mission = find(missions.getPlayerMissions(player.getUUID()), run.missionId);
            if (mission == null) continue;
            // Ohne Zaehlbedingung ist mit dem Ende der Kette alles erfuellt
            if (scenario.getObjectives().stream().noneMatch(o -> o.getType() == ObjectiveType.MISSION_TRACKING)) {
                mission.setProgress(mission.getDefinition().getTargetAmount());
            }
            if (mission.getStatus() == MissionStatus.COMPLETED) {
                claim(player, mission);
                RUNS.remove(run.key);
            } else {
                player.sendSystemMessage(Tx.c("§e[Mission] §fAll steps done. Finish the counting goal: %s/%s",
                        mission.getCurrentProgress(), mission.getDefinition().getTargetAmount()));
            }
        }
    }

    private static void claim(ServerPlayer player, PlayerMission mission) {
        if (PlayerMissionManager.getInstance().claimMission(player, mission.getMissionId())) {
            player.sendSystemMessage(Tx.c("§a§l[Mission completed] §r§a%s §f– reward received!",
                    Tx.c(mission.getDefinition().getTitle())));
        }
    }

    private static void remove(@Nullable MinecraftServer server, ScenarioRun run) {
        if (server != null) discardSpawned(server, run);
        RUNS.remove(run.key);
        dirty = true;
    }

    private static void discardSpawned(MinecraftServer server, ScenarioRun run) {
        for (String id : run.spawned) {
            for (ServerLevel level : server.getAllLevels()) {
                Entity entity = level.getEntity(UUID.fromString(id));
                if (entity != null) entity.discard();
            }
        }
        run.spawned.clear();
    }

    /** Ob ein gespawnter Gegner noch zu einem Lauf gehoert (sonst wird er beim Laden entfernt). */
    public static boolean hasRun(String key) {
        return RUNS.containsKey(key);
    }

    // ═══════════════════════════════════════════════════════════
    // EREIGNISSE
    // ═══════════════════════════════════════════════════════════

    private interface Call {
        void on(BlockHandler handler, BlockContext context);
    }

    private static void dispatch(ServerPlayer player, BiConsumer<ScenarioRun, MissionScenario> before, Call call) {
        if (RUNS.isEmpty() || ScenarioManager.getInstance() == null) return;
        for (ScenarioRun run : new ArrayList<>(RUNS.values())) {
            if (!RUNS.containsKey(run.key) || run.finished || !takesPart(run, player)) continue;
            MissionScenario scenario = scenario(run);
            if (scenario == null) continue;
            if (before != null) {
                before.accept(run, scenario);
                if (!RUNS.containsKey(run.key)) continue;
            }
            List<ServerPlayer> players = participants(player.server, run, player);
            boolean changed = false;
            for (ScenarioRun.BlockState state : new ArrayList<>(run.active)) {
                if (!state.started || !run.active.contains(state)) continue;
                ScenarioObjective block = scenario.getObjective(state.blockId);
                if (block == null) continue;
                BlockHandler handler = HANDLERS.get(block.getType());
                BlockContext context = new BlockContext(player.server, run, state, block, players);
                call.on(handler, context);
                changed |= apply(context, handler, scenario);
            }
            if (changed && RUNS.containsKey(run.key) && !run.finished) {
                process(player.server, run, scenario, players, false);
            }
        }
    }

    /** @return true, wenn ein Missionsschritt den Klick verbraucht hat. */
    public static boolean onNpcInteract(ServerPlayer player, CustomNPCEntity npc) {
        boolean[] consumed = {false};
        dispatch(player, null, (handler, context) -> {
            if (!consumed[0]) consumed[0] = handler.npc(context, player, npc);
        });
        return consumed[0];
    }

    public static void onKill(ServerPlayer player, LivingEntity victim, DamageSource source) {
        dispatch(player, null, (handler, context) -> handler.kill(context, player, victim, source));
    }

    public static void onHurt(ServerPlayer player, LivingEntity victim, DamageSource source) {
        dispatch(player, null, (handler, context) -> handler.hurt(context, player, victim, source));
    }

    /** Spielereignis melden; zaehlt auch fuer Bedingungen und Abbruchbedingungen. */
    public static void onEvent(ServerPlayer player, String key, int amount, String detail) {
        dispatch(player, (run, scenario) -> {
            if (amount <= 0) return;
            int count = run.counters.merge(key, amount, Integer::sum);
            Integer limit = run.failConditions.get(key);
            if (limit != null && count >= limit) {
                run.failConditions.remove(key);
                fail(player.server, run, scenario,
                        Tx.c(run.flags.getOrDefault("fail_" + key, "An abort condition was met.")));
            }
        }, (handler, context) -> handler.event(context, player, key, amount, detail));
    }

    public static void choose(ServerPlayer player, int option) {
        dispatch(player, null, (handler, context) -> {
            String choices = context.state.data.get("choices");
            if (choices == null || option < 0 || option >= Integer.parseInt(choices)) return;
            context.state.data.remove("choices");
            handler.choose(context, player, option);
        });
    }

    // ═══════════════════════════════════════════════════════════
    // ABFRAGEN UND HILFEN
    // ═══════════════════════════════════════════════════════════

    /** Zeigt dem Spieler, was in seinen laufenden Missionen zu tun ist. */
    public static void showStatus(ServerPlayer player) {
        boolean any = false;
        for (ScenarioRun run : RUNS.values()) {
            if (!takesPart(run, player)) continue;
            MissionScenario scenario = scenario(run);
            if (scenario == null) continue;
            any = true;
            player.sendSystemMessage(Tx.c("§6=== %s ===", Tx.c(scenario.getName())));
            if (run.flags.containsKey("objectiveText")) {
                player.sendSystemMessage(Tx.c("§6▶ %s", Tx.c(run.flags.get("objectiveText"))));
            }
            if (run.finished) {
                player.sendSystemMessage(Tx.c("§7All steps done."));
                continue;
            }
            for (ScenarioRun.BlockState state : run.active) {
                ScenarioObjective block = scenario.getObjective(state.blockId);
                if (block == null) continue;
                BlockHandler handler = HANDLERS.get(block.getType());
                MutableComponent hint = handler.hint(new BlockContext(player.server, run, state, block,
                        participants(player.server, run, player)));
                if (hint != null) player.sendSystemMessage(Tx.c("§b- %s", hint));
            }
        }
        if (!any) player.sendSystemMessage(Tx.c("§7You have no active mission steps."));
    }

    /** Aktive Bloecke eines Spielers (fuer missionsbasierte Zugriffsrechte). */
    public static List<ScenarioObjective> getActiveObjectivesForPlayer(UUID playerUUID) {
        if (playerUUID == null || ScenarioManager.getInstance() == null) return Collections.emptyList();
        List<ScenarioObjective> objectives = new ArrayList<>();
        for (ScenarioRun run : RUNS.values()) {
            if (run.gang || !run.ownerId.equals(playerUUID.toString())) continue;
            MissionScenario scenario = scenario(run);
            if (scenario == null) continue;
            for (ScenarioRun.BlockState state : run.active) {
                ScenarioObjective block = scenario.getObjective(state.blockId);
                if (block != null) objectives.add(block);
            }
        }
        return objectives;
    }

    public static void sendWaypoint(ServerPlayer player, BlockPos pos, String name) {
        MissionNetworkHandler.sendToPlayer(new MissionWaypointPacket(pos, name), player);
    }

    /** Legt einen NPC lahm wie nach einem Kampf. */
    static void knockOut(CustomNPCEntity npc) {
        npc.getPersistentData().putBoolean("IsKnockedOut", true);
        npc.getPersistentData().putLong("KnockoutDay", npc.level().getDayTime() / 24000);
        npc.getNavigation().stop();
        npc.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Integer.MAX_VALUE, 255, false, false));
        npc.addEffect(new MobEffectInstance(MobEffects.GLOWING, Integer.MAX_VALUE, 0, false, false));
    }
}
