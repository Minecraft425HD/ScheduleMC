package de.rolandsw.schedulemc.world;

import de.rolandsw.schedulemc.economy.ShopAccountManager;
import de.rolandsw.schedulemc.managers.NPCNameRegistry;
import de.rolandsw.schedulemc.npc.crime.prison.PrisonCell;
import de.rolandsw.schedulemc.npc.crime.prison.PrisonManager;
import de.rolandsw.schedulemc.npc.data.MerchantCategory;
import de.rolandsw.schedulemc.npc.data.NPCData;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.data.ShopEntry;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.entity.NPCEntities;
import de.rolandsw.schedulemc.npc.events.NPCNameSyncHandler;
import de.rolandsw.schedulemc.npc.events.PoliceSkins;
import de.rolandsw.schedulemc.npc.network.SpawnNPCPacket;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.region.PlotType;
import de.rolandsw.schedulemc.towing.TowingYardManager;
import de.rolandsw.schedulemc.vehicle.blocks.BlockFuelStation;
import de.rolandsw.schedulemc.vehicle.blocks.BlockFuelStationTop;
import de.rolandsw.schedulemc.vehicle.blocks.ModBlocks;
import de.rolandsw.schedulemc.vehicle.blocks.tileentity.TileEntityFuelStation;
import de.rolandsw.schedulemc.vehicle.fluids.ModFluids;
import de.rolandsw.schedulemc.vehicle.vehicle.VehicleSpawnRegistry;
import de.rolandsw.schedulemc.warehouse.WarehouseBlockEntity;
import de.rolandsw.schedulemc.warehouse.WarehouseBlocks;
import de.rolandsw.schedulemc.warehouse.WarehouseManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Creates the plots of the city, equips the workplaces (warehouse with stock, pumps, parking and delivery
 * spots) and spawns the residents with home, workplace and schedule.
 *
 * <p>Running it again on the same spot replaces the residents and reuses the plots.</p>
 */
final class CityPopulator {

    /** Marks NPCs spawned by the city, so a rebuild can replace them. */
    private static final String CITY_TAG = "ScheduleMCCity";
    private static final String SKIN = "1.png";
    private static final double HOUSE_PRICE = 5000;
    private static final int STOCK = 256;
    private static final int VEHICLE_STOCK = de.rolandsw.schedulemc.vehicle.VehicleRegistry.MAX_STOCK;
    private static final int PUMP_FUEL = 10000;
    private static final double PATH_RANGE = 96;
    /** Factor on the movement speed attribute; 1.0 is a brisk walk, this is a calm one. */
    private static final float WALK_SPEED = 0.7f;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final ServerLevel level;
    private final BlockPos origin;
    private final Map<CityPlan.Workplace, PlotRegion> workPlots = new EnumMap<>(CityPlan.Workplace.class);
    private final Map<CityPlan.Workplace, Integer> staff = new EnumMap<>(CityPlan.Workplace.class);
    private int officers;

    CityPopulator(ServerLevel level, BlockPos origin) {
        this.level = level;
        this.origin = origin;
    }

    /** @return the number of residents spawned */
    int populate() {
        removeOldResidents();
        createWorkPlots();
        createParkPlot();
        int spawned = 0;
        for (int i = 0; i < CityPlan.RESIDENTS.size(); i++) {
            if (spawnResident(i, CityPlan.RESIDENTS.get(i))) {
                spawned++;
            }
        }
        setUpPrison();
        PlotManager.markDirty();
        PlotManager.savePlots();
        NPCNameRegistry.saveIfNeeded();
        VehicleSpawnRegistry.saveIfNeeded();
        TowingYardManager.saveIfNeeded();
        return spawned;
    }

    private void removeOldResidents() {
        List<? extends CustomNPCEntity> old = level.getEntities(NPCEntities.CUSTOM_NPC.get(),
            npc -> npc.getPersistentData().getBoolean(CITY_TAG));
        for (CustomNPCEntity npc : new ArrayList<>(old)) {
            NPCNameRegistry.unregisterName(npc.getNpcName());
            NPCNameSyncHandler.broadcastNameRemoved(level.getServer(), npc.getNpcName());
            npc.discard();
        }
    }

    // ── Plots ────────────────────────────────────────────────────────────────

    private static String readableName(CityPlan.Workplace work) {
        StringBuilder name = new StringBuilder();
        for (String word : work.name().split("_")) {
            if (name.length() > 0) name.append(' ');
            name.append(word.charAt(0)).append(word.substring(1).toLowerCase(java.util.Locale.ROOT));
        }
        return name.toString();
    }

    private static final double TOWING_YARD_PRICE = 25_000.0;

    private void createWorkPlots() {
        for (CityPlan.Workplace work : CityPlan.Workplace.values()) {
            PlotType type = switch (work) {
                case POLICE_STATION -> PlotType.GOVERNMENT;
                case PRISON -> PlotType.PRISON;
                case BANK -> PlotType.PUBLIC;
                case TOWING_SERVICE -> PlotType.TOWING_YARD;
                default -> PlotType.SHOP;
            };
            PlotRegion plot = plot("City " + readableName(work), type, work.x, work.lotStart(),
                work.front() + 6 * work.depth, 0);
            // Customers must be able to open the door
            plot.setPublic(work != CityPlan.Workplace.PRISON);
            // Von den Stadtgrundstuecken ist nur der Abschlepphof zu kaufen
            if (work == CityPlan.Workplace.TOWING_SERVICE) {
                plot.setPurchasable(null);
                plot.setPrice(TOWING_YARD_PRICE);
            } else {
                plot.setPurchasable(false);
            }
            workPlots.put(work, plot);
        }
    }

    private void createParkPlot() {
        BlockPos min = origin.offset(CityPlan.PARK_MIN_X, -1, CityPlan.PARK_MIN_Z);
        BlockPos max = origin.offset(CityPlan.PARK_MAX_X, 6, CityPlan.PARK_MAX_Z);
        PlotRegion park = PlotManager.getPlotAt(min);
        if (park == null || !park.getMin().equals(min) || !park.getMax().equals(max)) {
            park = PlotManager.createPlot(min, max, "City Park", PlotType.PUBLIC, 0);
        }
        park.setPublic(true);
    }

    /** The plot covering x {@code cx-4..cx+4} between the two Z offsets; an identical one is reused. */
    private PlotRegion plot(String name, PlotType type, int cx, int z1, int z2, double price) {
        BlockPos min = origin.offset(cx - 4, -1, Math.min(z1, z2));
        BlockPos max = origin.offset(cx + 4, 4, Math.max(z1, z2));
        PlotRegion plot = PlotManager.getPlotAt(min);
        if (plot == null || !plot.getMin().equals(min) || !plot.getMax().equals(max)) {
            return PlotManager.createPlot(min, max, name, type, price);
        }
        plot.setPlotName(name);
        plot.setType(type);
        return plot;
    }

    // ── Residents ────────────────────────────────────────────────────────────

    private boolean spawnResident(int index, CityPlan.Resident resident) {
        CustomNPCEntity npc = NPCEntities.CUSTOM_NPC.get().create(level);
        if (npc == null) {
            return false;
        }
        String name = freeName(resident.name());
        String skin = resident.type() == NPCType.POLICE ? PoliceSkins.forStationPolice(SKIN) : SKIN;

        int cx = CityPlan.houseX(index);
        int depth = CityPlan.houseDepth(index);
        int front = CityPlan.houseFront(index);
        BlockPos home = origin.offset(cx, 0, front + 3 * depth);
        BlockPos work = workPosition(resident);

        NPCData data = new NPCData(name, skin, resident.type(), resident.merchant());
        data.setBankCategory(resident.bank());
        data.setServiceCategory(resident.service());
        SpawnNPCPacket.setupDialogForType(data, name, resident.type(), resident.merchant(), resident.bank(),
            resident.service());
        // NPCs stand still unless movement is switched on
        data.getBehavior().setCanMove(true);
        data.getBehavior().setMovementSpeed(WALK_SPEED);
        data.getLocationData().setHomeLocation(home);
        data.getLocationData().setWorkLocation(work);
        data.getLocationData().addLeisureLocation(origin.offset(cx, 0, front - depth));
        data.getLocationData().addLeisureLocation(at(CityPlan.PARK_SPOTS.get(index % CityPlan.PARK_SPOTS.size())));
        data.getLocationData().addLeisureLocation(at(CityPlan.TOWN_SPOTS.get(index % CityPlan.TOWN_SPOTS.size())));
        data.getLocationData().addLeisureLocation(
            at(CityPlan.TOWN_SPOTS.get((index + 3) % CityPlan.TOWN_SPOTS.size())));
        // Not everybody leaves at the same moment
        long delay = (index % 5) * 100L;
        data.getScheduleData().setWorkStartTime(resident.hours().workStart + delay);
        data.getScheduleData().setWorkEndTime(resident.hours().workEnd + delay);
        data.getScheduleData().setHomeTime(resident.hours().home + delay);
        if (resident.type() == NPCType.POLICE) {
            data.getPoliceData().setPoliceStation(work);
            data.getPoliceData().addPatrolPoint(work);
            for (CityPlan.Spot spot : CityPlan.PATROL_ROUTES.get(officers++ % CityPlan.PATROL_ROUTES.size())) {
                data.getPoliceData().addPatrolPoint(at(spot));
            }
        }

        BlockPos start = work != null && data.getScheduleData().isWithinWorkingHours(level) ? work : home;
        npc.setPos(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);
        npc.setNpcData(data);
        npc.setNpcName(name);
        npc.setSkinFileName(skin);
        npc.getPersistentData().putBoolean(CITY_TAG, true);
        // Path finding reaches only as far as the follow range; the way to work can cross the whole city
        npc.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(PATH_RANGE);
        level.addFreshEntity(npc);
        if (NPCNameRegistry.registerName(name, npc.getId())) {
            NPCNameSyncHandler.broadcastNameAdded(level.getServer(), name);
        }

        PlotRegion house = plot("City House " + (index + 1), PlotType.RESIDENTIAL, cx, front, front + 6 * depth,
            HOUSE_PRICE);
        house.setOwner(data.getNpcUUID(), name);

        if (resident.workplace() != null) {
            setUpWorkplace(resident, npc);
        }
        return true;
    }

    private BlockPos at(CityPlan.Spot spot) {
        return origin.offset(spot.x(), 0, spot.z());
    }

    private static String freeName(String wanted) {
        String name = wanted;
        for (int i = 2; NPCNameRegistry.isNameTaken(name); i++) {
            name = wanted + " " + i;
        }
        return name;
    }

    private BlockPos workPosition(CityPlan.Resident resident) {
        CityPlan.Workplace work = resident.workplace();
        if (work == null) {
            return resident.type() == NPCType.DRUG_DEALER
                ? origin.offset(CityPlan.DEALER_CORNER_X, 0, CityPlan.DEALER_CORNER_Z)
                : null;
        }
        // Colleagues stand next to each other
        int colleague = staff.merge(work, 1, Integer::sum) - 1;
        int[] offsets = {0, -2, 2, -1};
        int row = work == CityPlan.Workplace.PRISON ? 1 : 3;
        return origin.offset(work.x + offsets[colleague % offsets.length], 0, work.front() + row * work.depth);
    }

    // ── Workplaces ───────────────────────────────────────────────────────────

    /** Gives a seller everything a player needs to buy from them. */
    private void setUpWorkplace(CityPlan.Resident resident, CustomNPCEntity npc) {
        if (resident.type() != NPCType.MERCHANT && resident.type() != NPCType.TOW_TRUCK_DRIVER) {
            return;
        }
        CityPlan.Workplace work = resident.workplace();
        PlotRegion plot = workPlots.get(work);
        // Das Regal (3x3x2) steht an der Rueckwand, die Front zur Tuer
        net.minecraft.core.Direction outward = work.depth > 0 ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.SOUTH;
        int x = work.x + (outward == net.minecraft.core.Direction.NORTH ? -3 : -1);
        BlockPos warehousePos = origin.offset(x, 0, work.front() + 4 * work.depth);

        var rack = (de.rolandsw.schedulemc.warehouse.WarehouseBlock) WarehouseBlocks.WAREHOUSE.get();
        var rackState = rack.defaultBlockState().setValue(de.rolandsw.schedulemc.warehouse.WarehouseBlock.FACING, outward);
        level.setBlock(warehousePos, rackState, FLAGS);
        rack.placeParts(level, warehousePos, rackState, FLAGS);
        if (level.getBlockEntity(warehousePos) instanceof WarehouseBlockEntity warehouse) {
            warehouse.initializeOnPlace(level);
            WarehouseManager.registerWarehouse(level, warehousePos);
            warehouse.setShopId(plot.getPlotId());
            ShopAccountManager.getOrCreateAccount(plot.getPlotId());
            plot.setWarehouseLocation(warehousePos);
            int stock = resident.merchant() == MerchantCategory.CAR_DEALER
                && resident.type() == NPCType.MERCHANT ? VEHICLE_STOCK : STOCK;
            for (ShopEntry entry : npc.getNpcData().getShopData().getBuyShop().getEntries()) {
                warehouse.addItem(entry.getItem().getItem(), stock);
            }
            warehouse.addSeller(npc.getUUID());
            npc.getNpcData().getLocationData().setAssignedWarehouse(warehousePos);
            npc.setNpcData(npc.getNpcData());
        }

        switch (work) {
            case GAS_STATION -> placePumps(work, plot);
            case CAR_DEALER -> {
                UUID dealer = npc.getNpcData().getNpcUUID();
                for (BlockPos spot : forecourtSpots(work)) {
                    VehicleSpawnRegistry.addSpawnPoint(dealer, spot, forecourtYaw(work));
                }
            }
            case TOWING_SERVICE -> {
                if (TowingYardManager.countTotalSpots(plot.getPlotId()) == 0) {
                    for (BlockPos spot : forecourtSpots(work)) {
                        TowingYardManager.addParkingSpot(spot, plot.getPlotId());
                    }
                }
            }
            default -> {
            }
        }
    }

    /** Zwei Stellplätze nebeneinander, die Fahrzeuge längs zum Grundstück (bis 4,8 Blöcke lang). */
    private List<BlockPos> forecourtSpots(CityPlan.Workplace work) {
        int z = work.lotStart() + 3 * work.depth;
        return List.of(origin.offset(work.x - 2, 0, z), origin.offset(work.x + 2, 0, z));
    }

    /** Die Front zeigt zur Straße. */
    private static float forecourtYaw(CityPlan.Workplace work) {
        return work.depth > 0 ? 180.0F : 0.0F;
    }

    /** Two filled fuel pumps on the forecourt, billing to the shop plot. */
    private void placePumps(CityPlan.Workplace work, PlotRegion plot) {
        Direction outward = work.depth > 0 ? Direction.NORTH : Direction.SOUTH;
        int z = work.lotStart() + 2 * work.depth;
        for (int x : new int[] {work.x - 3, work.x + 3}) {
            BlockPos pos = origin.offset(x, 0, z);
            level.setBlock(pos, ModBlocks.FUEL_STATION.get().defaultBlockState()
                .setValue(BlockFuelStation.FACING, outward), FLAGS);
            level.setBlock(pos.above(), ModBlocks.FUEL_STATION_TOP.get().defaultBlockState()
                .setValue(BlockFuelStationTop.FACING, outward), FLAGS);
            if (level.getBlockEntity(pos) instanceof TileEntityFuelStation pump) {
                pump.setShopPlotId(plot.getPlotId());
                pump.setTradeAmount(0);
                pump.fill(new FluidStack(ModFluids.DIESEL.get(), PUMP_FUEL), IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    private void setUpPrison() {
        PrisonManager prisons = PrisonManager.getInstance();
        PlotRegion plot = workPlots.get(CityPlan.Workplace.PRISON);
        if (prisons == null) {
            return;
        }
        if (prisons.getDefaultPrison() == null) {
            prisons.registerPrison(plot.getPlotId());
        }
        if (plot.getSubAreas().stream().anyMatch(PrisonCell.class::isInstance)) {
            return;
        }
        // Cells saved by an older version came back as plain areas
        plot.removeSubArea("cell_1");
        plot.removeSubArea("cell_2");
        CityPlan.Workplace work = CityPlan.Workplace.PRISON;
        int near = work.front() + 3 * work.depth;
        int far = work.front() + 5 * work.depth;
        int number = 1;
        for (int[] x : new int[][] {{-3, -1}, {1, 3}}) {
            plot.addSubArea(new PrisonCell("cell_" + number, number, plot.getPlotId(),
                origin.offset(work.x + x[0], 0, Math.min(near, far)),
                origin.offset(work.x + x[1], 3, Math.max(near, far)), 1));
            number++;
        }
    }
}
