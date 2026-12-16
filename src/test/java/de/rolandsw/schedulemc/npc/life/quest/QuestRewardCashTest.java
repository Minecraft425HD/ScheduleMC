package de.rolandsw.schedulemc.npc.life.quest;

import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.economy.WalletManager;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestRewardCashTest {

    @Test
    void questMoneyIsPaidAsCashNotToTheBankAccount() {
        UUID player = UUID.randomUUID();
        double bankBefore = EconomyManager.getBalance(player);
        double walletBefore = WalletManager.getBalance(player);

        QuestReward.payCash(player, 250);
        QuestReward.payCash(player, 50);

        assertEquals(walletBefore + 300, WalletManager.getBalance(player), 1e-9);
        assertEquals(bankBefore, EconomyManager.getBalance(player), 1e-9);
    }
}
