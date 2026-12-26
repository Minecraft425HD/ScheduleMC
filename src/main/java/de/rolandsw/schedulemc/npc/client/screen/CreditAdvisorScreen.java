package de.rolandsw.schedulemc.npc.client.screen;

import de.rolandsw.schedulemc.client.gui.theme.UiButton;
import de.rolandsw.schedulemc.economy.CreditLoan;
import de.rolandsw.schedulemc.economy.CreditScore;
import de.rolandsw.schedulemc.economy.network.ClientBankDataCache;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.menu.CreditAdvisorMenu;
import de.rolandsw.schedulemc.npc.network.ApplyCreditLoanPacket;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import de.rolandsw.schedulemc.npc.network.RepayCreditLoanPacket;
import de.rolandsw.schedulemc.npc.network.RequestCreditDataPacket;
import de.rolandsw.schedulemc.economy.network.RequestBankDataPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Vollständige Kreditberater GUI
 *
 * Features:
 * - Bonitätsanzeige mit Sternen
 * - 4 Kredittypen zur Auswahl
 * - Aktiver Kredit-Status mit Fortschrittsbalken
 * - Vorzeitige Rückzahlung
 */
@OnlyIn(Dist.CLIENT)
public class CreditAdvisorScreen extends AbstractContainerScreen<CreditAdvisorMenu> {

    // Kredit-Buttons
    private Button starterLoanButton;
    private Button standardLoanButton;
    private Button premiumLoanButton;
    private Button vipLoanButton;

    // Aktionen-Buttons
    private Button repayButton;

    // Client-Side gecachte Daten (werden vom Server aktualisiert)
    private int creditScore = 500;
    private CreditScore.CreditRating creditRating = CreditScore.CreditRating.BB;
    private boolean hasActiveLoan = false;
    private String activeLoanType = "";
    private double activeLoanRemaining = 0;
    private double activeLoanDaily = 0;
    private int activeLoanProgress = 0;
    private int activeLoanRemainingDays = 0;

    private static final int ROW_H = 26;
    private static final int ROWS_Y = NpcGui.HEADER_H + 24;

    public CreditAdvisorScreen(CreditAdvisorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 300;
        this.imageHeight = 196;
    }

    @Override
    protected void init() {
        super.init();

        starterLoanButton = addLoanRow(CreditLoan.CreditLoanType.STARTER, "gui.npc.credit.starter", 0);
        standardLoanButton = addLoanRow(CreditLoan.CreditLoanType.STANDARD, "gui.npc.credit.standard", 1);
        premiumLoanButton = addLoanRow(CreditLoan.CreditLoanType.PREMIUM, "gui.npc.credit.premium", 2);
        vipLoanButton = addLoanRow(CreditLoan.CreditLoanType.VIP, "gui.npc.credit.vip", 3);

        int footer = topPos + imageHeight - 22;
        addRenderableWidget(new UiButton(leftPos + 6, footer, 80, 18, Component.translatable("gui.common.refresh"),
            button -> requestCreditData(), UiButton.Style.NORMAL));
        addRenderableWidget(new UiButton(leftPos + imageWidth - 68, footer, 62, 18,
            Component.translatable("gui.common.close"), button -> onClose(), UiButton.Style.NORMAL));
        repayButton = addRenderableWidget(new UiButton(leftPos + imageWidth - 222, footer, 148, 18,
            Component.translatable("gui.bank.repay_early"), button -> handleRepayLoan(), UiButton.Style.PRIMARY));

        updateButtonVisibility();

        // Initiale Daten vom Server anfordern
        requestCreditData();
        // Also request bank data for balance display
        NPCNetworkHandler.sendToServer(new RequestBankDataPacket());
    }

    private Button addLoanRow(CreditLoan.CreditLoanType type, String key, int index) {
        UiButton row = new UiButton(leftPos + 6, topPos + ROWS_Y + index * (ROW_H + 2), imageWidth - 12, ROW_H,
            Component.translatable(key), button -> selectLoanType(type), UiButton.Style.ROW);
        return addRenderableWidget(row);
    }

    /**
     * Wählt einen Kredittyp aus und zeigt Details/Bestätigung
     */
    private void selectLoanType(CreditLoan.CreditLoanType type) {
        if (hasActiveLoan) {
            if (minecraft != null && minecraft.player != null) {
                minecraft.player.sendSystemMessage(
                    Component.translatable("screen.credit_advisor.error_active_loan")
                );
            }
            return;
        }

        // Prüfe ob Rating ausreichend ist (Client-Side check, Server validiert nochmal)
        if (creditRating.ordinal() > type.getRequiredRating().ordinal()) {
            if (minecraft != null && minecraft.player != null) {
                minecraft.player.sendSystemMessage(Component.translatable(
                    "screen.credit_advisor.error_insufficient_rating",
                    type.getRequiredRating().getDisplayName(),
                    creditRating.getDisplayName()
                ));
            }
            return;
        }

        // Sende Antrag an Server
        NPCNetworkHandler.sendToServer(new ApplyCreditLoanPacket(type.ordinal()));

        // Schließe GUI nach Antrag
        this.onClose();
    }

    /**
     * Zahlt den aktiven Kredit vorzeitig zurück
     */
    private void handleRepayLoan() {
        if (!hasActiveLoan) {
            return;
        }

        NPCNetworkHandler.sendToServer(new RepayCreditLoanPacket());
        this.onClose();
    }

    /**
     * Fordert aktuelle Kredit-Daten vom Server an
     */
    private void requestCreditData() {
        NPCNetworkHandler.sendToServer(new RequestCreditDataPacket());
    }

    /**
     * Wird vom Server über Packet aufgerufen um Daten zu aktualisieren
     */
    public void updateCreditData(int score, int ratingOrdinal, boolean hasLoan,
                                  String loanType, double remaining, double daily,
                                  int progress, int remainingDays) {
        this.creditScore = score;
        this.creditRating = CreditScore.CreditRating.values()[
            Math.max(0, Math.min(ratingOrdinal, CreditScore.CreditRating.values().length - 1))
        ];
        this.hasActiveLoan = hasLoan;
        this.activeLoanType = loanType;
        this.activeLoanRemaining = remaining;
        this.activeLoanDaily = daily;
        this.activeLoanProgress = progress;
        this.activeLoanRemainingDays = remainingDays;

        // Update Button-Sichtbarkeit
        updateButtonVisibility();
    }

    /**
     * One state at a time: either the running loan or the list of loans.
     */
    private void updateButtonVisibility() {
        Button[] buttons = {starterLoanButton, standardLoanButton, premiumLoanButton, vipLoanButton};
        CreditLoan.CreditLoanType[] types = CreditLoan.CreditLoanType.values();
        for (int i = 0; i < buttons.length; i++) {
            UiButton row = (UiButton) buttons[i];
            boolean allowed = canTakeLoan(types[i]);
            row.visible = !hasActiveLoan;
            row.active = allowed;
            Component info = allowed
                ? Component.translatable("screen.credit_advisor.terms",
                    Math.round(types[i].getBaseInterestRate() * 100), types[i].getDurationDays())
                : Component.translatable("screen.credit_advisor.needs_rating",
                    types[i].getRequiredRating().getDisplayName());
            row.row(info, NpcGui.GREEN, "");
        }

        repayButton.visible = hasActiveLoan;
        repayButton.active = hasActiveLoan;
    }

    /**
     * Prüft ob ein Kredittyp basierend auf Rating verfügbar ist
     */
    private boolean canTakeLoan(CreditLoan.CreditLoanType type) {
        return creditRating.ordinal() <= type.getRequiredRating().ordinal();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);

        int textY = topPos + NpcGui.HEADER_H + 9;
        if (hasActiveLoan) {
            renderActiveLoan(guiGraphics, leftPos, textY);
        } else {
            guiGraphics.drawString(font, Component.translatable("screen.credit_advisor.max_loan",
                de.rolandsw.schedulemc.util.MoneyText.of(creditRating.getMaxLoanAmount(), 0)),
                leftPos + 8, textY, NpcGui.TEXT, false);
            Component balance = Component.translatable("screen.credit_advisor.balance",
                de.rolandsw.schedulemc.util.MoneyText.of(ClientBankDataCache.getBalance(), 2));
            guiGraphics.drawString(font, balance, leftPos + imageWidth - 8 - font.width(balance), textY,
                NpcGui.MUTED, false);
        }
    }

    private void renderActiveLoan(GuiGraphics g, int x, int y) {
        g.fill(x + 6, y - 3, x + imageWidth - 6, y + 62, NpcGui.SURFACE);
        g.fill(x + 6, y - 3, x + 9, y + 62, NpcGui.AMBER);
        g.drawString(font, Component.translatable("screen.credit_advisor.active_loan_header", activeLoanType.isEmpty() ? "" : de.rolandsw.schedulemc.economy.CreditLoan.CreditLoanType.valueOf(activeLoanType).getDisplayName()),
            x + 16, y + 3, NpcGui.TEXT, false);

        int barX = x + 16;
        int barY = y + 18;
        int barWidth = imageWidth - 70;
        g.fill(barX, barY, barX + barWidth, barY + 7, 0xFF101113);
        g.fill(barX, barY, barX + barWidth * activeLoanProgress / 100, barY + 7, NpcGui.GREEN);
        g.drawString(font, activeLoanProgress + "%", barX + barWidth + 6, barY, NpcGui.TEXT, false);

        g.drawString(font, Component.translatable("screen.credit_advisor.remaining",
            de.rolandsw.schedulemc.util.MoneyText.of(activeLoanRemaining, 2)), x + 16, y + 33, NpcGui.MUTED, false);
        g.drawString(font, Component.translatable("screen.credit_advisor.per_day",
            de.rolandsw.schedulemc.util.MoneyText.of(activeLoanDaily, 2), activeLoanRemainingDays),
            x + 16, y + 47, NpcGui.MUTED, false);

        g.drawWordWrap(font, Component.translatable("screen.credit_advisor.after_repay"),
            x + 8, y + 74, imageWidth - 16, NpcGui.MUTED);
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
            Component.translatable("screen.credit_advisor.header"),
            Component.literal(npc != null ? npc.getNpcName() : ""));
        NpcGui.headerRight(g, font, leftPos, topPos, imageWidth,
            Component.translatable("screen.credit_advisor.score_label").getString() + creditScore + "/1000",
            NpcGui.MUTED,
            creditRating.getStarsString() + " " + creditRating.getDisplayName(), 0xFF000000 | creditRating.getColor());
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // Everything is in the header
    }
}
