package de.rolandsw.schedulemc.mission.scenario.engine;

import de.rolandsw.schedulemc.gang.scenario.ObjectiveType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.util.Tx;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.base.EntityGenericVehicle;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.parts.PartBody;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.parts.PartLimousineChassis;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.parts.PartLuxusChassis;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.parts.PartOffroadChassis;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.parts.PartTruckChassis;
import de.rolandsw.schedulemc.vehicle.entity.vehicle.parts.PartVanChassis;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.Map;

/** Fortbewegung und Fahrzeuge. */
final class TravelBlocks {

    private TravelBlocks() {
    }

    static void register(Map<ObjectiveType, BlockHandler> map) {
        map.put(ObjectiveType.GOTO_LOCATION, Step
                .of(c -> Tx.c("Go to %s (radius %s).", coords(c.pos()), c.num("radius", 5)))
                .onStart(c -> waypoint(c, c.pos()))
                .until((c, p) -> c.near(p, c.pos(), c.num("radius", 5))));

        map.put(ObjectiveType.SWIM_TO, Step
                .of(c -> Tx.c("Swim to %s.", coords(c.pos())))
                .onStart(c -> waypoint(c, c.pos()))
                .until((c, p) -> p.isInWater() && c.near(p, c.pos(), c.num("radius", 5))));

        map.put(ObjectiveType.SPRINT_TO, Step
                .of(c -> Tx.c("Reach %s within %s seconds.", coords(c.pos()), c.num("time_limit", 30)))
                .onStart(c -> waypoint(c, c.pos()))
                .onTick(c -> {
                    for (ServerPlayer p : c.players) {
                        if (c.near(p, c.pos(), c.num("radius", 5))) {
                            c.done();
                            return;
                        }
                    }
                    c.state.elapsed += ScenarioEngine.STEP_TICKS;
                    int left = c.ticks("time_limit", 30) - c.state.elapsed;
                    if (left <= 0) {
                        c.fail("Time is up!");
                        return;
                    }
                    c.players.forEach(p -> c.actionBar(p, "Time left: %s s", left / 20));
                }));

        map.put(ObjectiveType.GOTO_NPC, Step
                .of(c -> Tx.c("Go to %s.", c.npcName("npc_name")))
                .onStart(c -> waypointNpc(c, "npc_name"))
                .until((c, p) -> nearNpc(c, p, "npc_name", c.num("radius", 5))));

        map.put(ObjectiveType.GOTO_PLOT, Step
                .of(c -> Tx.c("Go to %s.", c.plotName("plot_id")))
                .onStart(c -> waypointPlot(c, "plot_id"))
                .until((c, p) -> c.hasPlot("plot_id") && c.onPlot(p, "plot_id", c.num("radius", 5))));

        map.put(ObjectiveType.ENTER_BUILDING, Step
                .of(c -> Tx.c("Enter %s.", c.plotName("plot_id")))
                .onStart(c -> waypointPlot(c, "plot_id"))
                .until((c, p) -> c.onPlot(p, "plot_id", 0)));

        // Erst wer drin war, kann das Gebaeude verlassen
        map.put(ObjectiveType.LEAVE_BUILDING, Step
                .of(c -> Tx.c("Leave %s.", c.plotName("plot_id")))
                .onTick(c -> {
                    for (ServerPlayer p : c.players) {
                        boolean inside = c.hasPlot("plot_id") && c.onPlot(p, "plot_id", 0);
                        String key = "inside_" + p.getUUID();
                        if (inside) {
                            c.state.data.put(key, "1");
                        } else if (c.state.data.containsKey(key) || !c.hasPlot("plot_id")) {
                            c.done();
                        } else {
                            // War nie drin: zuerst hinein
                            c.actionBar(p, "Go inside first, then leave.");
                        }
                    }
                }));

        map.put(ObjectiveType.FOLLOW_NPC, Step
                .of(c -> Tx.c("Stay close to %s for %s seconds.", c.npcName("npc_name"), c.num("duration", 60)))
                .onStart(c -> waypointNpc(c, "npc_name"))
                .hold(c -> c.ticks("duration", 60), (c, p) -> nearNpc(c, p, "npc_name", 12), false));

        map.put(ObjectiveType.REACH_HEIGHT, Step
                .of(c -> Tx.c("Climb to height %s (%s).", c.num("min_y", 80), c.plotName("plot_id")))
                .onStart(c -> waypointPlot(c, "plot_id"))
                .until((c, p) -> p.getY() >= c.num("min_y", 80) && c.onPlot(p, "plot_id", 8)));

        map.put(ObjectiveType.DRIVE_TO, Step
                .of(c -> Tx.c("Drive a vehicle to %s.", toPoint(c) ? coords(c.pos()) : c.plotName("plot_id")))
                .onStart(c -> {
                    if (toPoint(c)) waypoint(c, c.pos());
                    else waypointPlot(c, "plot_id");
                })
                .until((c, p) -> driving(c, p)
                        && (toPoint(c) ? c.near(p, c.pos(), c.num("radius", 8)) : c.onPlot(p, "plot_id", 8))));

        map.put(ObjectiveType.ESCAPE_IN_VEHICLE, Step
                .of(c -> Tx.c("Flee by vehicle to %s.", c.plotName("plot_id")))
                .onStart(c -> waypointPlot(c, "plot_id"))
                .until((c, p) -> driving(c, p) && c.onPlot(p, "plot_id", 8)));

        map.put(ObjectiveType.MEET_AT_VEHICLE, Step
                .of(c -> Tx.c("Go to a vehicle (%s).", c.plotName("plot_id")))
                .onStart(c -> waypointPlot(c, "plot_id"))
                .until((c, p) -> nearVehicle(c, p, 4) != null && c.onPlot(p, "plot_id", 16)));

        map.put(ObjectiveType.CHASE_VEHICLE, Step
                .of(c -> Tx.c("Keep driving for %s seconds without stopping.", c.num("duration", 120)))
                .hold(c -> c.ticks("duration", 120), (c, p) -> driving(c, p) && speed(p) > 0.05F, false));

        map.put(ObjectiveType.RACE, Step
                .of(c -> Tx.c("Race: drive from %s to %s.", c.plotName("plot_from"), c.plotName("plot_to")))
                .onStart(c -> waypointPlot(c, "plot_from"))
                .onTick(c -> {
                    for (ServerPlayer p : c.players) {
                        if (!driving(c, p)) continue;
                        if (!c.state.data.containsKey("running")) {
                            if (c.onPlot(p, "plot_from", 8)) {
                                c.state.data.put("running", "1");
                                c.state.elapsed = 0;
                                c.tell("§aThe race starts now!");
                                waypointPlot(c, "plot_to");
                            }
                        } else {
                            c.state.elapsed += ScenarioEngine.STEP_TICKS;
                            c.actionBar(p, "Race time: %s s", c.state.elapsed / 20);
                            if (c.onPlot(p, "plot_to", 8)) {
                                c.tell("§aFinished in %s seconds.", c.state.elapsed / 20);
                                c.done();
                            }
                        }
                        return;
                    }
                }));

        // Hinfahren und aussteigen
        map.put(ObjectiveType.VEHICLE_DELIVERY, Step
                .of(c -> Tx.c("Drive a vehicle to %s and get out.", c.plotName("plot_id")))
                .onStart(c -> waypointPlot(c, "plot_id"))
                .onTick(c -> {
                    for (ServerPlayer p : c.players) {
                        String key = "drove_" + p.getUUID();
                        if (driving(c, p)) {
                            c.state.data.put(key, "1");
                        } else if (c.state.data.containsKey(key) && c.onPlot(p, "plot_id", 8)
                                && nearVehicle(c, p, 6) != null) {
                            c.done();
                        }
                    }
                }));

        map.put(ObjectiveType.PARK_VEHICLE, Step
                .of(c -> Tx.c("Park a vehicle at %s and get out.", c.plotName("plot_id")))
                .onStart(c -> waypointPlot(c, "plot_id"))
                .until((c, p) -> {
                    EntityGenericVehicle vehicle = nearVehicle(c, p, 6);
                    return p.getVehicle() == null && vehicle != null && Math.abs(vehicle.getSpeed()) < 0.05F
                            && c.onPlot(vehicle, "plot_id", c.num("radius", 5));
                }));

        map.put(ObjectiveType.HIJACK_VEHICLE, Step
                .of(c -> Tx.c("Sneak next to someone else's vehicle to break it open."))
                .sneak(Step::byDifficulty, (c, p) -> {
                    EntityGenericVehicle vehicle = nearVehicle(c, p, 4);
                    return vehicle != null && !p.getUUID().equals(vehicle.getOwnerId());
                }, (c, p) -> {
                    EntityGenericVehicle vehicle = nearVehicle(c, p, 4);
                    if (vehicle != null) p.startRiding(vehicle);
                    c.tell("§aThe vehicle is yours.");
                }));

        map.put(ObjectiveType.REPAIR_VEHICLE, Step
                .of(c -> Tx.c("Bring a vehicle to %s and sneak next to it to repair it.", c.plotName("plot_id")))
                .onStart(c -> waypointPlot(c, "plot_id"))
                .sneak(c -> 100, (c, p) -> {
                    EntityGenericVehicle vehicle = nearVehicle(c, p, 4);
                    return vehicle != null && c.onPlot(vehicle, "plot_id", 8);
                }, (c, p) -> {
                    EntityGenericVehicle vehicle = nearVehicle(c, p, 4);
                    if (vehicle != null) vehicle.getDamageComponent().setDamage(0F);
                    c.tell("§aThe vehicle has been repaired.");
                }));

        map.put(ObjectiveType.FUEL_VEHICLE, Step
                .of(c -> Tx.c("Refuel a vehicle at %s.", c.plotName("plot_id")))
                .onStart(c -> waypointPlot(c, "plot_id"))
                .until((c, p) -> {
                    EntityGenericVehicle vehicle = nearVehicle(c, p, 8);
                    if (vehicle == null || !c.onPlot(vehicle, "plot_id", 12)) return false;
                    String key = "fuel_" + vehicle.getUUID();
                    int fuel = vehicle.getFuelAmount();
                    String before = c.state.data.putIfAbsent(key, String.valueOf(fuel));
                    return before != null && fuel > Integer.parseInt(before);
                }));
    }

    // ═══════════════════════════════════════════════════════════
    // HILFEN
    // ═══════════════════════════════════════════════════════════

    /** Ohne Grundstueck, aber mit Koordinaten: ein Punkt ist das Ziel. */
    private static boolean toPoint(BlockContext c) {
        return !c.hasPlot("plot_id") && (c.num("x", 0) != 0 || c.num("z", 0) != 0);
    }

    static String coords(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    static void waypoint(BlockContext c, BlockPos pos) {
        c.players.forEach(p -> ScenarioEngine.sendWaypoint(p, pos,
                Tx.p(p.getUUID(), c.block.getType().getRawDisplayName())));
    }

    static void waypointPlot(BlockContext c, String key) {
        PlotRegion plot = c.plot(key);
        if (plot != null) waypoint(c, plot.getCenter());
    }

    static void waypointNpc(BlockContext c, String key) {
        CustomNPCEntity npc = c.findNpc(key);
        if (npc != null) waypoint(c, npc.blockPosition());
    }

    static boolean nearNpc(BlockContext c, ServerPlayer player, String key, int distance) {
        AABB box = player.getBoundingBox().inflate(distance);
        return player.serverLevel()
                .getEntitiesOfClass(CustomNPCEntity.class, box, n -> c.matches(n, key))
                .stream().anyMatch(n -> n.distanceTo(player) <= distance);
    }

    /** Ob der Spieler gerade ein passendes Fahrzeug faehrt. */
    static boolean driving(BlockContext c, ServerPlayer player) {
        Entity vehicle = player.getVehicle();
        String type = c.str("vehicle_type", "CAR");
        if ("BOAT".equals(type)) return vehicle instanceof Boat;
        return vehicle instanceof EntityGenericVehicle car && car.getDriver() == player && matchesType(car, type);
    }

    static float speed(ServerPlayer player) {
        return player.getVehicle() instanceof EntityGenericVehicle car ? Math.abs(car.getSpeed()) : 0F;
    }

    static boolean matchesType(EntityGenericVehicle vehicle, String type) {
        PartBody body = vehicle.getPartByClass(PartBody.class);
        return switch (type) {
            case "TRUCK" -> body instanceof PartTruckChassis;
            case "VAN" -> body instanceof PartVanChassis;
            case "OFFROAD" -> body instanceof PartOffroadChassis;
            case "LIMOUSINE" -> body instanceof PartLimousineChassis;
            case "LUXURY" -> body instanceof PartLuxusChassis;
            default -> true;
        };
    }

    @Nullable
    static EntityGenericVehicle nearVehicle(BlockContext c, ServerPlayer player, int distance) {
        String type = c.str("vehicle_type", "CAR");
        EntityGenericVehicle best = null;
        double bestDistance = (double) distance * distance;
        for (EntityGenericVehicle vehicle : player.serverLevel().getEntitiesOfClass(EntityGenericVehicle.class,
                player.getBoundingBox().inflate(distance), v -> matchesType(v, type))) {
            double d = vehicle.distanceToSqr(player);
            if (d <= bestDistance) {
                bestDistance = d;
                best = vehicle;
            }
        }
        return best;
    }
}
