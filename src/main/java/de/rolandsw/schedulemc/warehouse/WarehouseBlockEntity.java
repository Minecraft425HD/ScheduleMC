package de.rolandsw.schedulemc.warehouse;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.config.DeliveryPriceConfig;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.economy.StateAccount;
import de.rolandsw.schedulemc.economy.ShopAccountManager;
import de.rolandsw.schedulemc.economy.ShopAccount;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Warehouse BlockEntity - Speichert Items für Shops
 *
 * Features:
 * - Config-basierte Slot-Anzahl und Kapazität
 * - Automatische Lieferung alle 3 Tage (Staatskasse zahlt)
 * - Verknüpfung mit Shop-Konto für Expense-Tracking
 * - Unterstützung für mehrere Verkäufer-NPCs
 */
public class WarehouseBlockEntity extends BlockEntity {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int EXPENSE_RETENTION_DAYS = 30; // Behalte Ausgaben für 30 Tage

    private final WarehouseSlot[] slots;
    final private List<UUID> linkedSellers = new ArrayList<>();
    private long lastDeliveryDay = -1; // Tag der letzten Lieferung (nicht absolute ticks!)
    @Nullable
    private String shopId; // Referenz zum Shop-Konto

    /** Marker: no shop account known (never persisted; the value is synced to the client for the screen). */
    public static final int NO_ACCOUNT = Integer.MIN_VALUE;
    private int netRevenue7Days = NO_ACCOUNT;

    /** 7-day net revenue of the linked shop account (server: refreshed by the tick; client: synced). */
    public int getNetRevenue7Days() {
        return netRevenue7Days;
    }

    private void refreshNetRevenue() {
        int value = NO_ACCOUNT;
        if (shopId != null) {
            ShopAccount account = ShopAccountManager.getAccount(shopId);
            if (account != null) value = account.get7DayNetRevenue();
        }
        if (value != netRevenue7Days) {
            netRevenue7Days = value;
            needsSync = true;
        }
    }
    final private List<ExpenseEntry> expenses = new ArrayList<>(); // Ausgaben-Historie

    // Settings
    private boolean autoDeliveryEnabled = true;
    private int deliveryIntervalDays = 7;
    private int defaultSlotCapacity = -1; // -1 = use config default
    private boolean adminOnly = true;
    private boolean sellersCanView = true;

    // Performance-Optimierung: Batched Sync
    private boolean needsSync = false;
    private int syncCounter = 0;
    private static final int SYNC_INTERVAL = 20; // Sync alle 20 Ticks (1 Sekunde)

    public WarehouseBlockEntity(BlockPos pos, BlockState state) {
        super(WarehouseBlocks.WAREHOUSE_BLOCK_ENTITY.get(), pos, state);

        int slotCount = ModConfigHandler.COMMON.WAREHOUSE_SLOT_COUNT.get();
        int capacity = ModConfigHandler.COMMON.WAREHOUSE_MAX_CAPACITY_PER_SLOT.get();

        this.slots = new WarehouseSlot[slotCount];
        for (int i = 0; i < slotCount; i++) {
            slots[i] = new WarehouseSlot(capacity);
        }
    }

    /**
     * Initialisiert das Warehouse nach dem Platzieren
     * Setzt lastDeliveryDay auf aktuellen Tag, damit erste Lieferung nach Interval erfolgt
     */
    public void initializeOnPlace(Level level) {
        this.lastDeliveryDay = level.getDayTime() / 24000L;
        LOGGER.info("Warehouse initialized at {}, lastDeliveryDay set to {}", worldPosition.toShortString(), lastDeliveryDay);
        setChanged();
    }

    // ═══════════════════════════════════════════════════════════
    // ITEM MANAGEMENT
    // ═══════════════════════════════════════════════════════════

    /**
     * Fügt Items hinzu (Admin-Befüllung)
     */
    public int addItem(Item item, int amount) {
        int total = 0;
        boolean assigned = false;
        for (WarehouseSlot slot : slots) {
            if (slot.getAllowedItem() == item) {
                assigned = true;
                total += slot.addStock(item, amount - total);
            }
        }
        if (!assigned) {
            for (WarehouseSlot slot : slots) {
                if (slot.isEmpty()) {
                    total = slot.addStock(item, amount);
                    break;
                }
            }
        }
        if (total > 0) {
            setChanged();
            syncToClient();
        }
        return total; // 0 = Kein Platz
    }

    /**
     * Entfernt Items (Verkauf)
     */
    public int removeItem(Item item, int amount) {
        int total = 0;
        for (WarehouseSlot slot : slots) {
            if (total < amount && slot.getAllowedItem() == item) {
                total += slot.removeStock(amount - total);
                if (slot.getAllowedItem() == null) {
                    // Ausverkauft: das Fach bleibt dem Artikel zugeordnet, damit nachgeliefert wird
                    slot.addStock(item, 0);
                }
            }
        }
        if (total > 0) {
            setChanged();
            syncToClient();
        }
        return total;
    }

    /**
     * Prüft ob genug Stock vorhanden ist
     */
    public boolean hasStock(Item item, int amount) {
        return getStock(item) >= amount;
    }

    /**
     * Gibt aktuellen Stock zurück
     */
    public int getStock(Item item) {
        int total = 0;
        for (WarehouseSlot slot : slots) {
            if (slot.getAllowedItem() == item) {
                total += slot.getStock();
            }
        }
        return total;
    }

    // ═══════════════════════════════════════════════════════════
    // SELLER MANAGEMENT
    // ═══════════════════════════════════════════════════════════

    /** Sortiment eines Spielerladens: Ware -> {Verkaufspreis, Sollbestand}. */
    private final Map<Item, int[]> assortment = new java.util.LinkedHashMap<>();

    public Map<Item, int[]> getAssortment() {
        return assortment;
    }

    public void setAssortmentLine(Item item, int price, int target) {
        assortment.put(item, new int[]{price, target});
        setChanged();
    }

    public void removeAssortmentLine(Item item) {
        assortment.remove(item);
        setChanged();
    }

    public void addSeller(UUID sellerId) {
        if (!linkedSellers.contains(sellerId)) {
            linkedSellers.add(sellerId);
            setChanged();
            syncToClient();
        }
    }

    public void removeSeller(UUID sellerId) {
        linkedSellers.remove(sellerId);
        setChanged();
        syncToClient();
    }

    public List<UUID> getLinkedSellers() {
        return new ArrayList<>(linkedSellers);
    }

    // ═══════════════════════════════════════════════════════════
    // SHOP-KONTO
    // ═══════════════════════════════════════════════════════════

    @Nullable
    public String getShopId() {
        return shopId;
    }

    public void setShopId(String shopId) {
        this.shopId = shopId;
        setChanged();
        syncToClient();
    }

    // ═══════════════════════════════════════════════════════════
    // AUTO-LIEFERUNG
    // ═══════════════════════════════════════════════════════════

    /**
     * Tick-Methode für Expense Cleanup und batched synchronization (statisch für BlockEntityTicker)
     * Auto-Delivery wird vom WarehouseManager gehandhabt!
     */
    public static void tick(Level level, BlockPos pos, BlockState state, WarehouseBlockEntity be) {
        if (level == null || level.isClientSide) return;

        long currentTime = level.getGameTime();

        // Bereinige alte Ausgaben alle 10 Minuten (12000 ticks)
        if (currentTime % 12000 == 0) {
            be.cleanupOldExpenses(currentTime);
        }

        // Batched synchronization
        be.syncCounter++;
        if (be.syncCounter >= SYNC_INTERVAL) {
            be.syncCounter = 0;
            be.refreshNetRevenue();
            if (be.needsSync) {
                level.sendBlockUpdated(pos, state, state, 3);
                be.needsSync = false;
            }
        }
    }

    /**
     * Führt Warehouse-Lieferung durch.
     *
     * UDPS-Integration:
     * - Lieferkosten werden dynamisch via EconomyController berechnet
     *   (Wirtschaftszyklus + Inflation berücksichtigt)
     *
     * Zahlungsmodell:
     * 1. Shop-Konto zahlt aus akkumuliertem Umsatz (primär)
     * 2. Staatskasse übernimmt den Rest als Subvention (Fallback)
     * 3. Wenn auch Staatskasse leer: Lieferung schlägt fehl
     */
    public void performDelivery(Level level) {
        LOGGER.info("Warehouse @ {}: performDelivery() aufgerufen, shopId={}", worldPosition.toShortString(), shopId);

        // Spielerlaeden bezahlen ihren Nachschub selbst, ohne Zuschuss der Staatskasse
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel
                && de.rolandsw.schedulemc.delivery.PlayerShopManager.ownerOf(serverLevel, this) != null) {
            de.rolandsw.schedulemc.delivery.PlayerShopManager.restock(serverLevel, this);
            return;
        }

        // Berechne dynamische Lieferkosten via UDPS
        double totalCostDynamic = 0.0;
        Map<Item, Integer> toDeliver = new HashMap<>();  // NOPMD
        int slotsWithItems = 0;
        int emptySlots = 0;
        int fullSlots = 0;

        for (WarehouseSlot slot : slots) {
            int restockAmount = slot.getRestockAmount();
            if (slot.getAllowedItem() != null) {
                slotsWithItems++;
                if (restockAmount == 0) {
                    fullSlots++;
                }
            } else {
                emptySlots++;
            }

            if (restockAmount > 0 && slot.getAllowedItem() != null) {
                Item item = slot.getAllowedItem();
                // UDPS: Dynamischer Lieferpreis statt statischem Preis
                double dynamicCost = DeliveryPriceConfig.getDynamicPrice(item, restockAmount);
                totalCostDynamic += dynamicCost;
                toDeliver.merge(item, restockAmount, Integer::sum);
                LOGGER.debug("  Slot needs restock: item={}, amount={}, dynamicCost={}€ (base={}€/stk)",
                    item.getDescription().getString(), restockAmount, dynamicCost,
                    DeliveryPriceConfig.getBasePrice(item));
            }
        }

        int totalCost = (int) Math.ceil(totalCostDynamic * de.rolandsw.schedulemc.gang.GangEffects.deliveryCostMultiplierAt(worldPosition));

        LOGGER.info("Warehouse @ {}: Analysis - slots={}, empty={}, full={}, toDeliver={}, dynamicCost={}€",
            worldPosition.toShortString(), slotsWithItems, emptySlots, fullSlots, toDeliver.size(), totalCost);

        if (totalCost == 0 || toDeliver.isEmpty()) {
            LOGGER.info("Warehouse @ {}: Keine Lieferung notwendig (totalCost={}, toDeliver={})",
                worldPosition.toShortString(), totalCost, toDeliver.size());
            return; // Nichts zu liefern
        }

        // === ZAHLUNGSMODELL: Shop zahlt primär, Staat subventioniert Rest ===
        int shopPaid = 0;
        int statePaid = 0;

        // Schritt 1: Shop-Konto zahlt aus eigenem Umsatz
        if (shopId != null) {
            ShopAccount account = ShopAccountManager.getAccount(shopId);
            if (account != null) {
                shopPaid = account.payDeliveryCost(level, totalCost, "Warehouse-Lieferung");
            }
        }

        int remaining = totalCost - shopPaid;

        // Schritt 2: Staatskasse übernimmt den Rest (Subvention)
        if (remaining > 0) {
            if (StateAccount.withdraw(remaining, "Warehouse-Subvention @ " + worldPosition.toShortString())) {
                statePaid = remaining;
            } else {
                // Auch Staatskasse kann nicht zahlen - Lieferung schlägt fehl
                LOGGER.warn("Warehouse delivery failed @ {}: shop paid {}€, state treasury cannot cover {}€",
                    worldPosition.toShortString(), shopPaid, remaining);

                // Shop-Konto Geld zurückgeben falls teilgezahlt
                if (shopPaid > 0 && shopId != null) {
                    ShopAccount account = ShopAccountManager.getAccount(shopId);
                    if (account != null) {
                        // Direkte Rückerstattung (ohne erneute MwSt)
                        account.refundDeliveryCost(level, shopPaid, "Lieferung fehlgeschlagen");
                    }
                }

                // Benachrichtige nahe Spieler
                level.players().stream()
                    .filter(player -> player.blockPosition().distSqr(worldPosition) < 2500)
                    .forEach(player -> player.sendSystemMessage(
                        Component.translatable("message.warehouse.delivery_failed_treasury")
                    ));
                return;
            }
        }

        // === LIEFERUNG ERFOLGREICH ===
        for (Map.Entry<Item, Integer> entry : toDeliver.entrySet()) {
            addItem(entry.getKey(), entry.getValue());
        }

        // EXPENSE TRACKING: Füge Ausgabe zur Historie hinzu
        String costBreakdown = String.format("Auto delivery (%d items) - shop: %d, state: %d",
            toDeliver.size(), shopPaid, statePaid);
        addExpense(level.getGameTime(), totalCost, costBreakdown);

        LOGGER.info("Warehouse delivery successful @ {}: {}€ total (shop: {}€, state: {}€), {} items",
            worldPosition.toShortString(), totalCost, shopPaid, statePaid, toDeliver.size());

        // Benachrichtige nahe Spieler
        final int fCost = totalCost;
        final int fShop = shopPaid;  // NOPMD
        final int fState = statePaid;  // NOPMD
        level.players().stream()
            .filter(player -> player.blockPosition().distSqr(worldPosition) < 2500)
            .forEach(player -> player.sendSystemMessage(
                Component.translatable("message.warehouse.delivery_received", fCost)
            ));
    }

    /**
     * Manuelle Lieferung (Admin-Command)
     */
    public void performManualDelivery(Level level) {
        performDelivery(level);

        long currentDay = level.getDayTime() / 24000L;
        lastDeliveryDay = currentDay;
        setChanged();
        syncToClient();
    }

    // ═══════════════════════════════════════════════════════════
    // UTILITY & INFO
    // ═══════════════════════════════════════════════════════════

    public WarehouseSlot[] getSlots() {
        return slots;
    }

    /**
     * Returns the number of slots in this warehouse.
     */
    public int getSlotCount() {
        return slots.length;
    }

    /**
     * Returns a specific slot by index with bounds checking.
     * @param index the slot index (0-based)
     * @return the WarehouseSlot, or null if index is out of bounds
     */
    @Nullable
    public WarehouseSlot getSlot(int index) {
        if (index < 0 || index >= slots.length) {
            return null;
        }
        return slots[index];
    }

    public int getTotalItems() {
        int total = 0;
        for (WarehouseSlot slot : slots) {
            total += slot.getStock();
        }
        return total;
    }

    public int getUsedSlots() {
        int count = 0;
        for (WarehouseSlot slot : slots) {
            if (!slot.isEmpty()) count++;
        }
        return count;
    }

    public long getLastDeliveryDay() {
        return lastDeliveryDay;
    }

    public void setLastDeliveryDay(long day) {
        this.lastDeliveryDay = day;
        setChanged();
    }

    // ═══════════════════════════════════════════════════════════
    // SETTINGS
    // ═══════════════════════════════════════════════════════════

    public boolean isAutoDeliveryEnabled() { return autoDeliveryEnabled; }
    public void setAutoDeliveryEnabled(boolean v) { this.autoDeliveryEnabled = v; setChanged(); syncToClient(); }

    public int getDeliveryIntervalDays() { return deliveryIntervalDays; }
    public void setDeliveryIntervalDays(int v) { this.deliveryIntervalDays = Math.max(1, v); setChanged(); syncToClient(); }

    public int getDefaultSlotCapacity() {
        return defaultSlotCapacity > 0 ? defaultSlotCapacity : ModConfigHandler.COMMON.WAREHOUSE_MAX_CAPACITY_PER_SLOT.get();
    }
    public void setDefaultSlotCapacity(int v) { this.defaultSlotCapacity = Math.max(1, v); setChanged(); syncToClient(); }

    public boolean isAdminOnly() { return adminOnly; }
    public void setAdminOnly(boolean v) { this.adminOnly = v; setChanged(); syncToClient(); }

    public boolean isSellersCanView() { return sellersCanView; }
    public void setSellersCanView(boolean v) { this.sellersCanView = v; setChanged(); syncToClient(); }

    /**
     * Leert alle Slots (Admin-Funktion)
     */
    public void clearAll() {
        for (WarehouseSlot slot : slots) {
            slot.clear();
        }
        setChanged();
        syncToClient();
    }

    // ═══════════════════════════════════════════════════════════
    // EXPENSE TRACKING
    // ═══════════════════════════════════════════════════════════

    /**
     * Fügt eine Ausgabe zur Historie hinzu
     */
    public void addExpense(long timestamp, int amount, String description) {
        expenses.add(new ExpenseEntry(timestamp, amount, description));
        setChanged();
        syncToClient();
    }

    /**
     * Bereinigt alte Ausgaben (älter als EXPENSE_RETENTION_DAYS)
     */
    public void cleanupOldExpenses(long currentTime) {
        expenses.removeIf(entry -> entry.isOlderThan(currentTime, EXPENSE_RETENTION_DAYS));
    }

    /**
     * Gibt alle Ausgaben zurück
     */
    public List<ExpenseEntry> getExpenses() {
        return new ArrayList<>(expenses);
    }

    /**
     * Berechnet Gesamtausgaben über die letzten X Tage
     */
    public int getTotalExpenses(long currentTime, int days) {
        return expenses.stream()
            .filter(entry -> !entry.isOlderThan(currentTime, days))
            .mapToInt(ExpenseEntry::getAmount)
            .sum();
    }

    /**
     * Berechnet durchschnittliche Ausgaben pro Lieferung
     */
    public double getAverageExpensePerDelivery(long currentTime, int days) {
        List<ExpenseEntry> recentExpenses = expenses.stream()
            .filter(entry -> !entry.isOlderThan(currentTime, days))
            .toList();

        if (recentExpenses.isEmpty()) {
            return 0.0;
        }

        int total = recentExpenses.stream()
            .mapToInt(ExpenseEntry::getAmount)
            .sum();

        return (double) total / recentExpenses.size();
    }

    /**
     * Gibt Anzahl der Lieferungen in den letzten X Tagen zurück
     */
    public int getDeliveryCount(long currentTime, int days) {
        return (int) expenses.stream()
            .filter(entry -> !entry.isOlderThan(currentTime, days))
            .count();
    }

    // ═══════════════════════════════════════════════════════════
    // NBT SERIALISIERUNG
    // ═══════════════════════════════════════════════════════════

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);

        ListTag lines = new ListTag();
        assortment.forEach((item, line) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Item", String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item)));
            entry.putInt("Price", line[0]);
            entry.putInt("Target", line[1]);
            lines.add(entry);
        });
        tag.put("Assortment", lines);

        // Speichere Slots
        ListTag slotsList = new ListTag();
        for (int i = 0; i < slots.length; i++) {
            CompoundTag slotTag = new CompoundTag();
            slots[i].save(slotTag);
            slotTag.putInt("Index", i);
            slotsList.add(slotTag);
        }
        tag.put("Slots", slotsList);

        // Speichere Verkäufer
        if (!linkedSellers.isEmpty()) {
            String[] uuids = linkedSellers.stream()
                .map(UUID::toString)
                .toArray(String[]::new);
            tag.putString("Sellers", String.join(",", uuids));
        }

        tag.putLong("LastDeliveryDay", lastDeliveryDay);

        if (shopId != null) {
            tag.putString("ShopId", shopId);
        }

        // Speichere Settings
        tag.putBoolean("AutoDelivery", autoDeliveryEnabled);
        tag.putInt("DeliveryIntervalDays", deliveryIntervalDays);
        tag.putInt("DefaultSlotCapacity", defaultSlotCapacity);
        tag.putBoolean("AdminOnly", adminOnly);
        tag.putBoolean("SellersCanView", sellersCanView);

        // Speichere Ausgaben
        if (!expenses.isEmpty()) {
            ListTag expensesList = new ListTag();
            for (ExpenseEntry expense : expenses) {
                CompoundTag expenseTag = new CompoundTag();
                expense.save(expenseTag);
                expensesList.add(expenseTag);
            }
            tag.put("Expenses", expensesList);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);

        assortment.clear();
        ListTag lines = tag.getList("Assortment", 10);
        for (int i = 0; i < lines.size(); i++) {
            CompoundTag entry = lines.getCompound(i);
            var id = net.minecraft.resources.ResourceLocation.tryParse(entry.getString("Item"));
            if (id != null && net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)) {
                assortment.put(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id),
                        new int[]{entry.getInt("Price"), entry.getInt("Target")});
            }
        }

        // Lade Slots
        if (tag.contains("Slots")) {
            ListTag slotsList = tag.getList("Slots", 10);
            for (int i = 0; i < slotsList.size(); i++) {
                CompoundTag slotTag = slotsList.getCompound(i);
                int index = slotTag.getInt("Index");
                if (index >= 0 && index < slots.length) {
                    slots[index].load(slotTag);
                }
            }
        }

        // Lade Verkäufer
        // Auch leere Listen uebernehmen (Client-Sync)
        linkedSellers.clear();
        expenses.clear();

        if (tag.contains("Sellers")) {
            String sellersStr = tag.getString("Sellers");
            if (!sellersStr.isEmpty()) {
                for (String uuidStr : sellersStr.split(",")) {
                    try {
                        linkedSellers.add(UUID.fromString(uuidStr));
                    } catch (IllegalArgumentException e) {
                        LOGGER.warn("Invalid UUID while loading warehouse: {}", uuidStr);
                    }
                }
            }
        }

        // Lade lastDeliveryDay (mit Backwards-Compatibility für alte Saves)
        if (tag.contains("LastDeliveryDay")) {
            lastDeliveryDay = tag.getLong("LastDeliveryDay");
        } else if (tag.contains("LastDelivery")) {
            // Alte Saves: Konvertiere absolute Zeit zu Tag
            long oldTime = tag.getLong("LastDelivery");
            lastDeliveryDay = oldTime / 24000L;
            LOGGER.info("Converted old lastDeliveryTime {} to lastDeliveryDay {}", oldTime, lastDeliveryDay);
        } else {
            lastDeliveryDay = -1; // Keine Daten vorhanden
        }

        if (tag.contains("ShopId")) {
            shopId = tag.getString("ShopId");
        }
        if (tag.contains("NetRevenue7")) {
            netRevenue7Days = tag.getInt("NetRevenue7");
        }

        // Lade Settings
        if (tag.contains("AutoDelivery")) autoDeliveryEnabled = tag.getBoolean("AutoDelivery");
        if (tag.contains("DeliveryIntervalDays")) deliveryIntervalDays = Math.max(1, tag.getInt("DeliveryIntervalDays"));
        if (tag.contains("DefaultSlotCapacity")) defaultSlotCapacity = tag.getInt("DefaultSlotCapacity");
        if (tag.contains("AdminOnly")) adminOnly = tag.getBoolean("AdminOnly");
        if (tag.contains("SellersCanView")) sellersCanView = tag.getBoolean("SellersCanView");

        // Lade Ausgaben
        if (tag.contains("Expenses")) {
            ListTag expensesList = tag.getList("Expenses", 10);
            for (int i = 0; i < expensesList.size(); i++) {
                CompoundTag expenseTag = expensesList.getCompound(i);
                expenses.add(ExpenseEntry.load(expenseTag));
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // CLIENT-SERVER SYNCHRONISATION
    // ═══════════════════════════════════════════════════════════

    /**
     * Erstellt Sync-Packet für Client-Updates
     */
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * Daten für initiales Chunk-Loading
     */
    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        refreshNetRevenue();
        tag.putInt("NetRevenue7", netRevenue7Days);
        return tag;
    }

    /**
     * Empfängt Sync-Packet vom Server
     */
    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        CompoundTag tag = pkt.getTag();
        if (tag != null) {
            load(tag);
        }
    }

    /**
     * Markiert Warehouse für Synchronisation (Batched)
     * Performance-Optimierung: Sammelt Änderungen und synchronisiert gebündelt
     */
    public void syncToClient() {
        needsSync = true;
    }

}
