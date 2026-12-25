package de.rolandsw.schedulemc.vehicle.selftest;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.client.KeyBindings;
import de.rolandsw.schedulemc.client.screen.SmartphoneScreen;
import de.rolandsw.schedulemc.client.screen.apps.TowingServiceAppScreen;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.npc.client.screen.MerchantShopScreen;
import de.rolandsw.schedulemc.npc.data.MerchantCategory;
import de.rolandsw.schedulemc.npc.data.NPCData;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.entity.NPCEntities;
import de.rolandsw.schedulemc.npc.events.TrafficViolationHandler;
import de.rolandsw.schedulemc.npc.items.NPCItems;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import de.rolandsw.schedulemc.npc.network.OpenMerchantShopPacket;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.towing.TowingYardManager;
import de.rolandsw.schedulemc.towing.network.RequestTowingPacket;
import de.rolandsw.schedulemc.towing.network.TowingNetworkHandler;
import de.rolandsw.schedulemc.vehicle.Main;
import de.rolandsw.schedulemc.vehicle.TireType;
import de.rolandsw.schedulemc.vehicle.VehicleRegistry;
import de.rolandsw.schedulemc.vehicle.VehicleType;
import de.rolandsw.schedulemc.vehicle.blocks.ModBlocks;
import de.rolandsw.schedulemc.vehicle.client.screen.FuelStationScreen;
import de.rolandsw.schedulemc.vehicle.client.screen.TireChangeScreen;
import de.rolandsw.schedulemc.vehicle.client.screen.VehicleScreen;
import de.rolandsw.schedulemc.vehicle.client.screen.WorkshopScreen;
import de.rolandsw.schedulemc.vehicle.entity.VehicleEntity;
import de.rolandsw.schedulemc.vehicle.fuel.FuelBillManager;
import de.rolandsw.schedulemc.vehicle.items.ItemDieselCanister;
import de.rolandsw.schedulemc.vehicle.items.ItemKey;
import de.rolandsw.schedulemc.vehicle.items.ModItems;
import de.rolandsw.schedulemc.weapon.entity.WeaponBulletEntity;
import de.rolandsw.schedulemc.weapon.item.WeaponItems;
import de.rolandsw.schedulemc.world.CityBuilder;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static de.rolandsw.schedulemc.vehicle.selftest.VehicleSelfTest.after;
import static de.rolandsw.schedulemc.vehicle.selftest.VehicleSelfTest.check;
import static de.rolandsw.schedulemc.vehicle.selftest.VehicleSelfTest.key;
import static de.rolandsw.schedulemc.vehicle.selftest.VehicleSelfTest.press;
import static de.rolandsw.schedulemc.vehicle.selftest.VehicleSelfTest.server;
import static de.rolandsw.schedulemc.vehicle.selftest.VehicleSelfTest.shot;
import static de.rolandsw.schedulemc.vehicle.selftest.VehicleSelfTest.spawn;
import static de.rolandsw.schedulemc.vehicle.selftest.VehicleSelfTest.standAt;

/**
 * Die Verknüpfungen mit dem Rest der Mod, im Spiel bedient: Menüs, Schlüssel, Reifen, Waffen, Zapfsäule,
 * Werkstatt, Autohändler und Abschleppen in der gebauten Stadt, NPC-Fahrten und das Handy.
 */
final class VehicleFeatureTest {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Minecraft MC = Minecraft.getInstance();
    private static final int Y = -60;
    private static final int CITY_X = 400, CITY_Z = 400;

    private static UUID vehicleId;
    private static UUID dealerNpc, towNpc, civilian, police;
    private static int entityIdOfNpc;
    private static double balance;
    private static int fuelBefore;
    private static float damageBefore;
    private static List<UUID> bought = new ArrayList<>();

    private VehicleFeatureTest() {}

    private static VehicleEntity byId(ServerPlayer p, UUID id) {
        return p.serverLevel().getEntity(id) instanceof VehicleEntity v ? v : null;
    }

    private static VehicleEntity clientVehicle(UUID id) {
        for (Entity e : MC.level.entitiesForRendering()) if (e instanceof VehicleEntity v && v.getUUID().equals(id)) return v;
        return null;
    }

    private static VehicleEntity riding() {
        return MC.player.getVehicle() instanceof VehicleEntity v ? v : null;
    }

    /** Klickt den ersten sichtbaren Knopf mit diesem Text. */
    private static boolean click(Screen screen, String text) {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget w && w.visible && w.active && w.getMessage().getString().equals(text)) {
                screen.mouseClicked(w.getX() + w.getWidth() / 2.0, w.getY() + w.getHeight() / 2.0, 0);
                screen.mouseReleased(w.getX() + w.getWidth() / 2.0, w.getY() + w.getHeight() / 2.0, 0);
                return true;
            }
        }
        LOG.info("TEST no button '{}' on {}", text, screen.getClass().getSimpleName());
        return false;
    }

    private static boolean clickKey(String translation) {
        return MC.screen != null && click(MC.screen, Component.translatable(translation).getString());
    }

    private static void shiftClick(int slot) {
        MC.gameMode.handleInventoryMouseClick(MC.player.containerMenu.containerId, slot, 0, ClickType.QUICK_MOVE, MC.player);
    }

    private static void hold(int slot, ItemStack stack) {
        server(p -> p.getInventory().setItem(slot, stack));
    }

    private static void select(int slot) {
        MC.player.getInventory().selected = slot;
    }

    private static void startEngine() {
        after(5, () -> key(Main.START_KEY, true));
        after(60, () -> {
            key(Main.START_KEY, false);
            check("engine runs", riding() != null && riding().isEngineOn(), riding() == null ? "not riding" : riding().isEngineOn());
        });
    }

    private static void leave() {
        after(3, () -> key(MC.options.keyShift, true));
        after(6, () -> key(MC.options.keyShift, false));
        after(6, () -> check("got out", MC.player.getVehicle() == null, MC.player.getVehicle()));
    }

    /** Nur Anfahren, NPC am geparkten Auto, Entfernen-Werkzeug und Grundstücke. */
    static void planLinkage() {
        after(5, () -> server(p -> VehicleSelfTest.ground(p.serverLevel())));
        linkage();
    }

    static void plan() {
        vehicleMenu();
        keyAndTires();
        weapons();
        linkage();
        fuelStation();
        workshop();
        city();
        dealer();
        towing();
        npcCars();
        phone();
    }

    // ---------- Fahrzeugmenü ----------

    private static void vehicleMenu() {
        after(5, () -> {
            LOG.info("TEST ---- vehicle menu");
            server(p -> {
                ServerLevel l = p.serverLevel();
                VehicleSelfTest.clear(l);
                VehicleSelfTest.ground(l);
                p.setGameMode(GameType.SURVIVAL);
                p.getInventory().clearContent();
                VehicleEntity v = spawn(l, VehicleType.STATION_WAGON, 0.5, Y, 4.5, 0);
                v.setOwnerId(p.getUUID());
                v.setPlate("DEV-001");
                v.setBattery(1000);
                vehicleId = v.getUUID();
                p.teleportTo(l, 3, Y, 4.5, 90, 0);
                p.startRiding(v, true);
            });
        });
        after(20, () -> MC.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        startEngine();
        after(5, () -> {
            hold(0, ItemDieselCanister.createPreFilledStack());
            hold(1, new ItemStack(ModItems.BATTERY.get()));
            hold(2, new ItemStack(ModItems.REPAIR_KIT.get()));
            hold(3, new ItemStack(Items.DIAMOND, 5));
            server(p -> {
                VehicleEntity v = byId(p, vehicleId);
                v.condition().setDamage(95);
                v.setBattery(300);
                v.setFuel(500);
            });
        });
        after(10, () -> press(Main.VEHICLE_GUI_KEY));
        after(15, () -> {
            check("vehicle menu opens with its key", MC.screen instanceof VehicleScreen, MC.screen);
            shot("gui_vehicle");
        });
        after(3, () -> {
            VehicleEntity v = riding();
            fuelBefore = v.getFuel();
            damageBefore = v.getDamage();
            int hotbar = v.trunk().getContainerSize() + 1;
            shiftClick(hotbar);
            shiftClick(hotbar + 1);
            shiftClick(hotbar + 2);
            shiftClick(hotbar + 3);
        });
        after(15, () -> {
            VehicleEntity v = riding();
            check("canister fills the tank", v.getFuel() >= fuelBefore + 900, v.getFuel() - fuelBefore);
            check("battery item charges", v.getBattery() > 700, v.getBattery());
            check("repair kit repairs heavy damage", v.getDamage() < damageBefore - 4, damageBefore + " -> " + v.getDamage());
            check("item goes into the trunk", v.trunk().countItem(Items.DIAMOND) == 5, v.trunk().countItem(Items.DIAMOND));
            shot("gui_vehicle_filled");
            MC.player.closeContainer();
        });
        leave();
    }

    // ---------- Schlüssel und Reifen ----------

    private static void keyAndTires() {
        after(5, () -> {
            LOG.info("TEST ---- key and tires");
            MC.options.setCameraType(CameraType.FIRST_PERSON);
            server(p -> {
                p.getInventory().clearContent();
                p.getInventory().setItem(0, ItemKey.getKeyForVehicle(vehicleId));
                p.getInventory().setItem(1, new ItemStack(ModItems.WAGON_JACK.get()));
                p.getInventory().setItem(2, new ItemStack(ModItems.WINTER_TIRE.get()));
            });
            standAt(4, Y, 4.5, 4, Y + 10, 4.5);
        });
        after(20, () -> {
            select(0);
            MC.gameMode.useItem(MC.player, InteractionHand.MAIN_HAND);
        });
        after(10, () -> {
            check("key locks", clientVehicle(vehicleId).isLocked(), clientVehicle(vehicleId).isLocked());
            MC.gameMode.useItem(MC.player, InteractionHand.MAIN_HAND);
        });
        after(10, () -> {
            check("key unlocks", !clientVehicle(vehicleId).isLocked(), clientVehicle(vehicleId).isLocked());
            standAt(2.5, Y, 4.5, 0.5, Y + 0.6, 4.5);
        });
        after(20, () -> {
            select(1);
            if (MC.hitResult instanceof EntityHitResult hit) MC.gameMode.interact(MC.player, hit.getEntity(), InteractionHand.MAIN_HAND);
        });
        after(15, () -> {
            check("car jack opens the tire menu", MC.screen instanceof TireChangeScreen, MC.screen);
            shot("gui_tires");
        });
        after(3, () -> clickKey("gui.tire_change.btn.swap"));
        after(10, () -> {
            check("winter tires mounted", clientVehicle(vehicleId).getTire() == TireType.WINTER, clientVehicle(vehicleId).getTire());
            check("summer tires come back once", MC.player.getInventory().contains(new ItemStack(ModItems.STANDARD_TIRE.get())), "");
        });
    }

    // ---------- Waffen ----------

    private static void weapons() {
        after(5, () -> {
            LOG.info("TEST ---- weapons");
            server(p -> {
                VehicleEntity v = byId(p, vehicleId);
                v.condition().setDamage(0);
                WeaponBulletEntity bullet = new WeaponBulletEntity(p.serverLevel(), p, 12, WeaponItems.AMMO_STANDARD.get(), null, 40);
                bullet.setPos(v.getX() + 3, v.getY() + 0.8, v.getZ());
                bullet.shoot(-1, 0, 0, 2.5F, 0);
                p.serverLevel().addFreshEntity(bullet);
            });
        });
        after(15, () -> {
            check("bullet damages the vehicle", clientVehicle(vehicleId).getDamage() > 0, clientVehicle(vehicleId).getDamage());
            check("vehicle is still there", clientVehicle(vehicleId) != null, "");
        });
    }

    // ---------- Verknüpfungen: Anfahren, NPC an geparktem Auto, Entfernen-Werkzeug, Grundstücke ----------

    private static CustomNPCEntity npc(ServerLevel level, double x, double z) {
        CustomNPCEntity npc = NPCEntities.CUSTOM_NPC.get().create(level);
        NPCData data = new NPCData("Walker", "default", NPCType.CITIZEN, MerchantCategory.values()[0]);
        data.getBehavior().setCanMove(true);
        npc.setPos(x, Y, z);
        npc.setNpcData(data);
        npc.setNpcName("Walker");
        level.addFreshEntity(npc);
        return npc;
    }

    private static void linkage() {
        UUID[] walker = new UUID[1];
        // NPC anfahren: Schaden und Straftat
        after(5, () -> {
            LOG.info("TEST ---- hit an NPC");
            server(p -> {
                ServerLevel l = p.serverLevel();
                VehicleSelfTest.clear(l);
                p.getInventory().clearContent();
                VehicleEntity v = spawn(l, VehicleType.SMALL_CAR, 20.5, Y, 4.5, 0);
                v.setOwnerId(p.getUUID());
                v.setBattery(1000);
                vehicleId = v.getUUID();
                p.teleportTo(l, 23, Y, 4.5, 90, 0);
                p.startRiding(v, true);
                CustomNPCEntity target = npc(l, 20.5, 30.5); // Anlauf, damit das Auto über 25 km/h kommt
                target.setNoAi(true);
                walker[0] = target.getUUID();
                Villager villager = EntityType.VILLAGER.create(l);
                villager.setNoAi(true);
                villager.moveTo(20.5, Y, 30.5);
                l.addFreshEntity(villager);
            });
        });
        startEngine();
        after(5, () -> key(MC.options.keyUp, true));
        after(75, () -> key(MC.options.keyUp, false));
        after(10, () -> server(p -> {
            CustomNPCEntity target = p.serverLevel().getEntity(walker[0]) instanceof CustomNPCEntity n ? n : null;
            List<Villager> villagers = p.serverLevel().getEntitiesOfClass(Villager.class, new AABB(0, Y - 2, -10, 45, Y + 5, 40));
            check("driving into a villager hurts it", villagers.isEmpty() || villagers.get(0).getHealth() < villagers.get(0).getMaxHealth(),
                    villagers.isEmpty() ? "gone" : villagers.get(0).getHealth());
            check("driving into an NPC hurts them", target != null && target.getHealth() < target.getMaxHealth(), target == null ? "gone" : target.getHealth());
            check("driving into an NPC counts as traffic offence", trafficOffence(p.getUUID()), "");
            if (target != null) target.discard();
        }));
        leave();
        // NPC um ein quer geparktes Auto herum
        after(5, () -> {
            LOG.info("TEST ---- NPC passes a parked car");
            server(p -> {
                ServerLevel l = p.serverLevel();
                VehicleSelfTest.clear(l);
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(l, 22, Y + 3, 4.5, -60, 30);
                spawn(l, VehicleType.SMALL_CAR, 30.5, Y, 10.5, 90);
                walker[0] = npc(l, 30.5, 4.5).getUUID();
            });
        });
        for (int i = 0; i < 10; i++) {
            after(30, () -> server(p -> {
                if (p.serverLevel().getEntity(walker[0]) instanceof CustomNPCEntity n && n.getNavigation().isDone()
                        && n.distanceToSqr(30.5, Y, 16.5) > 2.25) n.getNavigation().moveTo(30.5, Y, 16.5, 1.0);
            }));
        }
        after(20, () -> {
            shot("npc_parked_car");
            server(p -> {
                CustomNPCEntity n = p.serverLevel().getEntity(walker[0]) instanceof CustomNPCEntity c ? c : null;
                double d = n == null ? -1 : Math.sqrt(n.distanceToSqr(30.5, Y, 16.5));
                check("NPC gets past a parked car", d >= 0 && d < 2, n == null ? "gone" : String.format("%.1f blocks from the goal at %s", d, n.position()));
                if (n != null) n.discard();
            });
        });
        // Entfernen-Werkzeug (Admin, Linksklick)
        after(5, () -> {
            LOG.info("TEST ---- entity remover");
            server(p -> {
                ServerLevel l = p.serverLevel();
                VehicleSelfTest.clear(l);
                p.getInventory().clearContent();
                p.getInventory().setItem(0, new ItemStack(NPCItems.ENTITY_REMOVER.get()));
                vehicleId = spawn(l, VehicleType.SMALL_CAR, 20.5, Y, 4.5, 0).getUUID();
            });
            select(0);
            standAt(23, Y, 4.5, 20.5, Y + 0.6, 4.5);
        });
        after(20, () -> {
            if (MC.hitResult instanceof EntityHitResult hit) MC.gameMode.attack(MC.player, hit.getEntity());
        });
        after(15, () -> server(p -> {
            check("entity remover deletes the vehicle", byId(p, vehicleId) == null, byId(p, vehicleId));
            check("and leaves no item behind", p.serverLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12)).isEmpty(), "");
        }));
        // fremdes Grundstück
        after(5, () -> {
            LOG.info("TEST ---- plots");
            server(p -> {
                ServerLevel l = p.serverLevel();
                VehicleSelfTest.clear(l);
                PlotRegion plot = PlotManager.createPlot(new BlockPos(90, Y - 1, -2), new BlockPos(100, Y + 6, 12), 100);
                plot.setOwner(UUID.randomUUID(), "Stranger");
                FakePlayer other = FakePlayerFactory.get(l, new GameProfile(UUID.randomUUID(), "Visitor"));
                other.setPos(95.5, Y, -1);
                other.setYRot(0);
                ItemStack item = new ItemStack(VehicleRegistry.item(VehicleType.SMALL_CAR));
                other.setItemInHand(InteractionHand.MAIN_HAND, item);
                BlockHitResult ground = new BlockHitResult(new Vec3(95.5, Y, 5.5), Direction.UP, new BlockPos(95, Y - 1, 5), false);
                InteractionResult refused = item.useOn(new UseOnContext(other, InteractionHand.MAIN_HAND, ground));
                check("no vehicle on someone else's plot", !refused.consumesAction()
                        && VehicleEntity.vehiclesIn(l, new AABB(plot.getMin(), plot.getMax())).isEmpty() && item.getCount() == 1, refused);
                plot.setOwner(other.getUUID(), "Visitor");
                InteractionResult allowed = item.useOn(new UseOnContext(other, InteractionHand.MAIN_HAND, ground));
                check("own plot is fine", allowed.consumesAction() && item.getCount() == 0, allowed);
                List<VehicleEntity> placed = VehicleEntity.vehiclesIn(l, new AABB(plot.getMin(), plot.getMax()));
                check("a placed vehicle gets a plate", placed.size() == 1 && placed.get(0).getPlate().matches("VIS-\\d{3}"),
                        placed.isEmpty() ? "none" : placed.get(0).getPlate());
                PlotManager.removePlot(plot.getPlotId());
                VehicleSelfTest.clear(l);
            });
        });
    }

    private static boolean trafficOffence(UUID player) {
        try {
            var field = TrafficViolationHandler.class.getDeclaredField("violationCooldowns");
            field.setAccessible(true);
            return ((Map<?, ?>) field.get(null)).containsKey(player);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    // ---------- Zapfsäule ----------

    private static void fuelStation() {
        BlockPos pump = new BlockPos(10, Y, 20);
        after(5, () -> {
            LOG.info("TEST ---- fuel station");
            server(p -> {
                ServerLevel l = p.serverLevel();
                p.getInventory().clearContent();
                l.setBlock(pump, ModBlocks.FUEL_STATION.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 3);
                l.setBlock(pump.above(), ModBlocks.FUEL_STATION_TOP.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 3);
                VehicleEntity v = spawn(l, VehicleType.SMALL_CAR, 10.5, Y, 18.0, 90);
                v.setOwnerId(p.getUUID());
                v.setFuel(100);
                vehicleId = v.getUUID();
            });
            standAt(10.5, Y, 23, 10.5, Y + 0.8, 20.5);
        });
        after(30, () -> MC.gameMode.useItemOn(MC.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(10.5, Y + 0.8, 20.69), Direction.SOUTH, pump, false)));
        after(20, () -> {
            check("fuel station menu opens", MC.screen instanceof FuelStationScreen, MC.screen);
            shot("gui_fuel_station");
            clickKey("button.vehicle.start");
        });
        after(100, () -> {
            check("pump fills the tank", clientVehicle(vehicleId).getFuel() > 300, clientVehicle(vehicleId).getFuel());
            shot("gui_fueling");
            clickKey("button.vehicle.stop");
        });
        after(10, () -> server(p -> check("fuel bill recorded", FuelBillManager.getTotalUnpaidAmount(p.getUUID()) > 0,
                FuelBillManager.getTotalUnpaidAmount(p.getUUID()))));
    }

    // ---------- Werkstatt ----------

    private static void workshop() {
        after(5, () -> {
            LOG.info("TEST ---- workshop");
            server(p -> {
                ServerLevel l = p.serverLevel();
                EconomyManager.deposit(p.getUUID(), 100_000);
                balance = EconomyManager.getBalance(p.getUUID());
                VehicleEntity v = spawn(l, VehicleType.COMPACT_CAR, 30.5, Y, 40.5, 0);
                v.setOwnerId(p.getUUID());
                v.setBattery(1000);
                v.condition().setDamage(30);
                vehicleId = v.getUUID();
                p.teleportTo(l, 33, Y, 40.5, 90, 0);
                p.startRiding(v, true);
            });
        });
        startEngine();
        after(5, () -> server(p -> p.serverLevel().setBlock(new BlockPos(30, Y, 43), ModBlocks.WORKSHOP.get().defaultBlockState(), 3)));
        after(20, () -> {
            check("workshop opens for the driver", MC.screen instanceof WorkshopScreen, MC.screen);
            check("vehicle held in the workshop", riding() != null && riding().isLockedInWorkshop(), "");
            shot("gui_workshop_overview");
            clickKey("workshop.tab.service");
        });
        after(5, () -> {
            clickKey("workshop.btn.add_to_cart");
            shot("gui_workshop_service");
            clickKey("workshop.tab.upgrades");
        });
        after(5, () -> {
            clickKey("workshop.btn.add_to_cart");
            shot("gui_workshop_upgrades");
            clickKey("workshop.tab.paint");
        });
        after(5, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) MC.screen;
            screen.mouseClicked(screen.getGuiLeft() + 27, screen.getGuiTop() + 113, 0);
            screen.mouseReleased(screen.getGuiLeft() + 27, screen.getGuiTop() + 113, 0);
        });
        after(5, () -> {
            clickKey("workshop.btn.add_to_cart");
            shot("gui_workshop_paint");
        });
        after(5, () -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) MC.screen;
            screen.mouseClicked(screen.getGuiLeft() + 90, screen.getGuiTop() + screen.getYSize() - 18, 0);
        });
        after(15, () -> {
            VehicleEntity v = riding();
            check("workshop menu closes after paying", MC.screen == null, MC.screen);
            check("repair done", v.getDamage() < 1, v.getDamage());
            check("motor upgraded", v.getMotorLevel() == 2, v.getMotorLevel());
            check("painted blue", v.getPaintColor() == 3, v.getPaintColor());
            server(p -> check("workshop bill paid", EconomyManager.getBalance(p.getUUID()) < balance, balance - EconomyManager.getBalance(p.getUUID())));
            startZ = v.getZ();
            key(MC.options.keyDown, true);
        });
        after(40, () -> {
            key(MC.options.keyDown, false);
            check("drives away after the workshop", Math.abs(riding().getZ() - startZ) > 3, riding().getZ() - startZ);
            MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            shot("workshop_left");
        });
        leave();
    }

    private static double startZ;

    // ---------- Stadt ----------

    private static void city() {
        after(5, () -> {
            LOG.info("TEST ---- city");
            server(p -> {
                VehicleSelfTest.clear(p.serverLevel());
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(p.serverLevel(), CITY_X, Y, CITY_Z, 0, 0);
            });
        });
        after(100, () -> server(p -> {
            CityBuilder.Result result = CityBuilder.build(p.serverLevel(), new BlockPos(CITY_X, Y, CITY_Z));
            check("city built", result != null, result);
            p.serverLevel().setDayTime(2000);
        }));
        after(200, () -> server(p -> {
            ServerLevel l = p.serverLevel();
            for (Entity e : l.getAllEntities()) {
                if (!(e instanceof CustomNPCEntity npc) || npc.getNpcData() == null) continue;
                if (npc.getNpcType() == NPCType.MERCHANT && npc.getMerchantCategory() == MerchantCategory.CAR_DEALER) dealerNpc = npc.getUUID();
                else if (npc.getNpcType() == NPCType.TOW_TRUCK_DRIVER && towNpc == null) towNpc = npc.getUUID();
                else if (npc.getNpcType() == NPCType.POLICE && police == null) police = npc.getUUID();
                else if (npc.getNpcType() == NPCType.CITIZEN && civilian == null) civilian = npc.getUUID();
            }
            check("car dealer lives in the city", dealerNpc != null, dealerNpc);
            check("towing driver, police and citizens too", towNpc != null && police != null && civilian != null, "");
        }));
    }

    // ---------- Autohändler ----------

    private static void visitDealer() {
        server(p -> {
            if (!(p.serverLevel().getEntity(dealerNpc) instanceof CustomNPCEntity npc)) return;
            BlockPos work = npc.getNpcData().getLocationData().getWorkLocation();
            npc.teleportTo(work.getX() + 0.5, work.getY(), work.getZ() + 0.5);
            npc.setNoAi(true);
            p.teleportTo(p.serverLevel(), work.getX() + 0.5, work.getY(), work.getZ() - 1.5, 0, 0);
            entityIdOfNpc = npc.getId();
        });
    }

    private static void openShop() {
        NPCNetworkHandler.sendToServer(new OpenMerchantShopPacket(entityIdOfNpc));
    }

    /** Menge in die Zeile schreiben und auf Kaufen klicken. */
    private static void buyRow(int row) {
        List<EditBox> boxes = new ArrayList<>();
        for (GuiEventListener child : MC.screen.children()) if (child instanceof EditBox box) boxes.add(box);
        if (row < boxes.size()) boxes.get(row).setValue("1");
        clickKey("gui.common.buy");
    }

    private static List<VehicleEntity> ownVehicles(ServerPlayer p) {
        List<VehicleEntity> list = new ArrayList<>();
        for (Entity e : p.serverLevel().getAllEntities())
            if (e instanceof VehicleEntity v && p.getUUID().equals(v.getOwnerId())) list.add(v);
        return list;
    }

    private static void buyOnce(int row, String what, boolean expected) {
        after(10, VehicleFeatureTest::openShop);
        after(20, () -> {
            check("shop opens", MC.screen instanceof MerchantShopScreen, MC.screen);
            if (what.equals("first small car")) shot("gui_dealer");
            server(p -> balance = EconomyManager.getBalance(p.getUUID()));
        });
        after(5, () -> buyRow(row));
        after(20, () -> {
            MC.setScreen(null);
            server(p -> {
                List<VehicleEntity> mine = ownVehicles(p);
                VehicleEntity fresh = null;
                for (VehicleEntity v : mine) if (!bought.contains(v.getUUID()) && v.type == VehicleType.SMALL_CAR) fresh = v;
                if (expected) {
                    check(what + " bought", fresh != null && EconomyManager.getBalance(p.getUUID()) <= balance - 2500, // Händler geben je nach Persönlichkeit Rabatt oder Aufschlag
                             balance - EconomyManager.getBalance(p.getUUID()));
                    if (fresh != null) {
                        bought.add(fresh.getUUID());
                        check(what + " has a plate from the name", fresh.getPlate().matches("[A-Z]{3}-\\d{3}"), fresh.getPlate());
                        check(what + " has room and no block in it", fresh.isNotStuck(), fresh.position());
                        int keys = 0;
                        for (ItemStack stack : p.getInventory().items) if (fresh.getUUID().equals(ItemKey.getVehicle(stack)) && stack.is(ModItems.KEY.get())) keys++;
                        check(what + " comes with two keys", keys == 2, keys);
                    }
                } else {
                    check(what + " refused", fresh == null && EconomyManager.getBalance(p.getUUID()) >= balance, balance - EconomyManager.getBalance(p.getUUID()));
                }
            });
        });
    }

    private static void dealer() {
        after(5, () -> {
            LOG.info("TEST ---- dealer");
            server(p -> {
                p.setGameMode(GameType.SURVIVAL);
                p.getInventory().clearContent();
                EconomyManager.deposit(p.getUUID(), 100_000);
            });
            visitDealer();
        });
        buyOnce(0, "first small car", true);
        buyOnce(0, "second small car", true);
        // beide Autos wegbringen, die Stellplätze werden frei; die Tagesgrenze bleibt
        after(5, () -> server(p -> {
            int i = 0;
            for (UUID id : bought) {
                VehicleEntity v = byId(p, id);
                if (v != null) v.teleportTo(CITY_X - 20 + 8 * i++, Y, CITY_Z - 8);
            }
        }));
        after(40, VehicleFeatureTest::visitDealer);
        buyOnce(0, "third small car of the day", false);
        // auch ohne das Menü lehnt der Server ab
        after(10, VehicleFeatureTest::openShop);
        after(20, () -> NPCNetworkHandler.sendToServer(new de.rolandsw.schedulemc.npc.network.PurchaseItemPacket(entityIdOfNpc, 0, 1)));
        after(15, () -> {
            MC.setScreen(null);
            server(p -> check("server refuses the third car too", ownVehicles(p).stream().filter(v -> v.type == VehicleType.SMALL_CAR).count() == 2,
                    ownVehicles(p).size()));
        });
        after(5, () -> server(p -> p.serverLevel().setDayTime(p.serverLevel().getDayTime() + 24000)));
        after(20, VehicleFeatureTest::visitDealer);
        buyOnce(0, "small car the next day", true);
        // Level-Sperre: der SUV braucht Level 22
        after(10, VehicleFeatureTest::openShop);
        after(20, () -> server(p -> balance = EconomyManager.getBalance(p.getUUID())));
        after(5, () -> NPCNetworkHandler.sendToServer(new de.rolandsw.schedulemc.npc.network.PurchaseItemPacket(entityIdOfNpc, suvRow(), 1)));
        after(15, () -> {
            MC.setScreen(null);
            server(p -> check("SUV needs level 22", EconomyManager.getBalance(p.getUUID()) == balance, balance - EconomyManager.getBalance(p.getUUID())));
        });
        after(5, () -> {
            server(p -> {
                VehicleEntity v = byId(p, bought.get(bought.size() - 1));
                // von der Straße aus: die Front zeigt nach Norden
                if (v != null) p.teleportTo(p.serverLevel(), v.getX() + 3, v.getY() + 3, v.getZ() - 9, 18, 18);
            });
            MC.options.hideGui = true;
        });
        after(40, () -> {
            shot("dealer_forecourt");
            MC.options.hideGui = false;
        });
    }

    private static int suvRow() {
        int row = 0;
        for (VehicleType type : VehicleType.values()) {
            if (type.sale == null || type.kind != VehicleType.Kind.LAND) continue;
            if (type == VehicleType.SUV) return row;
            row++;
        }
        return -1;
    }

    // ---------- Abschleppen ----------

    private static void towing() {
        after(10, () -> {
            LOG.info("TEST ---- towing");
            vehicleId = bought.get(0);
            server(p -> {
                VehicleEntity v = byId(p, vehicleId);
                v.teleportTo(CITY_X - 18, Y, CITY_Z - 8);
                v.condition().setDamage(40);
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(p.serverLevel(), CITY_X - 18, Y, CITY_Z - 14, 0, 10);
            });
        });
        after(20, () -> MC.setScreen(new TowingServiceAppScreen(null)));
        after(10, () -> {
            shot("gui_towing_app");
            MC.setScreen(null);
            server(p -> {
                PlotRegion yard = PlotManager.getPlots().stream().filter(plot -> plot.getType().isTowingYard()).findFirst().orElse(null);
                check("city has a towing yard with spots", yard != null && TowingYardManager.countTotalSpots(yard.getPlotId()) > 0, yard == null ? null : yard.getPlotId());
                if (yard != null) towingYard = yard.getPlotId();
            });
        });
        after(10, () -> TowingNetworkHandler.sendToServer(new RequestTowingPacket(vehicleId, towingYard)));
        after(20, () -> server(p -> {
            VehicleEntity v = byId(p, vehicleId);
            PlotRegion yard = PlotManager.getPlot(towingYard);
            check("towed to the yard", v != null && v.isOnTowingYard() && v.distanceToSqr(Vec3.atCenterOf(yard.getCenter())) < 400, v == null ? null : v.position());
            check("towing repairs a little", v.getDamage() <= 30.5F, v.getDamage());
            check("towing invoice", !TowingYardManager.getUnpaidInvoices(p.getUUID()).isEmpty(), TowingYardManager.getUnpaidInvoices(p.getUUID()).size());
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), v.getX() + 5, v.getY() + 7, v.getZ() - 8, 32, 38);
        }));
        after(40, () -> {
            MC.options.hideGui = true;
            shot("towing_yard");
            MC.options.hideGui = false;
        });
    }

    private static String towingYard = "";

    // ---------- NPC-Fahrten ----------

    private static void npcCars() {
        after(5, () -> {
            LOG.info("TEST ---- npc cars");
            server(p -> {
                ServerLevel l = p.serverLevel();
                double x = CITY_X - 30, z = CITY_Z - 30;
                p.teleportTo(l, x, Y + 2, z - 9, 0, 18);
                int i = 0;
                for (UUID id : new UUID[]{civilian, police}) {
                    if (!(l.getEntity(id) instanceof CustomNPCEntity npc)) continue;
                    npc.setNoAi(true);
                    npc.teleportTo(x - 3 + 7 * i, Y, z);
                    npc.setVehicleYaw(150 + 60 * i);
                    npc.setDriving(true);
                    npc.setSirenActive(i == 1);
                    i++;
                }
            });
            MC.options.hideGui = true;
            MC.options.setCameraType(CameraType.FIRST_PERSON);
        });
        after(30, () -> {
            CustomNPCEntity driver = null;
            for (Entity e : MC.level.entitiesForRendering()) if (e instanceof CustomNPCEntity npc && npc.getUUID().equals(civilian)) driver = npc;
            check("NPC sits in a car", driver != null && driver.isDriving(), driver == null ? null : driver.position());
            shot("npc_cars");
        });
        after(6, () -> shot("npc_cars_blink"));
        after(5, () -> {
            MC.options.hideGui = false;
            server(p -> {
                for (UUID id : new UUID[]{civilian, police})
                    if (p.serverLevel().getEntity(id) instanceof CustomNPCEntity npc) {
                        npc.setDriving(false);
                        npc.setSirenActive(false);
                    }
            });
        });
    }

    /** Ein echter Tastendruck, wie von der Tastatur (manche Tasten reagieren nur auf das Ereignis). */
    private static void tap(KeyMapping mapping) {
        long window = MC.getWindow().getWindow();
        int code = mapping.getKey().getValue();
        MC.keyboardHandler.keyPress(window, code, 0, 1, 0);
        MC.keyboardHandler.keyPress(window, code, 0, 0, 0);
    }

    // ---------- Handy ----------

    private static void phone() {
        after(10, () -> {
            LOG.info("TEST ---- phone");
            server(p -> {
                VehicleEntity v = spawn(p.serverLevel(), VehicleType.MOTORCYCLE, CITY_X - 30, Y, CITY_Z - 20, 0);
                v.setOwnerId(p.getUUID());
                v.setBattery(1000);
                vehicleId = v.getUUID();
                p.setGameMode(GameType.SURVIVAL);
                p.startRiding(v, true);
            });
        });
        startEngine();
        after(5, () -> tap(KeyBindings.OPEN_SMARTPHONE));
        after(10, () -> {
            check("phone stays closed with the engine running", !(MC.screen instanceof SmartphoneScreen), MC.screen);
            MC.setScreen(null);
        });
        after(5, () -> key(Main.START_KEY, true));
        after(10, () -> key(Main.START_KEY, false));
        after(10, () -> {
            check("starter key stops the engine", !riding().isEngineOn(), riding().isEngineOn());
            tap(KeyBindings.OPEN_SMARTPHONE);
        });
        after(10, () -> {
            check("phone opens with the engine off", MC.screen instanceof SmartphoneScreen, MC.screen);
            MC.setScreen(null);
        });
        leave();
    }
}
