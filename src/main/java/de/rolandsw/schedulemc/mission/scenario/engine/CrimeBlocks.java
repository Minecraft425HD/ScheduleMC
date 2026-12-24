package de.rolandsw.schedulemc.mission.scenario.engine;

import de.rolandsw.schedulemc.gang.scenario.ObjectiveType;
import de.rolandsw.schedulemc.mission.MissionEventBridge;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Ueberfaelle, Heimlichkeit und Technik. */
final class CrimeBlocks {

    private CrimeBlocks() {
    }

    static void register(Map<ObjectiveType, BlockHandler> map) {
        // ── Ueberfaelle ───────────────────────────────────────
        for (ObjectiveType type : List.of(ObjectiveType.ROB_STORE, ObjectiveType.ROB_BANK, ObjectiveType.ROB_JEWELRY,
                ObjectiveType.ROB_GAS_STATION, ObjectiveType.ROB_PLOT, ObjectiveType.ROB_CASINO,
                ObjectiveType.ROB_PHARMACY)) {
            map.put(type, robbery());
        }
        map.put(ObjectiveType.SABOTAGE, plotAction("Sneak at %s to sabotage it.", (c, p) -> {
            wanted(c, p, 1);
            c.tell("§aSabotage done.");
        }));

        map.put(ObjectiveType.CRACK_SAFE, anywhereAction("Sneak to crack the safe.", "§aThe safe is open."));
        map.put(ObjectiveType.HACK_SYSTEM, anywhereAction("Sneak to hack the system.", "§aSystem hacked."));

        map.put(ObjectiveType.ROB_NPC, Step
                .of(c -> Tx.c("Rob %s successfully (sneak + right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .onEvent((c, p, key, amount, detail) -> {
                    if (key.equals("theft") && InteractionBlocks.npcDetail(c, detail)) {
                        wanted(c, p, 1);
                        MissionEventBridge.fireRobberyCompleted(p);
                        c.done();
                    }
                }));

        // Scharfmachen, dann laeuft die Uhr
        map.put(ObjectiveType.PLANT_BOMB, Step
                .of(c -> Tx.c("Sneak at %s to plant the bomb.", c.plotName("plot_id")))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .onTick(c -> {
                    if (!c.state.data.containsKey("x")) {
                        for (ServerPlayer p : c.players) {
                            if (p.isShiftKeyDown() && c.onForeignPlot(p, "plot_id")) {
                                c.state.progress += ScenarioEngine.STEP_TICKS;
                                c.progressBar(p, c.state.progress, 60);
                                if (c.state.progress >= 60) {
                                    c.state.data.put("x", String.valueOf(p.blockPosition().asLong()));
                                    c.tell("§cThe bomb is armed. Get away!");
                                }
                                return;
                            }
                        }
                        return;
                    }
                    c.state.elapsed += ScenarioEngine.STEP_TICKS;
                    int left = c.ticks("timer", 30) - c.state.elapsed;
                    if (left > 0) {
                        c.players.forEach(p -> c.actionBar(p, "§cDetonation in %s s", left / 20));
                        return;
                    }
                    // Nur Knall und Rauch: Gebaeude werden nicht zerstoert
                    explosion(c, BlockPos.of(Long.parseLong(c.state.data.get("x"))));
                    if (c.leader() != null) wanted(c, c.leader(), 2);
                    c.done();
                }));

        map.put(ObjectiveType.BLOW_WALL, Step
                .of(c -> Tx.c("Sneak at %s with %s TNT to blast the wall.", c.plotName("plot_id"),
                        c.num("explosive_amount", 1)))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .sneak(c -> 60, (c, p) -> c.onForeignPlot(p, "plot_id")
                        && BlockContext.count(p, Items.TNT) >= c.num("explosive_amount", 1), (c, p) -> {
                    BlockContext.take(p, Items.TNT, c.num("explosive_amount", 1));
                    explosion(c, p.blockPosition());
                    wanted(c, p, 2);
                }));

        map.put(ObjectiveType.ROB_ARMORED_CAR, Step
                .of(c -> Tx.c("Sneak next to a vehicle (%s) to break it open.", Tx.c(c.str("vehicle_type", "TRUCK"))))
                .sneak(Step::byDifficulty, (c, p) -> TravelBlocks.nearVehicle(c, p, 4) != null, (c, p) -> {
                    wanted(c, p, 2);
                    MissionEventBridge.fireRobberyCompleted(p);
                }));

        // Geisel folgt bis zum Versteck
        map.put(ObjectiveType.KIDNAP_NPC, Step
                .of(c -> Tx.c("Grab %s (right-click) and take them to %s.", c.npcName("npc_name"),
                        c.plotName("plot_id")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    if (!c.state.data.containsKey("npc")) {
                        c.state.data.put("npc", npc.getUUID().toString());
                        c.state.data.put("by", p.getUUID().toString());
                        wanted(c, p, 2);
                        p.sendSystemMessage(Tx.c("§e%s: §fDon't hurt me! I'm coming.", npc.getNpcName()));
                        TravelBlocks.waypointPlot(c, "plot_id");
                    }
                    return false;
                })
                .onTick(c -> {
                    CustomNPCEntity npc = stored(c, "npc");
                    ServerPlayer p = player(c, "by");
                    if (npc == null || p == null) return;
                    follow(npc, p);
                    if (c.onPlot(p, "plot_id", 6) && npc.distanceTo(p) < 8) {
                        c.tell("§a%s is in the hideout.", npc.getNpcName());
                        c.done();
                    }
                }));

        map.put(ObjectiveType.TAKE_HOSTAGE, Step
                .of(c -> Tx.c("Take %s hostage (right-click) and stay close for 30 seconds.", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    if (!c.state.data.containsKey("npc")) {
                        c.state.data.put("npc", npc.getUUID().toString());
                        c.state.data.put("by", p.getUUID().toString());
                        wanted(c, p, 2);
                        c.tell("§cRansom demand sent: %s.", de.rolandsw.schedulemc.util.MoneyText.of(c.num("ransom", 10000), 0));
                    }
                    return false;
                })
                .onTick(c -> {
                    CustomNPCEntity npc = stored(c, "npc");
                    ServerPlayer p = player(c, "by");
                    if (npc == null || p == null) return;
                    npc.getNavigation().stop();
                    if (npc.distanceTo(p) > 8) {
                        c.fail("The hostage escaped.");
                        return;
                    }
                    c.state.progress += ScenarioEngine.STEP_TICKS;
                    c.progressBar(p, c.state.progress, 600);
                    if (c.state.progress >= 600) {
                        c.receive(p, c.num("ransom", 10000));
                        c.done();
                    }
                }));

        // ── Heimlichkeit ──────────────────────────────────────
        map.put(ObjectiveType.SNEAK_PAST, Step
                .of(c -> Tx.c("Sneak through %s unnoticed.", c.plotName("plot_id")))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .onTick(c -> {
                    int needed = c.difficulty() * 4 * 20;
                    for (ServerPlayer p : c.players) {
                        if (!c.onPlot(p, "plot_id", 4)) continue;
                        if (policeNear(p, 8)) {
                            c.state.progress = 0;
                            c.actionBar(p, "§cA police officer is too close!");
                        } else if (p.isShiftKeyDown() && !p.isSprinting()) {
                            c.state.progress += ScenarioEngine.STEP_TICKS;
                            c.progressBar(p, c.state.progress, needed);
                            if (c.state.progress >= needed) c.done();
                        }
                        return;
                    }
                }));

        map.put(ObjectiveType.DISGUISE, Step
                .of(c -> {
                    Item[] set = outfit(c.str("outfit", "POLICE_OFFICER"));
                    return Tx.c("Disguise yourself: wear %s and %s.", set[0].getDescription(), set[1].getDescription());
                })
                .until((c, p) -> {
                    for (Item item : outfit(c.str("outfit", "POLICE_OFFICER"))) {
                        boolean worn = false;
                        for (EquipmentSlot slot : EquipmentSlot.values()) {
                            if (slot.getType() == EquipmentSlot.Type.ARMOR && p.getItemBySlot(slot).is(item)) {
                                worn = true;
                            }
                        }
                        if (!worn) return false;
                    }
                    return true;
                }));

        map.put(ObjectiveType.DISTRACT_NPC, Step
                .of(c -> Tx.c("Distract %s (right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    npc.getNavigation().stop();
                    npc.getLookControl().setLookAt(p.getX() - (npc.getX() - p.getX()) * 3, npc.getEyeY(),
                            p.getZ() - (npc.getZ() - p.getZ()) * 3);
                    p.sendSystemMessage(Tx.c("§e%s: §fHuh? What was that over there?", npc.getNpcName()));
                    return true;
                }));

        map.put(ObjectiveType.TAIL_NPC, Step
                .of(c -> Tx.c("Tail %s for %s seconds: stay between 3 and %s blocks away.", c.npcName("npc_name"),
                        c.num("duration", 120), c.num("max_distance", 15)))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .onTick(c -> {
                    CustomNPCEntity npc = c.findNpc("npc_name");
                    if (npc == null) return;
                    for (ServerPlayer p : c.players) {
                        double distance = p.distanceTo(npc);
                        if (distance < 3) {
                            c.state.progress = 0;
                            c.actionBar(p, "§cToo close - you were noticed!");
                        } else if (distance <= c.num("max_distance", 15)) {
                            c.state.progress += ScenarioEngine.STEP_TICKS;
                            c.progressBar(p, c.state.progress, c.ticks("duration", 120));
                            if (c.state.progress >= c.ticks("duration", 120)) c.done();
                        } else {
                            continue;
                        }
                        return;
                    }
                }));

        map.put(ObjectiveType.HACK_CAMERA, plotAction("Sneak at %s to hack the camera.",
                (c, p) -> c.tell("§aThe camera now shows a still image.")));
        map.put(ObjectiveType.PLANT_BUG, plotAction("Sneak at %s to plant the bug.",
                (c, p) -> c.tell("§aBug planted.")));

        map.put(ObjectiveType.AVOID_GUARDS, Step
                .of(c -> Tx.c("Sneak to the middle of %s without being seen by the guards.", c.plotName("plot_id")))
                .onStart(c -> {
                    ServerPlayer leader = c.leader();
                    PlotRegion plot = c.plot("plot_id");
                    BlockPos center = plot != null ? plot.getCenter()
                            : leader.blockPosition().relative(leader.getDirection(), 14);
                    c.state.data.put("center", String.valueOf(center.asLong()));
                    CombatBlocks.spawn(c, EntityType.VINDICATOR, center, c.num("guard_count", 3), 6, true);
                    TravelBlocks.waypoint(c, center);
                })
                .onTick(c -> {
                    BlockPos center = BlockPos.of(Long.parseLong(c.state.data.get("center")));
                    ServerPlayer p = c.leader();
                    if (p == null) return;
                    for (String id : c.run.spawned) {
                        var entity = p.serverLevel().getEntity(UUID.fromString(id));
                        if (entity instanceof LivingEntity guard && guard.distanceTo(p) < (p.isShiftKeyDown() ? 2 : 5)
                                && guard.hasLineOfSight(p)) {
                            c.state.progress = 0;
                            c.actionBar(p, "§cThe guard has spotted you!");
                            return;
                        }
                    }
                    if (p.isShiftKeyDown() && c.near(p, center, 3)) {
                        c.state.progress += ScenarioEngine.STEP_TICKS;
                        c.progressBar(p, c.state.progress, 60);
                        if (c.state.progress >= 60) c.done();
                    }
                }));

        map.put(ObjectiveType.SILENTLY_ELIMINATE, Step
                .of(c -> Tx.c("Sneak up behind %s and right-click while sneaking.", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    Vec3 look = Vec3.directionFromRotation(0, npc.yBodyRot);
                    Vec3 toPlayer = p.position().subtract(npc.position()).multiply(1, 0, 1).normalize();
                    if (!p.isShiftKeyDown() || look.dot(toPlayer) > 0.2) {
                        p.sendSystemMessage(Tx.c("§cYou have to sneak up from behind."));
                        return false;
                    }
                    ScenarioEngine.knockOut(npc);
                    wanted(c, p, 1);
                    return true;
                }));

        // ── Technik ───────────────────────────────────────────
        map.put(ObjectiveType.HACK_NETWORK, Step
                .of(c -> Tx.c("Sneak to hack the network %s.", c.str("target_system")))
                .sneak(Step::byDifficulty, (c, p) -> true, (c, p) -> c.tell("§aAccess granted.")));
        map.put(ObjectiveType.DECRYPT_FILE, Step
                .of(c -> Tx.c("Sneak to decrypt the file %s.", c.str("file_id")))
                .sneak(Step::byDifficulty, (c, p) -> true, (c, p) -> c.tell("§aFile decrypted.")));
        map.put(ObjectiveType.CLONE_PHONE, Step
                .of(c -> Tx.c("Sneak close to %s to clone the phone.", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .sneak(Step::byDifficulty, (c, p) -> TravelBlocks.nearNpc(c, p, "npc_name", 4),
                        (c, p) -> c.tell("§aPhone cloned.")));
        map.put(ObjectiveType.TRACK_DEVICE, Step
                .of(c -> Tx.c("Attach the tracker to %s (go close and sneak).", c.str("target", "?")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "target"))
                .sneak(c -> 60, (c, p) -> TravelBlocks.nearNpc(c, p, "target", 4)
                        || TravelBlocks.nearVehicle(c, p, 4) != null, (c, p) -> c.tell("§aTracker active.")));
        map.put(ObjectiveType.INTERCEPT_CALL, Step
                .of(c -> Tx.c("Stay near %s for 20 seconds to listen in.", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .hold(c -> 400, (c, p) -> TravelBlocks.nearNpc(c, p, "npc_name", 10), false));
        map.put(ObjectiveType.INSTALL_MALWARE, plotAction("Sneak at %s to install the malware.",
                (c, p) -> c.tell("§aMalware installed.")));
        map.put(ObjectiveType.DISABLE_SECURITY, plotAction("Sneak at %s to disable the security system.",
                (c, p) -> c.tell("§aSecurity system disabled.")));
        map.put(ObjectiveType.DRONE_RECON, Step
                .of(c -> Tx.c("Stay near %s for %s seconds while the drone scans.", c.plotName("plot_id"),
                        c.num("scan_time", 60)))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .hold(c -> c.ticks("scan_time", 60), (c, p) -> c.onPlot(p, "plot_id", 32), false));
    }

    // ═══════════════════════════════════════════════════════════
    // HILFEN
    // ═══════════════════════════════════════════════════════════

    private static Step robbery() {
        return Step
                .of(c -> Tx.c("Sneak at %s to rob it.", c.hasPlot("plot_id") ? c.plotName("plot_id")
                        : Tx.c("any plot that isn't yours")))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .sneak(Step::byDifficulty, (c, p) -> c.onForeignPlot(p, "plot_id"), (c, p) -> {
                    wanted(c, p, (c.difficulty() + 1) / 2);
                    MissionEventBridge.fireRobberyCompleted(p);
                    c.tell("§aLoot secured!");
                });
    }

    private static Step plotAction(String hint, java.util.function.BiConsumer<BlockContext, ServerPlayer> success) {
        return Step
                .of(c -> Tx.c(hint, c.plotName("plot_id")))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .sneak(Step::byDifficulty, (c, p) -> c.onPlot(p, "plot_id", 4), success);
    }

    private static Step anywhereAction(String hint, String success) {
        return Step
                .of(c -> Tx.c(hint))
                .sneak(Step::byDifficulty, (c, p) -> true, (c, p) -> c.tell(success));
    }

    static void wanted(BlockContext c, ServerPlayer player, int stars) {
        CrimeManager.addWantedLevel(player.getUUID(), Math.max(1, stars), player.level().getDayTime() / 24000);
    }

    static boolean policeNear(ServerPlayer player, int distance) {
        return !player.serverLevel().getEntitiesOfClass(CustomNPCEntity.class,
                player.getBoundingBox().inflate(distance),
                n -> n.getNpcType() == NPCType.POLICE && n.hasLineOfSight(player)).isEmpty();
    }

    static Item[] outfit(String outfit) {
        return switch (outfit) {
            case "DOCTOR" -> new Item[]{Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS};
            case "CONSTRUCTION_WORKER" -> new Item[]{Items.GOLDEN_HELMET, Items.LEATHER_CHESTPLATE};
            case "BUSINESSPERSON" -> new Item[]{Items.LEATHER_CHESTPLATE, Items.LEATHER_BOOTS};
            case "COURIER" -> new Item[]{Items.LEATHER_HELMET, Items.LEATHER_BOOTS};
            case "MECHANIC" -> new Item[]{Items.IRON_HELMET, Items.LEATHER_CHESTPLATE};
            default -> new Item[]{Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE};
        };
    }

    private static void explosion(BlockContext c, BlockPos pos) {
        ServerPlayer p = c.leader();
        if (p == null) return;
        ServerLevel level = p.serverLevel();
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.getX(), pos.getY() + 1, pos.getZ(), 2, 1, 1, 1, 0);
        level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, 1.0F);
    }

    @javax.annotation.Nullable
    static CustomNPCEntity stored(BlockContext c, String key) {
        String id = c.state.data.get(key);
        if (id == null) return null;
        for (ServerLevel level : c.server.getAllLevels()) {
            if (level.getEntity(UUID.fromString(id)) instanceof CustomNPCEntity npc) return npc;
        }
        return null;
    }

    @javax.annotation.Nullable
    static ServerPlayer player(BlockContext c, String key) {
        String id = c.state.data.get(key);
        return id == null ? null : c.server.getPlayerList().getPlayer(UUID.fromString(id));
    }

    /** NPC laeuft dem Spieler hinterher; bleibt er haengen, wird er nachgeholt. */
    static void follow(Mob npc, ServerPlayer player) {
        double distance = npc.distanceTo(player);
        if (distance > 24 || npc.level() != player.level()) {
            npc.teleportTo(player.getX() - 1, player.getY(), player.getZ() - 1);
        } else if (distance > 3) {
            npc.getNavigation().moveTo(player, 1.2D);
        }
    }
}
