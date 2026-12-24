package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.screen.phone.ActionScreen;
import de.rolandsw.schedulemc.delivery.client.DeliveryClient;
import de.rolandsw.schedulemc.delivery.network.DeliveryNetworkHandler;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.LinkedHashMap;
import java.util.Map;

/** Bestell-App: Waren an ein eigenes Grundstueck liefern lassen. */
@OnlyIn(Dist.CLIENT)
public class OrderAppScreen extends ActionScreen {

    private CompoundTag data;
    /** Item-ID -> Anzahl Pakete. */
    private final Map<String, Integer> cart = new LinkedHashMap<>();
    private int plotIndex;
    private int sinceRefresh;

    public OrderAppScreen(Screen parent) {
        super(Component.translatable("gui.app.order.title"), parent);
    }

    @Override
    protected void init() {
        super.init();
        DeliveryNetworkHandler.sendRequest("orderData", new CompoundTag());
    }

    @Override
    public void tick() {
        // Der Lieferstatus aendert sich, waehrend das Fenster offen ist
        if (++sinceRefresh >= 100) {
            sinceRefresh = 0;
            DeliveryNetworkHandler.sendRequest("orderData", new CompoundTag());
        }
    }

    public void update(CompoundTag update) {
        data = update;
    }

    private int total() {
        if (data == null || cart.isEmpty()) return 0;
        double net = data.getInt("Fee");
        ListTag catalog = data.getList("Catalog", 10);
        for (int i = 0; i < catalog.size(); i++) {
            CompoundTag offer = catalog.getCompound(i);
            net += (double) offer.getInt("Price") * cart.getOrDefault(offer.getString("Item"), 0);
        }
        return (int) Math.ceil(net * (1 + data.getDouble("Vat")) - 1e-9);
    }

    private void placeOrder() {
        ListTag plots = data.getList("Plots", 10);
        if (plots.isEmpty() || cart.isEmpty()) return;
        CompoundTag request = new CompoundTag();
        request.putString("Plot", plots.getCompound(plotIndex % plots.size()).getString("Id"));
        CompoundTag items = new CompoundTag();
        cart.forEach(items::putInt);
        request.put("Items", items);
        DeliveryNetworkHandler.sendRequest("order", request);
        cart.clear();
    }

    @Override
    protected int renderContent(GuiGraphics g, int y, int mouseX, int mouseY) {
        int start = y;
        if (data == null) return note(g, y, Tx.c("Loading..."));
        ListTag plots = data.getList("Plots", 10);
        if (plots.isEmpty()) return note(g, y, Tx.c("You need your own plot to get deliveries."));

        int x = leftPos + 8;
        // Lieferadresse
        CompoundTag plot = plots.getCompound(plotIndex % plots.size());
        y = section(g, y, Tx.s("Deliver to"));
        chip(g, x, y, WIDTH - 16, plot.getString("Name") + (plots.size() > 1 ? "  >" : ""), false, mouseX, mouseY,
                () -> plotIndex = (plotIndex + 1) % plots.size());
        y += 17;
        if (plot.getBoolean("Warehouse") && plot.getInt("Spots") == 0) {
            for (var line : font.split(Tx.c("This warehouse plot needs a delivery parking spot first."), WIDTH - 20)) {
                g.drawString(font, line, x, y, UiTheme.RED, false);
                y += 10;
            }
        }

        // Warenkorb und Bestellknopf
        int total = total();
        text(g, Tx.s("Total incl. delivery and VAT: %s", de.rolandsw.schedulemc.util.MoneyText.of(total, 0)), x, y + 3, 140, UiTheme.TEXT);
        chip(g, leftPos + WIDTH - 78, y, 70, Tx.s("Order"), true, mouseX, mouseY,
                cart.isEmpty() ? null : this::placeOrder);
        y += 18;

        // Offene Lieferungen
        ListTag orders = data.getList("Orders", 10);
        if (!orders.isEmpty()) {
            y = section(g, y, Tx.s("Your deliveries"));
            for (int i = 0; i < orders.size(); i++) {
                CompoundTag order = orders.getCompound(i);
                String status = order.getBoolean("Arrived") ? Tx.s("arrived") : Tx.s("on the way");
                text(g, Tx.s("%s: %s items, %s - %s", order.getString("Plot"), order.getInt("Count"),
                        de.rolandsw.schedulemc.util.MoneyText.of(order.getInt("Cost"), 0), status), x, y, WIDTH - 16,
                        order.getBoolean("Arrived") ? UiTheme.GREEN : UiTheme.MUTED);
                y += 11;
            }
        }

        // Sortiment
        y = section(g, y + 4, Tx.s("Assortment"));
        ListTag catalog = data.getList("Catalog", 10);
        for (int i = 0; i < catalog.size(); i++) {
            CompoundTag offer = catalog.getCompound(i);
            String id = offer.getString("Item");
            if (y > contentTop() - 30 && y < contentBottom()) {
                ItemStack stack = DeliveryClient.stack(id);
                g.fill(leftPos + 4, y, leftPos + WIDTH - 4, y + 22, UiTheme.SURFACE);
                icon(g, stack, x, y + 3);
                int amount = cart.getOrDefault(id, 0);
                text(g, stack.getHoverName().getString(), x + 20, y + 3, 120, UiTheme.TEXT);
                text(g, Tx.s("%s pcs: %s", offer.getInt("Count"), de.rolandsw.schedulemc.util.MoneyText.of(offer.getInt("Price"), 0)), x + 20, y + 13, 120,
                        UiTheme.MUTED);
                chip(g, leftPos + WIDTH - 68, y + 4, 16, "-", false, mouseX, mouseY, amount == 0 ? null : () -> {
                    if (amount <= 1) cart.remove(id);
                    else cart.put(id, amount - 1);
                });
                String count = String.valueOf(amount);
                g.drawString(font, count, leftPos + WIDTH - 37 - font.width(count) / 2, y + 7,
                        amount > 0 ? UiTheme.GREEN : UiTheme.MUTED, false);
                chip(g, leftPos + WIDTH - 24, y + 4, 16, "+", false, mouseX, mouseY,
                        () -> cart.merge(id, 1, (a, b) -> Math.min(64, a + b)));
            }
            y += 24;
        }
        return y - start;
    }
}
