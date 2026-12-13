package de.rolandsw.schedulemc.npc.crime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ShopRobberyRules")
class ShopRobberyRulesTest {

    @Test
    void tillFillsFromSalesAndIsCapped() {
        assertEquals(15, ShopRobberyRules.tillAfterSale(0, 100));
        assertEquals(ShopRobberyRules.TILL_CAP, ShopRobberyRules.tillAfterSale(790, 10_000));
        assertEquals(40, ShopRobberyRules.tillAfterSale(40, 0));
    }

    @Test
    void lootIsNeverAboveCapAndZeroForAnAlmostEmptyRegister() {
        assertEquals(0, ShopRobberyRules.loot(0));
        assertEquals(0, ShopRobberyRules.loot(ShopRobberyRules.MIN_LOOT - 1));
        assertEquals(ShopRobberyRules.MIN_LOOT, ShopRobberyRules.loot(ShopRobberyRules.MIN_LOOT));
        assertEquals(ShopRobberyRules.TILL_CAP, ShopRobberyRules.loot(1_000_000));
    }

    @Test
    void robberyNeverPaysMoreThanTheMinimumPenalty() {
        // 3 stars at the per-star fine floor must exceed the best possible loot
        assertTrue(3 * PoliceBalance.FINE_FLOOR_PER_STAR > ShopRobberyRules.TILL_CAP);
    }

    @Test
    void shopCanBeRobbedOncePerDay() {
        assertTrue(ShopRobberyRules.shopReady(-1, 0));
        assertFalse(ShopRobberyRules.shopReady(5, 5));
        assertTrue(ShopRobberyRules.shopReady(5, 6));
    }

    @Test
    void playerHasACooldown() {
        assertTrue(ShopRobberyRules.playerReady(0, 100));
        assertFalse(ShopRobberyRules.playerReady(1000, 1000 + ShopRobberyRules.PLAYER_COOLDOWN_TICKS - 1));
        assertTrue(ShopRobberyRules.playerReady(1000, 1000 + ShopRobberyRules.PLAYER_COOLDOWN_TICKS));
    }
}
