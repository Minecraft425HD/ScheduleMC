package de.rolandsw.schedulemc.vehicle.selftest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.vehicle.Main;
import de.rolandsw.schedulemc.vehicle.VehicleRegistry;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Nur für die Entwicklung (nicht in der fertigen Jar): spielt mit -Dschedulemc.selftest=&lt;Liste&gt; einen Ablauf
 * durch. Liste: Fahrzeug-IDs mit Komma, "all", "ramming" oder "open" (alle hinstellen und offen lassen).
 */
@Mod.EventBusSubscriber(modid = Main.MODID, value = Dist.CLIENT)
public final class VehicleSelfTest {
    private static final String PLAN_PROPERTY = System.getProperty("schedulemc.selftest", "");
    private static final Logger LOG = LogUtils.getLogger();
    private static final Minecraft MC = Minecraft.getInstance();
    private static final int Y = -60;

    private record Step(int ticks, Runnable run) {}

    private static final List<Step> PLAN = new ArrayList<>();
    private static boolean started;
    private static int index, clock, failures, checks;
    private static double startX, startZ, rememberedY;
    private static float startYaw;
    private static int startFuel;
    private static long startOdometer;

    private VehicleSelfTest() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        // "remote" steuert VehicleRemoteClient, dort darf hier keine Welt angelegt werden
        if (PLAN_PROPERTY.isEmpty() || PLAN_PROPERTY.equals("remote") || event.phase != TickEvent.Phase.END) return;
        if (!started && MC.screen instanceof TitleScreen) {
            started = true;
            MC.options.pauseOnLostFocus = false;
            plan();
            LevelSettings settings = new LevelSettings("Selbsttest", GameType.CREATIVE, false, Difficulty.EASY, true, new GameRules(), WorldDataConfiguration.DEFAULT);
            MC.createWorldOpenFlows().createFreshLevel("selftest_" + System.currentTimeMillis(), settings, new WorldOptions(1, false, false),
                    registry -> registry.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
        }
        if (!started || MC.player == null || MC.level == null || MC.screen != null && index == 0 && clock == 0) return;
        observe();
        if (index >= PLAN.size()) return;
        if (++clock >= PLAN.get(index).ticks) {
            clock = 0;
            Step step = PLAN.get(index++);
            try {
                step.run.run();
            } catch (Throwable t) {
                failures++;
                LOG.error("TEST FAIL in step {}", index, t);
            }
        }
    }

    static void after(int ticks, Runnable r) { PLAN.add(new Step(ticks, r)); }

    static void check(String what, boolean good, Object value) {
        checks++;
        if (!good) failures++;
        LOG.info("TEST {} {} -> {}", good ? "OK  " : "FAIL", what, value);
    }

    static void server(Consumer<ServerPlayer> r) {
        MC.getSingleplayerServer().execute(() -> {
            try {
                r.accept(MC.getSingleplayerServer().getPlayerList().getPlayers().get(0));
            } catch (Throwable t) {
                failures++;
                LOG.error("TEST FAIL on server", t);
            }
        });
    }

    static void key(KeyMapping k, boolean down) { KeyMapping.set(k.getKey(), down); }

    static void press(KeyMapping k) { KeyMapping.click(k.getKey()); }

    static void shot(String name) {
        Screenshot.grab(MC.gameDirectory, "vehicle_" + name + ".png", MC.getMainRenderTarget(), t -> {});
    }

    static VehicleEntity car() {
        if (MC.player.getVehicle() instanceof VehicleEntity v) return v;
        for (Entity e : MC.level.entitiesForRendering()) if (e instanceof VehicleEntity v) return v;
        return null;
    }

    static VehicleEntity serverCar(ServerPlayer p) {
        Entity e = p.getVehicle();
        if (e instanceof VehicleEntity v) return v;
        for (Entity x : p.serverLevel().getAllEntities()) if (x instanceof VehicleEntity v) return v;
        return null;
    }

    static void standAt(double x, double y, double z, double tx, double ty, double tz) {
        Vec3 d = new Vec3(tx - x, ty - (y + 1.62), tz - z);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        server(p -> {
            p.getAbilities().flying = p.isCreative();
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), x, y, z, yaw, pitch);
        });
    }

    private static double front(VehicleType t) { return t.dimensions.hitbox().stream().mapToDouble(k -> -k.z() + k.width() / 2).max().orElse(1); }
    private static double back(VehicleType t) { return t.dimensions.hitbox().stream().mapToDouble(k -> k.z() + k.width() / 2).max().orElse(1); }
    private static double halfWidth(VehicleType t) { return t.dimensions.hitbox().stream().filter(k -> k.y() < 0.5).mapToDouble(k -> Math.abs(k.x()) + k.width() / 2).max().orElse(1); }

    /** Leere Testfläche; Wasserbecken bei x 50 bis 90. */
    static void ground(ServerLevel l) {
        for (BlockPos b : BlockPos.betweenClosed(-22, Y - 1, -20, 40, Y + 4, 120)) {
            var want = b.getY() == Y - 1 ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState() : Blocks.AIR.defaultBlockState();
            if (l.getBlockState(b) != want) l.setBlock(b, want, 2);
        }
        for (BlockPos b : BlockPos.betweenClosed(50, Y - 2, -20, 90, Y - 1, 90)) l.setBlock(b, Blocks.WATER.defaultBlockState(), 2);
    }

    static void clear(ServerLevel l) {
        List<Entity> away = new ArrayList<>();
        for (Entity e : l.getAllEntities()) if (!(e instanceof ServerPlayer)) away.add(e);
        away.forEach(Entity::discard);
    }

    static VehicleEntity spawn(ServerLevel l, VehicleType type, double x, double y, double z, float yaw) {
        VehicleEntity v = VehicleRegistry.entity(type).create(l);
        v.moveTo(x, y, z, yaw, 0);
        v.fillNewVehicle();
        l.addFreshEntity(v);
        return v;
    }

    /** Kennzeichen ansehen: jedes Fahrzeug von hinten, Boot und Flugzeug von der Seite. */
    private static void showPlates(VehicleType type) {
        boolean sides = type.kind != VehicleType.Kind.LAND;
        after(5, () -> {
            MC.options.hideGui = true;
            MC.options.setCameraType(CameraType.FIRST_PERSON);
            server(p -> {
                ServerLevel l = p.serverLevel();
                clear(l);
                if (type.ordinal() == 0) ground(l);
                p.setGameMode(GameType.CREATIVE);
                VehicleEntity v = spawn(l, type, 0.5, Y, 4.5, 0);
                v.setPlate(type == VehicleType.POLICE_CAR ? "ST-P 001" : type == VehicleType.AMBULANCE ? "ST-R 001" : String.format("DEV-%03d", type.ordinal() + 1));
            });
            // Front nach Süden: hinten ist Norden, die linke Seite Osten
            if (sides) standAt(0.5 + (type == VehicleType.AIRPLANE ? 4.2 : 3.6), Y, type == VehicleType.AIRPLANE ? 2.5 : 5, 0.5, Y + 0.8, type == VehicleType.AIRPLANE ? 2.5 : 5);
            else standAt(0.5, Y, 4.5 - back(type) - 1.7, 0.5, Y + 0.7, 4.5 - back(type));
        });
        after(30, () -> shot("plate_" + type.id));
    }

    private static void keepOpen() {
        MC.options.hideGui = false;
        MC.options.setCameraType(CameraType.FIRST_PERSON);
        server(p -> {
            ServerLevel l = p.serverLevel();
            clear(l);
            ground(l);
            for (BlockPos b : BlockPos.betweenClosed(-60, Y - 1, -60, 45, Y - 1, 100)) l.setBlock(b, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 2);
            p.setGameMode(GameType.CREATIVE);
            p.getInventory().clearContent();
            int i = 0;
            for (VehicleType t : VehicleType.values()) {
                VehicleEntity v;
                switch (t.kind) {
                    case WATER -> v = spawn(l, t, 55, Y - 0.5, 0, 0);
                    case AIR -> v = spawn(l, t, -32, Y, 0, 0);
                    default -> {
                        v = spawn(l, t, -14.5 + (i % 8) * 6, Y, i < 8 ? 6 : -4, 180);
                        i++;
                    }
                }
                v.setPlate(t.isStateVehicle() ? (t == VehicleType.POLICE_CAR ? "ST-P 001" : "ST-R 001") : String.format("DEV-%03d", t.ordinal() + 1));
                v.setPaintColor(t.ordinal() % 5);
                p.getInventory().add(new ItemStack(VehicleRegistry.item(t)));
            }
        });
        standAt(6.5, Y, 1, 6.5, Y + 1, 6);
        LOG.info("TEST game stays open");
    }

    private static void plan() {
        after(60, () -> server(p -> {
            ServerLevel l = p.serverLevel();
            l.setDayTime(5000);
            l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, l.getServer());
            l.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, l.getServer());
            l.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, l.getServer());
            l.setWeatherParameters(100000, 0, false, false);
        }));
        if (PLAN_PROPERTY.equals("open")) {
            after(20, VehicleSelfTest::keepOpen);
            after(60, () -> shot("all"));
            return;
        }
        if (PLAN_PROPERTY.equals("plates")) {
            for (VehicleType type : VehicleType.values()) showPlates(type);
        } else if (PLAN_PROPERTY.equals("ramming")) {
            planRamming();
        } else if (PLAN_PROPERTY.equals("features")) {
            VehicleFeatureTest.plan();
        } else if (PLAN_PROPERTY.equals("linkage")) {
            VehicleFeatureTest.planLinkage();
        } else {
            List<VehicleType> types = new ArrayList<>();
            if (PLAN_PROPERTY.equals("all")) types.addAll(List.of(VehicleType.values()));
            else for (String id : PLAN_PROPERTY.split(",")) types.add(VehicleType.byId(id.trim()));
            types.forEach(VehicleSelfTest::planType);
        }
        after(10, () -> LOG.info("TEST DONE: {} checks, {} failures", checks, failures));
        after(20, MC::stop);
    }

    private static double highest, deepest;
    private static boolean ramming;

    /** Große Fahrzeuge rammen kleine aus vielen Winkeln, lenken und schieben dabei; keines darf hinauf oder hinein. */
    private static void planRamming() {
        VehicleType[] big = {VehicleType.AMBULANCE, VehicleType.LARGE_PICKUP, VehicleType.OFFROADER, VehicleType.SPORTS_CAR},
                small = {VehicleType.QUAD, VehicleType.MOTORCYCLE, VehicleType.SMALL_CAR, VehicleType.SPORTS_CAR};
        int number = 0;
        for (VehicleType a : big) for (VehicleType b : small) {
            int i = number++;
            float across = (i * 37) % 180;
            double offset = (i % 5 - 2) * 0.55;
            after(2, () -> server(p -> {
                p.stopRiding();
                clear(p.serverLevel());
                if (i == 0) ground(p.serverLevel());
                p.setGameMode(GameType.CREATIVE);
                VehicleEntity v = spawn(p.serverLevel(), a, 0.5, Y, 0.5, 0);
                spawn(p.serverLevel(), b, 0.5 + offset, Y, 14.5, across);
                p.startRiding(v, true);
            }));
            after(10, () -> key(Main.START_KEY, true));
            after(60, () -> key(Main.START_KEY, false));
            after(2, () -> {
                check(a.id + " engine for ramming", car().isEngineOn(), car().isEngineOn());
                MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                highest = Y;
                deepest = 0;
                ramming = true;
                key(MC.options.keyUp, true);
            });
            after(45, () -> key(MC.options.keyLeft, true));
            after(14, () -> { key(MC.options.keyLeft, false); key(MC.options.keyRight, true); });
            after(16, () -> {
                ramming = false;
                key(MC.options.keyRight, false);
                key(MC.options.keyUp, false);
                boolean good = highest < Y + 0.05 && deepest < 0.06;
                check(a.id + " rams " + b.id, good, String.format("at most %.2f high, %.2f inside", highest - Y, deepest));
                if (!good) shot("ramming_" + a.id + "_" + b.id);
            });
        }
    }

    private static void observe() {
        if (!ramming || !(MC.player.getVehicle() instanceof VehicleEntity me)) return;
        highest = Math.max(highest, me.getY());
        for (Entity e : MC.level.entitiesForRendering()) if (e instanceof VehicleEntity v && v != me) {
            highest = Math.max(highest, v.getY());
            for (Entity x : me.getParts()) for (Entity y : v.getParts()) {
                var s = x.getBoundingBox();
                var t = y.getBoundingBox();
                if (!s.intersects(t)) continue;
                double depth = Math.min(Math.min(s.maxX, t.maxX) - Math.max(s.minX, t.minX), Math.min(s.maxZ, t.maxZ) - Math.max(s.minZ, t.minZ));
                deepest = Math.max(deepest, depth);
            }
        }
    }

    private static void planType(VehicleType type) {
        String n = type.id + "_";
        boolean land = type.kind == VehicleType.Kind.LAND, water = type.kind == VehicleType.Kind.WATER, air = type.kind == VehicleType.Kind.AIR;
        double X = water ? 70.5 : 0.5, Z = 4.5, f = front(type), b = back(type), hw = halfWidth(type), floor = water ? Y - 1 + 0.889 - VehicleType.BOAT_DRAUGHT : Y;
        after(5, () -> {
            LOG.info("TEST ---- {}", type.id);
            for (KeyMapping k : MC.options.keyMappings) k.setDown(false);
            server(p -> {
                p.stopRiding();
                clear(p.serverLevel());
                ground(p.serverLevel());
                p.setGameMode(GameType.CREATIVE);
                p.getInventory().clearContent();
                p.getInventory().setItem(0, new ItemStack(VehicleRegistry.item(type)));
                p.getInventory().selected = 0;
            });
            MC.options.hideGui = true;
            MC.options.setCameraType(CameraType.FIRST_PERSON);
        });
        after(10, () -> standAt(X, Y + (water ? 1 : 0), 0.5, X, Y, Z));
        after(15, () -> {
            MC.player.setYRot(0);
            if (water) MC.gameMode.useItem(MC.player, InteractionHand.MAIN_HAND);
            else MC.gameMode.useItemOn(MC.player, InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(X, Y, Z), Direction.UP, BlockPos.containing(X, Y - 1, Z), false));
        });
        after(25, () -> {
            VehicleEntity v = car();
            check("vehicle placed", v != null && v.type == type, v);
            check(water ? "floats" : "stands on the ground", Math.abs(v.getY() - floor) < 0.06, String.format("%.2f", v.getY() - floor));
            check("not stuck in blocks", water || v.isNotStuck(), v.position());
            check("owner is the player", MC.player.getUUID().equals(v.getOwnerId()), v.getOwnerId());
            check("tank a quarter full, engine off", v.getFuel() == v.getTankCapacity() / 4 && !v.isEngineOn(), v.getFuel());
            check("state plate only for police and ambulance", type.isStateVehicle() == v.getPlate().startsWith("ST-"), v.getPlate());
            double w = Math.max(type.dimensions.length(), type.dimensions.width());
            server(p -> {
                VehicleEntity s = serverCar(p);
                if (!type.isStateVehicle()) s.setPlate("DEV-" + String.format("%03d", type.ordinal() + 1));
                s.setPaintColor(2);
                s.setBattery(VehicleEntity.MAX_BATTERY);
            });
            standAt(X + w * 0.75, Y + w * 0.35, v.getZ() + w * 0.95, X, Y + 0.6, v.getZ());
        });
        after(15, () -> shot(n + "1_front"));
        if (land) {
            double[][] sides = {{X, Z + f + 2, 180, 0}, {X, Z - b - 2, 0, 1}, {X + hw + 2, Z, 90, 2}, {X - hw - 2, Z, -90, 3}};
            for (double[] a : sides) {
                after(3, () -> server(p -> {
                    p.getAbilities().flying = false;
                    p.onUpdateAbilities();
                    p.teleportTo(p.serverLevel(), a[0], Y, a[1], (float) a[2], 0);
                }));
                after(8, () -> key(MC.options.keyUp, true));
                after(22, () -> {
                    key(MC.options.keyUp, false);
                    double dx = Math.abs(MC.player.getX() - car().getX()) - 0.3, dz = Math.abs(MC.player.getZ() - car().getZ()) - 0.3;
                    double gap = a[3] == 0 ? dz - f : a[3] == 1 ? dz - b : dx - hw;
                    check(new String[]{"hitbox front", "hitbox back", "hitbox left", "hitbox right"}[(int) a[3]], Math.abs(gap) < 0.15, String.format("gap %.2f", gap));
                });
            }
        }
        // Verschlossen: kein Einsteigen
        after(3, () -> {
            VehicleEntity v = car();
            standAt(X, water ? Y + 1 : Y, v.getZ() - b - 1.6, X, v.getY() + (air ? 1.4 : 0.7), v.getZ() - b + 0.4);
            server(p -> serverCar(p).setLocked(true, false));
        });
        after(15, () -> {
            check("clickable", MC.hitResult instanceof EntityHitResult, MC.hitResult instanceof EntityHitResult t ? t.getEntity().getClass().getSimpleName() : MC.hitResult.getType());
            if (MC.hitResult instanceof EntityHitResult t) MC.gameMode.interact(MC.player, t.getEntity(), InteractionHand.MAIN_HAND);
        });
        after(8, () -> {
            check("locked vehicle stays closed", MC.player.getVehicle() == null, MC.player.getVehicle());
            server(p -> serverCar(p).setLocked(false, false));
        });
        after(8, () -> {
            if (MC.hitResult instanceof EntityHitResult t) MC.gameMode.interact(MC.player, t.getEntity(), InteractionHand.MAIN_HAND);
        });
        after(12, () -> {
            check("entered as driver", MC.player.getVehicle() == car() && car().getDriver() == MC.player, MC.player.getVehicle());
            MC.player.setYRot(car().getYRot());
            MC.player.setXRot(5);
        });
        after(5, () -> {
            MC.options.hideGui = false;
            shot(n + "2_driver");
        });
        // Ohne Motor keine Fahrt, auch nicht mit Gas
        after(3, () -> {
            startZ = car().getZ();
            key(MC.options.keyUp, true);
        });
        after(15, () -> {
            check("engine off, no driving", Math.abs(car().getZ() - startZ) < 0.3, car().getZ() - startZ);
            key(MC.options.keyUp, false);
            // Manipulierter Client: das Fahrzeug trotzdem versetzen, der Server muss es zurückholen
            startZ = car().getZ();
        });
        after(2, () -> car().setPos(car().getX(), car().getY(), car().getZ() + 4));
        after(10, () -> {
            check("server rejects driving without engine (client)", Math.abs(car().getZ() - startZ) < 0.5, car().getZ() - startZ);
            server(p -> check("server rejects driving without engine (server)", Math.abs(serverCar(p).getZ() - startZ) < 0.5, serverCar(p).getZ() - startZ));
        });
        after(2, () -> key(Main.START_KEY, true));
        after(70, () -> {
            key(Main.START_KEY, false);
            check("engine starts with the key", car().isEngineOn(), car().isEngineOn() + " battery " + car().getBattery() + " fuel " + car().getFuel());
            MC.options.hideGui = true;
        });
        after(2, () -> {
            MC.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            MC.player.setYRot(car().getYRot() + 40);
            MC.player.setXRot(-12);
            key(MC.options.keyLeft, true);
            server(p -> {
                for (int i = 1; i < type.dimensions.seats().size(); i++) {
                    Villager z = EntityType.VILLAGER.create(p.level());
                    z.setNoAi(true);
                    z.moveTo(p.position());
                    p.level().addFreshEntity(z);
                    z.startRiding(p.getVehicle(), true);
                }
                serverCar(p).trunk().addItem(new ItemStack(Items.DIAMOND, 3));
                serverCar(p).setMotorLevel(2);
                serverCar(p).setTankLevel(2);
            });
        });
        after(15, () -> {
            Set<String> places = new HashSet<>();
            for (Entity e : car().getPassengers()) places.add(String.format("%.2f/%.2f", e.getX() - car().getX(), e.getZ() - car().getZ()));
            check("every seat taken once", places.size() == type.dimensions.seats().size(), places.size() + " seats");
            check("steers while standing", car().steering(1) > 20, car().steering(1));
            shot(n + "3_full");
            key(MC.options.keyLeft, false);
            server(p -> {
                VehicleEntity s = serverCar(p);
                CompoundTag tag = new CompoundTag();
                boolean saved = s.save(tag);
                Entity loaded = EntityType.loadEntityRecursive(tag, p.level(), x -> x);
                boolean same = loaded instanceof VehicleEntity v && v.type == type && v.getPassengers().size() == type.dimensions.seats().size() - 1
                        && s.getPlate().equals(v.getPlate()) && java.util.Objects.equals(s.getOwnerId(), v.getOwnerId()) && v.getPaintColor() == 2
                        && v.getMotorLevel() == 2 && v.getTankLevel() == 2 && v.getFuel() == s.getFuel() && v.getBattery() == s.getBattery()
                        && (type.trunkSlots == 0 || v.trunk().countItem(Items.DIAMOND) == 3);
                check("save and load keeps everything", saved && same, loaded != null);
                s.setMotorLevel(1);
                s.setTankLevel(1);
            });
        });
        after(10, () -> {
            MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            MC.player.setYRot(car().getYRot());
            MC.player.setXRot(18);
            startX = car().getX();
            startZ = car().getZ();
            startFuel = car().getFuel();
            startOdometer = car().getOdometer();
            key(MC.options.keyUp, true);
        });
        after(air ? 75 : 55, () -> {
            double way = car().getZ() - startZ;
            float top = type.topSpeedPerTick(1);
            check("drives forward", way > 7 && Math.abs(car().getX() - startX) < 0.5, String.format("%.1f blocks, %.1f km/h", way, car().speed() * 72));
            check("not faster than motor 1 allows", car().speed() <= top * (type.wheelie() > 0 ? 1.21F : 1.001F), String.format("%.1f of %.1f km/h", car().speed() * 72, type.topSpeedKmh(1)));
            startYaw = car().getYRot();
            if (air) key(MC.options.keyJump, true);
            else key(MC.options.keyLeft, true);
        });
        if (air) {
            after(60, () -> {
                check("climbs", car().getY() > Y + 4, String.format("%.1f blocks high", car().getY() - Y));
                key(MC.options.keyJump, false);
                key(MC.options.keyLeft, true);
            });
            after(20, () -> {
                rememberedY = car().getY();
                shot(n + "4_flight");
            });
            after(30, () -> {
                check("holds height", Math.abs(car().getY() - rememberedY) < 0.5, String.format("%.2f", car().getY() - rememberedY));
                check("flies a left turn", car().getYRot() < startYaw - 5, car().getYRot() - startYaw);
                key(MC.options.keyLeft, false);
                key(MC.options.keySprint, true);
            });
            after(90, () -> {
                key(MC.options.keySprint, false);
                key(MC.options.keyUp, false);
                key(MC.options.keyDown, true);
            });
            after(90, () -> {
                check("landed and stopped", car().onGround() && Math.abs(car().speed()) < 0.2, String.format("height %.2f, speed %.1f", car().getY() - Y, car().speed() * 72));
                check("passengers unharmed", car().getPassengers().size() == type.dimensions.seats().size(), car().getPassengers().size());
                key(MC.options.keyDown, false);
            });
        } else {
            after(12, () -> {
                check("turns left", car().getYRot() < startYaw - 3, String.format("%.0f degrees", car().getYRot() - startYaw));
                shot(n + "4_turn");
                key(MC.options.keyLeft, false);
                key(MC.options.keyUp, false);
                key(MC.options.keyDown, true);
            });
            after(water ? 110 : 80, () -> {
                check("reverses", car().speed() < -0.05, String.format("%.1f km/h", car().speed() * 72));
                key(MC.options.keyDown, false);
            });
        }
        after(water || air ? 60 : 30, () -> server(p -> {
            VehicleEntity s = serverCar(p);
            double d = s.position().distanceTo(car().position());
            check("server and client agree", d < 0.1, String.format("%.3f", d));
            check("uses fuel", s.getFuel() < startFuel, startFuel - s.getFuel() + " mB");
            check("counts distance", s.getOdometer() > startOdometer + 5, s.getOdometer() - startOdometer + " blocks");
        }));
        after(2, () -> press(Main.HORN_KEY));
        after(6, () -> server(p -> check("horn", serverCar(p).honkedRecently(), "")));
        if (type.wheelie() > 0) {
            after(2, () -> {
                MC.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                MC.player.setYRot(car().getYRot() + 75);
                key(MC.options.keyUp, true);
                key(MC.options.keySprint, true);
            });
            after(35, () -> {
                check("wheelie", car().getXRot() < -type.wheelie() + 1 && MC.player.getY() > car().getY() + 0.3, String.format("%.0f degrees", -car().getXRot()));
                server(p -> check("wheelie on the server", serverCar(p).getXRot() < -20, serverCar(p).getXRot()));
                shot(n + "5_wheelie");
                key(MC.options.keySprint, false);
                key(MC.options.keyUp, false);
                key(MC.options.keyDown, true);
            });
            after(25, () -> key(MC.options.keyDown, false));
            after(30, () -> check("front wheel down again", car().getXRot() == 0, car().getXRot()));
        }
        if (land) {
            // Zweites Fahrzeug in den Weg stellen
            after(2, () -> {
                MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                Vec3 m = car().position().add(Vec3.directionFromRotation(0, car().getYRot()).scale(f + 5));
                float across = car().getYRot() + 90;
                server(p -> spawn(p.serverLevel(), VehicleType.SMALL_CAR, m.x, m.y, m.z, across));
            });
            after(10, () -> key(MC.options.keyUp, true));
            after(50, () -> {
                key(MC.options.keyUp, false);
                VehicleEntity me = car(), other = null;
                for (Entity e : MC.level.entitiesForRendering()) if (e instanceof VehicleEntity v && v != me) other = v;
                boolean inside = false;
                for (Entity a : me.getParts()) for (Entity c : other.getParts()) if (a.getBoundingBox().deflate(0.02).intersects(c.getBoundingBox())) inside = true;
                check("stops at another vehicle", !inside && Math.abs(me.getY() - Y) < 0.05 && Math.abs(me.speed()) < 0.08, String.format("speed %.1f, inside: %s", me.speed() * 72, inside));
                shot(n + "6_collision");
                int id = other.getId();
                server(p -> p.serverLevel().getEntity(id).discard());
            });
            after(8, () -> {
                Vec3 r = Vec3.directionFromRotation(0, car().getYRot()), m = car().position().add(r.scale(f + 2.5));
                rememberedY = car().getY();
                server(p -> {
                    for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(m).offset(-14, 0, -14), BlockPos.containing(m).offset(14, 0, 14))) {
                        double d = (pos.getX() + 0.5 - m.x) * r.x + (pos.getZ() + 0.5 - m.z) * r.z;
                        if (d > 0 && d < 9) p.level().setBlock(pos, Blocks.WHITE_CONCRETE.defaultBlockState(), 2);
                        if (d >= 9 && d < 11) for (int k = 0; k < 4; k++) p.level().setBlock(pos.above(k), Blocks.RED_CONCRETE.defaultBlockState(), 2);
                    }
                });
            });
            after(10, () -> key(MC.options.keyUp, true));
            after(70, () -> {
                check("drives up a step", Math.abs(car().getY() - rememberedY - 1) < 0.05, String.format("%.2f", car().getY() - rememberedY));
                check("stops at a wall, front free", Math.abs(car().speed()) < 0.06 && car().isNotStuck(), String.format("%.1f", car().speed() * 72));
                key(MC.options.keyUp, false);
            });
        }
        after(3, () -> key(MC.options.keyShift, true));
        after(6, () -> key(MC.options.keyShift, false));
        after(8, () -> {
            double off = Math.hypot(MC.player.getX() - car().getX(), MC.player.getZ() - car().getZ());
            check("got out", MC.player.getVehicle() == null && (water || off > 0.6 && off < hw + 1.2), String.format("distance %.2f, height %.2f", off, MC.player.getY() - car().getY()));
            check("passengers keep their seats", car().getDriver() == null && car().getPassengers().size() == type.dimensions.seats().size() - 1, car().getPassengers().size());
            server(p -> {
                VehicleEntity s = serverCar(p);
                // Niemand kann ein Fahrzeug aufnehmen: weder im Überlebensmodus noch kreativ
                p.getInventory().clearContent();
                p.setGameMode(GameType.SURVIVAL);
                for (int i = 0; i < 20; i++) s.hurt(p.damageSources().playerAttack(p), 5);
                p.setGameMode(GameType.CREATIVE);
                p.attack(s.getParts()[0]);
                s.hurt(p.damageSources().playerAttack(p), 100);
                float before = s.getDamage();
                p.level().explode(null, s.getX(), s.getY() + 1, s.getZ(), 4, Level.ExplosionInteraction.NONE);
                check("explosion only damages, once per blast", !s.isRemoved() && s.getDamage() > before && s.getDamage() <= before + 20.5, s.getDamage());
            });
        });
        after(8, () -> {
            boolean item = MC.player.getInventory().contains(new ItemStack(VehicleRegistry.item(type)));
            for (Entity e : MC.level.entitiesForRendering()) if (e instanceof ItemEntity i && i.getItem().is(VehicleRegistry.item(type))) item = true;
            check("cannot be picked up", car() != null && !item, car() != null);
        });
    }
}
