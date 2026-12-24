package de.rolandsw.schedulemc.npc.client.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.economy.RecurringPaymentInterval;
import de.rolandsw.schedulemc.economy.Transaction;
import de.rolandsw.schedulemc.economy.network.ClientBankDataCache;
import de.rolandsw.schedulemc.economy.network.RequestBankDataPacket;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.menu.BankerMenu;
import de.rolandsw.schedulemc.npc.network.BankDepositPacket;
import de.rolandsw.schedulemc.npc.network.BankTransferPacket;
import de.rolandsw.schedulemc.npc.network.BankWithdrawPacket;
import de.rolandsw.schedulemc.npc.network.CreateRecurringPaymentPacket;
import de.rolandsw.schedulemc.npc.network.DeleteRecurringPaymentPacket;
import de.rolandsw.schedulemc.npc.network.PauseRecurringPaymentPacket;
import de.rolandsw.schedulemc.npc.network.ResumeRecurringPaymentPacket;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.client.gui.components.Tooltip;
import de.rolandsw.schedulemc.npc.network.SavingsDepositPacket;
import de.rolandsw.schedulemc.npc.network.SavingsWithdrawPacket;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import de.rolandsw.schedulemc.util.MoneyFormat;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;

/**
 * Vollständige Banker GUI mit 6-Tab-Navigation
 * FIXED: Verwendet ClientBankDataCache statt Server-seitige Manager
 *
 * Tab 1: Übersicht - Anzeige aller Konten
 * Tab 2: Girokonto - Einzahlen/Abheben für Girokonto
 * Tab 3: Sparkonto - Einzahlen/Abheben für Sparkonto
 * Tab 4: Überweisung - Transfer zwischen Spielern
 * Tab 5: Historie - Transaktionshistorie
 * Tab 6: Daueraufträge - Ständige Zahlungsaufträge
 */
@OnlyIn(Dist.CLIENT)
public class BankerScreen extends AbstractContainerScreen<BankerMenu> {

    /** The tabs take the left column, the content starts right of it. */
    private static final int CONTENT_X = 96;

    private enum Tab {
        OVERVIEW,
        CHECKING_ACCOUNT,
        SAVINGS_ACCOUNT,
        TRANSFER,
        HISTORY,
        RECURRING
    }

    private Tab currentTab = Tab.OVERVIEW;

    // Tab Buttons
    private Button overviewTabButton;
    private Button checkingAccountTabButton;
    private Button savingsAccountTabButton;
    private Button transferTabButton;
    private Button historyTabButton;
    private Button recurringTabButton;

    // Girokonto Tab Components
    private Button giroDepositButton;
    private Button giroWithdrawButton;
    private EditBox giroDepositAmountInput;
    private EditBox giroWithdrawAmountInput;

    // Sparkonto Tab Components
    private Button savingsDepositButton;
    private Button savingsWithdrawButton;
    private EditBox savingsDepositAmountInput;
    private EditBox savingsWithdrawAmountInput;
    private Button savingsForceWithdrawCheckbox;
    private boolean forceWithdrawEnabled = false;

    // Überweisung Tab Components
    private EditBox transferTargetInput;
    private EditBox transferAmountInput;
    private Button transferButton;

    // Historie Tab Components
    private int transactionScrollOffset = 0;

    // Daueraufträge Tab Components
    private EditBox recurringRecipientInput;
    private EditBox recurringAmountInput;
    private Button recurringIntervalButton;
    private Button recurringCreateButton;
    // Per-row actions of the standing order list (the list shows at most MAX_ROWS orders here)
    private static final int RECURRING_ROWS = 2;
    private final Button[] rowToggleButtons = new Button[RECURRING_ROWS];
    private final Button[] rowDeleteButtons = new Button[RECURRING_ROWS];
    private final String[] rowPaymentIds = new String[RECURRING_ROWS];
    private final boolean[] rowActive = new boolean[RECURRING_ROWS];
    private RecurringPaymentInterval selectedInterval = RecurringPaymentInterval.MONTHLY;

    // Close Button
    private Button closeButton;

    // PERFORMANCE: Cache static translatable strings
    private String cachedOverviewTitle;
    private String cachedCash;
    private String cachedCheckingBalance;
    private String cachedSavings;
    private String cachedTotal;
    private String cachedLoading;
    private String cachedCheckingTitle;
    private String cachedBalance;
    private String cachedCashBalance;
    private String cachedDepositFromCash;
    private String cachedWithdrawToCash;
    private String cachedLimit;
    private String cachedOverdrawnWarning;
    private String cachedGoingToPrison;
    private String cachedSavingsTitle;
    private String cachedDepositFromChecking;
    private String cachedWithdrawToChecking;
    private String cachedInterest;
    private String cachedMinimum;
    private String cachedLockPeriod;
    private String cachedTransferTitle;
    private String cachedRecipientName;
    private String cachedAmountLabel;
    private String cachedAvailableBalance;
    private String cachedDailyLimit;
    private String cachedHistoryTitle;
    private String cachedLoadingTransactions;
    private String cachedNoTransactions;
    private String cachedStandingOrdersTitle;
    private String cachedNewStandingOrder;
    private String cachedRecipient;
    private String cachedInterval;
    private String cachedMaxReached;
    private String cachedActiveOrders;
    private String cachedCreditPayment;
    private String cachedIntervalDaily;
    private String cachedNoStandingOrders;

    public BankerScreen(BankerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 370;
        this.imageHeight = 234;
    }

    @Override
    protected void init() {
        super.init();

        int x = leftPos + CONTENT_X;
        int y = topPos;

        // Request bank data from server
        NPCNetworkHandler.sendToServer(new RequestBankDataPacket());

        // Tabs in the left column
        overviewTabButton = addTab("gui.bank.tab_overview", Tab.OVERVIEW);
        checkingAccountTabButton = addTab("gui.bank.checking", Tab.CHECKING_ACCOUNT);
        savingsAccountTabButton = addTab("gui.bank.savings", Tab.SAVINGS_ACCOUNT);
        transferTabButton = addTab("gui.bank.tab_transfer", Tab.TRANSFER);
        historyTabButton = addTab("gui.bank.tab_history", Tab.HISTORY);
        recurringTabButton = addTab("gui.bank.standing_orders", Tab.RECURRING);

        // Girokonto Tab Components
        giroDepositAmountInput = new EditBox(this.font, x + 15, y + 100, 90, 18, Component.translatable("gui.common.amount"));
        giroDepositAmountInput.setMaxLength(10);
        giroDepositAmountInput.setValue("1000");
        addRenderableWidget(giroDepositAmountInput);

        giroDepositButton = addRenderableWidget(new UiButton(x + 110, y + 100, 95, 18, Component.translatable("gui.bank.deposit"),
            button -> {
            handleGiroDeposit();
            }, UiButton.Style.PRIMARY));

        giroWithdrawAmountInput = new EditBox(this.font, x + 15, y + 140, 90, 18, Component.translatable("gui.common.amount"));
        giroWithdrawAmountInput.setMaxLength(10);
        giroWithdrawAmountInput.setValue("500");
        addRenderableWidget(giroWithdrawAmountInput);

        giroWithdrawButton = addRenderableWidget(new UiButton(x + 110, y + 140, 95, 18, Component.translatable("gui.bank.withdraw"),
            button -> {
            handleGiroWithdraw();
            }, UiButton.Style.NORMAL));

        // Sparkonto Tab Components
        savingsDepositAmountInput = new EditBox(this.font, x + 15, y + 100, 90, 18, Component.translatable("gui.common.amount"));
        savingsDepositAmountInput.setMaxLength(10);
        savingsDepositAmountInput.setValue("1000");
        addRenderableWidget(savingsDepositAmountInput);

        savingsDepositButton = addRenderableWidget(new UiButton(x + 110, y + 100, 95, 18, Component.translatable("gui.bank.deposit"),
            button -> {
            handleSavingsDeposit();
            }, UiButton.Style.PRIMARY));

        savingsWithdrawAmountInput = new EditBox(this.font, x + 15, y + 140, 90, 18, Component.translatable("gui.common.amount"));
        savingsWithdrawAmountInput.setMaxLength(10);
        savingsWithdrawAmountInput.setValue("500");
        addRenderableWidget(savingsWithdrawAmountInput);

        savingsWithdrawButton = addRenderableWidget(new UiButton(x + 110, y + 140, 95, 18, Component.translatable("gui.bank.withdraw"),
            button -> {
            handleSavingsWithdraw();
            }, UiButton.Style.NORMAL));

        savingsForceWithdrawCheckbox = addRenderableWidget(new UiButton(x + 210, y + 140, 20, 18, Component.literal("[ ]"), button -> {
            forceWithdrawEnabled = !forceWithdrawEnabled;
            button.setMessage(Component.literal(forceWithdrawEnabled ? "[✓]" : "[ ]"));
        }, UiButton.Style.NORMAL));

        // Überweisung Tab Components
        transferTargetInput = new EditBox(this.font, x + 15, y + 70, 190, 18, Component.translatable("gui.common.player_name"));
        transferTargetInput.setMaxLength(16);
        transferTargetInput.setValue("");
        addRenderableWidget(transferTargetInput);

        transferAmountInput = new EditBox(this.font, x + 15, y + 108, 90, 18, Component.translatable("gui.common.amount"));
        transferAmountInput.setMaxLength(10);
        transferAmountInput.setValue("100");
        addRenderableWidget(transferAmountInput);

        transferButton = addRenderableWidget(new UiButton(x + 15, y + 135, 190, 20, Component.translatable("gui.bank.transfer_button"),
            button -> {
            handleTransfer();
            }, UiButton.Style.PRIMARY));

        // Daueraufträge Tab Components
        recurringRecipientInput = new EditBox(this.font, x + 15, y + 84, 120, 15, Component.translatable("message.bank.recipient"));
        recurringRecipientInput.setMaxLength(16);
        recurringRecipientInput.setValue("");
        addRenderableWidget(recurringRecipientInput);

        recurringAmountInput = new EditBox(this.font, x + 15, y + 116, 80, 15, Component.translatable("gui.common.amount"));
        recurringAmountInput.setMaxLength(10);
        recurringAmountInput.setValue("");
        addRenderableWidget(recurringAmountInput);

        recurringIntervalButton = addRenderableWidget(new UiButton(x + 15, y + 145, 120, 18,
            Component.literal(selectedInterval.getDisplayName()), button -> {
                selectedInterval = selectedInterval.next();
                recurringIntervalButton.setMessage(Component.literal(selectedInterval.getDisplayName()));
            }, UiButton.Style.NORMAL));

        recurringCreateButton = addRenderableWidget(new UiButton(x + 145, y + 145, 120, 18, Component.translatable("gui.bank.create"),
            button -> {
            handleRecurringCreate();
            }, UiButton.Style.PRIMARY));

        for (int i = 0; i < RECURRING_ROWS; i++) {
            final int row = i;
            rowToggleButtons[i] = addRenderableWidget(new UiButton(x + 238, y + 186, 14, 11, Component.literal("\u23F8"), button -> {
                String id = rowPaymentIds[row];
                if (id == null) return;
                if (rowActive[row]) {
                    NPCNetworkHandler.sendToServer(new PauseRecurringPaymentPacket(id));
                } else {
                    NPCNetworkHandler.sendToServer(new ResumeRecurringPaymentPacket(id));
                }
            }, UiButton.Style.NORMAL));
            rowDeleteButtons[i] = addRenderableWidget(new UiButton(x + 254, y + 186, 14, 11, Component.literal("\u2716"), button -> {
                String id = rowPaymentIds[row];
                if (id != null) NPCNetworkHandler.sendToServer(new DeleteRecurringPaymentPacket(id));
            }, UiButton.Style.NORMAL));
            rowDeleteButtons[i].setTooltip(Tooltip.create(Tx.c("Delete standing order")));
            rowToggleButtons[i].visible = false;
            rowDeleteButtons[i].visible = false;
        }

        // Close below the tabs
        closeButton = addRenderableWidget(new UiButton(leftPos + 4, topPos + 210, 86, 18,
            Component.translatable("gui.common.close"), button -> onClose(), UiButton.Style.NORMAL));

        // PERFORMANCE: Cache static translatable strings
        cachedOverviewTitle = Component.translatable("gui.bank.overview_title").getString();
        cachedCash = Component.translatable("gui.bank.cash").getString();
        cachedCheckingBalance = Component.translatable("gui.bank.checking_balance").getString();
        cachedSavings = Component.translatable("gui.bank.savings").getString();
        cachedTotal = Component.translatable("gui.bank.total").getString();
        cachedLoading = Component.translatable("gui.bank.loading").getString();
        cachedCheckingTitle = Component.translatable("gui.bank.checking_title").getString();
        cachedBalance = Component.translatable("gui.bank.balance").getString();
        cachedCashBalance = Component.translatable("gui.bank.cash_balance").getString();
        cachedDepositFromCash = Component.translatable("gui.bank.deposit_from_cash").getString();
        cachedWithdrawToCash = Component.translatable("gui.bank.withdraw_to_cash").getString();
        cachedLimit = Component.translatable("gui.bank.limit").getString();
        cachedOverdrawnWarning = Component.translatable("gui.bank.overdrawn_warning").getString();
        cachedGoingToPrison = Component.translatable("gui.bank.going_to_prison").getString();
        cachedSavingsTitle = Component.translatable("gui.bank.savings_title").getString();
        cachedDepositFromChecking = Component.translatable("gui.bank.deposit_from_checking").getString();
        cachedWithdrawToChecking = Component.translatable("gui.bank.withdraw_to_checking").getString();
        cachedInterest = Component.translatable("gui.bank.interest").getString();
        cachedMinimum = Component.translatable("gui.bank.minimum").getString();
        cachedLockPeriod = Component.translatable("gui.bank.lock_period").getString();
        cachedTransferTitle = Component.translatable("gui.bank.transfer_title").getString();
        cachedRecipientName = Component.translatable("gui.bank.recipient_name").getString();
        cachedAmountLabel = Component.translatable("gui.bank.amount_label").getString();
        cachedAvailableBalance = Component.translatable("gui.bank.available_balance").getString();
        cachedDailyLimit = Component.translatable("gui.bank.daily_limit").getString();
        cachedHistoryTitle = Component.translatable("gui.bank.history_title").getString();
        cachedLoadingTransactions = Component.translatable("gui.bank.loading_transactions").getString();
        cachedNoTransactions = Component.translatable("gui.bank.no_transactions").getString();
        cachedStandingOrdersTitle = Component.translatable("gui.bank.standing_orders_title").getString();
        cachedNewStandingOrder = Component.translatable("gui.bank.new_standing_order").getString();
        cachedRecipient = Component.translatable("gui.bank.recipient").getString();
        cachedInterval = Component.translatable("gui.bank.interval").getString();
        cachedMaxReached = Component.translatable("gui.bank.max_reached").getString();
        cachedActiveOrders = Component.translatable("gui.bank.active_orders").getString();
        cachedCreditPayment = Component.translatable("gui.bank.credit_payment").getString();
        cachedIntervalDaily = Component.translatable("gui.bank.interval_daily").getString();
        cachedNoStandingOrders = Component.translatable("gui.bank.no_standing_orders").getString();

        // Initial tab
        updateComponentVisibility();
    }

    @Override
    public void containerTick() {
        super.containerTick();
        // Data is automatically updated via ClientBankDataCache from server packets
    }

    private Button addTab(String key, Tab tab) {
        return addRenderableWidget(new UiButton(leftPos + 2, topPos + NpcGui.HEADER_H + 6 + tab.ordinal() * 20,
            90, 18, Component.translatable(key), button -> switchTab(tab), UiButton.Style.TAB));
    }

    private void switchTab(Tab tab) {
        this.currentTab = tab;
        this.transactionScrollOffset = 0;
        updateComponentVisibility();
    }

    private void updateComponentVisibility() {
        Button[] tabs = {overviewTabButton, checkingAccountTabButton, savingsAccountTabButton,
            transferTabButton, historyTabButton, recurringTabButton};
        for (int i = 0; i < tabs.length; i++) {
            ((UiButton) tabs[i]).setSelected(i == currentTab.ordinal());
        }

        boolean isCheckingAccount = currentTab == Tab.CHECKING_ACCOUNT;
        boolean isSavingsAccount = currentTab == Tab.SAVINGS_ACCOUNT;
        boolean isTransfer = currentTab == Tab.TRANSFER;
        boolean isHistory = currentTab == Tab.HISTORY;
        boolean isRecurring = currentTab == Tab.RECURRING;

        giroDepositAmountInput.visible = isCheckingAccount;
        giroDepositButton.visible = isCheckingAccount;
        giroWithdrawAmountInput.visible = isCheckingAccount;
        giroWithdrawButton.visible = isCheckingAccount;

        savingsDepositAmountInput.visible = isSavingsAccount;
        savingsDepositButton.visible = isSavingsAccount;
        savingsWithdrawAmountInput.visible = isSavingsAccount;
        savingsWithdrawButton.visible = isSavingsAccount;
        savingsForceWithdrawCheckbox.visible = isSavingsAccount;

        transferTargetInput.visible = isTransfer;
        transferAmountInput.visible = isTransfer;
        transferButton.visible = isTransfer;

        recurringRecipientInput.visible = isRecurring;
        recurringAmountInput.visible = isRecurring;
        recurringIntervalButton.visible = isRecurring;
        recurringCreateButton.visible = isRecurring;
        if (!isRecurring) {
            for (int i = 0; i < RECURRING_ROWS; i++) {
                if (rowToggleButtons[i] != null) rowToggleButtons[i].visible = false;
                if (rowDeleteButtons[i] != null) rowDeleteButtons[i].visible = false;
            }
        }
    }

    private void handleGiroDeposit() {
        double amount = parsePositiveAmount(giroDepositAmountInput);
        if (amount > 0) {
            NPCNetworkHandler.sendToServer(new BankDepositPacket(amount));
            // GUI bleibt offen
        }
    }

    private void handleGiroWithdraw() {
        double amount = parsePositiveAmount(giroWithdrawAmountInput);
        if (amount > 0) {
            NPCNetworkHandler.sendToServer(new BankWithdrawPacket(amount));
            // GUI bleibt offen
        }
    }

    private void handleSavingsDeposit() {
        double amount = parsePositiveAmount(savingsDepositAmountInput);
        if (amount > 0) {
            NPCNetworkHandler.sendToServer(new SavingsDepositPacket(amount));
            // GUI bleibt offen
        }
    }

    private void handleSavingsWithdraw() {
        double amount = parsePositiveAmount(savingsWithdrawAmountInput);
        if (amount > 0) {
            NPCNetworkHandler.sendToServer(new SavingsWithdrawPacket(amount, forceWithdrawEnabled));
            // GUI bleibt offen
        }
    }

    private void handleTransfer() {
        String target = transferTargetInput.getValue();
        if (target == null || target.isBlank()) return;

        double amount = parsePositiveAmount(transferAmountInput);
        if (amount > 0) {
            NPCNetworkHandler.sendToServer(new BankTransferPacket(target, amount));
            // GUI bleibt offen
        }
    }

    private void handleRecurringCreate() {
        String recipient = recurringRecipientInput.getValue();
        if (recipient == null || recipient.isBlank()) return;

        double amount = parsePositiveAmount(recurringAmountInput);
        if (amount > 0) {
            NPCNetworkHandler.sendToServer(new CreateRecurringPaymentPacket(recipient, amount, selectedInterval));
            // GUI bleibt offen
        }
    }

    private double parsePositiveAmount(EditBox input) {
        if (input == null) return -1;
        String raw = input.getValue();
        if (raw == null || raw.isBlank()) return -1;

        try {
            double amount = Double.parseDouble(raw);
            return amount > 0 ? amount : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        int x = leftPos + CONTENT_X;
        int y = topPos;

        switch (currentTab) {
            case OVERVIEW -> renderOverviewTab(guiGraphics, x, y);
            case CHECKING_ACCOUNT -> renderCheckingAccountTab(guiGraphics, x, y);
            case SAVINGS_ACCOUNT -> renderSavingsAccountTab(guiGraphics, x, y);
            case TRANSFER -> renderTransferTab(guiGraphics, x, y);
            case HISTORY -> renderHistoryTab(guiGraphics, x, y);
            case RECURRING -> renderRecurringTab(guiGraphics, x, y);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Tab Renderers - ALL use ClientBankDataCache instead of server managers
    // ═══════════════════════════════════════════════════════════════════════════

    private void renderOverviewTab(GuiGraphics g, int x, int y) {
        g.drawString(font, cachedOverviewTitle, x + 55, y + 45, NpcGui.TEXT, false);

        double cash = ClientBankDataCache.getWalletBalance();
        g.drawString(font, cachedCash, x + 30, y + 65, NpcGui.MUTED, false);
        g.drawString(font, MoneyFormat.format(cash), x + 125, y + 65, NpcGui.AMBER, false);

        double checkingAccount = ClientBankDataCache.getBalance();
        g.drawString(font, cachedCheckingBalance, x + 30, y + 85, NpcGui.MUTED, false);
        g.drawString(font, MoneyFormat.format(checkingAccount), x + 125, y + 85, NpcGui.GREEN, false);

        double savingsAccount = ClientBankDataCache.getSavingsBalance();
        g.drawString(font, cachedSavings, x + 30, y + 105, NpcGui.MUTED, false);
        g.drawString(font, MoneyFormat.format(savingsAccount), x + 125, y + 105, NpcGui.BLUE, false);

        g.fill(x + 20, y + 120, x + 200, y + 121, 0x44FFFFFF);

        double total = cash + checkingAccount + savingsAccount;
        g.drawString(font, cachedTotal, x + 30, y + 130, NpcGui.TEXT, false);
        g.drawString(font, MoneyFormat.format(total), x + 125, y + 130, 0xFFD700, false);

        if (!ClientBankDataCache.hasData()) {
            g.drawString(font, cachedLoading, x + 30, y + 150, NpcGui.MUTED, false);
        }
    }

    private void renderCheckingAccountTab(GuiGraphics g, int x, int y) {
        g.drawString(font, cachedCheckingTitle, x + 75, y + 45, NpcGui.TEXT, false);

        double checkingAccount = ClientBankDataCache.getBalance();
        g.drawString(font, cachedBalance, x + 20, y + 60, NpcGui.MUTED, false);
        g.drawString(font, MoneyFormat.format(checkingAccount), x + 125, y + 60, NpcGui.GREEN, false);

        double cash = ClientBankDataCache.getWalletBalance();
        g.drawString(font, cachedCashBalance, x + 20, y + 72, NpcGui.MUTED, false);
        g.drawString(font, MoneyFormat.format(cash), x + 125, y + 72, NpcGui.AMBER, false);

        g.drawString(font, cachedDepositFromCash, x + 15, y + 85, NpcGui.MUTED, false);
        g.drawString(font, cachedWithdrawToCash, x + 15, y + 128, NpcGui.MUTED, false);

        double depositLimit = ModConfigHandler.COMMON.BANK_DEPOSIT_LIMIT.get();
        g.drawString(font, cachedLimit + MoneyFormat.formatNoDecimal(depositLimit), x + 15, y + 170, NpcGui.MUTED, false);

        // DISPO-ANZEIGE
        if (ClientBankDataCache.isOverdrawn()) {
            double overdraft = ClientBankDataCache.getOverdraftAmount();
            int daysPassed = ClientBankDataCache.getDebtDaysPassed();
            int daysUntilPrison = ClientBankDataCache.getDaysUntilPrison();
            int daysUntilAutoRepay = ClientBankDataCache.getDaysUntilAutoRepay();
            double prisonMinutes = ClientBankDataCache.getPotentialPrisonMinutes();

            // Warnung: KONTO ÜBERZOGEN!
            g.drawString(font, cachedOverdrawnWarning, x + 20, y + 185, NpcGui.RED, false);
            g.drawString(font, Component.translatable("gui.bank.debt_amount", de.rolandsw.schedulemc.util.MoneyText.number(overdraft, 2)).getString(), x + 20, y + 197, NpcGui.RED, false);

            // Phase-abhängige Anzeige
            if (daysPassed < 7) {
                // Tag 1-6: Countdown zu Auto-Repay
                g.drawString(font, Component.translatable("gui.bank.auto_repay_countdown", daysUntilAutoRepay).getString(), x + 20, y + 209, NpcGui.AMBER, false);
            } else if (daysPassed >= 7 && daysUntilPrison > 0) {
                // Tag 7-27: Countdown zu Gefängnis
                g.drawString(font, Component.translatable("gui.bank.prison_countdown", daysUntilPrison).getString(), x + 20, y + 209, 0xFF0000, false);
                g.drawString(font, Component.translatable("gui.bank.penalty_duration", de.rolandsw.schedulemc.util.MoneyText.number(prisonMinutes, 1)).getString(), x + 20, y + 221, NpcGui.RED, false);
            } else if (daysUntilPrison == 0) {
                // Tag 28+: KRITISCH!
                g.drawString(font, cachedGoingToPrison, x + 20, y + 209, 0xAA0000, false);
            }
        }
    }

    private void renderSavingsAccountTab(GuiGraphics g, int x, int y) {
        g.drawString(font, cachedSavingsTitle, x + 75, y + 45, NpcGui.TEXT, false);

        double savingsAccount = ClientBankDataCache.getSavingsBalance();
        g.drawString(font, cachedBalance, x + 20, y + 60, NpcGui.MUTED, false);
        g.drawString(font, MoneyFormat.format(savingsAccount), x + 125, y + 60, NpcGui.BLUE, false);

        double checkingAccount = ClientBankDataCache.getBalance();
        g.drawString(font, cachedCheckingBalance, x + 20, y + 72, NpcGui.MUTED, false);
        g.drawString(font, MoneyFormat.format(checkingAccount), x + 125, y + 72, NpcGui.GREEN, false);

        g.drawString(font, cachedDepositFromChecking, x + 15, y + 85, NpcGui.MUTED, false);
        g.drawString(font, cachedWithdrawToChecking, x + 15, y + 128, NpcGui.MUTED, false);

        // Label für Checkbox
        g.drawString(font, "10%", x + 235, y + 144, NpcGui.RED, false);

        g.drawString(font, cachedInterest, x + 15, y + 170, NpcGui.MUTED, false);
        g.drawString(font, cachedMinimum, x + 15, y + 182, NpcGui.MUTED, false);
        g.drawString(font, cachedLockPeriod, x + 15, y + 194, NpcGui.MUTED, false);
    }

    private void renderTransferTab(GuiGraphics g, int x, int y) {
        g.drawString(font, cachedTransferTitle, x + 70, y + 45, NpcGui.TEXT, false);
        g.drawString(font, cachedRecipientName, x + 15, y + 58, NpcGui.MUTED, false);
        g.drawString(font, cachedAmountLabel, x + 15, y + 96, NpcGui.MUTED, false);

        double balance = ClientBankDataCache.getBalance();
        g.drawString(font, cachedAvailableBalance, x + 15, y + 160, NpcGui.MUTED, false);
        g.drawString(font, MoneyFormat.format(balance), x + 140, y + 160, 0xFFD700, false);

        double remaining = ClientBankDataCache.getRemainingTransferLimit();
        g.drawString(font, cachedDailyLimit, x + 15, y + 172, NpcGui.MUTED, false);
        g.drawString(font, MoneyFormat.format(remaining), x + 140, y + 172, remaining > 0 ? NpcGui.GREEN : NpcGui.RED, false);
    }

    private void renderHistoryTab(GuiGraphics g, int x, int y) {
        g.drawString(font, cachedHistoryTitle, x + 65, y + 45, NpcGui.TEXT, false);

        List<Transaction> transactions = ClientBankDataCache.getTransactions();

        if (transactions.isEmpty()) {
            String msg = !ClientBankDataCache.hasData() ? cachedLoadingTransactions : cachedNoTransactions;
            g.drawString(font, msg, x + 50, y + 80, NpcGui.MUTED, false);
            return;
        }

        int maxDisplay = 8;
        int startIndex = Math.min(transactionScrollOffset, Math.max(0, transactions.size() - maxDisplay));
        int endIndex = Math.min(startIndex + maxDisplay, transactions.size());

        int yOffset = y + 65;
        for (int i = startIndex; i < endIndex; i++) {
            Transaction tx = transactions.get(i);

            String amountStr = (tx.getAmount() >= 0 ? "+" : "") + MoneyFormat.formatNoDecimal(tx.getAmount());
            // Die Art bekommt allen Platz bis zum Betrag
            g.drawString(font, NpcGui.fit(font, tx.getType().getDisplayName(), 186 - 15 - font.width(amountStr) - 4),
                x + 15, yOffset, NpcGui.TEXT, false);

            g.drawString(font, amountStr, x + 186 - font.width(amountStr), yOffset, tx.getAmount() >= 0 ? NpcGui.GREEN : NpcGui.RED, false);

            String balanceStr = MoneyFormat.formatNoDecimal(tx.getBalanceAfter());
            g.drawString(font, balanceStr, x + 264 - font.width(balanceStr), yOffset, NpcGui.MUTED, false);
            yOffset += 12;
        }

        if (transactions.size() > maxDisplay) {
            // Zeige "Start-Ende von Gesamt" statt "Start/Gesamt"
            String displayText = String.format("%d-%d/%d", startIndex + 1, endIndex, transactions.size());
            g.drawString(font, displayText, x + 155, y + 160, NpcGui.MUTED, false);

            int maxScroll = Math.max(0, transactions.size() - maxDisplay);
            if (maxScroll > 0) {
                int trackX = x + 268;
                int trackY = y + 64;
                int trackHeight = 96;
                g.fill(trackX, trackY, trackX + 3, trackY + trackHeight, 0x88222222);

                int handleHeight = Math.max(16, trackHeight * maxDisplay / transactions.size());
                int handleRange = trackHeight - handleHeight;
                int handleY = trackY + (int) ((transactionScrollOffset / (double) maxScroll) * handleRange);
                g.fill(trackX, handleY, trackX + 3, handleY + handleHeight, 0xAAFFFFFF);
            }
        }
    }

    private void renderRecurringTab(GuiGraphics g, int x, int y) {
        g.drawString(font, cachedStandingOrdersTitle, x + 85, y + 45, NpcGui.TEXT, false);
        g.drawString(font, cachedNewStandingOrder, x + 15, y + 60, NpcGui.MUTED, false);
        g.drawString(font, cachedRecipient, x + 15, y + 73, NpcGui.MUTED, false);
        g.drawString(font, cachedAmountLabel, x + 15, y + 104, NpcGui.MUTED, false);
        g.drawString(font, cachedInterval, x + 15, y + 135, NpcGui.MUTED, false);

        List<ClientBankDataCache.RecurringPaymentData> payments = ClientBankDataCache.getRecurringPayments();
        int maxPerPlayer = ModConfigHandler.COMMON.RECURRING_MAX_PER_PLAYER.get();

        String limitStr = payments.size() + "/" + maxPerPlayer;
        g.drawString(font, cachedLimit + limitStr, x + 200, y + 60, payments.size() >= maxPerPlayer ? NpcGui.RED : NpcGui.GREEN, false);

        if (payments.size() >= maxPerPlayer) {
            g.drawString(font, cachedMaxReached, x + 200, y + 73, NpcGui.RED, false);
        }

        g.fill(x + 15, y + 168, x + 265, y + 169, 0x44FFFFFF);
        g.drawString(font, cachedActiveOrders, x + 15, y + 173, NpcGui.MUTED, false);

        int yOffset = y + 186;
        ClientBankDataCache.CreditLoanData loan = ClientBankDataCache.getActiveLoan();

        if (loan != null) {
            g.fill(x + 15, yOffset - 2, x + 260, yOffset + 10, 0x44004400);
            g.drawString(font, cachedCreditPayment, x + 18, yOffset, 0xFFD700, false);
            g.drawString(font, "-" + MoneyFormat.formatNoDecimal(loan.dailyPayment), x + 90, yOffset, NpcGui.RED, false);
            g.drawString(font, cachedIntervalDaily, x + 145, yOffset, 0x00AAAA, false);
            g.drawString(font, "✓", x + 195, yOffset, 0x00FF00, false);
            g.drawString(font, loan.loanType.length() > 3 ? loan.loanType.substring(0, 3) : loan.loanType, x + 210, yOffset, NpcGui.MUTED, false);
            yOffset += 13;
        }

        if (payments.isEmpty()) {
            for (int i = 0; i < RECURRING_ROWS; i++) {
                rowPaymentIds[i] = null;
                rowToggleButtons[i].visible = false;
                rowDeleteButtons[i].visible = false;
            }
        }

        if (payments.isEmpty() && loan == null) {
            g.drawString(font, cachedNoStandingOrders, x + 65, yOffset, NpcGui.MUTED, false);
        } else {
            int maxDisplay = Math.min(loan != null ? 1 : RECURRING_ROWS, payments.size());
            for (int i = 0; i < maxDisplay; i++) {
                ClientBankDataCache.RecurringPaymentData p = payments.get(i);
                g.drawString(font, p.recipientName, x + 18, yOffset, 0xFFFFFF, false);
                g.drawString(font, MoneyFormat.formatNoDecimal(p.amount), x + 90, yOffset, NpcGui.AMBER, false);
                g.drawString(font, p.intervalDays + "d", x + 145, yOffset, 0x00AAAA, false);
                g.drawString(font, p.isActive ? "✓" : "⏸", x + 195, yOffset, p.isActive ? 0x00FF00 : NpcGui.AMBER, false);
                String id = p.paymentId.length() > 4 ? p.paymentId.substring(0, 4) : p.paymentId;
                g.drawString(font, "#" + id, x + 210, yOffset, NpcGui.MUTED, false);
                rowPaymentIds[i] = p.paymentId;
                rowActive[i] = p.isActive;
                rowToggleButtons[i].setY(yOffset - 1);
                rowDeleteButtons[i].setY(yOffset - 1);
                rowToggleButtons[i].setMessage(Component.literal(p.isActive ? "\u23F8" : "\u25B6"));
                rowToggleButtons[i].setTooltip(Tooltip.create(p.isActive ? Tx.c("Pause standing order") : Tx.c("Resume standing order")));
                rowToggleButtons[i].visible = true;
                rowDeleteButtons[i].visible = true;
                yOffset += 11;
            }
            for (int i = maxDisplay; i < RECURRING_ROWS; i++) {
                rowPaymentIds[i] = null;
                rowToggleButtons[i].visible = false;
                rowDeleteButtons[i].visible = false;
            }

            int total = payments.size() + (loan != null ? 1 : 0);
            int displayed = maxDisplay + (loan != null ? 1 : 0);
            if (total > displayed) {
                g.drawString(font, Component.translatable("gui.bank.more_items", (total - displayed)).getString(), x + 85, yOffset, NpcGui.MUTED, false);
            }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return keyCode == 69 || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (currentTab == Tab.HISTORY) {
            List<Transaction> transactions = ClientBankDataCache.getTransactions();
            int maxDisplay = 8;
            int maxScroll = Math.max(0, transactions.size() - maxDisplay);
            if (maxScroll > 0) {
                if (delta > 0) {
                    transactionScrollOffset = Math.max(0, transactionScrollOffset - 1);
                    return true;
                }
                if (delta < 0) {
                    transactionScrollOffset = Math.min(maxScroll, transactionScrollOffset + 1);
                    return true;
                }
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        NpcGui.frame(g, leftPos, topPos, imageWidth, imageHeight);
        CustomNPCEntity npc = menu.getNpc();
        NpcGui.header(g, font, leftPos, topPos, imageWidth, npc,
            Component.translatable("gui.npc.banking"),
            Component.literal(npc != null ? npc.getNpcName() : ""));
        if (ClientBankDataCache.hasData()) {
            NpcGui.headerRight(g, font, leftPos, topPos, imageWidth,
                cachedCash, NpcGui.MUTED,
                MoneyFormat.format(ClientBankDataCache.getWalletBalance()), NpcGui.AMBER);
        }
        g.fill(leftPos + CONTENT_X - 2, topPos + NpcGui.HEADER_H + 1, leftPos + CONTENT_X - 1,
            topPos + imageHeight, NpcGui.LINE);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // Everything is in the header
    }
}
