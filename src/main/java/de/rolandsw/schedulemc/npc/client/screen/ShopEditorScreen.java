package de.rolandsw.schedulemc.npc.client.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.economy.BlockShopCatalog;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.menu.ShopEditorMenu;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import de.rolandsw.schedulemc.npc.network.UpdateShopItemsPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * GUI für Shop-Editor (Admin-Only)
 * Professionelles Design mit 4x4 Item-Grid und Preis/Stock-Tabelle
 */
@OnlyIn(Dist.CLIENT)
public class ShopEditorScreen extends AbstractContainerScreen<ShopEditorMenu> {
    private static final Pattern DIGITS_ONLY = Pattern.compile("\\d*");

    private static class ItemRow {
        EditBox priceInput;
        Button unlimitedToggle;
        EditBox stockInput;
    }

    final private List<ItemRow> itemRows;
    private Button saveButton;
    private int scrollOffset = 0;
    private static final int VISIBLE_ROWS = 4; // Zeige 4 Zeilen gleichzeitig (keine Überlappung)

    private static final int TABLE_X = 88;
    private static final int HEAD_Y = NpcGui.HEADER_H + 6;
    private static final int ROWS_Y = HEAD_Y + 12;
    private static final int ROW_H = 28;
    private static final int PRICE_X = 196;
    private static final int TOGGLE_X = 242;
    private static final int STOCK_X = 266;

    public ShopEditorScreen(ShopEditorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 320;
        this.imageHeight = 250;
        this.itemRows = new ArrayList<>();
        this.inventoryLabelY = 10000; // Verstecke Inventar-Label
    }

    @Override
    protected void init() {
        super.init();

        // Katalog client-seitig aus Config füllen (damit Preise für neue Items vorbelegt werden)
        BlockShopCatalog.getInstance().applyConfig();

        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        // Erstelle Eingabefelder (scrollbar für alle 16 Items)
        createInputFields();

        saveButton = addRenderableWidget(new UiButton(x + imageWidth - 96, y + imageHeight - 22, 90, 18,
            Component.translatable("screen.shop_editor.save_button"), button -> saveShopItems(),
            UiButton.Style.PRIMARY));
    }

    /**
     * Erstellt die Eingabefelder für Preis, Unlimited und Stock
     */
    private void createInputFields() {
        // Entferne alte Felder
        for (ItemRow row : itemRows) {
            if (row.priceInput != null) this.removeWidget(row.priceInput);
            if (row.unlimitedToggle != null) this.removeWidget(row.unlimitedToggle);
            if (row.stockInput != null) this.removeWidget(row.stockInput);
        }
        itemRows.clear();

        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        // Erstelle sichtbare Eingabefelder
        for (int i = 0; i < Math.min(VISIBLE_ROWS, ShopEditorMenu.SHOP_SLOTS - scrollOffset); i++) {
            int slotIndex = i + scrollOffset;
            ItemRow row = new ItemRow();

            int rowY = y + ROWS_Y + i * ROW_H;

            // Preis-Eingabefeld
            row.priceInput = new EditBox(this.font,
                x + PRICE_X, rowY, 40, 16,
                Component.translatable("gui.common.price"));
            row.priceInput.setMaxLength(6);

            // Preis vorbelegen: gespeicherter Preis, oder Katalog-Preis falls 0
            int savedPrice = menu.getItemPrices()[slotIndex];
            if (savedPrice == 0) {
                ItemStack slotItem = menu.getShopContainer().getItem(slotIndex);
                if (!slotItem.isEmpty()) {
                    BlockShopCatalog.BlockCatalogEntry catEntry = BlockShopCatalog.getInstance().getEntry(slotItem);
                    if (catEntry != null && catEntry.price() > 0) {
                        savedPrice = (int) catEntry.price();
                        menu.setItemPrice(slotIndex, savedPrice); // auch im Menü setzen
                    }
                }
            }
            row.priceInput.setValue(String.valueOf(savedPrice));
            row.priceInput.setFilter(s -> DIGITS_ONLY.matcher(s).matches()); // Nur Zahlen

            final int finalSlotIndex = slotIndex;
            row.priceInput.setResponder(value -> {
                int price = parseNonNegativeInt(value);
                menu.setItemPrice(finalSlotIndex, price);
            });

            // Unlimited-Toggle Button (zeigt ∞ oder ✓)
            boolean initialUnlimited = menu.getItemUnlimited()[slotIndex];
            row.unlimitedToggle = new UiButton(x + TOGGLE_X, rowY, 18, 16,
                Component.literal(initialUnlimited ? "∞" : "✓"),
                button -> {
                    // Toggle unlimited status
                    boolean currentUnlimited = menu.getItemUnlimited()[finalSlotIndex];
                    boolean newUnlimited = !currentUnlimited;
                    menu.setItemUnlimited(finalSlotIndex, newUnlimited);

                    // Update Button-Text
                    button.setMessage(Component.literal(newUnlimited ? "∞" : "✓"));

                    // Aktiviere/Deaktiviere Stock-Feld basierend auf Unlimited
                    row.stockInput.setEditable(!newUnlimited);
                    if (newUnlimited) {
                        row.stockInput.setTextColor(0x808080); // Grau wenn deaktiviert
                    } else {
                        row.stockInput.setTextColor(0xE0E0E0); // Weiß wenn aktiv
                    }
                }, UiButton.Style.NORMAL);

            // Stock-Eingabefeld
            row.stockInput = new EditBox(this.font,
                x + STOCK_X, rowY, 40, 16,
                Component.translatable("gui.warehouse.storage"));
            row.stockInput.setMaxLength(6);
            row.stockInput.setValue(String.valueOf(menu.getItemStock()[slotIndex]));
            row.stockInput.setFilter(s -> DIGITS_ONLY.matcher(s).matches()); // Nur Zahlen

            // Deaktiviere Stock-Feld wenn Unlimited
            boolean unlimited = menu.getItemUnlimited()[slotIndex];
            row.stockInput.setEditable(!unlimited);
            row.stockInput.setTextColor(unlimited ? 0x808080 : 0xE0E0E0);

            row.stockInput.setResponder(value -> {
                int stock = parseNonNegativeInt(value);
                menu.setItemStock(finalSlotIndex, stock);
            });

            itemRows.add(row);
            addRenderableWidget(row.priceInput);
            addRenderableWidget(row.unlimitedToggle);
            addRenderableWidget(row.stockInput);
        }
    }

    private void scrollUp() {
        if (scrollOffset > 0) {
            scrollOffset--;
            createInputFields();
        }
    }

    private void scrollDown() {
        if (scrollOffset < ShopEditorMenu.SHOP_SLOTS - VISIBLE_ROWS) {
            scrollOffset++;
            createInputFields();
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta > 0) {
            scrollUp();
            return true;
        }
        if (delta < 0) {
            scrollDown();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private int parseNonNegativeInt(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) return 0;
        try {
            return Math.max(0, Integer.parseInt(rawValue));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    /**
     * Speichert die Shop-Items zum Server
     */
    private void saveShopItems() {
        List<ItemStack> items = new ArrayList<>();
        List<Integer> prices = new ArrayList<>();
        List<Boolean> unlimited = new ArrayList<>();
        List<Integer> stock = new ArrayList<>();

        // Sammle Items, Preise, Unlimited und Stock
        for (int i = 0; i < ShopEditorMenu.SHOP_SLOTS; i++) {
            ItemStack item = menu.getShopContainer().getItem(i);
            if (!item.isEmpty()) {
                items.add(item.copy());
                prices.add(menu.getItemPrices()[i]);
                unlimited.add(menu.getItemUnlimited()[i]);
                stock.add(menu.getItemStock()[i]);
            }
        }

        // Sende Packet an Server
        NPCNetworkHandler.sendToServer(new UpdateShopItemsPacket(
            menu.getEntityId(),
            items,
            prices,
            unlimited,
            stock
        ));

        // Schließe GUI
        this.onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);

        int x = leftPos;
        int y = topPos;
        drawColumn(g, "screen.shop_editor.column_number", x + TABLE_X + 4);
        drawColumn(g, "screen.shop_editor.column_item", x + TABLE_X + 24);
        drawColumn(g, "screen.shop_editor.column_price", x + PRICE_X);
        drawColumn(g, "screen.shop_editor.column_unlimited", x + TOGGLE_X + 3);
        drawColumn(g, "screen.shop_editor.column_stock", x + STOCK_X);

        for (int i = 0; i < Math.min(VISIBLE_ROWS, ShopEditorMenu.SHOP_SLOTS - scrollOffset); i++) {
            int slotIndex = i + scrollOffset;
            ItemStack item = menu.getShopContainer().getItem(slotIndex);
            int textY = y + ROWS_Y + i * ROW_H + 4;
            g.drawString(font, "#" + (slotIndex + 1), x + TABLE_X + 4, textY, NpcGui.MUTED, false);
            String name = item.isEmpty()
                ? Component.translatable("screen.shop_editor.empty_slot").getString()
                : item.getHoverName().getString();
            g.drawString(font, NpcGui.fit(font, name, PRICE_X - TABLE_X - 28), x + TABLE_X + 24, textY,
                item.isEmpty() ? NpcGui.DISABLED : NpcGui.TEXT, false);
        }

        int maxScroll = Math.max(0, ShopEditorMenu.SHOP_SLOTS - VISIBLE_ROWS);
        if (maxScroll > 0) {
            int trackX = x + imageWidth - 9;
            int trackY = y + ROWS_Y;
            int trackHeight = VISIBLE_ROWS * ROW_H - 12;
            g.fill(trackX, trackY, trackX + 3, trackY + trackHeight, NpcGui.SURFACE);
            int handleHeight = Math.max(18, trackHeight * VISIBLE_ROWS / ShopEditorMenu.SHOP_SLOTS);
            int handleY = trackY + (int) ((scrollOffset / (double) maxScroll) * (trackHeight - handleHeight));
            g.fill(trackX, handleY, trackX + 3, handleY + handleHeight, NpcGui.BLUE);
        }
    }

    private void drawColumn(GuiGraphics g, String key, int x) {
        g.drawString(font, Component.translatable(key), x, topPos + HEAD_Y, NpcGui.MUTED, false);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        NpcGui.frame(g, leftPos, topPos, imageWidth, imageHeight);
        CustomNPCEntity npc = minecraft != null && minecraft.level != null
            && minecraft.level.getEntity(menu.getEntityId()) instanceof CustomNPCEntity found ? found : null;
        NpcGui.header(g, font, leftPos, topPos, imageWidth, npc,
            Component.translatable("screen.shop_editor.title"),
            Component.literal(menu.getCategory().getDisplayName()));
        for (var slot : menu.slots) {
            int sx = leftPos + slot.x - 1;
            int sy = topPos + slot.y - 1;
            g.fill(sx, sy, sx + 18, sy + 18, 0xFF555A64);
            g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF101113);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, Component.translatable("screen.shop_editor.shop_items_heading"), 8, 118,
            NpcGui.MUTED, false);
        g.drawString(font, Component.translatable("screen.shop_editor.hotbar_label"), 8, 183, NpcGui.MUTED, false);
        g.drawString(font, Component.translatable("screen.shop_editor.hint_line1"), 8, 205, NpcGui.DISABLED, false);
        g.drawString(font, Component.translatable("screen.shop_editor.hint_line2"), 8, 216, NpcGui.DISABLED, false);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Verhindere, dass E-Taste das GUI schließt
        if (keyCode == 69) { // 69 = E-Taste  // NOPMD
            return true; // Event konsumieren ohne etwas zu tun
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
