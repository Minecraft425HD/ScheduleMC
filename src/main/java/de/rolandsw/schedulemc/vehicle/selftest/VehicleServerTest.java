package de.rolandsw.schedulemc.vehicle.selftest;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.vehicle.Main;
import de.rolandsw.schedulemc.vehicle.TireType;
import de.rolandsw.schedulemc.vehicle.VehicleRegistry;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Nur für die Entwicklung, dedizierter Server: -Dschedulemc.servertest=drive prüft das Fahren über das Netz mit
 * dem Client "Dev" (und, wenn verbunden, "Tester2"), =restart prüft danach die gespeicherten Fahrzeuge.
 */
@Mod.EventBusSubscriber(modid = Main.MODID, value = Dist.DEDICATED_SERVER)
public final class VehicleServerTest {
    private static final String MODE = System.getProperty("schedulemc.servertest", "");
    private static final Logger LOG = LogUtils.getLogger();
    private static final int Y = -60;
    private static final UUID PARKED = UUID.fromString("00000000-0000-4000-8000-00000000c001");

    private record Step(int ticks, Consumer<MinecraftServer> run) {}

    private static final List<Step> PLAN = new ArrayList<>();
    private static final Map<String, String> REPORTS = new HashMap<>();
    // wo das Fahrzeug auf dem Server stand, als die Meldung des Clients ankam
    private static final Map<String, Vec3> SERVER_AT = new HashMap<>();
    private static boolean started;
    private static int index, clock, checks, failures;
    private static VehicleEntity car;
    private static double startX, startZ;
    private static float startYaw;
    private static int waited;

    private VehicleServerTest() {}

    @SubscribeEvent
    public static void chat(ServerChatEvent event) {
        String text = event.getRawText();
        if (MODE.isEmpty() || !text.startsWith("VTR ")) return;
        String[] p = text.split(" ", 3);
        String key = event.getPlayer().getGameProfile().getName() + ":" + p[1];
        REPORTS.put(key, p[2]);
        if (car != null) SERVER_AT.put(key, car.position());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (MODE.isEmpty() || event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (!started) {
            // auf den zweiten Spieler höchstens 3 Minuten warten
            if (MODE.equals("drive") && (player(server, "Dev") == null || player(server, "Tester2") == null && ++waited < 3600)) return;
            started = true;
            if (MODE.equals("drive")) planDrive();
            else planRestart();
        }
        if (index >= PLAN.size()) return;
        if (++clock >= PLAN.get(index).ticks) {
            clock = 0;
            Step step = PLAN.get(index++);
            try {
                step.run.accept(server);
            } catch (Throwable t) {
                failures++;
                LOG.error("SERVERTEST FAIL in step {}", index, t);
            }
        }
    }

    private static void after(int ticks, Consumer<MinecraftServer> run) {
        PLAN.add(new Step(ticks, run));
    }

    private static void check(String what, boolean good, Object value) {
        checks++;
        if (!good) failures++;
        LOG.info("SERVERTEST {} {} -> {}", good ? "OK  " : "FAIL", what, value);
    }

    private static ServerPlayer player(MinecraftServer server, String name) {
        return server.getPlayerList().getPlayerByName(name);
    }

    private static ServerPlayer dev(MinecraftServer server) {
        return player(server, "Dev");
    }

    private static void tell(MinecraftServer server, String name, String command) {
        ServerPlayer p = player(server, name);
        if (p != null) p.sendSystemMessage(Component.literal("[VT] " + command));
    }

    private static void client(int ticks, String command) {
        after(ticks, s -> tell(s, "Dev", command));
    }

    private static VehicleEntity spawn(ServerLevel level, VehicleType type, double x, double y, double z, float yaw) {
        VehicleEntity v = VehicleRegistry.entity(type).create(level);
        v.moveTo(x, y, z, yaw, 0);
        v.fillNewVehicle();
        v.setBattery(VehicleEntity.MAX_BATTERY);
        level.addFreshEntity(v);
        return v;
    }

    private static void ground(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(-20, Y - 1, -20, 20, Y + 3, 220)) {
            var want = pos.getY() == Y - 1 ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState() : Blocks.AIR.defaultBlockState();
            if (level.getBlockState(pos) != want) level.setBlock(pos, want, 2);
        }
        for (BlockPos pos : BlockPos.betweenClosed(40, Y - 2, -20, 60, Y - 1, 120)) level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
    }

    private static void clear(ServerLevel level) {
        List<Entity> away = new ArrayList<>();
        for (Entity e : level.getAllEntities()) if (!(e instanceof ServerPlayer)) away.add(e);
        away.forEach(Entity::discard);
    }

    /** Neues Fahrzeug, Dev steigt ein und startet den Motor. */
    private static void drive(VehicleType type, double x, double y, double z) {
        after(10, s -> {
            tell(s, "Dev", "release");
            dev(s).stopRiding();
        });
        // erst aussteigen lassen, dann versetzen: beides im selben Tick meldet auch Vanilla als zu schnell
        after(10, s -> {
            ServerLevel l = s.overworld();
            if (car != null) car.discard();
            car = spawn(l, type, x, y, z, 0);
            car.setOwnerId(dev(s).getUUID());
            car.setPlate("DEV-900");
            dev(s).teleportTo(l, x + 3, y, z, 90, 0);
        });
        after(20, s -> dev(s).startRiding(car, true));
        client(20, "engine");
        after(90, s -> check(type.id + ": engine started over the network", car.isEngineOn(), car.isEngineOn()));
    }

    private static void report(String key) {
        client(1, "report " + key);
    }

    /** Vergleich Server/Client nach dem Ausrollen. */
    private static void agree(String type, String key) {
        client(1, "release");
        // ausrollen lassen (das Flugzeug braucht am längsten)
        after(140, s -> tell(s, "Dev", "report " + key));
        after(20, s -> {
            String state = REPORTS.get("Dev:" + key);
            Vec3 at = SERVER_AT.get("Dev:" + key);
            if (state == null || state.equals("none") || at == null) {
                check(type + ": client answers", false, state);
                return;
            }
            String[] p = state.split(" ");
            double d = at.distanceTo(new Vec3(Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2])));
            check(type + ": server and client agree", d < 0.3, String.format("%.2f blocks apart, client speed %s", d, p[3]));
        });
    }

    private static void planDrive() {
        after(60, s -> {
            ServerLevel l = s.overworld();
            l.setDayTime(2000);
            l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, s);
            l.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, s);
            l.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, s);
            clear(l);
            ground(l);
            dev(s).setGameMode(GameType.CREATIVE);
        });
        // Auto: fahren, lenken, rückwärts, Server und Client gleich
        drive(VehicleType.SPORTS_CAR, 0.5, Y, 4.5);
        after(1, s -> {
            startZ = car.getZ();
            tell(s, "Dev", "key up 1");
        });
        after(120, s -> {
            check("sports car drives over the network", car.getZ() - startZ > 30, String.format("%.1f blocks in 6 s", car.getZ() - startZ));
            startYaw = car.getYRot();
            tell(s, "Dev", "key left 1");
        });
        after(20, s -> {
            check("steers over the network", car.getYRot() < startYaw - 5, car.getYRot() - startYaw);
            tell(s, "Dev", "shot car_driving");
        });
        agree("sports car", "a");
        after(5, s -> {
            startZ = car.getZ();
            startX = car.getX();
            tell(s, "Dev", "key down 1");
        });
        after(60, s -> check("reverses over the network", Math.hypot(car.getX() - startX, car.getZ() - startZ) > 4,
                Math.hypot(car.getX() - startX, car.getZ() - startZ)));
        agree("sports car reversing", "b");
        // Sprit leer: der Motor geht aus, weiterfahren geht nicht
        after(1, s -> {
            car.setFuel(1);
            tell(s, "Dev", "key up 1");
        });
        after(160, s -> {
            check("engine stops when the tank is empty", !car.isEngineOn(), car.getFuel() + " mB");
            startX = car.getX();
            startZ = car.getZ();
        });
        after(40, s -> check("cannot drive with an empty tank", Math.hypot(car.getX() - startX, car.getZ() - startZ) < 0.5,
                Math.hypot(car.getX() - startX, car.getZ() - startZ)));
        client(1, "release");
        // Motorrad mit Wheelie
        drive(VehicleType.MOTORCYCLE, 0.5, Y, 4.5);
        client(1, "key up 1");
        client(30, "key sprint 1");
        after(40, s -> {
            check("wheelie arrives on the server", car.getXRot() < -20, car.getXRot());
            tell(s, "Dev", "shot wheelie");
        });
        agree("motorcycle", "c");
        // Boot im Wasser
        drive(VehicleType.MOTORBOAT, 50.5, Y - 0.5, 4.5);
        after(1, s -> {
            startZ = car.getZ();
            tell(s, "Dev", "key up 1");
        });
        after(100, s -> check("boat drives over the network", car.getZ() - startZ > 12, car.getZ() - startZ));
        agree("boat", "d");
        // Flugzeug: abheben, steigen, nicht hinausgeworfen werden
        drive(VehicleType.AIRPLANE, 0.5, Y, 4.5);
        client(1, "key up 1");
        client(60, "key jump 1");
        after(120, s -> {
            check("airplane climbs over the network", car.getY() > Y + 10, car.getY() - Y);
            check("pilot is not kicked", dev(s) != null && dev(s).getVehicle() == car, dev(s) != null);
            tell(s, "Dev", "shot flight");
        });
        client(1, "key jump 0");
        client(1, "key sprint 1");
        after(160, s -> {
            check("airplane comes down again", car.getY() < Y + 2, car.getY() - Y);
            tell(s, "Dev", "key sprint 0");
        });
        agree("airplane", "e");
        // Aussteigen
        client(5, "key shift 1");
        client(8, "key shift 0");
        after(10, s -> check("gets out over the network", dev(s).getVehicle() == null, dev(s).getVehicle()));
        // zweiter Spieler: Mitfahrer und eigenes Fahrzeug
        after(10, s -> {
            ServerPlayer other = player(s, "Tester2");
            if (other == null) {
                LOG.info("SERVERTEST no second player, skipping the two player checks");
                return;
            }
            ServerLevel l = s.overworld();
            other.setGameMode(GameType.CREATIVE);
            if (car != null) car.discard();
            car = spawn(l, VehicleType.STATION_WAGON, 0.5, Y, 4.5, 0);
            VehicleEntity second = spawn(l, VehicleType.SMALL_CAR, -8.5, Y, 4.5, 0);
            dev(s).teleportTo(l, 3, Y, 4.5, 90, 0);
            dev(s).startRiding(car, true);
            other.startRiding(second, true);
        });
        after(20, s -> {
            tell(s, "Dev", "engine");
            tell(s, "Tester2", "engine");
        });
        after(90, s -> {
            tell(s, "Dev", "key up 1");
            tell(s, "Tester2", "key up 1");
        });
        after(60, s -> {
            ServerPlayer other = player(s, "Tester2");
            if (other == null || !(other.getVehicle() instanceof VehicleEntity second)) return;
            check("two drivers at once", car.getZ() > 8 && second.getZ() > 8, String.format("%.1f / %.1f", car.getZ(), second.getZ()));
            tell(s, "Tester2", "shot sees_other");
        });
        client(1, "release");
        after(1, s -> tell(s, "Tester2", "release"));
        after(40, s -> {
            ServerPlayer other = player(s, "Tester2");
            if (other == null) return;
            other.stopRiding();
            other.teleportTo(s.overworld(), car.getX() + 2.5, Y, car.getZ(), 90, 0);
        });
        after(20, s -> {
            ServerPlayer other = player(s, "Tester2");
            if (other != null) other.startRiding(car, true);
        });
        after(20, s -> {
            ServerPlayer other = player(s, "Tester2");
            if (other != null) {
                check("second player rides along as passenger", car.getPassengers().size() == 2 && car.getDriver() == dev(s), car.getPassengers().size());
                tell(s, "Tester2", "shot passenger");
                other.stopRiding();
            }
        });
        // Neu anmelden im Fahrzeug: danach wieder drin
        after(10, s -> {
            if (car == null || dev(s).getVehicle() != car) {
                ServerLevel l = s.overworld();
                if (car != null) car.discard();
                car = spawn(l, VehicleType.STATION_WAGON, 0.5, Y, 4.5, 0);
                dev(s).teleportTo(l, 3, Y, 4.5, 90, 0);
                dev(s).startRiding(car, true);
            }
        });
        // danach ist es eine neu geladene Instanz, deshalb zählt die UUID
        UUID[] ridden = new UUID[1];
        after(1, s -> ridden[0] = car.getUUID());
        client(20, "reconnect");
        after(400, s -> {
            Entity back = dev(s) == null ? null : dev(s).getVehicle();
            check("back in the vehicle after logging in again", back != null && back.getUUID().equals(ridden[0]),
                    dev(s) == null ? "offline" : back);
        });
        // Geparktes Fahrzeug mit Daten für den Neustart
        after(10, s -> {
            ServerLevel l = s.overworld();
            VehicleEntity parked = VehicleRegistry.entity(VehicleType.DELIVERY_VAN).create(l);
            parked.setUUID(PARKED);
            parked.moveTo(-10.5, Y, 20.5, 90, 0);
            parked.fillNewVehicle();
            parked.setOwnerId(dev(s).getUUID());
            parked.setPlate("DEV-777");
            parked.setPaintColor(4);
            parked.setMotorLevel(3);
            parked.setTankLevel(2);
            parked.setTire(TireType.PREMIUM);
            parked.setLocked(true, false);
            parked.setFuel(4321);
            parked.condition().setDamage(12);
            parked.condition().setOdometer(1234);
            parked.trunk().addItem(new ItemStack(Items.EMERALD, 7));
            l.addFreshEntity(parked);
        });
        after(5, s -> {
            tell(s, "Dev", "quit");
            tell(s, "Tester2", "quit");
        });
        after(40, s -> {
            s.saveEverything(false, true, true);
            LOG.info("SERVERTEST DONE: {} checks, {} failures", checks, failures);
            s.halt(false);
        });
    }

    private static void planRestart() {
        after(100, s -> s.overworld().setChunkForced(-1, 1, true));
        after(100, s -> {
            Entity e = s.overworld().getEntity(PARKED);
            check("parked vehicle is back after a restart", e instanceof VehicleEntity, e);
            if (e instanceof VehicleEntity v) {
                check("keeps plate, paint and owner", v.getPlate().equals("DEV-777") && v.getPaintColor() == 4 && v.getOwnerId() != null, v.getPlate());
                check("keeps upgrades", v.getMotorLevel() == 3 && v.getTankLevel() == 2 && v.getTire() == TireType.PREMIUM, v.getTire());
                check("keeps lock, fuel, damage, odometer", v.isLocked() && v.getFuel() == 4321 && Math.abs(v.getDamage() - 12) < 0.01 && v.getOdometer() == 1234,
                        v.getFuel() + " " + v.getDamage() + " " + v.getOdometer());
                check("keeps the trunk", v.trunk().countItem(Items.EMERALD) == 7, v.trunk().countItem(Items.EMERALD));
                check("stands where it was", Math.abs(v.getX() + 10.5) < 0.2 && Math.abs(v.getZ() - 20.5) < 0.2, v.position());
            }
            LOG.info("SERVERTEST DONE: {} checks, {} failures", checks, failures);
            s.halt(false);
        });
    }
}
