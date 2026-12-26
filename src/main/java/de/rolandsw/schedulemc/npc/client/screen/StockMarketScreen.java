package de.rolandsw.schedulemc.npc.client.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.economy.network.ClientBankDataCache;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.menu.StockMarketMenu;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import de.rolandsw.schedulemc.util.MoneyFormat;
import de.rolandsw.schedulemc.npc.network.RequestStockDataPacket;
import de.rolandsw.schedulemc.npc.network.StockTradePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;

/**
 * Modern Trading Dashboard für Börsen-NPC
 * Multi-Panel Layout mit Charts, Slider und Portfolio
 */
@OnlyIn(Dist.CLIENT)
public class StockMarketScreen extends AbstractContainerScreen<StockMarketMenu> {

    /** Left column: the three stocks and the chart. */
    private static final int LIST_X = 6;
    private static final int LIST_W = 140;
    private static final int PANEL_X = 156;
    private static final int PANEL_W = 168;
    private static final int TOP = NpcGui.HEADER_H + 7;

    // Selected stock for trading
    private StockTradePacket.StockType selectedStock = StockTradePacket.StockType.GOLD;

    // Quantity slider
    private QuantitySlider quantitySlider;

    // Trade buttons
    private Button buyButton;
    private Button sellButton;
    private Button maxBuyButton;
    private Button sellAllButton;

    // Stock selection buttons
    private Button goldSelectButton;
    private Button diamondSelectButton;
    private Button emeraldSelectButton;

    // Close button
    private Button closeButton;

    public StockMarketScreen(StockMarketMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 330;
        this.imageHeight = 228;
    }

    @Override
    protected void init() {
        super.init();

        int x = leftPos;
        int y = topPos;

        goldSelectButton = addStockRow(StockTradePacket.StockType.GOLD, "gui.stock_market.stock_gold", 0);
        diamondSelectButton = addStockRow(StockTradePacket.StockType.DIAMOND, "gui.stock_market.stock_diamond", 1);
        emeraldSelectButton = addStockRow(StockTradePacket.StockType.EMERALD, "gui.stock_market.stock_emerald", 2);

        quantitySlider = addRenderableWidget(new QuantitySlider(x + PANEL_X, y + TOP + 50, PANEL_W, 18));

        int half = (PANEL_W - 4) / 2;
        buyButton = addTradeButton("gui.common.buy", 0, 72, half, UiButton.Style.PRIMARY,
            () -> executeTrade(StockTradePacket.TradeType.BUY));
        sellButton = addTradeButton("gui.stock_market.sell", half + 4, 72, half, UiButton.Style.NORMAL,
            () -> executeTrade(StockTradePacket.TradeType.SELL));
        maxBuyButton = addTradeButton("gui.stock_market.max_buy", 0, 94, half, UiButton.Style.NORMAL,
            () -> quantitySlider.setValue(Math.min(calculateMaxAffordable(), 64)));
        sellAllButton = addTradeButton("gui.stock_market.sell_all", half + 4, 94, half, UiButton.Style.NORMAL,
            this::executeSellAll);

        closeButton = addRenderableWidget(new UiButton(x + imageWidth - 68, y + imageHeight - 22, 62, 18,
            Component.translatable("gui.common.close"), btn -> onClose(), UiButton.Style.NORMAL));

        // Request stock market data from server
        NPCNetworkHandler.sendToServer(new RequestStockDataPacket());

        selectStock(StockTradePacket.StockType.GOLD);
    }

    private Button addStockRow(StockTradePacket.StockType stock, String key, int index) {
        return addRenderableWidget(new UiButton(leftPos + LIST_X, topPos + TOP + index * 28, LIST_W, 26,
            Component.translatable(key), btn -> selectStock(stock), UiButton.Style.ROW));
    }

    private Button addTradeButton(String key, int dx, int dy, int width, UiButton.Style style, Runnable action) {
        return addRenderableWidget(new UiButton(leftPos + PANEL_X + dx, topPos + TOP + dy, width, 18,
            Component.translatable(key), btn -> action.run(), style));
    }

    /** Price and change of each stock on its row, the selected one is marked. */
    private void updateStockRows() {
        Button[] rows = {goldSelectButton, diamondSelectButton, emeraldSelectButton};
        StockTradePacket.StockType[] stocks = {StockTradePacket.StockType.GOLD,
            StockTradePacket.StockType.DIAMOND, StockTradePacket.StockType.EMERALD};
        for (int i = 0; i < rows.length; i++) {
            int trend = getTrend(stocks[i]);
            String arrow = trend > 0 ? "\u2197" : (trend < 0 ? "\u2198" : "\u2192");
            ((UiButton) rows[i]).row(Component.literal(MoneyFormat.formatNoDecimal(getCurrentPrice(stocks[i]))
                    + "  " + arrow + " " + String.format("%+.1f%%", getChangePercent(stocks[i]))),
                stocks[i] == selectedStock ? NpcGui.BLUE : NpcGui.LINE, "");
        }
    }

    /**
     * Selects a stock for trading
     */
    private void selectStock(StockTradePacket.StockType stock) {
        selectedStock = stock;
        quantitySlider.setValue(1);
        updateStockRows();
    }

    /**
     * Executes a trade
     */
    private void executeTrade(StockTradePacket.TradeType tradeType) {
        int quantity = quantitySlider.getQuantity();
        if (quantity > 0) {
            NPCNetworkHandler.sendToServer(new StockTradePacket(tradeType, selectedStock, quantity));
            // DON'T CLOSE - let player continue trading!
            // Re-request data to update display
            NPCNetworkHandler.sendToServer(new RequestStockDataPacket());
        }
    }

    /**
     * Sells all items of selected stock
     */
    private void executeSellAll() {
        int count = countItems(selectedStock);
        if (count > 0) {
            NPCNetworkHandler.sendToServer(new StockTradePacket(
                StockTradePacket.TradeType.SELL, selectedStock, count
            ));
            NPCNetworkHandler.sendToServer(new RequestStockDataPacket());
        }
    }

    /**
     * Calculates maximum affordable quantity
     */
    private int calculateMaxAffordable() {
        double balance = ClientBankDataCache.getBalance();
        double price = getCurrentPrice(selectedStock);
        if (price <= 0) return 0;
        return Math.min(64, (int)(balance / price));
    }

    /**
     * Counts items in inventory
     */
    private int countItems(StockTradePacket.StockType stockType) {
        if (minecraft == null || minecraft.player == null) return 0;

        int count = 0;
        for (int i = 0; i < minecraft.player.getInventory().getContainerSize(); i++) {
            ItemStack stack = minecraft.player.getInventory().getItem(i);
            if (stack.getItem() == stockType.getItem()) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /**
     * Gets current price for a stock
     */
    private double getCurrentPrice(StockTradePacket.StockType stock) {
        return switch (stock) {
            case GOLD -> ClientBankDataCache.getGoldPrice();
            case DIAMOND -> ClientBankDataCache.getDiamondPrice();
            case EMERALD -> ClientBankDataCache.getEmeraldPrice();
        };
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        updateStockRows();
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);

        int x = leftPos;
        int y = topPos;

        int color = switch (selectedStock) {
            case GOLD -> 0xFFAA00;
            case DIAMOND -> 0x55FFFF;
            case EMERALD -> 0x55FF55;
        };
        List<Double> history = switch (selectedStock) {
            case GOLD -> ClientBankDataCache.getGoldHistory();
            case DIAMOND -> ClientBankDataCache.getDiamondHistory();
            case EMERALD -> ClientBankDataCache.getEmeraldHistory();
        };
        g.fill(x + LIST_X, y + TOP + 86, x + LIST_X + LIST_W, y + TOP + 132, NpcGui.SURFACE);
        renderMiniChart(g, x + LIST_X + 6, y + TOP + 92, LIST_W - 12, 34, history, color);

        double price = getCurrentPrice(selectedStock);
        int owned = countItems(selectedStock);
        int quantity = quantitySlider.getQuantity();
        int px = x + PANEL_X;

        g.drawString(font, selectedStock.getDisplayName(), px, y + TOP, NpcGui.TEXT, false);
        drawRight(g, MoneyFormat.formatNoDecimal(price), px + PANEL_W, y + TOP, NpcGui.AMBER);
        drawPair(g, "gui.stock_market.high_24h", MoneyFormat.formatNoDecimal(getHighPrice(selectedStock)),
            px, y + TOP + 16, PANEL_W, NpcGui.GREEN);
        drawPair(g, "gui.stock_market.low_24h", MoneyFormat.formatNoDecimal(getLowPrice(selectedStock)),
            px, y + TOP + 28, PANEL_W, NpcGui.RED);

        g.drawString(font, Component.translatable("gui.stock_market.cost", String.format("%.0f", price * quantity)),
            px, y + TOP + 118, NpcGui.TEXT, false);
        drawRight(g, Component.translatable("gui.stock_market.own", owned).getString(), px + PANEL_W, y + TOP + 118,
            NpcGui.MUTED);
        if (owned > 0) {
            g.drawString(font, NpcGui.fit(font, Component.translatable("gui.stock_market.tax_hint").getString(), PANEL_W),
                px, y + TOP + 130, NpcGui.AMBER, false);
        }

        // Portfolio
        g.fill(x, y + imageHeight - 46, x + imageWidth, y + imageHeight - 45, NpcGui.LINE);
        double holdings = calculatePortfolioValue();
        drawPair(g, "gui.stock_market.holdings", MoneyFormat.formatNoDecimal(holdings),
            x + 8, y + imageHeight - 37, 230, NpcGui.AMBER);
        drawPair(g, "gui.stock_market.total",
            MoneyFormat.formatNoDecimal(ClientBankDataCache.getBalance() + holdings),
            x + 8, y + imageHeight - 17, 230, NpcGui.BLUE);
    }

    private void drawPair(GuiGraphics g, String labelKey, String value, int x, int y, int width, int color) {
        g.drawString(font, Component.translatable(labelKey), x, y, NpcGui.MUTED, false);
        drawRight(g, value, x + width, y, color);
    }

    private void drawRight(GuiGraphics g, String text, int right, int y, int color) {
        g.drawString(font, text, right - font.width(text), y, color, false);
    }

    /**
     * Renders a mini price chart
     */
    private void renderMiniChart(GuiGraphics guiGraphics, int x, int y, int width, int height, List<Double> history, int color) {
        if (history == null || history.size() < 2) return;

        // PERFORMANCE: Simple loop statt .stream().min()/.max() (eliminiert Stream + OptionalDouble Allokation)
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (int idx = 0, sz = history.size(); idx < sz; idx++) {
            double val = history.get(idx);
            if (val < min) min = val;
            if (val > max) max = val;
        }
        if (min == Double.MAX_VALUE) min = 0;
        if (max == -Double.MAX_VALUE) max = 100;
        double range = max - min;
        if (range < 0.01) range = 1.0; // Avoid division by zero

        // Draw chart lines
        int segments = history.size() - 1;
        float segmentWidth = (float) width / segments;

        for (int i = 0; i < segments; i++) {
            double v1 = history.get(i);
            double v2 = history.get(i + 1);

            int y1 = y + height - (int)((v1 - min) / range * height);
            int y2 = y + height - (int)((v2 - min) / range * height);
            int x1 = x + (int)(i * segmentWidth);
            int x2 = x + (int)((i + 1) * segmentWidth);

            // Draw line using fill (simple line drawing)
            guiGraphics.fill(x1, Math.min(y1, y2), x2, Math.max(y1, y2) + 1, color | 0xFF000000);
        }
    }

    /**
     * Calculates portfolio value (all holdings)
     */
    private double calculatePortfolioValue() {
        double goldValue = countItems(StockTradePacket.StockType.GOLD) * ClientBankDataCache.getGoldPrice();
        double diamondValue = countItems(StockTradePacket.StockType.DIAMOND) * ClientBankDataCache.getDiamondPrice();
        double emeraldValue = countItems(StockTradePacket.StockType.EMERALD) * ClientBankDataCache.getEmeraldPrice();
        return goldValue + diamondValue + emeraldValue;
    }

    private int getTrend(StockTradePacket.StockType stock) {
        return switch (stock) {
            case GOLD -> ClientBankDataCache.getGoldTrend();
            case DIAMOND -> ClientBankDataCache.getDiamondTrend();
            case EMERALD -> ClientBankDataCache.getEmeraldTrend();
        };
    }

    private double getChangePercent(StockTradePacket.StockType stock) {
        // Calculate from current vs average (simplified)
        double current = getCurrentPrice(stock);
        double avg = getAvgPrice(stock);
        if (avg > 0) {
            return ((current - avg) / avg) * 100.0;
        }
        return 0.0;
    }

    private double getHighPrice(StockTradePacket.StockType stock) {
        return switch (stock) {
            case GOLD -> ClientBankDataCache.getGoldHigh();
            case DIAMOND -> ClientBankDataCache.getDiamondHigh();
            case EMERALD -> ClientBankDataCache.getEmeraldHigh();
        };
    }

    private double getLowPrice(StockTradePacket.StockType stock) {
        return switch (stock) {
            case GOLD -> ClientBankDataCache.getGoldLow();
            case DIAMOND -> ClientBankDataCache.getDiamondLow();
            case EMERALD -> ClientBankDataCache.getEmeraldLow();
        };
    }

    private double getAvgPrice(StockTradePacket.StockType stock) {
        return switch (stock) {
            case GOLD -> ClientBankDataCache.getGoldAvg();
            case DIAMOND -> ClientBankDataCache.getDiamondAvg();
            case EMERALD -> ClientBankDataCache.getEmeraldAvg();
        };
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Block E key (inventory key - 69) from closing the screen
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers); // Block E key (GLFW_KEY_E)
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        NpcGui.frame(g, leftPos, topPos, imageWidth, imageHeight);
        CustomNPCEntity npc = menu.getNpc();
        NpcGui.header(g, font, leftPos, topPos, imageWidth, npc,
            Component.translatable("gui.npc.stock_market"),
            Component.literal(npc != null ? npc.getNpcName() : ""));
        NpcGui.headerRight(g, font, leftPos, topPos, imageWidth,
            Component.translatable("screen.merchant_shop.account").getString(), NpcGui.MUTED,
            MoneyFormat.format(ClientBankDataCache.getBalance()), NpcGui.GREEN);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // Everything is in the header
    }

    /**
     * Custom slider for quantity selection
     */
    private class QuantitySlider extends AbstractSliderButton {
        private static final int MIN = 1;
        private static final int MAX = 64;

        public QuantitySlider(int x, int y, int width, int height) {
            super(x, y, width, height, Component.translatable("gui.stock_market.qty_label", 1), 0.0);
            updateMessage();  // NOPMD
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.translatable("gui.stock_market.qty_label", getQuantity()));
        }

        @Override
        protected void applyValue() {
            // Called when slider is moved
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            g.fill(getX(), getY(), getX() + width, getY() + height, 0xFF101113);
            int knob = getX() + (int) (value * (width - 6));
            g.fill(knob, getY(), knob + 6, getY() + height, isHoveredOrFocused() ? NpcGui.BLUE : 0xFF555A64);
            g.drawCenteredString(font, getMessage(), getX() + width / 2, getY() + (height - 8) / 2, NpcGui.TEXT);
        }

        public int getQuantity() {
            return MIN + (int)(this.value * (MAX - MIN));
        }

        public void setValue(int quantity) {
            this.value = (double)(quantity - MIN) / (MAX - MIN);
            this.value = Math.max(0.0, Math.min(1.0, this.value));
            updateMessage();
        }
    }
}
