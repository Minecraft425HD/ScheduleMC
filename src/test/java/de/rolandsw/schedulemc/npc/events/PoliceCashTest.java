package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.economy.WalletManager;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PoliceCashTest {

    @Test
    void fineIsChargedFromTheWalletWhenCovered() {
        UUID p = UUID.randomUUID();
        WalletManager.setBalance(p, 1200);
        assertEquals(1200, PoliceCash.cashOnHand(p), 1e-9);

        assertTrue(PoliceCash.payFineOrConfiscate(p, 500));
        assertEquals(700, WalletManager.getBalance(p), 1e-9);
    }

    @Test
    void allCashIsConfiscatedWhenTheFineIsNotCovered() {
        UUID p = UUID.randomUUID();
        WalletManager.setBalance(p, 300);

        assertFalse(PoliceCash.payFineOrConfiscate(p, 500));
        assertEquals(0, WalletManager.getBalance(p), 1e-9);
    }
}
