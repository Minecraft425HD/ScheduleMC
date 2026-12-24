package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.client.screen.phone.PhoneScreen;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.economy.CreditLoan;
import de.rolandsw.schedulemc.economy.RecurringPaymentInterval;
import de.rolandsw.schedulemc.economy.Transaction;
import de.rolandsw.schedulemc.economy.network.ClientBankDataCache;
import de.rolandsw.schedulemc.economy.network.RequestBankDataPacket;
import de.rolandsw.schedulemc.npc.network.BankTransferPacket;
import de.rolandsw.schedulemc.npc.network.CreateRecurringPaymentPacket;
import de.rolandsw.schedulemc.npc.network.DeleteRecurringPaymentPacket;
import de.rolandsw.schedulemc.npc.network.PauseRecurringPaymentPacket;
import de.rolandsw.schedulemc.npc.network.ResumeRecurringPaymentPacket;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;

/**
 * Bank-App - Kontoverwaltung auf dem Smartphone
 *
 * Features:
 * - Kontostand anzeigen
 * - Überweisungen tätigen
 * - Transaktionshistorie anzeigen
 * - Finanzstatistiken
 */
@OnlyIn(Dist.CLIENT)
public class BankAppScreen extends Screen {

    private final Screen parentScreen;
    private static final int WIDTH = 240;
    private static final int HEIGHT = 232;
    private static final int MARGIN_TOP = 5;

    // Tab-System
    private int currentTab = 0;
    private boolean recurringForm;
    private static final int TAB_HEIGHT = 22;
    // Tab widths: Account (45), History (45), Transfer (56), Recurring (76)
    private static final int[] TAB_WIDTHS = {42, 52, 50, 64};

    // PERFORMANCE: Tab-Namen einmal cachen statt 4x Component.translatable().getString() pro Aufruf
    private String[] cachedTabNames;

    // PERFORMANCE: Gecachte Render-Strings die sich nur bei refreshData() ändern
    private String cachedBalanceStr;
    private String cachedIncomeStr;
    private String cachedExpenseStr;
    private String cachedNetStr;
    private String cachedNetColor;
    private String cachedTitleStr;
    private String cachedBalanceTitleStr;
    private String cachedBalanceStatusStr;
    private String cachedStatisticsStr;
    private String cachedIncomeLabel;
    private String cachedExpenseLabel;
    private String cachedNetLabel;
    private String cachedAvailableLabel;
    private String cachedRecipientLabel;
    private String cachedAmountLabel;
    private String cachedTransferInfoStr;

    private String[] getTabNames() {
        return cachedTabNames;
    }

    // Click areas of the pause/resume/delete buttons of the standing order list (rebuilt every frame)
    private record RecurringAction(int x1, int y1, int x2, int y2, String paymentId, int action) {}
    private final java.util.List<RecurringAction> recurringActions = new java.util.ArrayList<>();
    private int recurringListTop;
    private int lastMouseX;
    private int lastMouseY;
    private int recurringListBottom;

    // Scrolling
    private int scrollOffset = 0;
    private int maxScroll = 0;
    private static final int SCROLL_SPEED = 15;
    private static final int CONTENT_HEIGHT = HEIGHT - 84;

    private int leftPos;
    private int topPos;

    // Transfer Form
    private EditBox transferRecipientBox;
    private EditBox transferAmountBox;
    private String transferMessage = "";
    private int transferMessageColor = 0xFFFFFF;

    // Recurring Payment Form
    private EditBox recurringRecipientBox;
    private EditBox recurringAmountBox;
    private Button recurringIntervalButton;
    private RecurringPaymentInterval selectedInterval = RecurringPaymentInterval.MONTHLY;

    // Cached Data
    private double balance = 0.0;
    private List<Transaction> recentTransactions = List.of();
    private double totalIncome = 0.0;
    private double totalExpenses = 0.0;

    /** Timestamp of last known cache update - used to detect server responses */
    private long lastKnownCacheUpdate = 0;
    /** Pre-formatted transaction strings (statt String.format() + substring() pro Frame pro Transaktion) */
    private String[] cachedTxAmountStrings = new String[0];
    private String[] cachedTxDescStrings = new String[0];

    public BankAppScreen(Screen parent) {
        super(Component.translatable("gui.app.bank.title"));
        this.parentScreen = parent;
    }

    @Override
    protected void init() {
        super.init();

        this.leftPos = (this.width - WIDTH) / 2;
        this.topPos = PhoneScreen.top(this.height);

        // PERFORMANCE: Tab-Namen und statische Labels einmal cachen
        this.cachedTabNames = new String[] {
            Component.translatable("gui.app.bank.tab.account").getString(),
            Component.translatable("gui.app.bank.tab.history").getString(),
            Component.translatable("gui.app.bank.tab.transfer").getString(),
            Component.translatable("gui.app.bank.tab.recurring").getString()
        };
        this.cachedTitleStr = Component.translatable("gui.app.bank.title").getString();
        this.cachedBalanceTitleStr = Component.translatable("gui.app.bank.balance_title").getString();
        this.cachedStatisticsStr = Component.translatable("gui.app.bank.statistics").getString();
        this.cachedIncomeLabel = Component.translatable("gui.app.bank.income").getString();
        this.cachedExpenseLabel = Component.translatable("gui.app.bank.expenses").getString();
        this.cachedNetLabel = Component.translatable("gui.app.bank.balance_calc").getString();
        this.cachedAvailableLabel = Component.translatable("gui.app.bank.available").getString();
        this.cachedRecipientLabel = Component.translatable("gui.app.bank.recipient_name").getString();
        this.cachedAmountLabel = Component.translatable("gui.app.bank.amount_label").getString();
        this.cachedTransferInfoStr = Component.translatable("gui.app.bank.transfer_info").getString();

        // Cache data
        refreshData();

        // Tab-Buttons mit individuellen Breiten
        int currentX = leftPos + 5;
        for (int i = 0; i < getTabNames().length; i++) {
            final int tabIndex = i;
            UiButton tab = addRenderableWidget(new UiButton(currentX, topPos + 28, TAB_WIDTHS[i] - 2, TAB_HEIGHT, Component.literal(getTabNames()[i]),
                button -> {
                    currentTab = tabIndex;
                    scrollOffset = 0;
                    transferMessage = "";
                    refreshData();
                    clearWidgets();
                    init();
                }, UiButton.Style.TAB));
            tab.setSelected(i == currentTab);
            currentX += TAB_WIDTHS[i];
        }

        // Transfer Form (nur in Tab 2)
        if (currentTab == 2) {
            int formY = topPos + 78;

            // Empfänger
            transferRecipientBox = new EditBox(this.font, leftPos + 15, formY, WIDTH - 30, 18, Component.translatable("message.bank.recipient"));
            transferRecipientBox.setMaxLength(16);
            transferRecipientBox.setHint(Component.translatable("gui.bank.player_name_hint"));
            addRenderableWidget(transferRecipientBox);

            // Betrag
            transferAmountBox = new EditBox(this.font, leftPos + 15, formY + 38, WIDTH - 30, 18, Component.translatable("gui.common.amount"));
            transferAmountBox.setMaxLength(10);
            transferAmountBox.setHint(Component.translatable("gui.common.amount_euro"));
            addRenderableWidget(transferAmountBox);

            // Senden-Button
            addRenderableWidget(new UiButton(leftPos + 15, formY + 67, WIDTH - 30, 20, Component.translatable("gui.bank.transfer_button"), button -> {
                performTransfer();
            }, UiButton.Style.NORMAL));
        }

        // Recurring Payment Form (nur in Tab 3)
        if (currentTab == 3) {
            addRenderableWidget(new UiButton(leftPos + 80, topPos + HEIGHT - 23, 62, 18,
                Component.translatable(recurringForm ? "gui.app.bank.show_list" : "gui.app.bank.show_form"), button -> {
                    recurringForm = !recurringForm;
                    scrollOffset = 0;
                    transferMessage = "";
                    clearWidgets();
                    init();
                }, UiButton.Style.PRIMARY));
        }
        if (currentTab == 3 && recurringForm) {
            int contentY = topPos + 55;  // Gleich wie render()

            // Empfänger (Label bei contentY + 25, Box bei contentY + 37)
            recurringRecipientBox = new EditBox(this.font, leftPos + 15, contentY + 37, WIDTH - 30, 18, Component.translatable("message.bank.recipient"));
            recurringRecipientBox.setMaxLength(16);
            recurringRecipientBox.setHint(Component.translatable("gui.bank.player_name_hint"));
            addRenderableWidget(recurringRecipientBox);

            // Betrag (Label bei contentY + 59, Box bei contentY + 71)
            recurringAmountBox = new EditBox(this.font, leftPos + 15, contentY + 71, WIDTH - 30, 18, Component.translatable("gui.common.amount"));
            recurringAmountBox.setMaxLength(10);
            recurringAmountBox.setHint(Component.translatable("gui.common.amount_euro"));
            addRenderableWidget(recurringAmountBox);

            // Intervall-Button (Label bei contentY + 93, Button bei contentY + 105)
            recurringIntervalButton = addRenderableWidget(new UiButton(leftPos + 15, contentY + 105, WIDTH - 30, 18, Component.literal(selectedInterval.getDisplayName()),
                button -> {
                    selectedInterval = selectedInterval.next();
                    recurringIntervalButton.setMessage(Component.literal(selectedInterval.getDisplayName()));
                }, UiButton.Style.NORMAL));

            // Erstellen-Button (bei contentY + 127)
            addRenderableWidget(new UiButton(leftPos + 15, contentY + 127, WIDTH - 30, 20, Component.translatable("gui.bank.create_standing_order"), button -> {
                performCreateRecurringPayment();
            }, UiButton.Style.NORMAL));
        }

        // Zurück-Button
        addRenderableWidget(new UiButton(leftPos + 8, topPos + HEIGHT - 23, 70, 18, Component.translatable("gui.common.back"), button -> {
            if (minecraft != null) {
                minecraft.setScreen(parentScreen);
            }
        }, UiButton.Style.NORMAL));

        // Refresh-Button
        addRenderableWidget(new UiButton(leftPos + WIDTH - 98, topPos + HEIGHT - 23, 90, 18, Component.translatable("gui.common.refresh"), button -> {
            refreshData();
            transferMessage = Component.translatable("message.bank.data_refreshed").getString();
            transferMessageColor = 0x55FF55;
        }, UiButton.Style.NORMAL));
    }

    /**
     * Sends a data request to the server and reads current cache
     */
    private void refreshData() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // Request latest data from server
        NPCNetworkHandler.INSTANCE.sendToServer(new RequestBankDataPacket());

        // Record current cache timestamp so tick() can detect server response
        lastKnownCacheUpdate = ClientBankDataCache.getLastUpdateTime();

        // Read currently available data (will be refreshed automatically when server responds)
        updateCachedData();
    }

    /**
     * Re-reads data from ClientBankDataCache and updates all cached display strings
     */
    private void updateCachedData() {
        balance = ClientBankDataCache.getBalance();
        recentTransactions = ClientBankDataCache.getTransactions();
        totalIncome = ClientBankDataCache.getTotalIncome();
        totalExpenses = ClientBankDataCache.getTotalExpenses();

        // Pre-format transaction strings (statt String.format() + substring() pro Frame)
        int txSize = recentTransactions.size();
        cachedTxAmountStrings = new String[txSize];
        cachedTxDescStrings = new String[txSize];
        for (int i = 0; i < txSize; i++) {
            Transaction tx = recentTransactions.get(i);
            String amountColor = tx.getAmount() > 0 ? "§a" : "§c";
            cachedTxAmountStrings[i] = amountColor + de.rolandsw.schedulemc.util.MoneyFormat.format(Math.abs(tx.getAmount()));
            String desc = de.rolandsw.schedulemc.util.StoredText.read(tx.getDescription()).getString();
            if (desc != null && !desc.isEmpty() && desc.length() > 20) {
                desc = desc.substring(0, 17) + "...";
            }
            cachedTxDescStrings[i] = "§8" + (desc != null ? desc : "");
        }

        // PERFORMANCE: Formatierte Strings einmal berechnen statt pro Frame
        cachedBalanceStr = "\u00a76\u00a7l" + de.rolandsw.schedulemc.util.MoneyFormat.format(balance);
        cachedIncomeStr = "\u00a7f+" + de.rolandsw.schedulemc.util.MoneyFormat.format(totalIncome);
        cachedExpenseStr = "\u00a7f-" + de.rolandsw.schedulemc.util.MoneyFormat.format(totalExpenses);
        double net = totalIncome - totalExpenses;
        cachedNetColor = net >= 0 ? "\u00a7a" : "\u00a7c";
        cachedNetStr = cachedNetColor + de.rolandsw.schedulemc.util.MoneyFormat.format(net);
        cachedBalanceStatusStr = balance >= 0
            ? ("\u00a7a" + (cachedBalanceTitleStr != null ? Component.translatable("gui.app.bank.balance_positive").getString() : ""))
            : ("\u00a7c" + (cachedBalanceTitleStr != null ? Component.translatable("gui.app.bank.balance_overdraft").getString() : ""));
    }

    /**
     * Führt Überweisung aus
     */
    private void performTransfer() {
        if (transferRecipientBox == null || transferAmountBox == null) {
            return;
        }

        String recipient = transferRecipientBox.getValue().trim();
        String amountStr = transferAmountBox.getValue().trim();

        // Validierung
        if (recipient.isEmpty()) {
            transferMessage = Component.translatable("message.bank.enter_recipient").getString();
            transferMessageColor = 0xFF5555;
            return;
        }

        if (amountStr.isEmpty()) {
            transferMessage = Component.translatable("message.bank.enter_amount").getString();
            transferMessageColor = 0xFF5555;
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            transferMessage = Component.translatable("message.bank.invalid_amount").getString();
            transferMessageColor = 0xFF5555;
            return;
        }

        if (amount <= 0) {
            transferMessage = Component.translatable("message.bank.amount_positive").getString();
            transferMessageColor = 0xFF5555;
            return;
        }

        if (amount > balance) {
            transferMessage = Component.translatable("message.bank.insufficient_funds").getString();
            transferMessageColor = 0xFF5555;
            return;
        }

        // Sende Überweisung an Server
        NPCNetworkHandler.sendToServer(new BankTransferPacket(recipient, amount));

        // Lokale Bestätigung (Server sendet detaillierte Nachricht)
        transferMessage = Component.translatable("message.bank.transfer_processing", recipient, de.rolandsw.schedulemc.util.MoneyText.number(amount, 2)).getString();
        transferMessageColor = 0x55FF55;

        // Felder leeren
        transferRecipientBox.setValue("");
        transferAmountBox.setValue("");

        // Daten aktualisieren nach kurzer Verzögerung
        refreshData();
    }

    /**
     * Erstellt Dauerauftrag
     */
    private void performCreateRecurringPayment() {
        if (recurringRecipientBox == null || recurringAmountBox == null) {
            return;
        }

        String recipient = recurringRecipientBox.getValue().trim();
        String amountStr = recurringAmountBox.getValue().trim();

        // Validierung: Empfänger
        if (recipient.isEmpty()) {
            transferMessage = Component.translatable("message.bank.enter_recipient").getString();
            transferMessageColor = 0xFF5555;
            return;
        }

        // Validierung: Betrag
        if (amountStr.isEmpty()) {
            transferMessage = Component.translatable("message.bank.enter_amount").getString();
            transferMessageColor = 0xFF5555;
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            transferMessage = Component.translatable("message.bank.invalid_amount").getString();
            transferMessageColor = 0xFF5555;
            return;
        }

        if (amount <= 0) {
            transferMessage = Component.translatable("message.bank.amount_positive").getString();
            transferMessageColor = 0xFF5555;
            return;
        }

        // Sende Packet an Server
        NPCNetworkHandler.sendToServer(new CreateRecurringPaymentPacket(recipient, amount, selectedInterval));

        // Erfolgs-Nachricht
        transferMessage = Component.translatable("message.bank.recurring_created",
            recipient, amount, selectedInterval.getDisplayName().toLowerCase()).getString();
        transferMessageColor = 0x55FF55;

        // Felder leeren
        recurringRecipientBox.setValue("");
        recurringAmountBox.setValue("");
    }

    @Override
    public void tick() {
        super.tick();
        // Check if the server has sent updated bank data since our last request
        long cacheTime = ClientBankDataCache.getLastUpdateTime();
        if (cacheTime > lastKnownCacheUpdate) {
            lastKnownCacheUpdate = cacheTime;
            updateCachedData();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        renderBackground(guiGraphics);

        PhoneScreen.chrome(guiGraphics, this.font, leftPos, topPos, cachedTitleStr);

        // Content-Bereich
        int contentY = topPos + 55;
        int contentEndY = topPos + HEIGHT - 29;

        // Render Tab-Content
        guiGraphics.enableScissor(leftPos, contentY, leftPos + WIDTH, contentEndY);
        switch (currentTab) {
            case 0 -> renderAccountTab(guiGraphics, contentY, contentEndY);
            case 1 -> renderHistoryTab(guiGraphics, contentY, contentEndY);
            case 2 -> renderTransferTab(guiGraphics, contentY, contentEndY);
            case 3 -> renderRecurringTab(guiGraphics, contentY, contentEndY);
            default -> {}
        }
        guiGraphics.disableScissor();

        // Scroll-Indikator (nicht in Tab 2)
        if (maxScroll > 0 && currentTab != 2) {
            int scrollBarHeight = Math.max(20, CONTENT_HEIGHT * CONTENT_HEIGHT / (CONTENT_HEIGHT + maxScroll));
            int scrollBarY = contentY + (scrollOffset * (CONTENT_HEIGHT - scrollBarHeight) / maxScroll);
            guiGraphics.fill(leftPos + WIDTH - 8, contentY, leftPos + WIDTH - 5, contentEndY, 0x44FFFFFF);
            guiGraphics.fill(leftPos + WIDTH - 8, scrollBarY, leftPos + WIDTH - 5, scrollBarY + scrollBarHeight, 0xAAFFFFFF);
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    // ═══════════════════════════════════════════════════════════
    // TAB 1: KONTOSTAND
    // ═══════════════════════════════════════════════════════════

    private void renderAccountTab(GuiGraphics guiGraphics, int startY, int endY) {
        int y = startY - scrollOffset;
        int contentHeight = 0;

        // Balance-Box
        if (y >= startY - 60 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 55, 0x44228B22);

            guiGraphics.drawCenteredString(this.font, cachedBalanceTitleStr, leftPos + WIDTH / 2, y + 5, 0xFFFFFF);
            guiGraphics.drawCenteredString(this.font, cachedBalanceStr, leftPos + WIDTH / 2, y + 22, 0xFFAA00);
            guiGraphics.drawCenteredString(this.font, cachedBalanceStatusStr, leftPos + WIDTH / 2, y + 40, 0xFFFFFF);
        }
        y += 60;
        contentHeight += 60;

        // Statistiken
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 8;
        contentHeight += 8;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedStatisticsStr, leftPos + 15, y, 0xFFAA00);
        }
        y += 15;
        contentHeight += 15;

        // Einnahmen - PERFORMANCE: gecachte Strings
        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedIncomeLabel, leftPos + 15, y, 0x55FF55);
            guiGraphics.drawString(this.font, cachedIncomeStr, leftPos + 110, y, 0xFFFFFF);
        }
        y += 12;
        contentHeight += 12;

        // Ausgaben - PERFORMANCE: gecachte Strings
        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedExpenseLabel, leftPos + 15, y, 0xFF5555);
            guiGraphics.drawString(this.font, cachedExpenseStr, leftPos + 110, y, 0xFFFFFF);
        }
        y += 12;
        contentHeight += 12;

        // Bilanz - PERFORMANCE: gecachte Strings
        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, cachedNetLabel, leftPos + 15, y, 0xFFFFFF);
            guiGraphics.drawString(this.font, cachedNetStr, leftPos + 110, y, 0xFFFFFF);
        }
        y += 15;
        contentHeight += 15;

        // Info
        if (y >= startY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 8;
        contentHeight += 8;

        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawCenteredString(this.font, Component.translatable("gui.app.bank.transactions_count").getString() + recentTransactions.size(), leftPos + WIDTH / 2, y, 0xAAAAAA);
        }
        y += 12;  // NOPMD
        contentHeight += 12;

        maxScroll = Math.max(0, contentHeight - CONTENT_HEIGHT);
    }

    // ═══════════════════════════════════════════════════════════
    // TAB 2: TRANSAKTIONSHISTORIE
    // ═══════════════════════════════════════════════════════════

    private void renderHistoryTab(GuiGraphics guiGraphics, int startY, int endY) {
        int y = startY - scrollOffset;
        int contentHeight = 0;

        if (recentTransactions.isEmpty()) {
            guiGraphics.drawCenteredString(this.font, Component.translatable("gui.app.bank.no_transactions").getString(), leftPos + WIDTH / 2, y + 20, 0xAAAAAA);
            maxScroll = 0;
            return;
        }

        // Header
        if (y >= startY - 10 && y < endY) {
            guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.transactions_header", recentTransactions.size()).getString(), leftPos + 15, y, 0xFFAA00);
        }
        y += 15;
        contentHeight += 15;

        for (int txIdx = 0; txIdx < recentTransactions.size(); txIdx++) {
            Transaction tx = recentTransactions.get(txIdx);
            if (y >= startY - 40 && y < endY) {
                // Transaction-Box
                guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 35, 0x44333333);

                // Typ & Betrag (gecacht statt String.format() pro Frame)
                guiGraphics.drawString(this.font, "§f" + tx.getType().getDisplayName(), leftPos + 15, y + 3, 0xFFFFFF);
                if (txIdx < cachedTxAmountStrings.length) {
                    guiGraphics.drawString(this.font, cachedTxAmountStrings[txIdx], leftPos + 130, y + 3, 0xFFFFFF);
                }

                // Beschreibung (gecacht statt substring() pro Frame)
                if (txIdx < cachedTxDescStrings.length) {
                    guiGraphics.drawString(this.font, cachedTxDescStrings[txIdx], leftPos + 15, y + 14, 0x666666);
                }

                // Datum
                guiGraphics.drawString(this.font, "§7" + tx.getFormattedDate(), leftPos + 15, y + 25, 0x888888);
            }
            y += 40;
            contentHeight += 40;
        }

        maxScroll = Math.max(0, contentHeight - CONTENT_HEIGHT);
    }

    // ═══════════════════════════════════════════════════════════
    // TAB 3: ÜBERWEISUNG
    // ═══════════════════════════════════════════════════════════

    private void renderTransferTab(GuiGraphics guiGraphics, int startY, int _endY) {
        // PERFORMANCE: gecachte Strings
        guiGraphics.drawString(this.font, cachedAvailableLabel, leftPos + 15, startY, 0xAAAAAA);
        guiGraphics.drawString(this.font, cachedBalanceStr, leftPos + 110, startY, 0xFFAA00);

        guiGraphics.drawString(this.font, cachedRecipientLabel, leftPos + 15, startY + 13, 0xFFFFFF);
        guiGraphics.drawString(this.font, cachedAmountLabel, leftPos + 15, startY + 51, 0xFFFFFF);

        // Transfer-Message
        if (!transferMessage.isEmpty()) {
            // unter Knopf und Hinweis, umbrochen auf die Breite des Handys
            int messageY = startY + 130;
            for (var line : this.font.split(Component.literal(transferMessage), WIDTH - 24)) {
                guiGraphics.drawCenteredString(this.font, line, leftPos + WIDTH / 2, messageY, transferMessageColor);
                messageY += 11;
            }
        }

        // Info - PERFORMANCE: gecachter String
        guiGraphics.drawCenteredString(this.font, cachedTransferInfoStr, leftPos + WIDTH / 2, startY + 118, 0x666666);
    }

    // ═══════════════════════════════════════════════════════════
    // TAB 4: DAUERAUFTRÄGE
    // ═══════════════════════════════════════════════════════════

    private void renderRecurringTab(GuiGraphics guiGraphics, int startY, int endY) {
        // ═══════════════════════════════════════════════════════════
        // FIXED SECTION: Form (kein Scrolling, bleibt mit EditBoxes aligned)
        // ═══════════════════════════════════════════════════════════

        recurringActions.clear();
        // Überschrift
        guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.recurring_title"), leftPos + 15, startY, 0xFFAA00);

        // Limit-Anzeige (10er-Limit prüfen)
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            // Data comes from the server through ClientBankDataCache (works on dedicated servers, too)
            int maxPerPlayer = ModConfigHandler.COMMON.RECURRING_MAX_PER_PLAYER.get();

            // Kredit zählt auch als Dauerauftrag
            int creditCount = ClientBankDataCache.getActiveLoan() != null ? 1 : 0;
            int totalCount = ClientBankDataCache.getRecurringPayments().size() + creditCount;

            String limitStr = totalCount + "/" + maxPerPlayer;
            int limitColor = totalCount >= maxPerPlayer ? 0xFF5555 : 0x00AA00;
            guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.limit").getString() + limitStr, leftPos + WIDTH - 75, startY, limitColor, false);

            if (totalCount >= maxPerPlayer) {
                guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.max").getString(), leftPos + WIDTH - 75, startY + 10, 0xFF5555, false);
            }
        }

        if (recurringForm) {
        // Neuer Dauerauftrag Überschrift - an ihrer Stelle erscheint die Meldung, darunter ist kein Platz
        if (transferMessage.isEmpty()) {
            guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.new_recurring").getString(), leftPos + 15, startY + 10, 0xFFFFFF);
        } else {
            guiGraphics.drawString(this.font, UiTheme.fit(this.font, transferMessage, WIDTH - 30), leftPos + 15, startY + 10, transferMessageColor);
        }

        // Form Labels (direkt über den Input-Feldern - FIXED positions wie EditBoxes)
        guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.recipient_label").getString(), leftPos + 15, startY + 25, 0xAAAAAA);
        guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.amount_recurring_label").getString(), leftPos + 15, startY + 59, 0xAAAAAA);
        guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.interval_label").getString(), leftPos + 15, startY + 93, 0xAAAAAA);

        maxScroll = 0;
        return;
        }

        // ═══════════════════════════════════════════════════════════
        // SCROLLABLE SECTION: Liste (scrollt, wenn zu viele Einträge)
        // ═══════════════════════════════════════════════════════════

        int listStartY = startY + 14;  // Start der scrollbaren Liste
        recurringActions.clear();
        recurringListTop = listStartY - 15;
        recurringListBottom = endY;
        int y = listStartY - scrollOffset;
        int contentHeight = 0;

        // Trennlinie
        if (y >= listStartY - 10 && y < endY) {
            guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 1, 0x44FFFFFF);
        }
        y += 8;
        contentHeight += 8;

        // Aktive Daueraufträge Header
        if (y >= listStartY - 15 && y < endY) {
            guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.active_recurring").getString(), leftPos + 15, y, 0xFFFFFF);
        }
        y += 15;
        contentHeight += 15;

        // Liste anzeigen (wenn Server verfügbar)
        Minecraft mcList = Minecraft.getInstance();
        if (mcList.player != null) {
            java.util.List<ClientBankDataCache.RecurringPaymentData> payments = ClientBankDataCache.getRecurringPayments();
            ClientBankDataCache.CreditLoanData activeLoan = ClientBankDataCache.getActiveLoan();

            boolean hasAnyPayments = !payments.isEmpty() || activeLoan != null;

            if (!hasAnyPayments) {
                if (y >= listStartY - 15 && y < endY) {
                    guiGraphics.drawCenteredString(this.font, Component.translatable("gui.app.bank.no_recurring").getString(),
                        leftPos + WIDTH / 2, y, 0xAAAAAA);
                }
                y += 15;  // NOPMD
                contentHeight += 15;
            } else {
                // Kredit-Dauerauftrag ZUERST anzeigen (als spezielle Zahlung)
                if (activeLoan != null) {
                    if (y >= listStartY - 50 && y < endY) {
                        // Kredit-Box (besondere Hervorhebung)
                        guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 45, 0x44AA6600);

                        // Kredit-Symbol und Typ
                        guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.credit_title").getString(), leftPos + 15, y + 3, 0xFFAA00);
                        guiGraphics.drawString(this.font, "§f" + CreditLoan.CreditLoanType.valueOf(activeLoan.loanType).getDisplayName().getString(), leftPos + 80, y + 3, 0xFFFFFF);

                        // Tägliche Rate
                        String dailyStr = "§e" + de.rolandsw.schedulemc.util.MoneyFormat.format(activeLoan.dailyPayment);
                        guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.credit_daily").getString() + dailyStr, leftPos + 15, y + 15, 0xFFFFFF);

                        // Restbetrag und Fortschritt
                        String remainingStr = "§c" + de.rolandsw.schedulemc.util.MoneyFormat.format(activeLoan.remainingAmount);
                        guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.credit_remaining").getString() + remainingStr, leftPos + 15, y + 27, 0xFFFFFF);

                        // Fortschrittsbalken
                        int progress = activeLoan.totalAmount <= 0 ? 100
                            : (int) Math.max(0, Math.min(100, Math.round((1.0 - activeLoan.remainingAmount / activeLoan.totalAmount) * 100)));
                        int barWidth = 60;
                        int filledWidth = (barWidth * progress) / 100;
                        guiGraphics.fill(leftPos + 145, y + 28, leftPos + 145 + barWidth, y + 34, 0xFF333333);
                        guiGraphics.fill(leftPos + 145, y + 28, leftPos + 145 + filledWidth, y + 34, 0xFF00AA00);
                        guiGraphics.drawString(this.font, "§a" + progress + "%", leftPos + 148, y + 28, 0x55FF55, false);
                    }
                    y += 50;
                    contentHeight += 50;
                }
                // Zeige ALLE Daueraufträge mit vollständigen Informationen
                for (ClientBankDataCache.RecurringPaymentData payment : payments) {
                    if (y >= listStartY - 50 && y < endY) {
                        // Box für jeden Eintrag
                        guiGraphics.fill(leftPos + 10, y, leftPos + WIDTH - 10, y + 45, 0x44333333);

                        // Empfänger (voller Name wenn möglich)
                        String recipientStr = payment.recipientName;
                        if (recipientStr.length() > 22) {
                            recipientStr = recipientStr.substring(0, 19) + "...";
                        }
                        guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.payment_to").getString() + recipientStr, leftPos + 15, y + 3, 0xFFFFFF);

                        // Betrag
                        String amountStr = "§6" + de.rolandsw.schedulemc.util.MoneyFormat.format(payment.amount);
                        guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.payment_amount").getString() + amountStr, leftPos + 15, y + 15, 0xFFFFFF);

                        // Intervall
                        String intervalName = RecurringPaymentInterval.fromDays(payment.intervalDays).getDisplayName();
                        guiGraphics.drawString(this.font, Component.translatable("gui.app.bank.payment_interval").getString() + intervalName, leftPos + 15, y + 27, 0xFFFFFF);

                        // Status
                        String statusStr = payment.isActive ?
                            Component.translatable("gui.app.bank.payment_status_active").getString() :
                            Component.translatable("gui.app.bank.payment_status_paused").getString();
                        guiGraphics.drawString(this.font, statusStr, leftPos + 145, y + 27, 0xFFFFFF);

                        // Actions: pause/resume and delete
                        int bx = leftPos + WIDTH - 50;
                        drawRecurringButton(guiGraphics, bx, y + 3, payment.isActive ? "\u23F8" : "\u25B6", payment.paymentId, payment.isActive ? 0 : 1, y, endY);
                        drawRecurringButton(guiGraphics, bx + 20, y + 3, "\u2716", payment.paymentId, 2, y, endY);
                    }
                    y += 50;
                    contentHeight += 50;
                }
            }
        } else {
            if (y >= listStartY - 15 && y < endY) {
                guiGraphics.drawCenteredString(this.font, Component.translatable("gui.app.bank.no_recurring").getString(),
                    leftPos + WIDTH / 2, y, 0xAAAAAA);
            }
            y += 15;  // NOPMD
            contentHeight += 15;
        }

        // MaxScroll: Nur basierend auf dem sichtbaren Bereich der Liste
        int visibleListHeight = endY - listStartY;
        maxScroll = Math.max(0, contentHeight - visibleListHeight);
    }

    /** Draws a small button of a standing order row and remembers its click area (0 = pause, 1 = resume, 2 = delete). */
    private void drawRecurringButton(GuiGraphics g, int bx, int by, String label, String paymentId, int action, int rowY, int endY) {
        int w = 18;
        int h = 12;
        if (by < recurringListTop || by + h > endY) {
            return; // partly scrolled out - not clickable
        }
        int mx = lastMouseX;
        int my = lastMouseY;
        boolean hover = mx >= bx && mx < bx + w && my >= by && my < by + h;
        g.fill(bx, by, bx + w, by + h, hover ? 0xFF666666 : 0xFF3A3A3A);
        g.drawCenteredString(this.font, label, bx + w / 2, by + 2, action == 2 ? 0xFF5555 : 0xFFFFFF);
        recurringActions.add(new RecurringAction(bx, by, bx + w, by + h, paymentId, action));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (currentTab == 3 && button == 0) {
            for (RecurringAction a : recurringActions) {
                if (mouseX >= a.x1() && mouseX < a.x2() && mouseY >= a.y1() && mouseY < a.y2()) {
                    switch (a.action()) {
                        case 0 -> NPCNetworkHandler.sendToServer(new PauseRecurringPaymentPacket(a.paymentId()));
                        case 1 -> NPCNetworkHandler.sendToServer(new ResumeRecurringPaymentPacket(a.paymentId()));
                        default -> NPCNetworkHandler.sendToServer(new DeleteRecurringPaymentPacket(a.paymentId()));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    // ═══════════════════════════════════════════════════════════
    // SCROLL HANDLING
    // ═══════════════════════════════════════════════════════════

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (currentTab != 2 && maxScroll > 0) {
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - delta * SCROLL_SPEED));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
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
}
