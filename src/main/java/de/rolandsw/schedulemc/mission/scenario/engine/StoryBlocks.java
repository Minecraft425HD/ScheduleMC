package de.rolandsw.schedulemc.mission.scenario.engine;

import de.rolandsw.schedulemc.gang.scenario.ObjectiveType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Ablauf, Meldungen, Ereignisse und Story-Bausteine. */
final class StoryBlocks {

    private StoryBlocks() {
    }

    static void register(Map<ObjectiveType, BlockHandler> map) {
        registerFlow(map);
        registerMisc(map);
        registerStory(map);
    }

    private static void registerFlow(Map<ObjectiveType, BlockHandler> map) {
        map.put(ObjectiveType.START, Step.instant(c -> { }));
        map.put(ObjectiveType.COMMENT, Step.instant(c -> { }));
        // Die Belohnung zahlt der Missionsabschluss aus
        map.put(ObjectiveType.REWARD, Step.instant(c -> c.jump(null)));
        // Die parallelen Bloecke startet die ScenarioEngine
        map.put(ObjectiveType.PARALLEL_HINT, Step.instant(c -> { }));

        map.put(ObjectiveType.CHECKPOINT, Step.instant(StoryBlocks::checkpoint));
        map.put(ObjectiveType.SAVE_CHECKPOINT, Step.instant(StoryBlocks::checkpoint));

        map.put(ObjectiveType.CONDITION_BRANCH, Step.instant(c -> {
            int count = c.run.counters.getOrDefault(c.str("condition_key", "player_died"), 0);
            String next = c.str(count >= c.num("threshold", 1) ? "next_if_true" : "next_if_false");
            if (!next.isEmpty()) c.jump(next);
        }));

        // Zurueck zum Zielblock, bis er count-mal durchlaufen wurde
        map.put(ObjectiveType.LOOP_REPEAT, Step.instant(c -> {
            String target = c.str("target_id");
            if (target.isEmpty()) return;
            int round = c.run.loops.merge(c.block.getId(), 1, Integer::sum);
            if (round < c.num("count", 3)) c.jump(target);
            else c.run.loops.remove(c.block.getId());
        }));

        map.put(ObjectiveType.WAIT_TIME, Step
                .of(c -> Tx.c("Wait %s seconds.", c.num("duration", 30)))
                .hold(c -> c.ticks("duration", 30), (c, p) -> true, false));
    }

    private static void registerMisc(Map<ObjectiveType, BlockHandler> map) {
        map.put(ObjectiveType.SEND_MESSAGE, Step.instant(c -> message(c, c.str("text"), c.str("color", "YELLOW"))));

        map.put(ObjectiveType.RADIO_CALL, Step.instant(c -> {
            c.tell("§8[Radio] §e%s§8: §f%s", c.str("caller", "Boss"), Tx.c(c.str("message", "Well done.")));
            sound(c, SoundEvents.NOTE_BLOCK_BIT.value());
        }));

        map.put(ObjectiveType.PLAY_SOUND, Step.instant(c -> {
            ResourceLocation id = ResourceLocation.tryParse(c.str("sound_id"));
            if (id != null && BuiltInRegistries.SOUND_EVENT.containsKey(id)) {
                sound(c, BuiltInRegistries.SOUND_EVENT.get(id));
            }
        }));

        map.put(ObjectiveType.SET_WAYPOINT, Step.instant(c -> {
            BlockPos pos = c.pos();
            c.players.forEach(p -> ScenarioEngine.sendWaypoint(p, pos,
                    Tx.p(p.getUUID(), c.str("name", "Destination"))));
            c.tell("§7Waypoint set: %s", TravelBlocks.coords(pos));
        }));

        map.put(ObjectiveType.SET_FLAG, Step.instant(c ->
                c.run.flags.put(c.str("flag_key", "custom_flag"), c.str("flag_value", "1"))));

        map.put(ObjectiveType.TELEPORT, Step.instant(c -> c.players.forEach(p ->
                p.teleportTo(c.num("x", 0) + 0.5, c.num("y", 64), c.num("z", 0) + 0.5))));

        map.put(ObjectiveType.SPAWN_ENTITY, Step.instant(c -> {
            PlotRegion plot = c.plot("plot_id");
            ServerPlayer leader = c.leader();
            CombatBlocks.spawn(c, CombatBlocks.enemy(c), plot != null ? plot.getCenter() : leader.blockPosition(),
                    c.num("count", 3), 6, false);
        }));

        map.put(ObjectiveType.RANDOM_EVENT, Step.instant(c -> {
            if (ThreadLocalRandom.current().nextInt(100) >= c.num("chance", 50)) return;
            randomEvent(c, c.str("event_type", "POLICE_CHECK"));
        }));

        map.put(ObjectiveType.TAKE_PHOTO, Step
                .of(c -> Tx.c("Go close to %s and sneak to take a photo.", c.str("target", "?")))
                .sneak(k -> 40, (c, p) -> nearTarget(c, p, c.str("target"), c.num("radius", 10)), (c, p) -> {
                    p.playNotifySound(SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 1F, 2F);
                    c.tell("§aPhoto taken.");
                }));

        map.put(ObjectiveType.PATROL_ROUTE, Step
                .of(c -> Tx.c("Patrol between %s and %s for %s seconds.", c.plotName("plot_from"),
                        c.plotName("plot_to"), c.num("duration", 120)))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_from"))
                .onTick(c -> {
                    c.state.progress += ScenarioEngine.STEP_TICKS;
                    String next = c.state.data.getOrDefault("next", "plot_from");
                    for (ServerPlayer p : c.players) {
                        if (c.onPlot(p, next, 6)) {
                            c.state.data.put("visited_" + next, "1");
                            String other = next.equals("plot_from") ? "plot_to" : "plot_from";
                            c.state.data.put("next", other);
                            TravelBlocks.waypointPlot(c, other);
                        }
                        c.actionBar(p, "Patrol: %s s left", Math.max(0, c.ticks("duration", 120) - c.state.progress) / 20);
                    }
                    if (c.state.progress >= c.ticks("duration", 120) && c.state.data.containsKey("visited_plot_from")
                            && c.state.data.containsKey("visited_plot_to")) {
                        c.done();
                    }
                }));

        map.put(ObjectiveType.TRIGGER_ALARM, Step
                .of(c -> Tx.c("Sneak at %s to trigger the alarm.", c.plotName("plot_id")))
                .onStart(c -> TravelBlocks.waypointPlot(c, "plot_id"))
                .sneak(k -> 40, (c, p) -> c.onPlot(p, "plot_id", 4), (c, p) -> {
                    sound(c, SoundEvents.BELL_BLOCK);
                    if ("POLICE".equalsIgnoreCase(c.str("alarm_type", "POLICE"))) CrimeBlocks.wanted(c, p, 1);
                    c.tell("§cThe alarm is ringing!");
                }));

        map.put(ObjectiveType.UNLOCK_DOOR, Step
                .of(c -> Tx.c("Open the lock %s (%s).", c.str("lock_id", "?"), Tx.c(c.str("method", "CODE"))))
                .onStart(c -> {
                    var lock = InteractionBlocks.lock(c.str("lock_id"));
                    if (lock != null) {
                        TravelBlocks.waypoint(c, new BlockPos(lock.getDoorX(), lock.getDoorY(), lock.getDoorZ()));
                    }
                })
                .onEvent((c, p, key, amount, detail) -> {
                    if (key.equals("unlock") && (c.str("lock_id").isEmpty() || c.str("lock_id").equals(detail))) c.done();
                }));

        // Die Zugriffsrechte vergibt SecretDoorMissionAccessManager anhand der aktiven Bloecke
        map.put(ObjectiveType.SECRET_BLOCK_LIST, Step.instant(c -> { }));
    }

    private static void registerStory(Map<ObjectiveType, BlockHandler> map) {
        map.put(ObjectiveType.MISSION_INFO, Step.instant(c -> { }));
        map.put(ObjectiveType.MISSION_PREREQ, Step.instant(c -> { }));
        map.put(ObjectiveType.MISSION_TRACKING, Step.instant(c -> { }));

        map.put(ObjectiveType.NPC_GIVE_MISSION, Step
                .of(c -> Tx.c("Pick up the job from %s (right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    p.sendSystemMessage(Tx.c("§e%s: §f%s", npc.getNpcName(),
                            Tx.c(c.str("dialog", "I have a job for you."))));
                    return true;
                }));
        map.put(ObjectiveType.NPC_COMPLETE_MISSION, Step
                .of(c -> Tx.c("Report back to %s (right-click).", c.npcName("npc_name")))
                .onStart(c -> TravelBlocks.waypointNpc(c, "npc_name"))
                .talk("npc_name", (c, p, npc) -> {
                    p.sendSystemMessage(Tx.c("§e%s: §f%s", npc.getNpcName(), Tx.c(c.str("dialog", "Well done."))));
                    return true;
                }));

        map.put(ObjectiveType.MISSION_FAIL_COND, Step.instant(c -> {
            String key = c.str("condition_key", "player_died");
            // Gezaehlt wird ab diesem Schritt
            c.run.failConditions.put(key, c.run.counters.getOrDefault(key, 0) + c.num("threshold", 1));
            if (!c.str("fail_message").isEmpty()) c.run.flags.put("fail_" + key, c.str("fail_message"));
        }));

        map.put(ObjectiveType.MISSION_TIMER, Step.instant(c -> {
            c.run.deadline = c.ticks("time_limit", 300);
            c.run.deadlineMessage = c.str("fail_message");
            c.tell("§cYou have %s seconds.", c.num("time_limit", 300));
        }));

        map.put(ObjectiveType.PLAYER_NOTIFY, Step.instant(c -> {
            message(c, c.str("text"), c.str("color", "YELLOW"));
            if (c.num("persistent", 0) == 1) c.run.flags.put("objectiveText", c.str("text"));
        }));

        map.put(ObjectiveType.SET_OBJECTIVE_TEXT, Step.instant(c -> {
            c.run.flags.put("objectiveText", c.str("objective_text"));
            c.tell("§6▶ %s", Tx.c(c.str("objective_text")));
        }));

        map.put(ObjectiveType.MISSION_STAGE, Step.instant(c -> {
            if (c.num("notify_player", 1) != 1) return;
            MutableComponent name = Tx.c(c.str("stage_name", "Part 2")).withStyle(ChatFormatting.GOLD);
            c.players.forEach(p -> {
                p.connection.send(new ClientboundSetTitleTextPacket(name));
                p.sendSystemMessage(name);
            });
        }));

        map.put(ObjectiveType.GRANT_ITEM, Step.instant(c -> {
            Item item = BlockContext.item(c.str("item_id"));
            if (item == null) return;
            c.players.forEach(p -> BlockContext.give(p, new ItemStack(item, Math.max(1, c.num("amount", 1)))));
            if (!c.str("message").isEmpty()) c.tell("§a%s", Tx.c(c.str("message")));
        }));

        map.put(ObjectiveType.DIALOG_CHOICE, Step
                .of(c -> c.str("npc_name").isEmpty() ? Tx.c("Make your choice (click in chat).")
                        : Tx.c("Talk to %s (right-click).", c.str("npc_name")))
                .onStart(c -> {
                    if (c.str("npc_name").isEmpty()) ask(c);
                    else TravelBlocks.waypointNpc(c, "npc_name");
                })
                .onNpc((c, p, npc) -> {
                    if (c.str("npc_name").isEmpty() || !c.matches(npc, "npc_name")) return false;
                    ask(c);
                    return true;
                })
                .onChoose((c, option) -> {
                    c.run.flags.put("choice", option == 0 ? "a" : "b");
                    if (option == 0) c.done();
                    else c.fail("You declined.");
                }));
    }

    // ═══════════════════════════════════════════════════════════
    // HILFEN
    // ═══════════════════════════════════════════════════════════

    private static void ask(BlockContext c) {
        c.offerChoices(Tx.c("§6%s", Tx.c(c.str("question", "What do you want to do?"))),
                List.of(Tx.c(c.str("choice_a", "Accept")), Tx.c(c.str("choice_b", "Decline"))));
    }

    private static void checkpoint(BlockContext c) {
        String next = c.block.getNextObjectiveId();
        if (next == null || next.isEmpty()) return;
        c.run.checkpoint = next;
        c.run.retries = 0;
        c.tell("§a✓ Checkpoint saved.");
    }

    private static void message(BlockContext c, String text, String color) {
        ChatFormatting formatting = ChatFormatting.getByName("PURPLE".equals(color) ? "LIGHT_PURPLE"
                : "ORANGE".equals(color) ? "GOLD" : color);
        ChatFormatting style = formatting == null ? ChatFormatting.YELLOW : formatting;
        c.players.forEach(p -> p.sendSystemMessage(Tx.c(text).withStyle(style)));
    }

    private static void sound(BlockContext c, SoundEvent sound) {
        c.players.forEach(p -> p.playNotifySound(sound, SoundSource.PLAYERS, 1F, 1F));
    }

    private static boolean nearTarget(BlockContext c, ServerPlayer player, String target, int radius) {
        if (target.isEmpty()) return true;
        PlotRegion plot = de.rolandsw.schedulemc.region.PlotManager.getPlot(target);
        if (plot != null) {
            return plot.contains(player.blockPosition()) || BlockContext.horizontalDistanceSqr(
                    player.blockPosition(), plot.getCenter()) <= (double) radius * radius;
        }
        boolean npcNearby = !player.serverLevel().getEntitiesOfClass(CustomNPCEntity.class,
                player.getBoundingBox().inflate(radius), n -> n.getNpcName().equalsIgnoreCase(target)).isEmpty();
        // Freitext, der weder Grundstueck noch NPC ist: das Foto kann ueberall entstehen
        return npcNearby || de.rolandsw.schedulemc.managers.NPCNameRegistry.getEntityId(target) == null;
    }

    private static void randomEvent(BlockContext c, String event) {
        ServerPlayer leader = c.leader();
        if (leader == null) return;
        ServerLevel level = leader.serverLevel();
        switch (event) {
            case "POLICE_CHECK" -> {
                c.tell("§cEvent: a police check!");
                CrimeBlocks.wanted(c, leader, 1);
            }
            case "ROBBERY" -> {
                c.tell("§cEvent: you are being mugged!");
                CombatBlocks.spawn(c, net.minecraft.world.entity.EntityType.VINDICATOR, leader.blockPosition(), 2, 6,
                        false);
            }
            case "STORM" -> {
                c.tell("§9Event: a storm is coming.");
                level.setWeatherParameters(0, 2400, true, true);
            }
            case "ACCIDENT" -> c.tell("§6Event: an accident blocks the road.");
            case "FIRE" -> {
                c.tell("§cEvent: fire alarm in the neighbourhood!");
                sound(c, SoundEvents.BELL_BLOCK);
            }
            case "POWER_OUTAGE" -> c.tell("§8Event: a power outage.");
            default -> c.tell("§7Event: something is going on.");
        }
    }
}
