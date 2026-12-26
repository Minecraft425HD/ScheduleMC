package de.rolandsw.schedulemc.util;

import de.rolandsw.schedulemc.economy.EconomyManager;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldLifecycleTest {

    @Test
    void leavingAWorldForgetsItsAccounts() {
        UUID player = UUID.randomUUID();
        EconomyManager.setBalance(player, 250.0);
        WorldLifecycle.resetAll();
        assertEquals(0.0, EconomyManager.getBalance(player));
    }
}
