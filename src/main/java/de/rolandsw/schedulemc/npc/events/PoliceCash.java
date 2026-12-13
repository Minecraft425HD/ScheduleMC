package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.economy.WalletManager;

import java.util.UUID;

/** Cash handling for police actions: the cash lives in the {@link WalletManager}, not in the wallet item. */
final class PoliceCash {

    private PoliceCash() {
    }

    /** Cash the player carries. */
    static double cashOnHand(UUID player) {
        return WalletManager.getBalance(player);
    }

    /**
     * Charges the fine from the player's cash. If there is not enough, all cash is confiscated instead.
     *
     * @return true if the fine was paid in full, false if the cash was confiscated
     */
    static boolean payFineOrConfiscate(UUID player, double fine) {
        if (WalletManager.removeMoney(player, fine)) {
            return true;
        }
        WalletManager.setBalance(player, 0.0);
        return false;
    }
}
