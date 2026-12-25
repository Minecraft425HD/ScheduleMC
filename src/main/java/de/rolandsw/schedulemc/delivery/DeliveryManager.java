package de.rolandsw.schedulemc.delivery;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.StateAccount;
import de.rolandsw.schedulemc.economy.TransactionType;
import de.rolandsw.schedulemc.level.ProducerLevel;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.util.Tx;
import de.rolandsw.schedulemc.warehouse.WarehouseBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nullable;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Bestellungen und ihre Zustellung. Die Ware kommt nach kurzer Zeit in einem Lieferfass an
 * (auf einem Lieferparkplatz, sonst nahe der Grundstuecksmitte) oder, beim Nachschub eines
 * Ladens, direkt ins Lager. Leere Lieferfaesser verschwinden wieder.
 */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DeliveryManager {

    /** Lieferzeit in Ticks (eine Minute). */
    public static final int DELIVERY_TICKS = 1200;
    public static final int DELIVERY_FEE = 10;
    /** Hoechstens so viele Stapel passen in ein Lieferfass. */
    public static final int MAX_STACKS = 27;

    private static final Logger LOGGER = LoggerFactory.getLogger(DeliveryManager.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Eine Bestellung; nach der Zustellung im Fass merkt sie sich dessen Position. */
    public static class Order {
        public String id;
        public String player;
        public String plotId;
        public Map<String, Integer> items = new LinkedHashMap<>();
        public long due;
        /** Lager, in das der Nachschub geht; null = Lieferfass. */
        public Long warehouse;
        /** Position des Fasses, sobald zugestellt. */
        public Long barrel;
        public int cost;

        public int count() {
            return items.values().stream().mapToInt(Integer::intValue).sum();
        }
    }

    private static final List<Order> ORDERS = new ArrayList<>();
    private static Path file;
    private static int ticks;

    private DeliveryManager() {
    }

    // ═══════════════════════════════════════════════════════════
    // LEBENSZYKLUS
    // ═══════════════════════════════════════════════════════════

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ORDERS.clear();
        file = de.rolandsw.schedulemc.util.WorldPaths.dir().resolve("schedulemc_deliveries.json");
        if (!Files.exists(file)) return;
        try {
            Type type = new TypeToken<List<Order>>() { }.getType();
            List<Order> saved = GSON.fromJson(Files.readString(file), type);
            if (saved != null) ORDERS.addAll(saved);
        } catch (IOException | com.google.gson.JsonParseException e) {
            LOGGER.error("Failed to load deliveries", e);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        save();
        ORDERS.clear();
        file = null;
    }

    private static void save() {
        if (file == null) return;
        try {
            de.rolandsw.schedulemc.util.DiskWriter.write(file.toFile(),
                    GSON.toJson(ORDERS).getBytes(java.nio.charset.StandardCharsets.UTF_8), false,
                    e -> LOGGER.error("Failed to save deliveries", e));
        } catch (IOException e) {
            LOGGER.error("Failed to save deliveries", e);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // LIEFERPARKPLAETZE
    // ═══════════════════════════════════════════════════════════

    /** Kleines Grundstueck 1, mittleres 2, grosses 3 Parkplaetze. */
    public static int maxSpots(PlotRegion plot) {
        long area = (long) (plot.getMax().getX() - plot.getMin().getX() + 1)
                * (plot.getMax().getZ() - plot.getMin().getZ() + 1);
        return area <= 256 ? 1 : area <= 1024 ? 2 : 3;
    }

    /** Ein Warengrundstueck ist eines mit Lagerblock. */
    public static boolean isWarehousePlot(ServerLevel level, PlotRegion plot) {
        BlockPos pos = plot.getWarehouseLocation();
        return pos != null && (!level.isLoaded(pos) || level.getBlockEntity(pos) instanceof WarehouseBlockEntity);
    }

    public static boolean isOwner(PlotRegion plot, UUID player) {
        return plot.isOwnedBy(player) || plot.isRented() && player.toString().equals(plot.getRenterUUID());
    }

    // ═══════════════════════════════════════════════════════════
    // BESTELLEN
    // ═══════════════════════════════════════════════════════════

    public static List<Order> ordersOf(UUID player) {
        String id = player.toString();
        return ORDERS.stream().filter(o -> o.player.equals(id)).toList();
    }

    /** Bereits unterwegs befindliche Menge eines Lagers. */
    public static int pendingFor(BlockPos warehouse, Item item) {
        String id = String.valueOf(BuiltInRegistries.ITEM.getKey(item));
        return ORDERS.stream()
                .filter(o -> o.barrel == null && o.warehouse != null && o.warehouse == warehouse.asLong())
                .mapToInt(o -> o.items.getOrDefault(id, 0)).sum();
    }

    /**
     * Bestellung eines Spielers aus der Bestell-App.
     *
     * @param packages Item-ID -> Anzahl Pakete
     * @return Fehlermeldung oder null, wenn die Bestellung angenommen wurde
     */
    @Nullable
    public static Component order(ServerPlayer player, String plotId, Map<String, Integer> packages) {
        PlotRegion plot = PlotManager.getPlot(plotId);
        if (plot == null || !isOwner(plot, player.getUUID())) return Tx.c("You can only order to your own plots.");
        if (isWarehousePlot(player.serverLevel(), plot) && plot.getDeliverySpots().isEmpty()) {
            return Tx.c("Add a delivery parking spot to this warehouse plot first.");
        }
        Order order = new Order();
        double net = 0;
        int stacks = 0;
        for (Map.Entry<String, Integer> entry : packages.entrySet()) {
            Item item = item(entry.getKey());
            DeliveryCatalog.Offer offer = item == null ? null : DeliveryCatalog.get(item);
            int amount = entry.getValue();
            if (offer == null || amount <= 0) continue;
            if (amount > 64) return Tx.c("Too many packages of one item.");
            if (offer.requiredLevel() > ProducerLevel.getInstance().getPlayerLevel(player.getUUID())) {
                return Tx.c("Your producer level is too low for %s.", new ItemStack(item).getHoverName());
            }
            int units = offer.count() * amount;
            stacks += (units + item.getMaxStackSize(new ItemStack(item)) - 1) / item.getMaxStackSize(new ItemStack(item));
            order.items.put(entry.getKey(), units);
            net += (double) offer.price() * amount;
        }
        if (order.items.isEmpty()) return Tx.c("Choose something to order first.");
        if (stacks > MAX_STACKS) return Tx.c("This order is too big for one delivery.");
        order.cost = DeliveryCatalog.gross(net + DELIVERY_FEE);
        if (!EconomyManager.withdraw(player.getUUID(), order.cost, TransactionType.OTHER, de.rolandsw.schedulemc.util.StoredText.of("transaction.delivery_order"))) {
            return Tx.c("You need %s for this order.", de.rolandsw.schedulemc.util.MoneyText.of(order.cost, 0));
        }
        payVat(order.cost);
        add(player.serverLevel(), order, player.getUUID(), plot.getPlotId());
        player.sendSystemMessage(Tx.c("§aOrder placed for %s. Delivery in about one minute.", de.rolandsw.schedulemc.util.MoneyText.of(order.cost, 0)));
        return null;
    }

    /** Nachschub eines Ladens ins Lager; bezahlt wurde schon. */
    static void restock(ServerLevel level, UUID owner, PlotRegion plot, BlockPos warehouse,
                        Map<String, Integer> items, int cost) {
        Order order = new Order();
        order.items.putAll(items);
        order.cost = cost;
        order.warehouse = warehouse.asLong();
        add(level, order, owner, plot.getPlotId());
    }

    static void payVat(int gross) {
        double rate = DeliveryCatalog.vatRate();
        int vat = (int) Math.round(gross - gross / (1 + rate));
        if (vat > 0) StateAccount.deposit(vat, "VAT delivery");
    }

    private static void add(ServerLevel level, Order order, UUID player, String plotId) {
        order.id = UUID.randomUUID().toString();
        order.player = player.toString();
        order.plotId = plotId;
        order.due = level.getServer().overworld().getGameTime() + DELIVERY_TICKS;
        ORDERS.add(order);
        save();
    }

    // ═══════════════════════════════════════════════════════════
    // ZUSTELLUNG
    // ═══════════════════════════════════════════════════════════

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || file == null || ++ticks % 20 != 0) return;
        MinecraftServer server = event.getServer();
        ServerLevel level = server.overworld();
        showSpots(server);
        boolean changed = false;
        for (Order order : new ArrayList<>(ORDERS)) {
            if (order.barrel != null) {
                changed |= collectEmpty(level, order);
            } else if (level.getGameTime() >= order.due) {
                changed |= deliver(server, level, order);
            }
        }
        if (changed) save();
    }

    private static boolean deliver(MinecraftServer server, ServerLevel level, Order order) {
        PlotRegion plot = PlotManager.getPlot(order.plotId);
        if (plot == null) {
            ORDERS.remove(order);
            return true;
        }
        Map<String, Integer> rest = new LinkedHashMap<>(order.items);
        if (order.warehouse != null) {
            BlockPos pos = BlockPos.of(order.warehouse);
            if (!level.isLoaded(pos)) return false;
            if (level.getBlockEntity(pos) instanceof WarehouseBlockEntity warehouse) {
                rest.replaceAll((id, amount) -> amount - warehouse.addItem(item(id), amount));
                rest.values().removeIf(amount -> amount <= 0);
                if (rest.isEmpty()) {
                    ORDERS.remove(order);
                    notify(server, order, Tx.c("§a[Delivery] Your shop has been restocked."));
                    return true;
                }
            }
        }
        BlockPos target = freeSpot(level, plot);
        if (target == null) return false;
        level.setBlock(target, Blocks.BARREL.defaultBlockState(), 3);
        if (!(level.getBlockEntity(target) instanceof BarrelBlockEntity barrel)) return false;
        barrel.setCustomName(Tx.c("Delivery"));
        int slot = 0;
        for (Map.Entry<String, Integer> entry : rest.entrySet()) {
            Item item = item(entry.getKey());
            int left = entry.getValue();
            while (item != null && left > 0 && slot < barrel.getContainerSize()) {
                int n = Math.min(left, new ItemStack(item).getMaxStackSize());
                barrel.setItem(slot++, new ItemStack(item, n));
                left -= n;
            }
        }
        barrel.setChanged();
        order.barrel = target.asLong();
        level.playSound(null, target, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 2F, 1F);
        notify(server, order, Tx.c("§a[Delivery] Your order has arrived at %s %s %s.", target.getX(),
                target.getY(), target.getZ()));
        return true;
    }

    /** Freier Parkplatz; Grundstuecke ohne Parkplatz bekommen eine Stelle nahe der Mitte. */
    @Nullable
    private static BlockPos freeSpot(ServerLevel level, PlotRegion plot) {
        List<BlockPos> spots = plot.getDeliverySpots();
        for (BlockPos spot : spots) {
            if (level.isLoaded(spot) && level.getBlockState(spot).canBeReplaced()) return spot;
        }
        if (!spots.isEmpty()) return null; // alle belegt: warten
        BlockPos center = plot.getCenter();
        if (!level.isLoaded(center)) return null;
        for (int radius = 0; radius <= 8; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    for (int y = plot.getMin().getY(); y <= plot.getMax().getY(); y++) {
                        BlockPos pos = new BlockPos(center.getX() + dx, y, center.getZ() + dz);
                        if (plot.contains(pos) && level.getBlockState(pos).isAir()
                                && level.getBlockState(pos.above()).isAir()
                                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(),
                                net.minecraft.core.Direction.UP)) {
                            return pos;
                        }
                    }
                }
            }
        }
        return null;
    }

    private static boolean collectEmpty(ServerLevel level, Order order) {
        BlockPos pos = BlockPos.of(order.barrel);
        if (!level.isLoaded(pos)) return false;
        if (level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) {
            boolean open = level.getBlockState(pos).getValue(net.minecraft.world.level.block.BarrelBlock.OPEN);
            if (!barrel.isEmpty() || open) return false;
            level.removeBlock(pos, false);
        }
        ORDERS.remove(order);
        return true;
    }

    private static void notify(MinecraftServer server, Order order, Component message) {
        ServerPlayer player = server.getPlayerList().getPlayer(UUID.fromString(order.player));
        if (player != null) player.sendSystemMessage(message);
    }

    /** Wer den Markierer haelt, sieht die Parkplaetze seiner Grundstuecke. */
    private static void showSpots(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!(player.getMainHandItem().getItem() instanceof DeliverySpotItem)) continue;
            PlotRegion plot = PlotManager.getPlotAt(player.blockPosition());
            if (plot == null) continue;
            for (BlockPos spot : plot.getDeliverySpots()) {
                player.serverLevel().sendParticles(player, ParticleTypes.HAPPY_VILLAGER, true,
                        spot.getX() + 0.5, spot.getY() + 0.3, spot.getZ() + 0.5, 8, 0.35, 0.1, 0.35, 0);
            }
        }
    }

    @Nullable
    static Item item(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null || !BuiltInRegistries.ITEM.containsKey(location)) return null;
        return BuiltInRegistries.ITEM.get(location);
    }
}
