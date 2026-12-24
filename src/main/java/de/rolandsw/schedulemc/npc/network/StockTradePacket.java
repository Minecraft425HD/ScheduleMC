package de.rolandsw.schedulemc.npc.network;

import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.StateAccount;
import de.rolandsw.schedulemc.economy.TransactionType;
import de.rolandsw.schedulemc.npc.bank.StockMarketData;
import de.rolandsw.schedulemc.npc.bank.StockTradingTracker;
import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Packet für Börsenhandel (Kauf/Verkauf von Gold/Diamant/Smaragd)
 */
public class StockTradePacket {
    private final TradeType tradeType;  // BUY oder SELL
    private final StockType stockType;  // GOLD, DIAMOND, EMERALD
    private final int quantity;

    public enum TradeType {
        BUY, SELL
    }

    public enum StockType {
        GOLD(Items.GOLD_INGOT),
        DIAMOND(Items.DIAMOND),
        EMERALD(Items.EMERALD);

        private final Item item;
        StockType(Item item) {
            this.item = item;
        }

        public Item getItem() {
            return item;
        }

        public String getDisplayName() {
            return item.getDescription().getString();
        }
    }

    public StockTradePacket(TradeType tradeType, StockType stockType, int quantity) {
        this.tradeType = tradeType;
        this.stockType = stockType;
        this.quantity = quantity;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(tradeType);
        buf.writeEnum(stockType);
        buf.writeInt(quantity);
    }

    public static StockTradePacket decode(FriendlyByteBuf buf) {
        return new StockTradePacket(
            buf.readEnum(TradeType.class),
            buf.readEnum(StockType.class),
            buf.readInt()
        );
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, player -> {
            // nur beim Boersenmakler
            if (!(player.containerMenu instanceof de.rolandsw.schedulemc.npc.menu.StockMarketMenu menu) || !menu.stillValid(player)) return;
            if (quantity <= 0 || quantity > 9999) {
                player.sendSystemMessage(Component.translatable("message.common.quantity_positive")
                    .withStyle(ChatFormatting.RED));
                return;
            }

            StockMarketData stockMarket = StockMarketData.getInstance(player.server);
            Item tradedItem = stockType.getItem();
            double currentPrice = stockMarket.getCurrentPrice(tradedItem);
            double totalCost = currentPrice * quantity;

            if (tradeType == TradeType.BUY) {
                handleBuy(player, tradedItem, stockType.getDisplayName(), quantity, currentPrice, totalCost);
            } else {
                handleSell(player, tradedItem, stockType.getDisplayName(), quantity, currentPrice, totalCost);
            }

            // Solange ein Menü ohne Inventarslots offen ist, erfährt der Client sonst nichts von der Änderung
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                player.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(
                    net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0, i,
                    player.getInventory().getItem(i)));
            }
        });
    }

    /**
     * Verarbeitet Kauf
     */
    private void handleBuy(net.minecraft.server.level.ServerPlayer player, Item item, String itemName,
                          int quantity, double pricePerUnit, double totalCost) {
        // Prüfe ob Spieler genug Geld hat
        double balance = EconomyManager.getBalance(player.getUUID());
        if (balance < totalCost) {
            player.sendSystemMessage(Component.translatable("message.bank.insufficient_balance")
                .withStyle(ChatFormatting.RED));
            player.sendSystemMessage(Component.translatable("message.bank.required")
                .withStyle(ChatFormatting.GRAY)
                .append(de.rolandsw.schedulemc.util.MoneyText.of(totalCost, 2)
                    .withStyle(ChatFormatting.YELLOW)));
            player.sendSystemMessage(Component.translatable("message.bank.available")
                .withStyle(ChatFormatting.GRAY)
                .append(de.rolandsw.schedulemc.util.MoneyText.of(balance, 2)
                    .withStyle(ChatFormatting.YELLOW)));
            return;
        }

        // Prüfe ob genug Platz im Inventar
        int slotsNeeded = (quantity + 63) / 64;  // Items stacken bis 64
        int emptySlots = 0;
        for (int i = 0; i < 36; i++) {  // Nur Hauptinventar
            if (player.getInventory().getItem(i).isEmpty()) {
                emptySlots++;
            }
        }

        if (emptySlots < slotsNeeded) {
            player.sendSystemMessage(Component.translatable("message.common.no_inventory_space")
                .withStyle(ChatFormatting.RED));
            player.sendSystemMessage(Component.translatable("message.bank.required")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal(String.valueOf(slotsNeeded))
                    .withStyle(ChatFormatting.YELLOW))
                .append(Component.translatable("network.stock.free_slots_suffix")
                    .withStyle(ChatFormatting.YELLOW)));
            return;
        }

        // Ziehe Geld ab
        if (!EconomyManager.withdraw(player.getUUID(), totalCost, TransactionType.NPC_PURCHASE,
                de.rolandsw.schedulemc.util.StoredText.of("transaction.stock_purchase", quantity, itemName))) {
            player.sendSystemMessage(Component.translatable("message.bank.debit_error")
                .withStyle(ChatFormatting.RED));
            return;
        }

        // Gebe Items
        int remaining = quantity;
        while (remaining > 0) {
            int stackSize = Math.min(remaining, 64);
            ItemStack stack = new ItemStack(item, stackSize);
            player.getInventory().add(stack);
            remaining -= stackSize;
        }

        // Tracke Kauf für Trading Achievements
        StockTradingTracker tracker = StockTradingTracker.initialize(player.server);
        tracker.recordPurchase(player.getUUID(), item, quantity, pricePerUnit);
        de.rolandsw.schedulemc.gang.mission.GangMissionHooks.traded(player.getUUID(), (int) totalCost);

        // Erfolgs-Nachricht
        player.sendSystemMessage(Component.literal("═══════════════════════════════")
            .withStyle(ChatFormatting.GREEN));
        player.sendSystemMessage(Component.literal("📈 ")
            .withStyle(ChatFormatting.YELLOW)
            .append(Component.translatable("message.stock.purchase_successful")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)));
        player.sendSystemMessage(Component.translatable("message.stock.bought_label")
            .withStyle(ChatFormatting.GRAY)
            .append(Component.literal(quantity + "x " + itemName)
                .withStyle(ChatFormatting.YELLOW)));
        player.sendSystemMessage(Component.translatable("message.stock.price_per_unit")
            .withStyle(ChatFormatting.GRAY)
            .append(de.rolandsw.schedulemc.util.MoneyText.of(pricePerUnit, 2)
                .withStyle(ChatFormatting.GOLD)));
        player.sendSystemMessage(Component.translatable("network.stock.total_cost")
            .withStyle(ChatFormatting.GRAY)
            .append(Component.literal("-").append(de.rolandsw.schedulemc.util.MoneyText.of(totalCost, 2))
                .withStyle(ChatFormatting.RED)));
        player.sendSystemMessage(Component.translatable("message.bank.new_balance_label")
            .withStyle(ChatFormatting.GRAY)
            .append(de.rolandsw.schedulemc.util.MoneyText.of(EconomyManager.getBalance(player.getUUID()), 2)
                .withStyle(ChatFormatting.AQUA)));
        player.sendSystemMessage(Component.literal("═══════════════════════════════")
            .withStyle(ChatFormatting.GREEN));
    }

    /**
     * Verarbeitet Verkauf
     */
    private void handleSell(net.minecraft.server.level.ServerPlayer player, Item item, String itemName,
                           int quantity, double pricePerUnit, double totalRevenue) {
        // Prüfe ob Spieler genug Items hat
        int itemCount = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() == item) {
                itemCount += stack.getCount();
            }
        }

        if (itemCount < quantity) {
            player.sendSystemMessage(Component.translatable("message.common.not_enough_items")
                .withStyle(ChatFormatting.RED));
            player.sendSystemMessage(Component.translatable("message.bank.required")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal(quantity + "x " + itemName)
                    .withStyle(ChatFormatting.YELLOW)));
            player.sendSystemMessage(Component.translatable("message.bank.available")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal(itemCount + "x")
                    .withStyle(ChatFormatting.YELLOW)));
            return;
        }

        // Entferne Items aus Inventar
        int remaining = quantity;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() == item) {
                int toRemove = Math.min(stack.getCount(), remaining);
                stack.shrink(toRemove);
                remaining -= toRemove;
            }
        }

        // Tracke Verkauf und berechne Gewinn/Verlust + Spekulationssteuer
        StockTradingTracker tracker = StockTradingTracker.initialize(player.server);
        double[] saleResult = tracker.recordSaleWithTax(player.getUUID(), item, quantity, pricePerUnit);
        double profitLoss = saleResult[0];
        double tax = saleResult[1];
        double avgAgeDays = saleResult[2];

        // Berechne Netto-Erlös (nach Steuer)
        double netRevenue = totalRevenue - tax;

        // Zahle Spekulationssteuer an den Staat
        if (tax > 0) {
            StateAccount.deposit((int) Math.round(tax), "Spekulationssteuer: " + quantity + "x " + itemName);
        }

        // Zahle Netto-Betrag an Spieler aus
        EconomyManager.deposit(player.getUUID(), netRevenue, TransactionType.OTHER,
            de.rolandsw.schedulemc.util.StoredText.of("transaction.stock_sale", quantity, itemName));
        de.rolandsw.schedulemc.gang.mission.GangMissionHooks.traded(player.getUUID(), (int) totalRevenue);

        // Erfolgs-Nachricht
        player.sendSystemMessage(Component.literal("═══════════════════════════════")
            .withStyle(ChatFormatting.GREEN));
        player.sendSystemMessage(Component.literal("📉 ")
            .withStyle(ChatFormatting.YELLOW)
            .append(Component.translatable("message.stock.sale_successful")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)));
        player.sendSystemMessage(Component.translatable("message.stock.sold_label")
            .withStyle(ChatFormatting.GRAY)
            .append(Component.literal(quantity + "x " + itemName)
                .withStyle(ChatFormatting.YELLOW)));
        player.sendSystemMessage(Component.translatable("message.stock.price_per_unit")
            .withStyle(ChatFormatting.GRAY)
            .append(de.rolandsw.schedulemc.util.MoneyText.of(pricePerUnit, 2)
                .withStyle(ChatFormatting.GOLD)));

        // Zeige Haltezeit
        player.sendSystemMessage(Component.translatable("message.stock.holding_time")
            .withStyle(ChatFormatting.GRAY)
            .append(de.rolandsw.schedulemc.util.Tx.c("%s days", de.rolandsw.schedulemc.util.MoneyText.number(avgAgeDays, 1))
                .withStyle(avgAgeDays >= 7.0 ? ChatFormatting.GREEN : ChatFormatting.YELLOW)));

        // Bruttoerlös
        player.sendSystemMessage(Component.translatable("message.stock.gross_proceeds")
            .withStyle(ChatFormatting.GRAY)
            .append(de.rolandsw.schedulemc.util.MoneyText.of(totalRevenue, 2)
                .withStyle(ChatFormatting.YELLOW)));

        // Spekulationssteuer (falls vorhanden)
        if (tax > 0) {
            player.sendSystemMessage(Component.translatable("message.stock.speculation_tax")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal("-").append(de.rolandsw.schedulemc.util.MoneyText.of(tax, 2)).append(" (25%)")
                    .withStyle(ChatFormatting.RED)));
        }

        // Nettoerlös
        player.sendSystemMessage(Component.translatable("message.stock.net_proceeds")
            .withStyle(ChatFormatting.GRAY)
            .append(Component.literal("+").append(de.rolandsw.schedulemc.util.MoneyText.of(netRevenue, 2))
                .withStyle(ChatFormatting.GREEN)));

        player.sendSystemMessage(Component.translatable("message.bank.new_balance_label")
            .withStyle(ChatFormatting.GRAY)
            .append(de.rolandsw.schedulemc.util.MoneyText.of(EconomyManager.getBalance(player.getUUID()), 2)
                .withStyle(ChatFormatting.AQUA)));

        // Zeige Gewinn/Verlust
        if (profitLoss > 0) {
            player.sendSystemMessage(Component.translatable("message.stock.profit")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal("+").append(de.rolandsw.schedulemc.util.MoneyText.of(profitLoss, 2))
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)));
        } else if (profitLoss < 0) {
            player.sendSystemMessage(Component.translatable("message.stock.loss")
                .withStyle(ChatFormatting.GRAY)
                .append(de.rolandsw.schedulemc.util.MoneyText.of(profitLoss, 2)
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)));
        } else {
            player.sendSystemMessage(Component.translatable("message.stock.breakeven")
                .withStyle(ChatFormatting.GRAY));
        }

        player.sendSystemMessage(Component.literal("═══════════════════════════════")
            .withStyle(ChatFormatting.GREEN));
    }
}
