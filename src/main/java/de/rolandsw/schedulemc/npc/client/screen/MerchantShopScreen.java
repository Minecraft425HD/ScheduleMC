package de.rolandsw.schedulemc.npc.client.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.economy.network.ClientBankDataCache;
import de.rolandsw.schedulemc.economy.network.RequestBankDataPacket;
import de.rolandsw.schedulemc.level.client.ClientProducerLevelCache;
import de.rolandsw.schedulemc.npc.data.ShopEntry;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.menu.MerchantShopMenu;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import de.rolandsw.schedulemc.npc.network.PurchaseItemPacket;
import de.rolandsw.schedulemc.util.MoneyFormat;
import de.rolandsw.schedulemc.vehicle.items.ItemSpawnVehicle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Vollständig neu gestaltetes Merchant Shop GUI.
 *
 * Moderne Dark-Theme UI mit:
 * - Mausrad-Scrolling
 * - Hover-Highlight pro Zeile
 * - Scroll-Indikator
 * - Out-of-Stock-Markierung in Rot
 * - Gesamtkosten-Anzeige
 */
@OnlyIn(Dist.CLIENT)
public class MerchantShopScreen extends AbstractContainerScreen<MerchantShopMenu> {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Pattern DIGITS_ONLY = Pattern.compile("\\d*");

    // ─── Layout ──────────────────────────────────────────────────────
    private static final int GUI_W = 360;
    private static final int GUI_H = 236;
    private static final int VISIBLE_ROWS = 7;
    private static final int ROW_H = 24;
    private static final int LIST_Y = NpcGui.HEADER_H + 4;
    private static final int FOOTER_H = 26;

    // Spalten relativ zum GUI-Ursprung
    private static final int COL_ICON   = 10;
    private static final int COL_NAME   = 32;
    private static final int COL_PRICE_END = 236;
    private static final int COL_MINUS  = 244;
    private static final int COL_INPUT  = 260;
    private static final int COL_PLUS   = 296;
    private static final int COL_TOTAL_END = 348;

    /** Upper limit of the plus button for unlimited stock. */
    private static final int MAX_QTY = 9999;

    // ─── State ────────────────────────────────────────────────────────
    private final List<ShopItemRow> shopItemRows = new ArrayList<>();
    private int scrollOffset = 0;

    private final List<Button> stepButtons = new ArrayList<>();

    // ─── Konstruktor ──────────────────────────────────────────────────

    public MerchantShopScreen(MerchantShopMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth  = GUI_W;
        this.imageHeight = GUI_H;
    }

    // ─── Init ─────────────────────────────────────────────────────────

    @Override
    protected void init() {
        super.init();

        // Balance for the header and the footer
        NPCNetworkHandler.sendToServer(new RequestBankDataPacket());

        loadShopItems();
        rebuildInputFields();
        addFooterButtons();
    }

    private void addFooterButtons() {
        int y = topPos + GUI_H - FOOTER_H + 4;
        addRenderableWidget(new UiButton(leftPos + GUI_W - 140, y, 62, 18,
            Component.translatable("gui.common.close"), btn -> onClose(), UiButton.Style.NORMAL));
        addRenderableWidget(new UiButton(leftPos + GUI_W - 72, y, 64, 18,
            Component.translatable("gui.common.buy"), btn -> purchaseAllItems(), UiButton.Style.PRIMARY));
    }

    // ─── Item-Laden ───────────────────────────────────────────────────

    private void loadShopItems() {
        shopItemRows.clear();
        int playerLevel = ClientProducerLevelCache.getCurrentLevel();
        for (ShopEntry entry : menu.getShopItems()) {
            ShopItemRow row = new ShopItemRow();
            row.item           = entry.getItem().copy();
            row.price          = entry.getPrice();
            row.unlimited      = entry.isUnlimited();
            row.stock          = entry.isUnlimited() ? Integer.MAX_VALUE : entry.getStock();
            row.requiredLevel  = entry.getRequiredLevel();
            row.locked         = row.requiredLevel > 0 && playerLevel < row.requiredLevel;
            if (row.item.hasTag() && row.item.getTag().contains("BillType")) {
                // An open invoice is preselected, the "no invoices" note cannot be chosen
                row.savedQty = "NoBill".equals(row.item.getTag().getString("BillType")) ? "" : "1";
                row.isBill   = true;
            }
            shopItemRows.add(row);
        }
        LOGGER.info("[MerchantShop] Loaded {} items", shopItemRows.size());
    }

    // ─── Input-Felder ────────────────────────────────────────────────

    private void rebuildInputFields() {
        // Alte Felder entfernen
        for (ShopItemRow row : shopItemRows) {
            if (row.input != null) { removeWidget(row.input); row.input = null; }
        }

        stepButtons.forEach(this::removeWidget);
        stepButtons.clear();

        int x = leftPos;
        int y = topPos;
        int visible = Math.min(VISIBLE_ROWS, shopItemRows.size() - scrollOffset);

        for (int i = 0; i < visible; i++) {
            int idx = i + scrollOffset;
            ShopItemRow row = shopItemRows.get(idx);
            boolean oos = !row.unlimited && row.stock <= 0;

            EditBox box = new EditBox(this.font,
                x + COL_INPUT + 1, y + LIST_Y + i * ROW_H + 5, 32, 14,
                Component.translatable("screen.merchant_shop.quantity"));
            box.setMaxLength(4);

            if (row.isBill) {
                box.setValue(row.savedQty);
                box.setEditable(false);
                box.setTextColor(0xAAAAAA);
            } else if (row.locked) {
                box.setValue("0");
                box.setEditable(false);
                box.setTextColor(NpcGui.RED);
            } else if (oos) {
                box.setValue("0");
                box.setEditable(false);
                box.setTextColor(NpcGui.RED);
            } else {
                box.setValue(row.savedQty);
                boolean isVehicle = row.item.getItem() instanceof ItemSpawnVehicle;
                if (isVehicle) {
                    box.setMaxLength(1);
                    box.setFilter(s -> s.isEmpty() || "1".equals(s));
                } else {
                    box.setFilter(s -> DIGITS_ONLY.matcher(s).matches());
                }
                final int fi = idx;
                box.setResponder(v -> shopItemRows.get(fi).savedQty = v);
            }
            row.input = box;
            addRenderableWidget(box);
            // der Platzhalter "keine offenen Rechnungen" braucht kein Mengenfeld
            box.visible = !(row.isBill && row.price <= 0);

            if (!row.isBill && !row.locked && !oos) {
                addStepButton(x + COL_MINUS, y + LIST_Y + i * ROW_H + 5, "-", row, -1);
                addStepButton(x + COL_PLUS, y + LIST_Y + i * ROW_H + 5, "+", row, 1);
            }
        }
    }

    private void addStepButton(int x, int y, String label, ShopItemRow row, int step) {
        Button button = new UiButton(x, y, 14, 14, Component.literal(label), btn -> {
            int max = row.item.getItem() instanceof ItemSpawnVehicle ? 1
                : row.unlimited ? MAX_QTY : Math.min(row.stock, MAX_QTY);
            int qty = Math.max(0, Math.min(max, parsePositiveIntOrZero(row.input.getValue()) + step));
            row.input.setValue(qty == 0 ? "" : String.valueOf(qty));
        }, UiButton.Style.NORMAL);
        stepButtons.add(button);
        addRenderableWidget(button);
    }

    // ─── Scrollen ─────────────────────────────────────────────────────

    private void scrollUp() {
        if (scrollOffset > 0) { scrollOffset--; rebuildInputFields(); }
    }

    private void scrollDown() {
        if (scrollOffset < shopItemRows.size() - VISIBLE_ROWS) { scrollOffset++; rebuildInputFields(); }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta > 0) scrollUp();
        else if (delta < 0) scrollDown();
        return true;
    }

    // ─── Kaufen ───────────────────────────────────────────────────────

    private void purchaseAllItems() {
        saveInputValues();
        int sent = 0;

        // Bottom up: invoices sit at the top and leave the list once paid, which must not
        // shift the indices of the rows still to be bought
        for (int i = shopItemRows.size() - 1; i >= 0; i--) {
            ShopItemRow row = shopItemRows.get(i);
            if (row.locked) continue;
            if (row.savedQty.isEmpty() || "0".equals(row.savedQty)) continue;

            try {
                int qty = Integer.parseInt(row.savedQty);
                if (qty <= 0) continue;

                // Prüfe ob out of stock (clientseitig bekannte Menge)
                if (!row.unlimited && qty > row.stock) {
                    Minecraft.getInstance().player.sendSystemMessage(
                        Component.translatable("message.shop.out_of_stock", row.item.getHoverName())
                            .withStyle(ChatFormatting.RED));
                    continue;
                }

                NPCNetworkHandler.sendToServer(new PurchaseItemPacket(menu.getEntityId(), i, qty));
                sent++;
            } catch (NumberFormatException e) {
                LOGGER.error("[MerchantShop] Invalid quantity '{}'", row.savedQty, e);
            }
        }

        LOGGER.info("[MerchantShop] {} purchase packet(s) sent", sent);
        this.onClose();
    }

    private void saveInputValues() {
        for (ShopItemRow row : shopItemRows) {
            if (row.input != null) row.savedQty = row.input.getValue();
        }
    }

    // ─── Rendering ───────────────────────────────────────────────────

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos;
        int y = topPos;
        NpcGui.frame(g, x, y, GUI_W, GUI_H);
        CustomNPCEntity npc = npc();
        NpcGui.header(g, font, x, y, GUI_W, npc,
            Component.literal(menu.getCategory().getDisplayName()),
            Component.literal(npc != null ? npc.getNpcName() : ""));
        if (ClientBankDataCache.hasData()) {
            NpcGui.headerRight(g, font, x, y, GUI_W,
                Component.translatable("screen.merchant_shop.account").getString(), NpcGui.MUTED,
                MoneyFormat.format(ClientBankDataCache.getBalance()), NpcGui.GREEN);
        }

        int visible = Math.min(VISIBLE_ROWS, shopItemRows.size() - scrollOffset);
        for (int i = 0; i < visible; i++) {
            ShopItemRow row = shopItemRows.get(i + scrollOffset);
            int rowY = y + LIST_Y + i * ROW_H;
            boolean hovered = my >= rowY && my < rowY + ROW_H - 2 && mx >= x && mx < x + GUI_W;
            boolean chosen = row.input != null && !row.locked && parsePositiveIntOrZero(row.input.getValue()) > 0;
            g.fill(x + 4, rowY, x + GUI_W - 8, rowY + ROW_H - 2, hovered ? NpcGui.SURFACE_HOVER : NpcGui.SURFACE);
            if (chosen) {
                g.fill(x + 4, rowY, x + 7, rowY + ROW_H - 2, NpcGui.GREEN);
            }
        }

        if (hasScrollbar()) {
            renderScrollbar(g, x, y);
        }
        int footerY = y + GUI_H - FOOTER_H;
        g.fill(x, footerY, x + GUI_W, footerY + 1, NpcGui.LINE);
    }

    private CustomNPCEntity npc() {
        return minecraft != null && minecraft.level != null
            && minecraft.level.getEntity(menu.getEntityId()) instanceof CustomNPCEntity npc ? npc : null;
    }

    private boolean hasScrollbar() {
        return shopItemRows.size() > VISIBLE_ROWS;
    }

    private void renderScrollbar(GuiGraphics g, int x, int y) {
        int sbX = x + GUI_W - 6;
        int sbY = y + LIST_Y;
        int sbH = VISIBLE_ROWS * ROW_H - 2;
        g.fill(sbX, sbY, sbX + 3, sbY + sbH, NpcGui.SURFACE);
        int thumbH = Math.max(10, sbH * VISIBLE_ROWS / shopItemRows.size());
        int thumbY = sbY + (sbH - thumbH) * scrollOffset / (shopItemRows.size() - VISIBLE_ROWS);
        g.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, NpcGui.BLUE);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        this.renderBackground(g);
        super.render(g, mx, my, partial);
        this.renderTooltip(g, mx, my);

        int visible = Math.min(VISIBLE_ROWS, shopItemRows.size() - scrollOffset);
        for (int i = 0; i < visible; i++) {
            renderRow(g, shopItemRows.get(i + scrollOffset), leftPos, topPos + LIST_Y + i * ROW_H);
        }

        if (shopItemRows.isEmpty()) {
            Component empty = Component.translatable("screen.merchant_shop.empty");
            g.drawString(font, empty, leftPos + (GUI_W - font.width(empty)) / 2, topPos + LIST_Y + 3 * ROW_H,
                NpcGui.MUTED, false);
        }

        renderFooter(g, leftPos, topPos);
    }

    private void renderRow(GuiGraphics g, ShopItemRow row, int x, int rowY) {
        boolean oos = !row.unlimited && row.stock <= 0;

        g.renderItem(row.item, x + COL_ICON, rowY + 3);

        int nameWidth = COL_PRICE_END - COL_NAME - 50;
        g.drawString(font, NpcGui.fit(font, row.item.getHoverName().getString(), nameWidth),
            x + COL_NAME, rowY + 3, oos || row.locked ? NpcGui.MUTED : NpcGui.TEXT, false);

        // Second line: why it cannot be bought, or how many are left
        Component info;
        if (row.locked) {
            info = Component.translatable("screen.merchant_shop.requires_level", row.requiredLevel);
        } else if (oos) {
            info = Component.translatable("screen.merchant_shop.sold_out");
        } else if (row.unlimited) {
            info = Component.translatable("screen.merchant_shop.unlimited");
        } else {
            info = Component.translatable("screen.merchant_shop.in_stock", row.stock);
        }
        g.drawString(font, info, x + COL_NAME, rowY + 13, oos || row.locked ? NpcGui.RED : NpcGui.DISABLED, false);

        String price = MoneyFormat.format(row.price);
        g.drawString(font, price, x + COL_PRICE_END - font.width(price), rowY + 7, NpcGui.GREEN, false);

        if (row.input != null) {
            int qty = parsePositiveIntOrZero(row.input.getValue());
            if (qty > 0) {
                String rowTotal = MoneyFormat.format((long) row.price * qty);
                g.drawString(font, rowTotal, x + Math.max(COL_PLUS + 18, COL_TOTAL_END - font.width(rowTotal)),
                    rowY + 7, NpcGui.TEXT, false);
            }
        }
    }

    private int parsePositiveIntOrZero(String raw) {
        if (raw == null || raw.isBlank()) return 0;
        try {
            return Math.max(0, Integer.parseInt(raw));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private void renderFooter(GuiGraphics g, int x, int y) {
        saveInputValues(); // aktuellen Stand für Berechnung sichern
        int textY = y + GUI_H - FOOTER_H + 9;

        long total = 0;
        for (ShopItemRow row : shopItemRows) {
            total += (long) row.price * parsePositiveIntOrZero(row.savedQty);
        }
        String sum = Component.translatable("screen.merchant_shop.total_cost").getString() + " "
            + MoneyFormat.format(total);
        g.drawString(font, sum, x + 8, textY, total > 0 ? NpcGui.TEXT : NpcGui.MUTED, false);

        if (total > 0 && ClientBankDataCache.hasData()) {
            double after = ClientBankDataCache.getBalance() - total;
            g.drawString(font, Component.translatable("screen.merchant_shop.after", MoneyFormat.format(after)),
                x + 14 + font.width(sum), textY, after < 0 ? NpcGui.RED : NpcGui.MUTED, false);
        }
    }

    // ─── Labels ───────────────────────────────────────────────────────

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        // Everything is in the header
    }

    // ─── Keys ─────────────────────────────────────────────────────────

    @Override
    public boolean keyPressed(int keyCode, int scan, int mods) {
        if (keyCode == 264 || keyCode == 265) { // NOPMD
            return true;
        }

        return keyCode == 69 || super.keyPressed(keyCode, scan, mods);
    }

    // ─── Interne Datenklasse ──────────────────────────────────────────

    private static class ShopItemRow {
        ItemStack item;
        int       price;
        boolean   unlimited;
        int       stock;
        boolean   isBill;
        EditBox   input;
        String    savedQty      = "";
        int       requiredLevel = 0;
        boolean   locked        = false;
    }
}
