package de.rolandsw.schedulemc.economy.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.economy.menu.ATMMenu;
import de.rolandsw.schedulemc.economy.network.ATMTransactionPacket;
import de.rolandsw.schedulemc.economy.network.ClientBankDataCache;
import de.rolandsw.schedulemc.economy.network.EconomyNetworkHandler;
import de.rolandsw.schedulemc.economy.network.RequestATMDataPacket;
import de.rolandsw.schedulemc.util.MoneyFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * ATM GUI Screen mit Modus-System (Abheben/Einzahlen)
 */
public class ATMScreen extends AbstractContainerScreen<ATMMenu> {

    // Modus: true = Einzahlen, false = Abheben
    private boolean isDepositMode = false;

    // UI Components
    private EditBox amountInput;
    private Button withdrawModeButton;
    private Button depositModeButton;
    // Quick amount buttons
    private Button[] quickButtons;
    private static final double[] QUICK_AMOUNTS = {50, 100, 200, 500, 1000, 5000};

    // Cached values from server
    private double balance = 0.0;
    private double walletBalance = 0.0;

    public ATMScreen(ATMMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 200;
        this.imageHeight = 200;
    }

    @Override
    protected void init() {
        super.init();

        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        // Request initial data from server
        EconomyNetworkHandler.INSTANCE.sendToServer(new RequestATMDataPacket());

        // ═══════════════════════════════════════════════════════════════════════════
        // Mode Buttons (Abheben / Einzahlen)
        // ═══════════════════════════════════════════════════════════════════════════
        withdrawModeButton = addRenderableWidget(new UiButton(x + 15, y + 55, 80, 20, 
            Component.translatable("gui.bank.withdraw"), button -> setMode(false), UiButton.Style.NORMAL));

        depositModeButton = addRenderableWidget(new UiButton(x + 105, y + 55, 80, 20, 
            Component.translatable("gui.bank.deposit"), button -> setMode(true), UiButton.Style.NORMAL));

        // ═══════════════════════════════════════════════════════════════════════════
        // Quick Amount Buttons (2 rows x 3 columns)
        // ═══════════════════════════════════════════════════════════════════════════
        quickButtons = new Button[QUICK_AMOUNTS.length + 2]; // +2 for ALLES and custom

        int btnWidth = 55;
        int btnHeight = 18;
        int startX = x + 15;
        int startY = y + 82;
        int gap = 5;

        for (int i = 0; i < QUICK_AMOUNTS.length; i++) {
            final double amount = QUICK_AMOUNTS[i];
            int row = i / 3;
            int col = i % 3;
            int bx = startX + col * (btnWidth + gap);
            int by = startY + row * (btnHeight + gap);

            String label = amount >= 1000
                ? Component.translatable("currency.format", (int) (amount / 1000) + "k").getString()
                : MoneyFormat.formatNoDecimal(amount);
            quickButtons[i] = addRenderableWidget(new UiButton(bx, by, btnWidth, btnHeight, 
                Component.literal(label), button -> executeTransaction(amount), UiButton.Style.NORMAL));
        }

        // "ALLES" Button (deposit all wallet / withdraw all balance)
        quickButtons[QUICK_AMOUNTS.length] = addRenderableWidget(new UiButton(x + 15, y + 130, 80, 18, 
            Component.translatable("gui.atm.all_button"), button -> executeAllTransaction(), UiButton.Style.NORMAL));

        // ═══════════════════════════════════════════════════════════════════════════
        // Amount Input Field
        // ═══════════════════════════════════════════════════════════════════════════
        amountInput = new EditBox(this.font, x + 15, y + 155, 110, 18, Component.translatable("gui.atm.amount_field"));
        amountInput.setValue("");
        amountInput.setHint(Component.translatable("gui.atm.custom_hint"));
        amountInput.setMaxLength(12);
        addRenderableWidget(amountInput);

        // Confirm Button for custom amount
        addRenderableWidget(new UiButton(x + 130, y + 155, 55, 18, 
            Component.literal("OK"), button -> executeCustomAmount(), UiButton.Style.NORMAL));

        // Set initial mode (Abheben)
        setMode(false);
    }

    /**
     * Sets the transaction mode
     */
    private void setMode(boolean deposit) {
        this.isDepositMode = deposit;
        updateModeButtons();
    }

    /**
     * Updates button appearance based on current mode
     */
    private void updateModeButtons() {
        // Visual feedback: active mode button is highlighted
        withdrawModeButton.active = isDepositMode;
        depositModeButton.active = !isDepositMode;
    }

    /**
     * Execute transaction with given amount
     */
    private void executeTransaction(double amount) {
        if (amount <= 0) return;

        // Validate against available funds
        // ATM-Gebühr ist immer 5.0€ (sync with FeeManager.ATM_FEE)
        double atmFee = 5.0;
        double clampedAmount;

        if (isDepositMode) {
            // Bei Einzahlen wird das gesamte Bargeld eingezahlt
            // Die Gebühr wird dann vom eingezahlten Betrag auf dem Konto abgezogen
            // Beispiel: 100€ Bargeld → 100€ aufs Konto → 5€ Gebühr abgezogen → 95€ Kontostand
            clampedAmount = Math.min(amount, walletBalance);
        } else {
            // Bei Abheben wird die Gebühr zusätzlich vom Konto abgezogen
            // Beispiel: 100€ Konto → 95€ abheben möglich, 5€ Gebühr
            double maxWithdraw = Math.max(0, balance - atmFee);
            clampedAmount = Math.min(amount, maxWithdraw);
        }

        if (clampedAmount <= 0) return;

        ATMTransactionPacket packet = new ATMTransactionPacket(
            menu.getBlockPos(),
            clampedAmount,
            isDepositMode
        );
        EconomyNetworkHandler.INSTANCE.sendToServer(packet);

        // Don't close - wait for server response to update display
    }

    /**
     * Execute "ALLES" transaction
     */
    private void executeAllTransaction() {
        double amount = isDepositMode ? walletBalance : balance;
        if (amount > 0) {
            executeTransaction(amount);
        }
    }

    /**
     * Execute transaction with custom input amount
     */
    private void executeCustomAmount() {
        double amount = parsePositiveAmount(amountInput.getValue());
        if (amount > 0) {
            executeTransaction(amount);
            amountInput.setValue("");
        }
    }

    private double parsePositiveAmount(String rawInput) {
        if (rawInput == null || rawInput.isBlank()) return -1;
        try {
            double parsed = Double.parseDouble(rawInput.replace(",", "."));
            return parsed > 0 ? parsed : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    @Override
    public void containerTick() {
        super.containerTick();

        // Update from ClientBankDataCache
        if (ClientBankDataCache.hasData()) {
            balance = ClientBankDataCache.getBalance();
            walletBalance = ClientBankDataCache.getWalletBalance();
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        // Dark background
        graphics.fill(x, y, x + imageWidth, y + imageHeight, UiTheme.BG);

        // Header area
        graphics.fill(x, y, x + imageWidth, y + 22, UiTheme.SURFACE);

        // Separator lines
        graphics.fill(x + 10, y + 78, x + imageWidth - 10, y + 79, UiTheme.LINE);
        graphics.fill(x + 10, y + 150, x + imageWidth - 10, y + 151, UiTheme.LINE);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        renderInfo(graphics);
    }

    private void renderInfo(GuiGraphics graphics) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        // Title
        graphics.drawCenteredString(this.font, Component.translatable("gui.atm.title").getString(), x + imageWidth / 2, y + 7, 0xFFFFFF);

        // Balance Info
        graphics.drawString(this.font, Component.translatable("gui.atm.account_label").getString(), x + 15, y + 28, 0xAAAAAA, false);
        graphics.drawString(this.font, de.rolandsw.schedulemc.util.MoneyFormat.format(balance), x + 100, y + 28, 0xFFD700, false);

        graphics.drawString(this.font, Component.translatable("gui.atm.cash_label").getString(), x + 15, y + 40, 0xAAAAAA, false);
        graphics.drawString(this.font, de.rolandsw.schedulemc.util.MoneyFormat.format(walletBalance), x + 100, y + 40, 0x00FF00, false);

        // ATM Fee info
        graphics.drawString(this.font, Component.translatable("gui.atm.fee_info").getString(), x + 15, y + 182, 0x666666, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Don't render default labels
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Block E key from closing
        if (keyCode == 69) {
            return true;
        }

        // Enter key executes custom amount
        if (keyCode == 257 && amountInput.isFocused()) {
            executeCustomAmount();
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
