package de.rolandsw.schedulemc.mission.scenario.engine;

import de.rolandsw.schedulemc.gang.scenario.ObjectiveType;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Map;

/** Kampf und Ueberleben. */
final class CombatBlocks {

    static final String RUN_TAG = "ScheduleMCScenario";

    private CombatBlocks() {
    }

    static void register(Map<ObjectiveType, BlockHandler> map) {
        // ── Kampf ─────────────────────────────────────────────
        map.put(ObjectiveType.KILL_MOBS, Step
                .of(c -> Tx.c("Defeat %s x %s.", c.num("count", 5), enemyName(c)))
                .onStart(c -> spawnWave(c, c.num("count", 5)))
                .onTick(c -> refill(c, c.num("count", 5)))
                .onKill((c, p, victim, source) -> {
                    if (victim.getType() == enemy(c)) countUp(c, p, c.num("count", 5));
                }));

        map.put(ObjectiveType.MELEE_FIGHT, Step
                .of(c -> Tx.c("Defeat %s x %s in close combat.", c.num("count", 5), enemyName(c)))
                .onStart(c -> spawnWave(c, c.num("count", 5)))
                .onTick(c -> refill(c, c.num("count", 5)))
                .onKill((c, p, victim, source) -> {
                    if (victim.getType() == enemy(c) && source.getDirectEntity() == p) {
                        countUp(c, p, c.num("count", 5));
                    }
                }));

        map.put(ObjectiveType.KILL_WITH_WEAPON, Step
                .of(c -> Tx.c("Defeat %s enemies while holding %s.", c.num("count", 5),
                        InteractionBlocks.itemName(c.str("weapon_id"))))
                .onStart(c -> {
                    InteractionBlocks.requireItem(c, "weapon_id");
                    spawnWave(c, c.num("count", 5));
                })
                .onTick(c -> refill(c, c.num("count", 5)))
                .onKill((c, p, victim, source) -> {
                    if (victim instanceof Mob && p.getMainHandItem().is(BlockContext.item(c.str("weapon_id")))) {
                        countUp(c, p, c.num("count", 5));
                    }
                }));

        map.put(ObjectiveType.HEADSHOT, Step
                .of(c -> Tx.c("Score %s headshots.", c.num("count", 3)))
                .onStart(c -> spawnWave(c, c.num("count", 3)))
                .onTick(c -> refill(c, c.num("count", 3)))
                .onHurt((c, p, victim, source) -> {
                    if (source.getDirectEntity() instanceof Projectile shot
                            && shot.getY() >= victim.getY() + victim.getBbHeight() * 0.75) {
                        countUp(c, p, c.num("count", 3));
                    }
                }));

        map.put(ObjectiveType.SUPPRESS_AREA, Step
                .of(c -> Tx.c("Keep shooting at %s for %s seconds.", c.plotName("plot_id"), c.num("duration", 60)))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .onEvent((c, p, key, amount, detail) -> {
                    if (key.equals("shot") && c.onPlot(p, "plot_id", 24)) {
                        c.state.data.put("shot", String.valueOf(p.level().getGameTime()));
                    }
                })
                .hold(c -> c.ticks("duration", 60), (c, p) -> c.onPlot(p, "plot_id", 24)
                        && p.level().getGameTime() - Long.parseLong(c.state.data.getOrDefault("shot", "-1000")) <= 60,
                        false));

        map.put(ObjectiveType.FIGHT_NPC, knockoutNpc("Knock out %s."));
        map.put(ObjectiveType.ELIMINATE_RIVAL, knockoutNpc("Eliminate the rival %s (knock them out)."));

        map.put(ObjectiveType.CAPTURE_ENEMY, Step
                .of(c -> Tx.c("Knock out %s, then right-click to capture them.", c.npcName("npc_name")))
                .onStart(c -> makeVulnerable(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    if (!npc.getPersistentData().getBoolean("IsKnockedOut")) {
                        p.sendSystemMessage(Tx.c("§cKnock them out first."));
                        return false;
                    }
                    p.sendSystemMessage(Tx.c("§a%s is captured.", npc.getNpcName()));
                    return true;
                })
                .onEnd(c -> protect(c, "npc_name")));

        // Gebiet halten, waehrend Wellen angreifen
        map.put(ObjectiveType.DEFEND_AREA, defend(c -> 3, "Defend %s for %s seconds."));
        map.put(ObjectiveType.GANG_FIGHT, defend(c -> 2 + c.difficulty(), "Gang fight: hold %s for %s seconds."));

        map.put(ObjectiveType.AMBUSH, Step
                .of(c -> Tx.c("Go to %s and defeat the ambush (%s x %s).", c.plotName("plot_id"), c.num("count", 3),
                        enemyName(c)))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .onTick(c -> {
                    if (!c.state.data.containsKey("sprung")) {
                        for (ServerPlayer p : c.players) {
                            if (c.onPlot(p, "plot_id", 8)) {
                                c.state.data.put("sprung", "1");
                                c.tell("§cAmbush!");
                                spawn(c, enemy(c), p.blockPosition(), c.num("count", 3), 6, false);
                                if (p.level().getDifficulty() == Difficulty.PEACEFUL) c.done();
                                return;
                            }
                        }
                    } else if (c.aliveSpawned() == 0) {
                        c.done();
                    }
                }));

        map.put(ObjectiveType.PROTECT_NPC, Step
                .of(c -> Tx.c("Protect %s for %s seconds.", c.npcName("npc_name"), c.num("duration", 120)))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .onTick(c -> {
                    CustomNPCEntity npc = c.findNpc("npc_name");
                    if (npc == null) return; // Chunk nicht geladen: warten statt scheitern
                    if (!npc.isAlive() || npc.getPersistentData().getBoolean("IsKnockedOut")) {
                        c.fail("The NPC to protect was eliminated!");
                        return;
                    }
                    c.state.progress += ScenarioEngine.STEP_TICKS;
                    c.players.forEach(p -> c.progressBar(p, c.state.progress, c.ticks("duration", 120)));
                    if (c.state.progress >= c.ticks("duration", 120)) c.done();
                }));

        // ── Ueberleben ────────────────────────────────────────
        map.put(ObjectiveType.SURVIVE_TIME, Step
                .of(c -> Tx.c("Stay alive for %s seconds.", c.num("duration", 60)))
                .onEvent((c, p, key, amount, detail) -> {
                    if (key.equals("player_died")) c.fail("You died.");
                })
                .hold(c -> c.ticks("duration", 60), (c, p) -> p.isAlive(), false));

        map.put(ObjectiveType.ESCAPE_ZONE, Step
                .of(c -> Tx.c("Get at least %s blocks away from %s.", c.num("radius", 50),
                        c.hasPlot("plot_id") ? c.plotName("plot_id") : Tx.c("here")))
                .onStart(c -> {
                    PlotRegion plot = c.plot("plot_id");
                    BlockPos from = plot != null ? plot.getCenter() : c.leader().blockPosition();
                    c.state.data.put("from", String.valueOf(from.asLong()));
                })
                .until((c, p) -> BlockContext.horizontalDistanceSqr(p.blockPosition(),
                        BlockPos.of(Long.parseLong(c.state.data.get("from"))))
                        >= (double) c.num("radius", 50) * c.num("radius", 50)));

        map.put(ObjectiveType.EVADE_POLICE, Step
                .of(c -> Tx.c("Evade the police for %s seconds.", c.num("duration", 120)))
                .onStart(c -> {
                    for (ServerPlayer p : c.players) {
                        int missing = Math.min(5, c.num("wanted_level", 2))
                                - CrimeManager.getWantedLevel(p.getUUID());
                        if (missing > 0) CrimeBlocks.wanted(c, p, missing);
                    }
                })
                .onEvent((c, p, key, amount, detail) -> {
                    if (key.equals("arrested")) c.fail("You were arrested.");
                })
                .onTick(c -> {
                    c.state.progress += ScenarioEngine.STEP_TICKS;
                    boolean clean = c.players.stream().allMatch(p -> CrimeManager.getWantedLevel(p.getUUID()) == 0);
                    c.players.forEach(p -> c.progressBar(p, c.state.progress, c.ticks("duration", 120)));
                    if (clean || c.state.progress >= c.ticks("duration", 120)) c.done();
                }));

        map.put(ObjectiveType.HIDE_FROM_POLICE, Step
                .of(c -> Tx.c("Hide at %s for %s seconds.", c.plotName("plot_id"), c.num("duration", 90)))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .onEvent((c, p, key, amount, detail) -> {
                    if (key.equals("arrested")) c.fail("You were arrested.");
                })
                .hold(c -> c.ticks("duration", 90),
                        (c, p) -> c.onPlot(p, "plot_id", 4) && !CrimeBlocks.policeNear(p, 8), true));

        map.put(ObjectiveType.LOSE_WANTED, Step
                .of(c -> Tx.c("Lower your wanted level to %s.", c.num("target_level", 0)))
                .until((c, p) -> CrimeManager.getWantedLevel(p.getUUID()) <= c.num("target_level", 0)));

        map.put(ObjectiveType.HEAL_TO_FULL, Step
                .of(c -> Tx.c("Heal yourself to %s hearts.", c.num("min_hearts", 10)))
                .until((c, p) -> p.getHealth() >= Math.min(p.getMaxHealth(), c.num("min_hearts", 10) * 2)));

        map.put(ObjectiveType.AVOID_DETECTION, Step
                .of(c -> Tx.c("Stay unseen by the police at %s for %s seconds.", c.plotName("plot_id"),
                        c.num("duration", 60)))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .hold(c -> c.ticks("duration", 60),
                        (c, p) -> c.onPlot(p, "plot_id", 8) && !CrimeBlocks.policeNear(p, 12), true));

        map.put(ObjectiveType.SURVIVE_WITH_HP, Step
                .of(c -> Tx.c("Keep at least %s%% health for %s seconds.", c.num("min_hp_percent", 50),
                        c.num("duration", 120)))
                .hold(c -> c.ticks("duration", 120),
                        (c, p) -> p.getHealth() >= p.getMaxHealth() * c.num("min_hp_percent", 50) / 100F, true));

        map.put(ObjectiveType.TAKE_COVER, Step
                .of(c -> Tx.c("Take cover at %s and sneak for %s seconds.", c.plotName("plot_id"),
                        c.num("duration", 30)))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .hold(c -> c.ticks("duration", 30), (c, p) -> c.onPlot(p, "plot_id", 4) && p.isShiftKeyDown(), true));

        map.put(ObjectiveType.OUTRUN_VEHICLE, Step
                .of(c -> Tx.c("Drive 150 blocks away within %s seconds to shake off your pursuers.",
                        c.num("time_limit", 90)))
                .onStart(c -> c.state.data.put("from", String.valueOf(c.leader().blockPosition().asLong())))
                .onTick(c -> {
                    BlockPos from = BlockPos.of(Long.parseLong(c.state.data.get("from")));
                    for (ServerPlayer p : c.players) {
                        if (TravelBlocks.driving(c, p)
                                && BlockContext.horizontalDistanceSqr(p.blockPosition(), from) >= 150 * 150) {
                            c.done();
                            return;
                        }
                    }
                    c.state.elapsed += ScenarioEngine.STEP_TICKS;
                    int left = c.ticks("time_limit", 90) - c.state.elapsed;
                    if (left <= 0) c.fail("Your pursuers caught up with you.");
                    else c.players.forEach(p -> c.actionBar(p, "Time left: %s s", left / 20));
                }));
    }

    // ═══════════════════════════════════════════════════════════
    // HILFEN
    // ═══════════════════════════════════════════════════════════

    private static Step knockoutNpc(String hint) {
        return Step
                .of(c -> Tx.c(hint, c.npcName("npc_name")))
                .onStart(c -> makeVulnerable(c, "npc_name"))
                .onTick(c -> {
                    CustomNPCEntity npc = c.findNpc("npc_name");
                    if (npc != null) {
                        npc.setMissionVulnerable(true);
                        if (npc.getPersistentData().getBoolean("IsKnockedOut")) c.done();
                    }
                })
                .onEnd(c -> protect(c, "npc_name"));
    }

    private static void protect(BlockContext c, String key) {
        CustomNPCEntity npc = c.findNpc(key);
        if (npc != null) npc.setMissionVulnerable(false);
    }

    private static void makeVulnerable(BlockContext c, String key) {
        CustomNPCEntity npc = c.findNpc(key);
        if (npc != null) {
            npc.setMissionVulnerable(true);
            TravelBlocks.waypoint(c, npc.blockPosition());
        }
    }

    private static Step defend(java.util.function.Function<BlockContext, Integer> waveSize, String hint) {
        return Step
                .of(c -> Tx.c(hint, c.plotName("plot_id"), c.num("duration", 180)))
                .onStart(c -> {
                    TravelBlocks.waypointPlot(c, "plot_id");
                    // Ohne Grundstueck wird die Stelle verteidigt, an der man steht
                    c.state.data.put("center", String.valueOf(c.leader().blockPosition().asLong()));
                })
                .onTick(c -> {
                    int needed = c.ticks("duration", 180);
                    ServerPlayer defender = null;
                    for (ServerPlayer p : c.players) {
                        boolean there = c.hasPlot("plot_id") ? c.onPlot(p, "plot_id", 8)
                                : c.near(p, BlockPos.of(Long.parseLong(c.state.data.get("center"))), 16);
                        if (there && p.isAlive()) {
                            defender = p;
                            break;
                        }
                    }
                    if (defender == null) {
                        if (c.state.progress == 0) return;
                        c.state.elapsed += ScenarioEngine.STEP_TICKS;
                        if (c.state.elapsed > 200) c.fail("You abandoned the area.");
                        else c.players.forEach(p -> c.actionBar(p, "§cReturn to the area!"));
                        return;
                    }
                    c.state.elapsed = 0;
                    if (c.state.progress % 400 == 0) {
                        spawn(c, EntityType.ZOMBIE, defender.blockPosition(), waveSize.apply(c), 8, false);
                    }
                    c.state.progress += ScenarioEngine.STEP_TICKS;
                    c.progressBar(defender, c.state.progress, needed);
                    if (c.state.progress >= needed) c.done();
                });
    }

    private static void countUp(BlockContext c, ServerPlayer player, int needed) {
        c.state.progress++;
        c.actionBar(player, "%s: %s/%s", Tx.c(c.block.getType().getRawDisplayName()), c.state.progress, needed);
        if (c.state.progress >= needed) c.done();
    }

    static EntityType<?> enemy(BlockContext c) {
        String name = c.str("entity_type", "zombie");
        ResourceLocation id = ResourceLocation.tryParse(name.contains(":") ? name : "minecraft:" + name);
        return id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)
                ? BuiltInRegistries.ENTITY_TYPE.get(id) : EntityType.ZOMBIE;
    }

    private static Object enemyName(BlockContext c) {
        return enemy(c).getDescription();
    }

    private static void spawnWave(BlockContext c, int count) {
        ServerPlayer leader = c.leader();
        if (leader.level().getDifficulty() == Difficulty.PEACEFUL) {
            c.tell("§7There are no enemies on peaceful. This step is skipped.");
            c.done();
            return;
        }
        spawn(c, enemy(c), leader.blockPosition(), count, 8, false);
    }

    /** Sorgt dafuer, dass genug Gegner da sind, falls welche verschwunden sind. */
    private static void refill(BlockContext c, int needed) {
        c.state.elapsed += ScenarioEngine.STEP_TICKS;
        if (c.state.elapsed < 200) return;
        c.state.elapsed = 0;
        int missing = needed - c.state.progress - c.aliveSpawned();
        if (missing > 0 && c.leader().level().getDifficulty() != Difficulty.PEACEFUL) {
            spawn(c, enemy(c), c.leader().blockPosition(), missing, 8, false);
        }
    }

    /**
     * Spawnt Gegner rund um {@code center}. Sie verschwinden mit dem Lauf.
     *
     * @param guards true: unbewegliche Wachposten
     */
    static void spawn(BlockContext c, EntityType<?> type, BlockPos center, int count, int radius, boolean guards) {
        ServerPlayer leader = c.leader();
        if (leader == null) return;
        ServerLevel level = leader.serverLevel();
        RandomSource random = level.getRandom();
        for (int i = 0; i < Math.min(count, 20); i++) {
            BlockPos pos = spot(level, center, radius, random);
            var entity = type.create(level);
            if (entity == null) return;
            entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360, 0);
            entity.getPersistentData().putString(RUN_TAG, c.run.key);
            if (entity instanceof Mob mob) {
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
                mob.setPersistenceRequired();
                // Zombies und Skelette sollen nicht in der Sonne verbrennen
                if (mob.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                    mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    mob.setDropChance(EquipmentSlot.HEAD, 0F);
                }
                if (guards) {
                    mob.setNoAi(true);
                    mob.setInvulnerable(true);
                } else {
                    mob.setTarget(leader);
                }
            }
            level.addFreshEntity((net.minecraft.world.entity.Entity) entity);
            c.run.spawned.add(entity.getUUID().toString());
        }
    }

    /** Freie Stelle auf Hoehe des Zentrums (auch in Gebaeuden), sonst an der Oberflaeche. */
    private static BlockPos spot(ServerLevel level, BlockPos center, int radius, RandomSource random) {
        for (int attempt = 0; attempt < 24; attempt++) {
            int dx = random.nextInt(radius * 2 + 1) - radius;
            int dz = random.nextInt(radius * 2 + 1) - radius;
            if (dx * dx + dz * dz < 9) continue;
            for (int dy = 1; dy >= -3; dy--) {
                BlockPos pos = center.offset(dx, dy, dz);
                if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                        && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                        && !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()) {
                    return pos;
                }
            }
        }
        BlockPos fallback = center.offset(4, 0, 4);
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fallback);
    }
}
