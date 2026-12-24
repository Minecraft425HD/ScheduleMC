package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.client.screen.phone.PhoneScreen;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.screen.ConfirmDialogScreen;
import de.rolandsw.schedulemc.client.screen.InputDialogScreen;
import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.region.network.*;
import de.rolandsw.schedulemc.utility.PlotUtilityData;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;
import de.rolandsw.schedulemc.player.network.ClientPlayerSettings;
import de.rolandsw.schedulemc.player.network.PlayerSettingsNetworkHandler;
import de.rolandsw.schedulemc.player.network.PlayerSettingsPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Settings App - Einstellungen auf dem Smartphone
 *
 * Features:
 * - 3 Tabs mit Scroll-Support
 * - Tab 1: Plot-Einstellungen (Verkauf/Miete, Trusted Players, Umbenennen)
 * - Tab 2: Benachrichtigungen (Utility-Warnungen, Schwellenwerte)
 * - Tab 3: Konto (Kontostand)
 */
@OnlyIn(Dist.CLIENT)
public class SettingsAppScreen extends Screen {

    private final Screen parentScreen;
    private static final int WIDTH = 240;
    private static final int HEIGHT = 232;
    private static final int MARGIN_TOP = 5;

    // Tab-System
    private int currentTab = 0;
    private static final int TAB_HEIGHT = 22;
    private static final int[] TAB_WIDTHS = {52, 90, 62};

    // Scrolling
    private int scrollOffset = 0;
    private int maxScroll = 0;
    private static final int SCROLL_SPEED = 15;
    private static final int CONTENT_HEIGHT = HEIGHT - 84;

    private int leftPos;
    private int topPos;

    // Cached Data
    private PlotRegion currentPlot;
    private List<PlotRegion> myPlots;

    // Settings State (simuliert - würde normalerweise persistent gespeichert)
    private boolean utilityWarningsEnabled = true;
    private double electricityWarningThreshold = 100.0; // kWh
    private double waterWarningThreshold = 500.0; // L

    // Clickable regions for interactive elements
    private final List<ClickableRegion> clickableRegions = new ArrayList<>();
    private final List<SliderRegion> sliderRegions = new ArrayList<>();

    // PERFORMANCE: Cache static translatable strings
    private String cachedTitle;
    private String cachedNoPlot;
    private String cachedStandOnPlot;
    private String cachedNotYourPlot;
    private String cachedSaleRent;
    private String cachedForSale;
    private String cachedRented;
    private String cachedToRent;
    private String cachedPrivate;
    private String cachedStatus;
    private String cachedTrustedPlayers;
    private String cachedNoTrusted;
    private String cachedAddPlayer;
    private String cachedPlotName;
    private String cachedCurrent;
    private String cachedRename;
    private String cachedDescription;
    private String cachedNoDescription;
    private String cachedChangeDescription;
    private String cachedAbandonPlot;
    private String cachedWarningIrreversible;
    private String cachedReturnedToServer;
    private String cachedAbandonButton;
    private String cachedListForSale;
    private String cachedListForRent;
    private String cachedEndOffer;
    private String cachedUtilityWarnings;
    private String cachedUtilityWarningsEnabled;
    private String cachedWarningsInfo1;
    private String cachedWarningsInfo2;
    private String cachedThresholds;
    private String cachedPowerWarning;
    private String cachedKwh;
    private String cachedWaterWarning;
    private String cachedLiters;
    private String cachedThresholdInfo1;
    private String cachedThresholdInfo2;
    private String cachedPoliceHeat;
    private String cachedHeatInfo1;
    private String cachedHeatInfo2;
    private String cachedHeatThreshold;
    private String cachedBalance;
    private String cachedAvailable;
    private String cachedBankName;
    private String cachedRunningCosts;
    private String cachedDaily;
    private String cachedWeekly;
    private String cachedMonthly;
    private String cachedRange;
    private String cachedDays;
    /** Gecachte formatierte Kosten/Balance Strings (statt String.format pro Frame) */
    private double lastRenderedBalance = Double.NaN;
    private String cachedBalanceFormatted = "";
    private double lastRenderedDailyCost = Double.NaN;
    private String cachedDailyCostStr = "";
    private String cachedWeeklyCostStr = "";
    private String cachedMonthlyCostStr = "";
    private double lastElecThreshold = Double.NaN;
    private String cachedElecThresholdStr = "";
    private double lastWaterThreshold = Double.NaN;
    private String cachedWaterThresholdStr = "";
    private String cachedProperty;
    private String cachedNoProperties;
    private String cachedPropertiesCount;
    private String cachedEarnMoney;
    private String cachedSellProducts;

    private static class ClickableRegion {
        final int x1;
        final int y1;
        final int x2;
        final int y2;
        final Runnable onClick;

        ClickableRegion(int x1, int y1, int x2, int y2, Runnable onClick) {
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
            this.onClick = onClick;
        }

        boolean contains(int mouseX, int mouseY) {
            return mouseX >= x1 && mouseX <= x2 && mouseY >= y1 && mouseY <= y2;
        }
    }

    private static class SliderRegion {
        final int x;
        final int y;
        final int width;
        final double minValue;
        final double maxValue;
        final java.util.function.Consumer<Double> onValueChange;

        SliderRegion(int x, int y, int width, double minValue, double maxValue,
                    java.util.function.Consumer<Double> onValueChange) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.minValue = minValue;
            this.maxValue = maxValue;
            this.onValueChange = onValueChange;
        }

        boolean contains(int mouseX, int mouseY) {
            return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + 6;
        }

        double getValue(int mouseX) {
            double percent = Math.max(0, Math.min(1, (mouseX - x) / (double) width));
            return minValue + (maxValue - minValue) * percent;
        }
    }

    public SettingsAppScreen(Screen parent) {
        super(Component.translatable("gui.app.settings.title"));
        this.parentScreen = parent;
    }

    @Override
    protected void init() {
        super.init();

        // Lade gespeicherte Einstellungen vom Client-Cache
        this.utilityWarningsEnabled = ClientPlayerSettings.utilityWarningsEnabled;
        this.electricityWarningThreshold = ClientPlayerSettings.electricityThreshold;
        this.waterWarningThreshold = ClientPlayerSettings.waterThreshold;

        this.leftPos = (this.width - WIDTH) / 2;
        this.topPos = PhoneScreen.top(this.height);

        // Cache data
        refreshData();

        // Cache translatable strings to avoid per-frame allocations
        cachedTitle = Component.translatable("gui.app.settings.title").getString();
        cachedNoPlot = Component.translatable("gui.app.settings.no_plot").getString();
        cachedStandOnPlot = Component.translatable("gui.app.settings.stand_on_plot").getString();
        cachedNotYourPlot = Component.translatable("gui.app.settings.not_your_plot").getString();
        cachedSaleRent = Component.translatable("gui.app.settings.sale_rent").getString();
        cachedForSale = Component.translatable("gui.app.settings.for_sale").getString();
        cachedRented = Component.translatable("gui.app.settings.rented").getString();
        cachedToRent = Component.translatable("gui.app.settings.to_rent").getString();
        cachedPrivate = Component.translatable("gui.app.settings.private").getString();
        cachedStatus = Component.translatable("gui.app.settings.status").getString();
        cachedTrustedPlayers = Component.translatable("gui.app.settings.trusted_players").getString();
        cachedNoTrusted = Component.translatable("gui.app.settings.no_trusted").getString();
        cachedAddPlayer = Component.translatable("gui.app.settings.add_player").getString();
        cachedPlotName = Component.translatable("gui.app.settings.plot_name").getString();
        cachedCurrent = Component.translatable("gui.app.settings.current").getString();
        cachedRename = Component.translatable("gui.app.settings.rename").getString();
        cachedDescription = Component.translatable("gui.app.settings.description").getString();
        cachedNoDescription = Component.translatable("gui.app.settings.no_description").getString();
        cachedChangeDescription = Component.translatable("gui.app.settings.change_description").getString();
        cachedAbandonPlot = Component.translatable("gui.app.settings.abandon_plot").getString();
        cachedWarningIrreversible = Component.translatable("gui.app.settings.warning_irreversible").getString();
        cachedReturnedToServer = Component.translatable("gui.app.settings.returned_to_server").getString();
        cachedAbandonButton = Component.translatable("gui.app.settings.abandon_button").getString();
        cachedListForSale = Component.translatable("gui.app.settings.list_for_sale").getString();
        cachedListForRent = Component.translatable("gui.app.settings.list_for_rent").getString();
        cachedEndOffer = Component.translatable("gui.app.settings.end_offer").getString();
        cachedUtilityWarnings = Component.translatable("gui.app.settings.utility_warnings").getString();
        cachedUtilityWarningsEnabled = Component.translatable("gui.app.settings.utility_warnings_enabled").getString();
        cachedWarningsInfo1 = Component.translatable("gui.app.settings.warnings_info1").getString();
        cachedWarningsInfo2 = Component.translatable("gui.app.settings.warnings_info2").getString();
        cachedThresholds = Component.translatable("gui.app.settings.thresholds").getString();
        cachedPowerWarning = Component.translatable("gui.app.settings.power_warning").getString();
        cachedKwh = Component.translatable("gui.app.settings.kwh").getString();
        cachedWaterWarning = Component.translatable("gui.app.settings.water_warning").getString();
        cachedLiters = Component.translatable("gui.app.settings.liters").getString();
        cachedThresholdInfo1 = Component.translatable("gui.app.settings.threshold_info1").getString();
        cachedThresholdInfo2 = Component.translatable("gui.app.settings.threshold_info2").getString();
        cachedPoliceHeat = Component.translatable("gui.app.settings.police_heat").getString();
        cachedHeatInfo1 = Component.translatable("gui.app.settings.heat_info1").getString();
        cachedHeatInfo2 = Component.translatable("gui.app.settings.heat_info2").getString();
        cachedHeatThreshold = Component.translatable("gui.app.settings.heat_threshold").getString();
        cachedBalance = Component.translatable("gui.app.settings.balance").getString();
        cachedAvailable = Component.translatable("gui.app.settings.available").getString();
        cachedBankName = Component.translatable("gui.app.settings.bank_name").getString();
        cachedRunningCosts = Component.translatable("gui.app.settings.running_costs").getString();
        cachedDaily = Component.translatable("gui.app.settings.daily").getString();
        cachedWeekly = Component.translatable("gui.app.settings.weekly").getString();
        cachedMonthly = Component.translatable("gui.app.settings.monthly").getString();
        cachedRange = Component.translatable("gui.app.settings.range").getString();
        cachedDays = Component.translatable("gui.app.settings.days").getString();
        cachedProperty = Component.translatable("gui.app.settings.property").getString();
        cachedNoProperties = Component.translatable("gui.app.settings.no_properties").getString();
        cachedPropertiesCount = Component.translatable("gui.app.settings.properties_count").getString();
        cachedEarnMoney = Component.translatable("gui.app.settings.earn_money").getString();
        cachedSellProducts = Component.translatable("gui.app.settings.sell_products").getString();

        // Tab-Buttons
        String[] tabKeys = {"gui.app.settings.tab.plot", "gui.app.settings.tab.notification", "gui.app.settings.tab.account"};
        for (int i = 0; i < tabKeys.length; i++) {
            final int tabIndex = i;
            int tabX = leftPos + 10;
            for (int k = 0; k < i; k++) tabX += TAB_WIDTHS[k];
            UiButton tab = addRenderableWidget(new UiButton(tabX, topPos + 28, TAB_WIDTHS[i] - 2, TAB_HEIGHT, Component.translatable(tabKeys[i]),
                button -> {
                    currentTab = tabIndex;
                    children().forEach(w -> { if (w instanceof UiButton b) b.setSelected(b == button); });
                    scrollOffset = 0;
                    refreshData();
                }, UiButton.Style.TAB));
            tab.setSelected(i == currentTab);
        }

        // Zurück-Button
        addRenderableWidget(new UiButton(leftPos + 8, topPos + HEIGHT - 23, 70, 18, Component.translatable("gui.common.back"), button -> {
            if (minecraft != null) {
                minecraft.setScreen(parentScreen);
            }
        }, UiButton.Style.NORMAL));
    }

    /**
     * Aktualisiert gecachte Daten
     */
    private void refreshData() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        BlockPos playerPos = mc.player.blockPosition();
        String playerUUID = mc.player.getUUID().toString();

        // Aktueller Plot
        currentPlot = PlotManager.getPlotAt(playerPos);

        // Meine Plots
        myPlots = new ArrayList<>();
        for (PlotRegion plot : PlotManager.getPlots()) {
            if (playerUUID.equals(plot.getOwnerUUID())) {
                myPlots.add(plot);
            }
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);

        PhoneScreen.chrome(guiGraphics, this.font, leftPos, topPos, cachedTitle);

        // Content-Bereich
        int contentY = topPos + 55;
        int contentEndY = topPos + HEIGHT - 29;

        guiGraphics.enableScissor(leftPos, contentY, leftPos + WIDTH, contentEndY);
        // Clear clickable regions
        clickableRegions.clear();

        // Render Tab-Content
        switch (currentTab) {
            case 0 -> renderPlotSettingsTab(guiGraphics, contentY, contentEndY, mouseX, mouseY);
            case 1 -> renderNotificationsTab(guiGraphics, contentY, contentEndY, mouseX, mouseY);
            case 2 -> renderAccountTab(guiGraphics, contentY, contentEndY);
            default -> {}
        }

        guiGraphics.disableScissor();
        // Scroll-Indikator
        if (maxScroll > 0) {
            int scrollBarHeight = Math.max(20, CONTENT_HEIGHT * CONTENT_HEIGHT / (CONTENT_HEIGHT + maxScroll));
            int scrollBarY = contentY + (scrollOffset * (CONTENT_HEIGHT - scrollBarHeight) / maxScroll);
            guiGraphics.fill(leftPos + WIDTH - 8, contentY, leftPos + WIDTH - 5, contentEndY, 0x44FFFFFF);
            guiGraphics.fill(leftPos + WIDTH - 8, scrollBarY, leftPos + WIDTH - 5, scrollBarY + scrollBarHeight, 0xAAFFFFFF);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // TAB 1: PLOT-EINSTELLUNGEN
    // ═══════════════════════════════════════════════════════════════════════════

    private void renderPlotSettingsTab(GuiGraphics guiGraphics, int startY, int endY, int mouseX, int mouseY) {
        int y = startY - scrollOffset;
        int contentHeight = 0;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        String playerUUID = mc.player.getUUID().toString();

        // Aktueller Plot Check
        if (currentPlot == null) {
            guiGraphics.drawCenteredString(this.font, cachedNoPlot, leftPos + WIDTH / 2, y + 20, 0xAAAAAA);
            guiGraphics.drawCenteredString(this.font, cachedStandOnPlot, leftPos + WIDTH / 2, y + 35, 0x666666);
            maxScroll = 0;
            return;
        }

        boolean isOwner = playerUUID.equals(currentPlot.getOwnerUUID());
        String plotId = currentPlot.getPlotId();

        // Plot-Header
        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, "§6§l" + currentPlot.getPlotName(), leftPos + 15, y, 0xFFAA00);
        }
        y += 15;
        contentHeight += 15;

        if (!isOwner) {
            if (y >= startY - 10 && y < endY) {
                guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 25, 0x44AA0000);
                guiGraphics.drawString(this.font, cachedNotYourPlot, leftPos + 15, y + 8, 0xFF5555);
            }
            y += 30;  // NOPMD
            contentHeight += 30;
            maxScroll = Math.max(0, contentHeight - CONTENT_HEIGHT);
            return;
        }

        // ═══════════════════════════════════════════════════════════════════════════
        // VERKAUF / MIETE
        // ═══════════════════════════════════════════════════════════════════════════
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 8;
        contentHeight += 8;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedSaleRent, leftPos + 15, y, 0xFFAA00);
        }
        y += 15;
        contentHeight += 15;

        // Aktueller Status
        String saleStatus;
        if (currentPlot.isForSale()) {
            saleStatus = cachedForSale + " (" + de.rolandsw.schedulemc.util.MoneyFormat.formatNoDecimal(currentPlot.getSalePrice()) + ")";
        } else if (currentPlot.isForRent()) {
            if (currentPlot.isRented()) {
                saleStatus = cachedRented;
            } else {
                saleStatus = cachedToRent + " (" + net.minecraft.network.chat.Component.translatable("hud.plot.rent_per_day", de.rolandsw.schedulemc.util.MoneyText.of(currentPlot.getRentPricePerDay(), 0)).getString() + ")";
            }
        } else {
            saleStatus = cachedPrivate;
        }

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedStatus + saleStatus, leftPos + 15, y, 0xAAAAAA);
        }
        y += 12;
        contentHeight += 12;

        // ✅ INTERAKTIVE BUTTONS
        if (y >= startY - 30 && y < endY + 30) {
            int btnY = y;
            int btnWidth = WIDTH - 20;

            // "Zum Verkauf stellen" Button
            if (!currentPlot.isForSale()) {
                drawButton(guiGraphics, leftPos + 10, btnY, btnWidth, 18, cachedListForSale, 0x55FF55, mouseX, mouseY);
                clickableRegions.add(new ClickableRegion(leftPos + 10, btnY, leftPos + 10 + btnWidth, btnY + 18, () -> {
                    minecraft.setScreen(new InputDialogScreen(this, Component.translatable("gui.app.settings.sale_price").getString(), Component.translatable("gui.app.settings.enter_price").getString(),
                        InputDialogScreen.InputType.NUMBER, price -> {
                            PlotNetworkHandler.sendToServer(new PlotSalePacket(plotId, Double.parseDouble(price), PlotSalePacket.SaleType.SELL));
                        }));
                }));
                btnY += 20;
            }

            // "Zur Miete stellen" Button
            if (!currentPlot.isForRent()) {
                drawButton(guiGraphics, leftPos + 10, btnY, btnWidth, 18, cachedListForRent, 0xFF55FF, mouseX, mouseY);
                clickableRegions.add(new ClickableRegion(leftPos + 10, btnY, leftPos + 10 + btnWidth, btnY + 18, () -> {
                    minecraft.setScreen(new InputDialogScreen(this, Component.translatable("gui.app.settings.rent_price").getString(), Component.translatable("gui.app.settings.price_per_day").getString(),
                        InputDialogScreen.InputType.NUMBER, price -> {
                            PlotNetworkHandler.sendToServer(new PlotSalePacket(plotId, Double.parseDouble(price), PlotSalePacket.SaleType.RENT));
                        }));
                }));
                btnY += 20;
            }

            // "Angebot beenden" Button
            if (currentPlot.isForSale() || currentPlot.isForRent()) {
                drawButton(guiGraphics, leftPos + 10, btnY, btnWidth, 18, cachedEndOffer, 0xFF5555, mouseX, mouseY);
                clickableRegions.add(new ClickableRegion(leftPos + 10, btnY, leftPos + 10 + btnWidth, btnY + 18, () -> {
                    PlotNetworkHandler.sendToServer(new PlotSalePacket(plotId, 0, PlotSalePacket.SaleType.CANCEL));
                }));
                btnY += 20;
            }

            y = btnY;
        } else {
            y += 60; // Reserve space even when scrolled out of view
        }
        contentHeight += 60;

        // ═══════════════════════════════════════════════════════════════════════════
        // TRUSTED PLAYERS
        // ═══════════════════════════════════════════════════════════════════════════
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 8;
        contentHeight += 8;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedTrustedPlayers, leftPos + 15, y, 0x55FFFF);
        }
        y += 15;
        contentHeight += 15;

        // Zeige Trusted Players mit Remove-Buttons
        Set<String> trustedPlayers = currentPlot.getTrustedPlayers();
        if (trustedPlayers.isEmpty()) {
            if (y >= startY - 10 && y < endY) {
                guiGraphics.drawString(this.font, de.rolandsw.schedulemc.client.gui.theme.UiTheme.fit(this.font, cachedNoTrusted, WIDTH - 30), leftPos + 15, y, 0x666666);
            }
            y += 12;
            contentHeight += 12;
        } else {
            for (String trusted : trustedPlayers) {
                if (y >= startY - 30 && y < endY + 30) {
                    guiGraphics.drawString(this.font, "§a● §f" + currentPlot.getTrustedName(trusted), leftPos + 20, y, 0xFFFFFF);

                    // ✅ Remove button
                    int btnX = leftPos + WIDTH - 50;
                    drawButton(guiGraphics, btnX, y - 2, 40, 12, "§c×", 0xFF5555, mouseX, mouseY);
                    String trustedName = trusted;
                    clickableRegions.add(new ClickableRegion(btnX, y - 2, btnX + 40, y + 10, () -> {
                        PlotNetworkHandler.sendToServer(new PlotTrustPacket(plotId, trustedName, PlotTrustPacket.TrustAction.REMOVE));
                    }));
                }
                y += 13;
                contentHeight += 13;
            }
        }

        // ✅ "Add player" Button
        if (y >= startY - 30 && y < endY + 30) {
            drawButton(guiGraphics, leftPos + 10, y + 5, WIDTH - 20, 18, cachedAddPlayer, 0x55FFFF, mouseX, mouseY);
            clickableRegions.add(new ClickableRegion(leftPos + 10, y + 5, leftPos + WIDTH - 10, y + 23, () -> {
                minecraft.setScreen(new InputDialogScreen(this, Component.translatable("gui.app.settings.trust_player").getString(), Component.translatable("gui.app.settings.enter_username").getString(),
                    InputDialogScreen.InputType.TEXT, playerName -> {
                        PlotNetworkHandler.sendToServer(new PlotTrustPacket(plotId, playerName, PlotTrustPacket.TrustAction.ADD));
                    }).limit(16));
            }));
        }
        y += 30;
        contentHeight += 30;

        // ═══════════════════════════════════════════════════════════════════════════
        // PLOT UMBENENNEN
        // ═══════════════════════════════════════════════════════════════════════════
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 8;
        contentHeight += 8;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedPlotName, leftPos + 15, y, 0xFF55FF);
        }
        y += 15;
        contentHeight += 15;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, de.rolandsw.schedulemc.client.gui.theme.UiTheme.fit(this.font, cachedCurrent + currentPlot.getPlotName(), WIDTH - 30), leftPos + 15, y, 0xFFFFFF);
        }
        y += 12;
        contentHeight += 12;

        // ✅ "Umbenennen" Button
        if (y >= startY - 30 && y < endY + 30) {
            drawButton(guiGraphics, leftPos + 10, y + 3, WIDTH - 20, 18, cachedRename, 0xFFAA00, mouseX, mouseY);
            clickableRegions.add(new ClickableRegion(leftPos + 10, y + 3, leftPos + WIDTH - 10, y + 21, () -> {
                minecraft.setScreen(new InputDialogScreen(this, Component.translatable("gui.app.settings.rename_plot").getString(), Component.translatable("gui.app.settings.enter_new_name").getString(),
                    InputDialogScreen.InputType.TEXT, newName -> {
                        PlotNetworkHandler.sendToServer(new PlotRenamePacket(plotId, newName));
                    }).limit(32));
            }));
        }
        y += 25;
        contentHeight += 25;

        // ═══════════════════════════════════════════════════════════════════════════
        // PLOT BESCHREIBUNG
        // ═══════════════════════════════════════════════════════════════════════════
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 8;
        contentHeight += 8;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedDescription, leftPos + 15, y, 0xFFAA00);
        }
        y += 15;
        contentHeight += 15;

        String desc = currentPlot.getDescription();
        if (desc != null && !desc.isEmpty()) {
            if (y >= startY - 10 && y < endY) {
                guiGraphics.drawString(this.font, de.rolandsw.schedulemc.client.gui.theme.UiTheme.fit(this.font, "§7" + desc, WIDTH - 30), leftPos + 15, y, 0xAAAAAA);
            }
            y += 12;
            contentHeight += 12;
        } else {
            if (y >= startY - 10 && y < endY) {
                guiGraphics.drawString(this.font, cachedNoDescription, leftPos + 15, y, 0x666666);
            }
            y += 12;
            contentHeight += 12;
        }

        // ✅ "Change description" Button
        if (y >= startY - 30 && y < endY + 30) {
            drawButton(guiGraphics, leftPos + 10, y + 3, WIDTH - 20, 18, cachedChangeDescription, 0x55FF55, mouseX, mouseY);
            clickableRegions.add(new ClickableRegion(leftPos + 10, y + 3, leftPos + WIDTH - 10, y + 21, () -> {
                minecraft.setScreen(new InputDialogScreen(this, Component.translatable("gui.app.settings.description_label").getString(), Component.translatable("gui.app.settings.enter_description").getString(),
                    InputDialogScreen.InputType.TEXT, description -> {
                        PlotNetworkHandler.sendToServer(new PlotDescriptionPacket(plotId, description));
                    }).limit(16));
            }));
        }
        y += 30;
        contentHeight += 30;

        // ═══════════════════════════════════════════════════════════════════════════
        // PLOT AUFGEBEN
        // ═══════════════════════════════════════════════════════════════════════════
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 8;
        contentHeight += 8;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedAbandonPlot, leftPos + 15, y, 0xFF5555);
        }
        y += 15;
        contentHeight += 15;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 30, 0x44330000);
            guiGraphics.drawString(this.font, de.rolandsw.schedulemc.client.gui.theme.UiTheme.fit(this.font, cachedWarningIrreversible, WIDTH - 30), leftPos + 15, y + 5, 0x666666);
            guiGraphics.drawString(this.font, de.rolandsw.schedulemc.client.gui.theme.UiTheme.fit(this.font, cachedReturnedToServer, WIDTH - 30), leftPos + 15, y + 15, 0x666666);
        }
        y += 35;
        contentHeight += 35;

        // ✅ "Plot aufgeben" Button (ROT)
        if (y >= startY - 30 && y < endY + 30) {
            drawButton(guiGraphics, leftPos + 10, y, WIDTH - 20, 18, cachedAbandonButton, 0xFF5555, mouseX, mouseY);
            clickableRegions.add(new ClickableRegion(leftPos + 10, y, leftPos + WIDTH - 10, y + 18, () -> {
                minecraft.setScreen(new ConfirmDialogScreen(this, Component.translatable("gui.app.settings.confirm_abandon").getString(),
                    Component.translatable("gui.app.settings.confirm_message").getString(),
                    Component.translatable("gui.app.settings.returned_warning").getString(),
                    () -> PlotNetworkHandler.sendToServer(new PlotAbandonPacket(plotId)),
                    null));
            }));
        }
        y += 25;  // NOPMD
        contentHeight += 25;

        maxScroll = Math.max(0, contentHeight - CONTENT_HEIGHT);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // TAB 2: BENACHRICHTIGUNGEN
    // ═══════════════════════════════════════════════════════════════════════════

    private void renderNotificationsTab(GuiGraphics guiGraphics, int startY, int endY, int _mouseX, int _mouseY) {
        sliderRegions.clear(); // Clear slider regions before re-rendering
        int y = startY - scrollOffset;
        int contentHeight = 0;

        // ═══════════════════════════════════════════════════════════════════════════
        // UTILITY-WARNUNGEN
        // ═══════════════════════════════════════════════════════════════════════════
        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedUtilityWarnings, leftPos + 15, y, 0xFFAA00);
        }
        y += 18;
        contentHeight += 18;

        // ✅ An/Aus Toggle (Checkbox)
        if (y >= startY - 30 && y < endY + 30) {
            String checkBox = utilityWarningsEnabled ? "§a[✓]" : "§7[ ]";
            guiGraphics.drawString(this.font, checkBox + cachedUtilityWarningsEnabled, leftPos + 15, y, 0xFFFFFF);

            clickableRegions.add(new ClickableRegion(leftPos + 15, y - 2, leftPos + WIDTH - 10, y + 10, () -> {
                utilityWarningsEnabled = !utilityWarningsEnabled;
                saveSettings(); // Sende Settings zum Server
            }));
        }
        y += 15;
        contentHeight += 15;

        // Info über Warnungen
        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, de.rolandsw.schedulemc.client.gui.theme.UiTheme.fit(this.font, cachedWarningsInfo1, WIDTH - 30), leftPos + 15, y, 0x666666);
        }
        y += 11;
        contentHeight += 11;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, de.rolandsw.schedulemc.client.gui.theme.UiTheme.fit(this.font, cachedWarningsInfo2, WIDTH - 30), leftPos + 15, y, 0x666666);
        }
        y += 18;
        contentHeight += 18;

        // ═══════════════════════════════════════════════════════════════════════════
        // SCHWELLENWERTE
        // ═══════════════════════════════════════════════════════════════════════════
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 10;
        contentHeight += 10;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedThresholds, leftPos + 15, y, 0x55FFFF);
        }
        y += 18;
        contentHeight += 18;

        // Strom-Schwellenwert
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 30, 0x33333333);
            guiGraphics.drawString(this.font, cachedPowerWarning, leftPos + 15, y + 4, 0xFFAA00);
            if (electricityWarningThreshold != lastElecThreshold) {
                lastElecThreshold = electricityWarningThreshold;
                cachedElecThresholdStr = "§f" + String.format("%.0f", electricityWarningThreshold) + cachedKwh;
            }
            guiGraphics.drawString(this.font, cachedElecThresholdStr, leftPos + 130, y + 4, 0xFFFFFF);

            // Mini-Balken (Interaktiv!)
            int barWidth = WIDTH - 40;
            int filledWidth = (int) ((electricityWarningThreshold / 500.0) * barWidth);
            int barX = leftPos + 15;
            int barY = y + 18;

            guiGraphics.fill(barX, barY, barX + barWidth, barY + 6, 0x44666666);
            guiGraphics.fill(barX, barY, barX + filledWidth, barY + 6, 0xAAFFAA00);

            // Registriere Slider (0-500 kWh)
            sliderRegions.add(new SliderRegion(barX, barY, barWidth, 0, 500,
                value -> {
                    electricityWarningThreshold = value;
                    saveSettings(); // Sende Settings zum Server
                }));
        }
        y += 35;
        contentHeight += 35;

        // Wasser-Schwellenwert
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 30, 0x33333333);
            guiGraphics.drawString(this.font, cachedWaterWarning, leftPos + 15, y + 4, 0x55AAFF);
            if (waterWarningThreshold != lastWaterThreshold) {
                lastWaterThreshold = waterWarningThreshold;
                cachedWaterThresholdStr = "§f" + String.format("%.0f", waterWarningThreshold) + cachedLiters;
            }
            guiGraphics.drawString(this.font, cachedWaterThresholdStr, leftPos + 135, y + 4, 0xFFFFFF);

            // Mini-Balken (Interaktiv!)
            int barWidth = WIDTH - 40;
            int filledWidth = (int) ((waterWarningThreshold / 2000.0) * barWidth);
            int barX = leftPos + 15;
            int barY = y + 18;

            guiGraphics.fill(barX, barY, barX + barWidth, barY + 6, 0x44666666);
            guiGraphics.fill(barX, barY, barX + filledWidth, barY + 6, 0xAA55AAFF);

            // Registriere Slider (0-2000 L)
            sliderRegions.add(new SliderRegion(barX, barY, barWidth, 0, 2000,
                value -> {
                    waterWarningThreshold = value;
                    saveSettings(); // Sende Settings zum Server
                }));
        }
        y += 38;
        contentHeight += 38;

        // Info-Text
        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, de.rolandsw.schedulemc.client.gui.theme.UiTheme.fit(this.font, cachedThresholdInfo1, WIDTH - 30), leftPos + 15, y, 0x666666);
        }
        y += 11;
        contentHeight += 11;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, de.rolandsw.schedulemc.client.gui.theme.UiTheme.fit(this.font, cachedThresholdInfo2, WIDTH - 30), leftPos + 15, y, 0x666666);
        }
        y += 20;
        contentHeight += 20;

        // ═══════════════════════════════════════════════════════════════════════════
        // VERDÄCHTIGKEITS-HINWEIS
        // ═══════════════════════════════════════════════════════════════════════════
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 10;
        contentHeight += 10;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedPoliceHeat, leftPos + 15, y, 0xFF5555);
        }
        y += 15;
        contentHeight += 15;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 45, 0x44330000);
            guiGraphics.drawString(this.font, de.rolandsw.schedulemc.client.gui.theme.UiTheme.fit(this.font, cachedHeatInfo1, WIDTH - 30), leftPos + 15, y + 5, 0x666666);
            guiGraphics.drawString(this.font, de.rolandsw.schedulemc.client.gui.theme.UiTheme.fit(this.font, cachedHeatInfo2, WIDTH - 30), leftPos + 15, y + 15, 0x666666);
            guiGraphics.drawString(this.font, de.rolandsw.schedulemc.client.gui.theme.UiTheme.fit(this.font, cachedHeatThreshold, WIDTH - 30), leftPos + 15, y + 30, 0xAA5555);
        }
        y += 50;  // NOPMD
        contentHeight += 50;

        maxScroll = Math.max(0, contentHeight - CONTENT_HEIGHT);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // TAB 3: KONTO
    // ═══════════════════════════════════════════════════════════════════════════

    private void renderAccountTab(GuiGraphics guiGraphics, int startY, int endY) {
        int y = startY - scrollOffset;
        int contentHeight = 0;

        // ═══════════════════════════════════════════════════════════════════════════
        // KONTOSTAND
        // ═══════════════════════════════════════════════════════════════════════════
        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedBalance, leftPos + 15, y, 0xFFAA00);
        }
        y += 18;
        contentHeight += 18;

        // Großer Kontostand-Display
        if (y >= startY - 10 && y < endY) {
            // ✅ Lade echten Kontostand von EconomyManager
            double accountBalance = 0.0;
            if (minecraft.player != null) {
                accountBalance = de.rolandsw.schedulemc.economy.network.ClientBankDataCache.currentBalance(minecraft.player.getUUID());
            }

            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 50, 0x44228B22);
            guiGraphics.drawCenteredString(this.font, cachedAvailable, leftPos + WIDTH / 2, y + 8, 0xFFFFFF);

            // Großer Betrag (nur re-formatieren wenn Wert sich ändert)
            if (accountBalance != lastRenderedBalance) {
                lastRenderedBalance = accountBalance;
                cachedBalanceFormatted = "§a§l" + de.rolandsw.schedulemc.util.MoneyFormat.format(accountBalance);
            }
            guiGraphics.drawCenteredString(this.font, cachedBalanceFormatted, leftPos + WIDTH / 2, y + 25, 0x55FF55);

            guiGraphics.drawCenteredString(this.font, cachedBankName, leftPos + WIDTH / 2, y + 40, 0x666666);
        }
        y += 58;
        contentHeight += 58;

        // ═══════════════════════════════════════════════════════════════════════════
        // MONATLICHE KOSTEN ÜBERSICHT
        // ═══════════════════════════════════════════════════════════════════════════
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 10;
        contentHeight += 10;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedRunningCosts, leftPos + 15, y, 0xFFAA00);
        }
        y += 15;
        contentHeight += 15;

        // Berechne geschätzte monatliche Kosten
        double totalDailyElec = 0;
        double totalDailyWater = 0;

        for (PlotRegion plot : myPlots) {
            Optional<PlotUtilityData> dataOpt = PlotUtilityManager.getPlotData(plot.getPlotId());
            if (dataOpt.isPresent()) {
                PlotUtilityData data = dataOpt.get();
                totalDailyElec += data.get7DayAverageElectricity();
                totalDailyWater += data.get7DayAverageWater();
            }
        }

        double dailyCost = totalDailyElec * de.rolandsw.schedulemc.config.ModConfigHandler.COMMON.UTILITY_ELECTRICITY_PRICE_PER_KWH.get()
            + totalDailyWater * de.rolandsw.schedulemc.config.ModConfigHandler.COMMON.UTILITY_WATER_PRICE_PER_LITER.get();
        double weeklyCost = dailyCost * 7;
        double monthlyCost = dailyCost * 30;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 55, 0x33333333);

            // Nur re-formatieren wenn dailyCost sich geändert hat
            if (dailyCost != lastRenderedDailyCost) {
                lastRenderedDailyCost = dailyCost;
                cachedDailyCostStr = "§e" + de.rolandsw.schedulemc.util.MoneyFormat.format(dailyCost);
                cachedWeeklyCostStr = "§e" + de.rolandsw.schedulemc.util.MoneyFormat.format(weeklyCost);
                cachedMonthlyCostStr = "§e" + de.rolandsw.schedulemc.util.MoneyFormat.format(monthlyCost);
            }
            guiGraphics.drawString(this.font, cachedDaily, leftPos + 15, y + 5, 0xAAAAAA);
            guiGraphics.drawString(this.font, cachedDailyCostStr, leftPos + 100, y + 5, 0xFFAA00);

            guiGraphics.drawString(this.font, cachedWeekly, leftPos + 15, y + 18, 0xAAAAAA);
            guiGraphics.drawString(this.font, cachedWeeklyCostStr, leftPos + 100, y + 18, 0xFFAA00);

            guiGraphics.drawString(this.font, cachedMonthly, leftPos + 15, y + 31, 0xAAAAAA);
            guiGraphics.drawString(this.font, cachedMonthlyCostStr, leftPos + 100, y + 31, 0xFFAA00);

            // Reichweite - lade echten Kontostand
            double currentBalance = minecraft.player != null ? de.rolandsw.schedulemc.economy.network.ClientBankDataCache.currentBalance(minecraft.player.getUUID()) : 0.0;
            int daysUntilEmpty = dailyCost > 0 ? (int) (currentBalance / dailyCost) : 999;
            String rangeColor = daysUntilEmpty < 7 ? "§c" : (daysUntilEmpty < 30 ? "§e" : "§a");
            guiGraphics.drawString(this.font, cachedRange + rangeColor + daysUntilEmpty + cachedDays, leftPos + 15, y + 44, 0x888888);
        }
        y += 60;
        contentHeight += 60;

        // ═══════════════════════════════════════════════════════════════════════════
        // GRUNDSTÜCKE
        // ═══════════════════════════════════════════════════════════════════════════
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 10;
        contentHeight += 10;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedProperty, leftPos + 15, y, 0x55FFFF);
        }
        y += 15;
        contentHeight += 15;

        if (myPlots.isEmpty()) {
            if (y >= startY - 10 && y < endY) {
                guiGraphics.drawString(this.font, cachedNoProperties, leftPos + 15, y, 0x666666);
            }
            y += 12;
            contentHeight += 12;
        } else {
            if (y >= startY - 10 && y < endY) {
                guiGraphics.drawString(this.font, "§a" + myPlots.size() + cachedPropertiesCount, leftPos + 15, y, 0x55FF55);
            }
            y += 12;
            contentHeight += 12;

            // Liste der Grundstücke
            for (PlotRegion plot : myPlots) {
                if (y >= startY - 10 && y < endY) {
                    guiGraphics.drawString(this.font, "§7● " + plot.getPlotName(), leftPos + 20, y, 0xAAAAAA);
                }
                y += 11;
                contentHeight += 11;
            }
        }
        y += 10;
        contentHeight += 10;

        // ═══════════════════════════════════════════════════════════════════════════
        // HINWEIS
        // ═══════════════════════════════════════════════════════════════════════════
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 30, 0x33222222);
            guiGraphics.drawCenteredString(this.font, cachedEarnMoney, leftPos + WIDTH / 2, y + 5, 0x666666);
            guiGraphics.drawCenteredString(this.font, cachedSellProducts, leftPos + WIDTH / 2, y + 17, 0xAAAAAA);
        }
        y += 35;  // NOPMD
        contentHeight += 35;

        maxScroll = Math.max(0, contentHeight - CONTENT_HEIGHT);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // SCROLL HANDLING
    // ═══════════════════════════════════════════════════════════════════════════

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (maxScroll > 0) {
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - delta * SCROLL_SPEED));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) { // Left click
            // Check sliders first
            for (SliderRegion slider : sliderRegions) {
                if (mouseY >= topPos + 55 && mouseY < topPos + HEIGHT - 29 && slider.contains((int) mouseX, (int) mouseY)) {
                    double newValue = slider.getValue((int) mouseX);
                    slider.onValueChange.accept(newValue);
                    return true;
                }
            }

            // Then check regular clickable regions
            for (ClickableRegion region : clickableRegions) {
                if (mouseY >= topPos + 55 && mouseY < topPos + HEIGHT - 29 && region.contains((int) mouseX, (int) mouseY)) {
                    region.onClick.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 264 || keyCode == 265) { // NOPMD
            return true;
        }

        // Block E key (inventory key - 69) from closing the screen
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers); // Block E key (GLFW_KEY_E)
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /**
     * Sendet aktuelle Einstellungen zum Server zum persistenten Speichern
     */
    private void saveSettings() {
        // Sende zum Server
        PlayerSettingsNetworkHandler.sendToServer(
            new PlayerSettingsPacket(
                utilityWarningsEnabled,
                electricityWarningThreshold,
                waterWarningThreshold
            )
        );

        // Aktualisiere auch lokal den Client-Cache
        ClientPlayerSettings.utilityWarningsEnabled = utilityWarningsEnabled;
        ClientPlayerSettings.electricityThreshold = electricityWarningThreshold;
        ClientPlayerSettings.waterThreshold = waterWarningThreshold;
    }

    // Helper method to draw a button-like region
    private void drawButton(GuiGraphics guiGraphics, int x, int y, int width, int height,
                           String text, int color, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
        guiGraphics.fill(x, y, x + width, y + height, hovered ? 0xFF4A90E2 : 0xFF333333);
        guiGraphics.fill(x, y, x + width, y + 1, 0xFF555555);
        guiGraphics.fill(x, y + height - 1, x + width, y + height, 0xFF111111);
        guiGraphics.drawCenteredString(this.font, text, x + width / 2, y + (height - 8) / 2, hovered ? 0xFFFFFF : color);
    }
}
