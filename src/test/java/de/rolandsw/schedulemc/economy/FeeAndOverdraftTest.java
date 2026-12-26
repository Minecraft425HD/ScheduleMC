package de.rolandsw.schedulemc.economy;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeeAndOverdraftTest {

    @Test
    void transferFeeIsAShareWithAMinimum() {
        assertEquals(FeeManager.getMinTransferFee(), FeeManager.getTransferFee(1.0));
        assertEquals(1_000_000 * FeeManager.getTransferFeePercentage(), FeeManager.getTransferFee(1_000_000), 0.001);
    }

    @Test
    void aTransferNeedsTheAmountAndTheFee() {
        UUID player = UUID.randomUUID();
        EconomyManager.setBalance(player, 100.0);
        assertFalse(FeeManager.canAffordTransfer(player, 100.0));
        assertTrue(FeeManager.canAffordTransfer(player, 100.0 - FeeManager.getMinTransferFee()));
    }

    @Test
    void spendingStopsAtTheOverdraftLimit() {
        UUID player = UUID.randomUUID();
        EconomyManager.setBalance(player, 0.0);
        assertTrue(EconomyManager.withdraw(player, 5000.0, TransactionType.ADMIN_TAKE, null));
        assertFalse(EconomyManager.withdraw(player, 0.01, TransactionType.ADMIN_TAKE, null));
        assertEquals(-5000.0, EconomyManager.getBalance(player), 0.001);
    }

    @Test
    void interestAndTaxesCanGoPastTheLimit() {
        UUID player = UUID.randomUUID();
        EconomyManager.setBalance(player, 0.0);
        EconomyManager.charge(player, 6000.0, TransactionType.OVERDRAFT_FEE, null);
        assertEquals(-6000.0, EconomyManager.getBalance(player), 0.001);
    }
}
