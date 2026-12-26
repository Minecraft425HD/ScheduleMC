package de.rolandsw.schedulemc.economy;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Typen von Transaktionen im Economy-System
 */
public enum TransactionType {
    TRANSFER,
    ATM_DEPOSIT,
    ATM_WITHDRAW,
    DEATH_FEE,
    ADMIN_SET,
    ADMIN_GIVE,
    ADMIN_TAKE,
    NPC_PURCHASE,
    VEHICLE_PURCHASE,
    WORKSHOP_FEE,
    ATM_FEE,
    TRANSFER_FEE,
    TAX_INCOME,
    TAX_SALES,
    TAX_PROPERTY,
    INTEREST,
    INTEREST_SAVINGS,
    LOAN_DISBURSEMENT,
    LOAN_REPAYMENT,
    LOAN_INTEREST,
    OVERDRAFT_FEE,
    BOND_PURCHASE,
    BOND_MATURITY,
    INSURANCE_PAYMENT,
    INSURANCE_PAYOUT,
    STATE_SUBSIDY,
    STATE_SPENDING,
    SAVINGS_DEPOSIT,
    SAVINGS_WITHDRAW,
    DAILY_REWARD,
    PLOT_PURCHASE,
    PLOT_SALE,
    PLOT_RENT,
    TAX_VAT,          // MwSt. auf Grundstückskauf (19%)
    TAX_SPECULATION,  // Spekulationssteuer beim Weiterverkauf innerhalb 7 Tage (40%)
    OVERDRAFT_REPAY_WALLET,
    OVERDRAFT_REPAY_SAVINGS,
    PRISON_DEBT_CLEARED,
    OTHER;

    public net.minecraft.network.chat.MutableComponent getDisplayComponent() {
        return Component.translatable("enum.transaction_type." + this.name().toLowerCase(Locale.ROOT));
    }

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    public net.minecraft.network.chat.Component displayName() {
        return Component.translatable("enum.transaction_type." + this.name().toLowerCase(Locale.ROOT));
    }

    public String getDisplayName() {
        return displayName().getString();
    }
}
