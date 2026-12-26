package de.rolandsw.schedulemc.delivery;

import de.rolandsw.schedulemc.delivery.network.DeliveryNetworkHandler;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.ShopAccount;
import de.rolandsw.schedulemc.economy.ShopAccountManager;
import de.rolandsw.schedulemc.economy.TransactionType;
import de.rolandsw.schedulemc.level.ProducerLevel;
import de.rolandsw.schedulemc.managers.NPCNameRegistry;
import de.rolandsw.schedulemc.npc.data.MerchantCategory;
import de.rolandsw.schedulemc.npc.data.NPCData;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.data.ShopEntry;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.entity.NPCEntities;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.util.Tx;
import de.rolandsw.schedulemc.warehouse.WarehouseBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Spielerlaeden: Ein Lagerblock auf dem eigenen Grundstueck. Der Besitzer bestimmt Sortiment und
 * Preise, stellt beim Arbeitsvermittler Verkaeufer ein, bezahlt Gehalt und Nachschub (inklusive
 * MwSt) selbst und holt die Einnahmen aus der Ladenkasse.
 */
public final class PlayerShopManager {

    /** NBT-Schluessel am Verkaeufer: UUID des Arbeitgebers. */
    public static final String EMPLOYER = "EmployerUUID";
    public static final String UNPAID = "EmployerUnpaid";
    private static final String SHOP_POS = "EmployerWarehouse";

    public static final int HIRE_FEE = 500;
    public static final int DAILY_WAGE = 100;
    private static final int MAX_STAFF = 3;
    private static final int DEFAULT_TARGET = 32;

    private PlayerShopManager() {
    }

    // ═══════════════════════════════════════════════════════════
    // BESITZ
    // ═══════════════════════════════════════════════════════════

    /** Besitzer des Ladens; null bei staatlichen Laeden und freien Grundstuecken. */
    @Nullable
    public static UUID ownerOf(ServerLevel level, WarehouseBlockEntity warehouse) {
        PlotRegion plot = PlotManager.getPlotAt(warehouse.getBlockPos());
        if (plot == null) return null;
        if (plot.isRented()) return UUID.fromString(plot.getRenterUUID());
        String owner = plot.getOwnerUUID();
        return owner == null || owner.isEmpty() ? null : plot.getOwnerUUIDAsUUID();
    }

    public static boolean canManage(ServerPlayer player, WarehouseBlockEntity warehouse) {
        return player.getUUID().equals(ownerOf(player.serverLevel(), warehouse));
    }

    /** Ladenkasse zum Grundstueck (wird beim ersten Zugriff angelegt). */
    private static ShopAccount account(WarehouseBlockEntity warehouse, PlotRegion plot) {
        if (warehouse.getShopId() == null) warehouse.setShopId(plot.getPlotId());
        if (plot.getWarehouseLocation() == null) {
            plot.setWarehouseLocation(warehouse.getBlockPos());
            PlotManager.markDirty();
        }
        return ShopAccountManager.getOrCreateAccount(warehouse.getShopId());
    }

    @Nullable
    private static WarehouseBlockEntity warehouseAt(ServerPlayer player, BlockPos pos) {
        if (!(player.level().getBlockEntity(pos) instanceof WarehouseBlockEntity warehouse)) return null;
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64) return null;
        return canManage(player, warehouse) ? warehouse : null;
    }

    public static void openScreen(ServerPlayer player, WarehouseBlockEntity warehouse) {
        PlotRegion plot = PlotManager.getPlotAt(warehouse.getBlockPos());
        if (plot == null) return;
        ShopAccount account = account(warehouse, plot);

        CompoundTag data = new CompoundTag();
        data.putLong("Pos", warehouse.getBlockPos().asLong());
        String name = plot.getPlotName();
        data.putString("Name", name == null || name.isEmpty() ? plot.getPlotId() : name);
        data.putInt("Balance", account.getBalance());
        data.putBoolean("Auto", warehouse.isAutoDeliveryEnabled());
        data.putInt("Spots", plot.getDeliverySpots().size());

        ListTag lines = new ListTag();
        warehouse.getAssortment().forEach((item, line) -> {
            CompoundTag tag = new CompoundTag();
            tag.putString("Item", String.valueOf(BuiltInRegistries.ITEM.getKey(item)));
            tag.putInt("Price", line[0]);
            tag.putInt("Target", line[1]);
            tag.putInt("Stock", warehouse.getStock(item));
            tag.putInt("Pending", DeliveryManager.pendingFor(warehouse.getBlockPos(), item));
            tag.putDouble("Buy", DeliveryCatalog.wholesale(item) * (1 + DeliveryCatalog.vatRate()));
            lines.add(tag);
        });
        data.put("Lines", lines);

        ListTag staff = new ListTag();
        for (UUID seller : warehouse.getLinkedSellers()) {
            CustomNPCEntity npc = npc(player.serverLevel(), seller);
            if (npc == null) continue;
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Id", seller);
            tag.putString("Name", npc.getNpcName());
            tag.putBoolean("Unpaid", npc.getNpcData().getCustomData().getBoolean(UNPAID));
            staff.add(tag);
        }
        data.put("Staff", staff);

        ListTag catalog = new ListTag();
        int producerLevel = ProducerLevel.getInstance().getPlayerLevel(player.getUUID());
        for (DeliveryCatalog.Offer offer : DeliveryCatalog.all()) {
            if (offer.requiredLevel() > producerLevel || warehouse.getAssortment().containsKey(offer.item())) continue;
            CompoundTag tag = new CompoundTag();
            tag.putString("Item", offer.id());
            tag.putInt("Price", offer.unitPrice());
            catalog.add(tag);
        }
        data.put("Catalog", catalog);
        DeliveryNetworkHandler.sendData(player, "shop", data);
    }

    // ═══════════════════════════════════════════════════════════
    // VERWALTEN
    // ═══════════════════════════════════════════════════════════

    /** Aktion aus dem Laden-Fenster; danach bekommt der Spieler den neuen Stand. */
    public static void action(ServerPlayer player, CompoundTag request) {
        WarehouseBlockEntity warehouse = warehouseAt(player, BlockPos.of(request.getLong("Pos")));
        if (warehouse == null) return;
        PlotRegion plot = PlotManager.getPlotAt(warehouse.getBlockPos());
        if (plot == null) return;
        ShopAccount account = account(warehouse, plot);
        Item item = DeliveryManager.item(request.getString("Item"));
        int[] line = item == null ? null : warehouse.getAssortment().get(item);
        int value = request.getInt("Value");

        switch (request.getString("Do")) {
            case "add" -> {
                DeliveryCatalog.Offer offer = item == null ? null : DeliveryCatalog.get(item);
                if (offer != null && line == null
                        && offer.requiredLevel() <= ProducerLevel.getInstance().getPlayerLevel(player.getUUID())) {
                    if (warehouse.getAssortment().size() >= warehouse.getSlotCount()) {
                        player.sendSystemMessage(Tx.c("§cThe warehouse has no free slot for another product."));
                    } else {
                        warehouse.setAssortmentLine(item, offer.unitPrice(), DEFAULT_TARGET);
                    }
                }
            }
            case "remove" -> {
                if (line != null) {
                    // Restbestand geht an den Besitzer
                    int stock = warehouse.getStock(item);
                    if (stock > 0) {
                        warehouse.removeItem(item, stock);
                        while (stock > 0) {
                            ItemStack stack = new ItemStack(item, Math.min(stock, new ItemStack(item).getMaxStackSize()));
                            stock -= stack.getCount();
                            if (!player.getInventory().add(stack)) player.drop(stack, false);
                        }
                    }
                    warehouse.removeAssortmentLine(item);
                }
            }
            case "price" -> {
                if (line != null) warehouse.setAssortmentLine(item, Math.max(1, Math.min(100_000, value)), line[1]);
            }
            case "target" -> {
                if (line != null) warehouse.setAssortmentLine(item, line[0], Math.max(0, Math.min(1000, value)));
            }
            case "auto" -> warehouse.setAutoDeliveryEnabled(!warehouse.isAutoDeliveryEnabled());
            case "restock" -> {
                if (!restock(player.serverLevel(), warehouse)) return;
            }
            case "withdraw" -> {
                int amount = value <= 0 ? account.getBalance() : Math.min(value, account.getBalance());
                if (account.withdraw(amount)) {
                    EconomyManager.deposit(player.getUUID(), amount, TransactionType.OTHER, de.rolandsw.schedulemc.util.StoredText.of("transaction.shop_withdrawal"));
                    player.sendSystemMessage(Tx.c("§a%s taken from the shop till.", de.rolandsw.schedulemc.util.MoneyText.of(amount, 0)));
                }
            }
            case "deposit" -> {
                if (value > 0 && EconomyManager.withdraw(player.getUUID(), value, TransactionType.OTHER, de.rolandsw.schedulemc.util.StoredText.of("transaction.shop_deposit"))) {
                    account.deposit(value);
                }
            }
            case "dismiss" -> {
                if (request.hasUUID("Seller")) dismiss(player.serverLevel(), warehouse, request.getUUID("Seller"));
            }
            default -> {
            }
        }
        openScreen(player, warehouse);
    }

    /**
     * Bestellt alles, was zum Sollbestand fehlt. Bezahlt wird aus der Ladenkasse, der Rest vom
     * Konto des Besitzers.
     *
     * @return false, wenn nichts bestellt werden konnte
     */
    public static boolean restock(ServerLevel level, WarehouseBlockEntity warehouse) {
        UUID owner = ownerOf(level, warehouse);
        PlotRegion plot = PlotManager.getPlotAt(warehouse.getBlockPos());
        if (owner == null || plot == null) return false;
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);

        Map<String, Integer> missing = new LinkedHashMap<>();
        double net = 0;
        for (Map.Entry<Item, int[]> entry : warehouse.getAssortment().entrySet()) {
            Item item = entry.getKey();
            int amount = entry.getValue()[1] - warehouse.getStock(item)
                    - DeliveryManager.pendingFor(warehouse.getBlockPos(), item);
            if (amount <= 0) continue;
            missing.put(String.valueOf(BuiltInRegistries.ITEM.getKey(item)), amount);
            net += DeliveryCatalog.wholesale(item) * amount;
        }
        if (missing.isEmpty()) {
            tell(player, Tx.c("§7Everything is stocked."));
            return false;
        }
        if (plot.getDeliverySpots().isEmpty()) {
            tell(player, Tx.c("§c[Shop] No delivery: the plot needs a delivery parking spot."));
            return false;
        }
        int cost = DeliveryCatalog.gross(net + DeliveryManager.DELIVERY_FEE);
        ShopAccount account = account(warehouse, plot);
        int fromTill = Math.min(cost, account.getBalance());
        int fromOwner = cost - fromTill;
        if (fromOwner > 0 && !EconomyManager.withdraw(owner, fromOwner, TransactionType.OTHER, de.rolandsw.schedulemc.util.StoredText.of("transaction.shop_restock"))) {
            tell(player, Tx.c("§c[Shop] No delivery: %s are missing.", de.rolandsw.schedulemc.util.MoneyText.of(fromOwner, 0)));
            return false;
        }
        account.withdraw(fromTill);
        if (fromTill > 0) account.addExpense(level, fromTill, "Restock");
        warehouse.addExpense(level.getGameTime(), cost, "Restock");
        DeliveryManager.payVat(cost);
        DeliveryManager.restock(level, owner, plot, warehouse.getBlockPos(), missing, cost);
        tell(player, Tx.c("§a[Shop] Restock ordered for %s (%s from the till).", de.rolandsw.schedulemc.util.MoneyText.of(cost, 0), de.rolandsw.schedulemc.util.MoneyText.of(fromTill, 0)));
        return true;
    }

    private static void tell(@Nullable ServerPlayer player, Component message) {
        if (player != null) player.sendSystemMessage(message);
    }

    // ═══════════════════════════════════════════════════════════
    // PERSONAL
    // ═══════════════════════════════════════════════════════════

    /** Eigene Laeden (Grundstuecke mit Lager), an die sich Personal vermitteln laesst. */
    public static List<PlotRegion> shopsOf(ServerLevel level, UUID player) {
        return PlotManager.getPlots().stream()
                .filter(p -> DeliveryManager.isOwner(p, player) && DeliveryManager.isWarehousePlot(level, p))
                .toList();
    }

    /**
     * Stellt einen Verkaeufer fuer den Laden ein.
     *
     * @return Fehlermeldung oder null bei Erfolg
     */
    @Nullable
    public static Component hire(ServerPlayer player, String plotId, String name) {
        ServerLevel level = player.serverLevel();
        PlotRegion plot = PlotManager.getPlot(plotId);
        if (plot == null || !DeliveryManager.isOwner(plot, player.getUUID())
                || plot.getWarehouseLocation() == null
                || !(level.getBlockEntity(plot.getWarehouseLocation()) instanceof WarehouseBlockEntity warehouse)) {
            return Tx.c("This shop is not available.");
        }
        String clean = name.trim();
        if (clean.length() < 3 || clean.length() > 16 || !clean.matches("[\\p{L}\\p{N} _-]+")) {
            return Tx.c("The name needs 3 to 16 letters or digits.");
        }
        if (NPCNameRegistry.isNameTaken(clean)) return Tx.c("There already is somebody with that name.");
        if (warehouse.getLinkedSellers().size() >= MAX_STAFF) return Tx.c("This shop has enough staff.");
        BlockPos spot = standingSpot(level, plot, warehouse.getBlockPos());
        if (spot == null) return Tx.c("There is no room for a seller next to the warehouse.");
        if (!EconomyManager.withdraw(player.getUUID(), HIRE_FEE, TransactionType.OTHER, de.rolandsw.schedulemc.util.StoredText.of("transaction.hiring_fee"))) {
            return Tx.c("The placement fee is %s.", de.rolandsw.schedulemc.util.MoneyText.of(HIRE_FEE, 0));
        }

        CustomNPCEntity npc = NPCEntities.CUSTOM_NPC.get().create(level);
        if (npc == null) return Tx.c("This shop is not available.");
        npc.setPos(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        NPCData data = new NPCData(clean, "default", NPCType.MERCHANT, MerchantCategory.GROCERY);
        data.getLocationData().setWorkLocation(spot);
        data.getLocationData().setHomeLocation(spot);
        data.getLocationData().setAssignedWarehouse(warehouse.getBlockPos());
        data.getCustomData().putUUID(EMPLOYER, player.getUUID());
        data.getCustomData().putLong(SHOP_POS, warehouse.getBlockPos().asLong());
        // Heute ist mit der Vermittlungsgebuehr abgegolten
        data.setLastDailyIncome(level.getDayTime() / 24000L);
        npc.setNpcData(data);
        npc.setNpcName(clean);
        npc.setSkinFileName("default");
        level.addFreshEntity(npc);
        NPCNameRegistry.registerName(clean, npc.getId());
        NPCNameRegistry.saveIfNeeded();
        de.rolandsw.schedulemc.npc.events.NPCNameSyncHandler.broadcastNameAdded(level.getServer(), clean);

        // Das Lager fuehrt Verkaeufer unter ihrer Entity-UUID (wie beim manuellen Verknuepfen)
        warehouse.addSeller(npc.getUUID());
        refresh(npc);
        player.sendSystemMessage(Tx.c("§a%s now works for you (wage: %s a day).", clean, de.rolandsw.schedulemc.util.MoneyText.of(DAILY_WAGE, 0)));
        return null;
    }

    private static void dismiss(ServerLevel level, WarehouseBlockEntity warehouse, UUID seller) {
        CustomNPCEntity npc = npc(level, seller);
        if (npc != null && npc.getNpcData().getCustomData().hasUUID(EMPLOYER)) {
            NPCNameRegistry.unregisterName(npc.getNpcName());
            NPCNameRegistry.saveIfNeeded();
            npc.discard();
        }
        warehouse.removeSeller(seller);
    }

    /**
     * Angestellte bieten genau das Sortiment zu den Preisen des Besitzers an. Wird vor jedem
     * Oeffnen des Ladens aufgerufen; fuer andere NPCs passiert nichts.
     */
    public static void refresh(CustomNPCEntity npc) {
        CompoundTag custom = npc.getNpcData().getCustomData();
        if (!custom.hasUUID(EMPLOYER)
                || !(npc.level().getBlockEntity(BlockPos.of(custom.getLong(SHOP_POS)))
                instanceof WarehouseBlockEntity warehouse)) {
            return;
        }
        var shop = npc.getNpcData().getShopData().getBuyShop();
        shop.clear();
        warehouse.getAssortment().forEach((item, line) ->
                shop.addEntry(new ShopEntry(new ItemStack(item), line[0], false, 0)));
    }

    /** Taeglicher Lohn: erst aus der Ladenkasse, dann vom Konto des Besitzers. */
    public static void payWage(ServerLevel level, CustomNPCEntity npc) {
        CompoundTag custom = npc.getNpcData().getCustomData();
        UUID employer = custom.getUUID(EMPLOYER);
        BlockPos pos = BlockPos.of(custom.getLong(SHOP_POS));
        ShopAccount account = null;
        if (level.getBlockEntity(pos) instanceof WarehouseBlockEntity warehouse && warehouse.getShopId() != null) {
            account = ShopAccountManager.getAccount(warehouse.getShopId());
        }
        boolean paid = account != null && account.withdraw(DAILY_WAGE);
        if (paid) account.addExpense(level, DAILY_WAGE, "Wage");
        else paid = EconomyManager.withdraw(employer, DAILY_WAGE, TransactionType.OTHER, de.rolandsw.schedulemc.util.StoredText.of("transaction.wage"));
        custom.putBoolean(UNPAID, !paid);
        if (paid) {
            npc.getNpcData().addMoney(DAILY_WAGE);
            npc.syncWalletToClient();
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(employer);
        if (!paid) tell(player, Tx.c("§c[Shop] You could not pay %s. No sales until you do.", npc.getNpcName()));
    }

    // ═══════════════════════════════════════════════════════════
    // HILFEN
    // ═══════════════════════════════════════════════════════════

    @Nullable
    private static CustomNPCEntity npc(ServerLevel level, UUID uuid) {
        return de.rolandsw.schedulemc.managers.NPCEntityRegistry.getNPCByUUID(uuid, level);
    }

    /** Freier Platz neben dem Lagerblock, innerhalb des Grundstuecks. */
    @Nullable
    private static BlockPos standingSpot(ServerLevel level, PlotRegion plot, BlockPos warehouse) {
        List<BlockPos> candidates = new ArrayList<>();
        for (int radius = 1; radius <= 3; radius++) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                candidates.add(warehouse.relative(direction, radius));
                candidates.add(warehouse.relative(direction, radius).below());
            }
        }
        for (BlockPos pos : candidates) {
            if (plot.contains(pos) && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                    && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                return pos;
            }
        }
        return null;
    }
}
