package de.rolandsw.schedulemc.delivery.client;

import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.screen.phone.ActionScreen;
import de.rolandsw.schedulemc.delivery.network.DeliveryNetworkHandler;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;


/** Laden-Verwaltung: Kasse, Nachschub, Sortiment, Preise und Personal. */
@OnlyIn(Dist.CLIENT)
public class ShopOwnerScreen extends ActionScreen {

    private CompoundTag data;

    public ShopOwnerScreen(CompoundTag data) {
        super(Tx.c("Shop: %s", data.getString("Name")), null);
        this.data = data;
    }

    public void update(CompoundTag update) {
        data = update;
    }

    private void send(String action, String item, int value) {
        CompoundTag request = new CompoundTag();
        request.putLong("Pos", data.getLong("Pos"));
        request.putString("Do", action);
        request.putString("Item", item);
        request.putInt("Value", value);
        DeliveryNetworkHandler.sendRequest("shop", request);
    }

    private void dismiss(CompoundTag seller) {
        CompoundTag request = new CompoundTag();
        request.putLong("Pos", data.getLong("Pos"));
        request.putString("Do", "dismiss");
        request.putUUID("Seller", seller.getUUID("Id"));
        DeliveryNetworkHandler.sendRequest("shop", request);
    }

    /** Umschalt-Klick aendert in groesseren Schritten. */
    private static int step() {
        return net.minecraft.client.gui.screens.Screen.hasShiftDown() ? 10 : 1;
    }

    @Override
    protected int renderContent(GuiGraphics g, int y, int mouseX, int mouseY) {
        int start = y;
        int x = leftPos + 8;
        int right = leftPos + WIDTH - 8;

        y = section(g, y, Tx.s("Till: %s", de.rolandsw.schedulemc.util.MoneyText.of(data.getInt("Balance"), 0)));
        chip(g, x, y, 100, Tx.s("Withdraw all"), true, mouseX, mouseY,
                data.getInt("Balance") > 0 ? () -> send("withdraw", "", 0) : null);
        chip(g, x + 104, y, 100, Tx.s("Deposit %s", de.rolandsw.schedulemc.util.MoneyText.of(500, 0)), false, mouseX, mouseY, () -> send("deposit", "", 500));
        y += 18;
        chip(g, x, y, 100, Tx.s("Restock now"), true, mouseX, mouseY, () -> send("restock", "", 0));
        chip(g, x + 104, y, 120, data.getBoolean("Auto") ? Tx.s("Auto restock: on") : Tx.s("Auto restock: off"),
                false, mouseX, mouseY, () -> send("auto", "", 0));
        y += 18;
        if (data.getInt("Spots") == 0) {
            for (var line : font.split(Tx.c("Restocking needs a delivery parking spot on this plot."), WIDTH - 20)) {
                g.drawString(font, line, x, y, UiTheme.RED, false);
                y += 10;
            }
        }

        // Sortiment
        y = section(g, y + 4, Tx.s("Products (shift: steps of 10)"));
        ListTag lines = data.getList("Lines", 10);
        if (lines.isEmpty()) {
            text(g, Tx.s("Add products from the list below."), x, y, WIDTH - 16, UiTheme.MUTED);
            y += 12;
        }
        for (int i = 0; i < lines.size(); i++) {
            CompoundTag line = lines.getCompound(i);
            String id = line.getString("Item");
            int price = line.getInt("Price");
            int target = line.getInt("Target");
            if (y > contentTop() - 50 && y < contentBottom()) {
                ItemStack stack = DeliveryClient.stack(id);
                g.fill(leftPos + 4, y, leftPos + WIDTH - 4, y + 44, UiTheme.SURFACE);
                icon(g, stack, x, y + 3);
                text(g, stack.getHoverName().getString(), x + 20, y + 3, 170, UiTheme.TEXT);
                int pending = line.getInt("Pending");
                String stock = pending > 0
                        ? Tx.s("Stock %s (+%s coming)", line.getInt("Stock"), pending)
                        : Tx.s("Stock %s", line.getInt("Stock"));
                text(g, stock + " - " + Tx.s("buy %s", de.rolandsw.schedulemc.util.MoneyText.of(line.getDouble("Buy"), 2)),
                        x + 20, y + 13, 190, UiTheme.MUTED);
                chip(g, right - 16, y + 2, 14, "x", false, mouseX, mouseY, () -> send("remove", id, 0));

                text(g, Tx.s("Price %s", de.rolandsw.schedulemc.util.MoneyText.of(price, 0)), x, y + 30, 54, UiTheme.GREEN);
                chip(g, x + 56, y + 27, 14, "-", false, mouseX, mouseY, () -> send("price", id, price - step()));
                chip(g, x + 72, y + 27, 14, "+", false, mouseX, mouseY, () -> send("price", id, price + step()));
                text(g, Tx.s("Target %s", target), x + 96, y + 30, 70, UiTheme.TEXT);
                chip(g, x + 170, y + 27, 14, "-", false, mouseX, mouseY, () -> send("target", id, target - step()));
                chip(g, x + 186, y + 27, 14, "+", false, mouseX, mouseY, () -> send("target", id, target + step()));
            }
            y += 46;
        }

        // Personal
        y = section(g, y + 2, Tx.s("Staff"));
        ListTag staff = data.getList("Staff", 10);
        if (staff.isEmpty()) {
            for (var line : font.split(Tx.c("Hire a seller at the employment agency."), WIDTH - 20)) {
                g.drawString(font, line, x, y, UiTheme.MUTED, false);
                y += 10;
            }
        }
        for (int i = 0; i < staff.size(); i++) {
            CompoundTag seller = staff.getCompound(i);
            String name = seller.getString("Name");
            if (seller.getBoolean("Unpaid")) name += " " + Tx.s("(unpaid)");
            text(g, name, x, y + 3, 150, seller.getBoolean("Unpaid") ? UiTheme.RED : UiTheme.TEXT);
            chip(g, right - 64, y, 64, Tx.s("Dismiss"), false, mouseX, mouseY, () -> dismiss(seller));
            y += 17;
        }

        // Weitere Waren
        y = section(g, y + 4, Tx.s("Add a product"));
        ListTag catalog = data.getList("Catalog", 10);
        for (int i = 0; i < catalog.size(); i++) {
            CompoundTag offer = catalog.getCompound(i);
            String id = offer.getString("Item");
            if (y > contentTop() - 30 && y < contentBottom()) {
                ItemStack stack = DeliveryClient.stack(id);
                g.fill(leftPos + 4, y, leftPos + WIDTH - 4, y + 20, UiTheme.SURFACE);
                icon(g, stack, x, y + 2);
                text(g, stack.getHoverName().getString(), x + 20, y + 6, 150, UiTheme.TEXT);
                chip(g, right - 60, y + 3, 60, Tx.s("Add"), false, mouseX, mouseY, () -> send("add", id, 0));
            }
            y += 22;
        }
        return y - start;
    }
}
