package de.rolandsw.schedulemc.delivery.network;

import de.rolandsw.schedulemc.delivery.DeliveryCatalog;
import de.rolandsw.schedulemc.delivery.DeliveryManager;
import de.rolandsw.schedulemc.delivery.PlayerShopManager;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.level.ProducerLevel;
import de.rolandsw.schedulemc.npc.data.MerchantCategory;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Client -> Server. Alles wird auf dem Server geprueft. */
public class DeliveryRequestPacket {

    private final String action;
    private final CompoundTag data;

    public DeliveryRequestPacket(String action, CompoundTag data) {
        this.action = action;
        this.data = data;
    }

    public static void encode(DeliveryRequestPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.action, 32);
        buf.writeNbt(msg.data);
    }

    public static DeliveryRequestPacket decode(FriendlyByteBuf buf) {
        String action = buf.readUtf(32);
        CompoundTag data = buf.readNbt();
        return new DeliveryRequestPacket(action, data == null ? new CompoundTag() : data);
    }

    public static void handle(DeliveryRequestPacket msg, Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, player -> {
            switch (msg.action) {
                case "orderData" -> sendOrderData(player);
                case "order" -> {
                    Map<String, Integer> packages = new LinkedHashMap<>();
                    CompoundTag items = msg.data.getCompound("Items");
                    items.getAllKeys().stream().limit(DeliveryManager.MAX_STACKS)
                            .forEach(key -> packages.put(key, items.getInt(key)));
                    Component error = DeliveryManager.order(player, msg.data.getString("Plot"), packages);
                    if (error != null) player.sendSystemMessage(error);
                    sendOrderData(player);
                }
                case "shop" -> PlayerShopManager.action(player, msg.data);
                case "hireData" -> {
                    if (hrManager(player, msg.data.getInt("Npc")) != null) sendHireData(player, msg.data.getInt("Npc"));
                }
                case "hire" -> {
                    if (hrManager(player, msg.data.getInt("Npc")) == null) return;
                    Component error = PlayerShopManager.hire(player, msg.data.getString("Plot"),
                            msg.data.getString("Name"));
                    if (error != null) player.sendSystemMessage(error);
                    sendHireData(player, msg.data.getInt("Npc"));
                }
                default -> {
                }
            }
        });
    }

    /** Der Arbeitsvermittler, wenn der Spieler bei ihm steht und er gerade arbeitet. */
    private static CustomNPCEntity hrManager(ServerPlayer player, int entityId) {
        if (player.level().getEntity(entityId) instanceof CustomNPCEntity npc && player.distanceToSqr(npc) <= 64
                && npc.getNpcType() == NPCType.MERCHANT
                && npc.getMerchantCategory() == MerchantCategory.STAFF_MANAGEMENT && npc.isOnWorkPlot()) {
            return npc;
        }
        return null;
    }

    private static void sendOrderData(ServerPlayer player) {
        CompoundTag data = new CompoundTag();
        data.putDouble("Balance", EconomyManager.getBalance(player.getUUID()));
        data.putDouble("Vat", DeliveryCatalog.vatRate());
        data.putInt("Fee", DeliveryManager.DELIVERY_FEE);

        ListTag catalog = new ListTag();
        int level = ProducerLevel.getInstance().getPlayerLevel(player.getUUID());
        for (DeliveryCatalog.Offer offer : DeliveryCatalog.all()) {
            if (offer.requiredLevel() > level) continue;
            CompoundTag tag = new CompoundTag();
            tag.putString("Item", offer.id());
            tag.putInt("Count", offer.count());
            tag.putInt("Price", offer.price());
            catalog.add(tag);
        }
        data.put("Catalog", catalog);

        ListTag plots = new ListTag();
        for (PlotRegion plot : PlotManager.getPlots()) {
            if (!DeliveryManager.isOwner(plot, player.getUUID())) continue;
            CompoundTag tag = new CompoundTag();
            tag.putString("Id", plot.getPlotId());
            tag.putString("Name", plotName(plot));
            tag.putBoolean("Warehouse", DeliveryManager.isWarehousePlot(player.serverLevel(), plot));
            tag.putInt("Spots", plot.getDeliverySpots().size());
            plots.add(tag);
        }
        data.put("Plots", plots);

        ListTag orders = new ListTag();
        for (DeliveryManager.Order order : DeliveryManager.ordersOf(player.getUUID())) {
            CompoundTag tag = new CompoundTag();
            PlotRegion plot = PlotManager.getPlot(order.plotId);
            tag.putString("Plot", plot == null ? order.plotId : plotName(plot));
            tag.putInt("Count", order.count());
            tag.putInt("Cost", order.cost);
            tag.putBoolean("Arrived", order.barrel != null);
            orders.add(tag);
        }
        data.put("Orders", orders);
        DeliveryNetworkHandler.sendData(player, "order", data);
    }

    private static void sendHireData(ServerPlayer player, int npcId) {
        CompoundTag data = new CompoundTag();
        data.putInt("Npc", npcId);
        data.putInt("Fee", PlayerShopManager.HIRE_FEE);
        data.putInt("Wage", PlayerShopManager.DAILY_WAGE);
        ListTag plots = new ListTag();
        List<PlotRegion> shops = PlayerShopManager.shopsOf(player.serverLevel(), player.getUUID());
        for (PlotRegion plot : shops) {
            CompoundTag tag = new CompoundTag();
            tag.putString("Id", plot.getPlotId());
            tag.putString("Name", plotName(plot));
            plots.add(tag);
        }
        data.put("Plots", plots);
        DeliveryNetworkHandler.sendData(player, "hire", data);
    }

    private static String plotName(PlotRegion plot) {
        String name = plot.getPlotName();
        return name == null || name.isEmpty() ? plot.getPlotId() : name;
    }
}
