package de.rolandsw.schedulemc.npc.network;

import de.rolandsw.schedulemc.economy.BlockShopCatalog;
import de.rolandsw.schedulemc.util.PacketHandler;
import de.rolandsw.schedulemc.vehicle.fuel.FuelBillManager;
import de.rolandsw.schedulemc.vehicle.fuel.FuelStationRegistry;
import de.rolandsw.schedulemc.npc.data.MerchantCategory;
import de.rolandsw.schedulemc.npc.data.ShopEntry;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.core.EmotionState;
import de.rolandsw.schedulemc.npc.menu.MerchantShopMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Packet zum Öffnen des Verkäufer-Shops
 */
public class OpenMerchantShopPacket {
    private final int merchantEntityId;

    public OpenMerchantShopPacket(int merchantEntityId) {
        this.merchantEntityId = merchantEntityId;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(merchantEntityId);
    }

    public static OpenMerchantShopPacket decode(FriendlyByteBuf buf) {
        return new OpenMerchantShopPacket(buf.readInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, player -> {
            if (player.level().getEntity(merchantEntityId) instanceof CustomNPCEntity npc) {
                openShop(player, npc);
            }
        });
    }

    /** Opens the shop of a merchant or towing service, also used by the "I want to buy" dialogue option. */
    public static void openShop(net.minecraft.server.level.ServerPlayer player, CustomNPCEntity npc) {
            de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.TALK_TO_NPC);
            {
                // Null-Safety: Prüfe ob NPC-Daten vorhanden sind
                if (npc.getNpcData() == null) {
                    player.sendSystemMessage(Component.translatable("message.npc.data_unavailable")
                        .withStyle(ChatFormatting.RED));
                    return;
                }

                // Prüfe ob es ein Verkäufer oder Abschlepper ist
                if (npc.getNpcType() == NPCType.MERCHANT || npc.getNpcType() == NPCType.TOW_TRUCK_DRIVER) {
                    // Prüfe ob NPC innerhalb der Arbeitszeiten ist
                    if (!npc.getNpcData().getScheduleData().isWithinWorkingHours(player.level())) {
                        player.sendSystemMessage(Component.translatable("message.npc.outside_working_hours")
                            .withStyle(ChatFormatting.RED));
                        return;
                    }
                    if (!npc.isOnWorkPlot()) {
                        player.sendSystemMessage(Component.translatable("message.npc.not_at_workplace")
                            .withStyle(ChatFormatting.RED));
                        return;
                    }

                    // ═══════════════════════════════════════════════════════════
                    // NPC LIFE SYSTEM INTEGRATION: Willingness Check
                    // ═══════════════════════════════════════════════════════════
                    if (!npc.isWillingToTrade()) {
                        if (npc.getLifeData() != null && npc.getLifeData().getEmotions() != null) {
                            EmotionState emotion = npc.getLifeData().getEmotions().getCurrentEmotion();
                            if (emotion == EmotionState.FEARFUL) {
                                player.sendSystemMessage(Component.translatable("message.npc.too_scared_to_trade")
                                    .withStyle(ChatFormatting.RED));
                            } else if (emotion == EmotionState.ANGRY) {
                                player.sendSystemMessage(Component.translatable("message.npc.too_angry_to_trade")
                                    .withStyle(ChatFormatting.RED));
                            } else {
                                player.sendSystemMessage(Component.translatable("message.npc.not_willing_to_trade")
                                    .withStyle(ChatFormatting.RED));
                            }
                        } else {
                            player.sendSystemMessage(Component.translatable("message.npc.not_willing_to_trade")
                                .withStyle(ChatFormatting.RED));
                        }
                        return;
                    }

                    // Prices shown = prices charged (shared ShopPricing)
                    float combinedPriceModifier = de.rolandsw.schedulemc.npc.shop.ShopPricing.priceModifier(npc, player);

                    // Öffne Shop-GUI und sende Shop-Items zum Client
                    // Null-Safety: Prüfe ob BuyShop vorhanden ist
                    if (npc.getNpcData().getShopData().getBuyShop() == null) {
                        player.sendSystemMessage(Component.translatable("message.npc.shop_unavailable")
                            .withStyle(ChatFormatting.RED));
                        return;
                    }
                    List<ShopEntry> shopItems = shopEntries(npc, player);

                    // Determine display name based on NPC type
                    Component displayName = npc.getNpcType() == NPCType.MERCHANT
                        ? npc.getMerchantCategory().displayName()
                        : npc.getServiceCategory().displayName();

                    npc.holdFor(player, de.rolandsw.schedulemc.npc.life.behavior.BehaviorState.TRADING);
                    NetworkHooks.openScreen(player, new SimpleMenuProvider(
                        (id, playerInventory, p) -> new MerchantShopMenu(id, playerInventory, npc),
                        displayName
                    ), buf -> {
                        buf.writeInt(npc.getId());
                        // Sende Shop-Items mit angepassten Preisen (NPC + WorldEvent Modifikatoren)
                        buf.writeInt(shopItems.size());
                        for (var entry : shopItems) {
                            buf.writeItem(entry.getItem());
                            // Wende kombinierte Preismodifikatoren an
                            int adjustedPrice = de.rolandsw.schedulemc.npc.shop.ShopPricing.unitPrice(npc, entry, combinedPriceModifier);
                            buf.writeInt(adjustedPrice);
                            buf.writeBoolean(entry.isUnlimited());

                            // Stock aus Warehouse oder lokalem Entry
                            int actualStock;
                            if (entry.isUnlimited()) {
                                actualStock = Integer.MAX_VALUE;
                            } else if (npc.getNpcData().hasWarehouse()) {
                                // Hole Stock aus Warehouse
                                var warehouse = npc.getNpcData().getWarehouseEntity(player.level());
                                if (warehouse != null) {
                                    actualStock = warehouse.getStock(entry.getItem().getItem());
                                } else {
                                    actualStock = entry.getStock(); // Fallback
                                }
                            } else {
                                actualStock = entry.getStock();
                            }
                            // Fahrzeuge: nur so viele, wie heute und diese Woche noch verkauft werden
                            if (entry.getItem().getItem() instanceof de.rolandsw.schedulemc.vehicle.items.VehicleItem vehicle
                                    && npc.getNpcData() != null) {
                                actualStock = Math.min(actualStock, de.rolandsw.schedulemc.vehicle.vehicle.VehicleSalesLimits
                                        .get(player.serverLevel()).remaining(player.serverLevel(), npc.getNpcData().getNpcUUID(), vehicle.type));
                            }
                            buf.writeInt(actualStock);

                            // Level-Voraussetzung: aus ShopEntry oder Katalog-Fallback
                            int reqLevel = entry.getRequiredLevel();
                            if (reqLevel == 0) {
                                BlockShopCatalog.BlockCatalogEntry catEntry =
                                    BlockShopCatalog.getInstance().getEntry(entry.getItem());
                                if (catEntry != null) reqLevel = catEntry.requiredLevel();
                            }
                            buf.writeInt(reqLevel);
                        }
                    });
                }
            }
    }

    /**
     * The rows of a merchant's shop. Opening and buying both use this list, so the row index
     * sent by the client points at the same entry on the server.
     */
    static List<ShopEntry> shopEntries(CustomNPCEntity npc, ServerPlayer player) {
        // Angestellte eines Spielerladens: Sortiment frisch aus dem Lager
        de.rolandsw.schedulemc.delivery.PlayerShopManager.refresh(npc);
        List<ShopEntry> shopItems = new ArrayList<>(npc.getNpcData().getShopData().getBuyShop().getEntries());

        // Gas station: unpaid fuel bills come first
        if (npc.getMerchantCategory() == MerchantCategory.GAS_STATION) {
            shopItems.addAll(0, createFuelBillEntries(player));
        }

        // Towing: slot 0 is always the oldest unpaid invoice (or the "no invoices" note)
        if (npc.getNpcType() == NPCType.TOW_TRUCK_DRIVER) {
            List<ShopEntry> towingBillEntries = createTowingBillEntries(player);
            if (!towingBillEntries.isEmpty()) {
                shopItems.add(0, towingBillEntries.get(0));
            }
        }
        return shopItems;
    }

    /**
     * Erstellt Shop-Einträge für unbezahlte Tankrechnungen
     */
    private static List<ShopEntry> createFuelBillEntries(ServerPlayer player) {
        List<ShopEntry> billEntries = new ArrayList<>();

        // Alle Tankstellen durchgehen
        for (UUID fuelStationId : FuelStationRegistry.getAllFuelStationIds()) {
            List<FuelBillManager.UnpaidBill> unpaidBills = FuelBillManager.getUnpaidBills(player.getUUID(), fuelStationId);

            if (!unpaidBills.isEmpty()) {
                // Summiere alle unbezahlten Rechnungen für diese Tankstelle
                int totalFueled = 0;
                double totalCost = 0.0;

                for (FuelBillManager.UnpaidBill bill : unpaidBills) {
                    totalFueled += bill.amountFueled;
                    totalCost += bill.totalCost;
                }

                // Erstelle Bill-Item
                String stationName = FuelStationRegistry.getDisplayName(fuelStationId);
                ItemStack billItem = new ItemStack(Items.PAPER);
                CompoundTag tag = billItem.getOrCreateTag();
                tag.putString("BillType", "FuelBill");
                tag.putUUID("FuelStationId", fuelStationId);
                tag.putInt("TotalFueled", totalFueled);
                tag.putDouble("TotalCost", totalCost);

                // Setze Namen mit Formatierung
                billItem.setHoverName(de.rolandsw.schedulemc.util.Tx.c("⛽ Fuel invoice - %s", stationName)
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

                // Erstelle Shop-Entry (Preis ist die Rechnungssumme)
                ShopEntry billEntry = new ShopEntry(
                    billItem,
                    (int) Math.ceil(totalCost), // Preis aufgerundet
                    true, // Unbegrenzt verfügbar (ist ja eine Rechnung)
                    1     // Stock: 1
                );

                billEntries.add(billEntry);
            }
        }

        // WICHTIG: Wenn keine Rechnungen vorhanden, zeige trotzdem ein Papier-Item
        if (billEntries.isEmpty()) {
            ItemStack noBillItem = new ItemStack(Items.PAPER);
            CompoundTag tag = noBillItem.getOrCreateTag();
            tag.putString("BillType", "NoBill");
            tag.putDouble("TotalCost", 0.0);

            // Setze Namen: Keine offenen Rechnungen
            noBillItem.setHoverName(Component.translatable("message.bank.no_open_bills")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));

            // Erstelle Shop-Entry mit Preis 0
            ShopEntry noBillEntry = new ShopEntry(
                noBillItem,
                0, // Preis: 0€
                true,
                1
            );

            billEntries.add(noBillEntry);
        }

        return billEntries;
    }

    /**
     * Erstellt Shop-Einträge für unbezahlte Abschlepprechnungen
     */
    private static List<ShopEntry> createTowingBillEntries(ServerPlayer player) {
        List<ShopEntry> billEntries = new ArrayList<>();

        // Hole unbezahlte Abschlepprechnungen
        java.util.List<de.rolandsw.schedulemc.towing.TowingInvoiceData> unpaidInvoices =
            de.rolandsw.schedulemc.towing.TowingYardManager.getUnpaidInvoices(player.getUUID());

        if (!unpaidInvoices.isEmpty()) {
            for (de.rolandsw.schedulemc.towing.TowingInvoiceData invoice : unpaidInvoices) {
                // Erstelle Bill-Item
                ItemStack billItem = new ItemStack(Items.PAPER);
                CompoundTag tag = billItem.getOrCreateTag();
                tag.putString("BillType", "TowingBill");
                tag.putUUID("InvoiceId", invoice.getInvoiceId());
                tag.putDouble("TotalCost", invoice.getAmount());

                // Hole den Yard-Namen vom PlotManager
                String yardName = invoice.getTowingYardPlotId();
                de.rolandsw.schedulemc.region.PlotRegion plot =
                    de.rolandsw.schedulemc.region.PlotManager.getPlot(yardName);
                if (plot != null && plot.getPlotName() != null && !plot.getPlotName().isEmpty()) {
                    yardName = plot.getPlotName();
                }

                // Setze Namen mit Formatierung
                billItem.setHoverName(de.rolandsw.schedulemc.util.Tx.c("Towing invoice - %s", yardName)
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

                // Erstelle Shop-Entry
                ShopEntry billEntry = new ShopEntry(
                    billItem,
                    (int) Math.ceil(invoice.getAmount()), // Preis aufgerundet
                    true, // Unbegrenzt verfügbar
                    1     // Stock: 1
                );

                billEntries.add(billEntry);
            }
        } else {
            // Keine offenen Rechnungen
            ItemStack noBillItem = new ItemStack(Items.PAPER);
            CompoundTag tag = noBillItem.getOrCreateTag();
            tag.putString("BillType", "NoBill");
            tag.putDouble("TotalCost", 0.0);

            noBillItem.setHoverName(Component.translatable("towing.no_invoices")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));

            ShopEntry noBillEntry = new ShopEntry(
                noBillItem,
                0,
                true,
                1
            );

            billEntries.add(noBillEntry);
        }

        return billEntries;
    }
}
