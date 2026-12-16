package de.rolandsw.schedulemc.npc.crime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PoliceBalance")
class PoliceBalanceTest {

    @Test
    @DisplayName("Strafe folgt den Taten, nicht den Sternen")
    void sentenceFollowsCrimes() {
        // Kleine Tat (500 EUR, 1 Tag) vs. schwere Tat (20000 EUR, 10 Tage), beide bei 3 Sternen, viel Geld
        var small = PoliceBalance.sentence(List.of(500.0), List.of(1), 3, 1_000_000);
        var big = PoliceBalance.sentence(List.of(20000.0), List.of(10), 3, 1_000_000);
        assertEquals(500.0, small.fine(), 0.001);
        assertEquals(20000.0, big.fine(), 0.001);
        assertTrue(big.jailSeconds() > small.jailSeconds());
    }

    @Test
    @DisplayName("Geldstrafe ist auf 35 % des Vermoegens gedeckelt")
    void fineCappedByAssets() {
        var s = PoliceBalance.sentence(List.of(100_000.0), List.of(20), 5, 10_000);
        assertEquals(3500.0, s.fine(), 0.001);
    }

    @Test
    @DisplayName("Arme zahlen mindestens die Sternenmindeststrafe, soweit vorhanden")
    void floorForPoorPlayers() {
        var s = PoliceBalance.sentence(List.of(20000.0), List.of(10), 2, 100);
        assertEquals(1000.0, s.fine(), 0.001);          // floor = 2 * 500
        // Vermoegen 100 < 1000: nicht voll bezahlbar -> Haft laenger als bei Zahlungsfaehigkeit
        var paid = PoliceBalance.sentence(List.of(20000.0), List.of(10), 2, 1_000_000);
        assertTrue(s.jailSeconds() > paid.jailSeconds());
    }

    @Test
    @DisplayName("Haft liegt zwischen Minimum und Maximum")
    void jailBounds() {
        var tiny = PoliceBalance.sentence(List.of(100.0), List.of(0), 1, 1_000_000);
        assertEquals(PoliceBalance.JAIL_MIN_SECONDS, tiny.jailSeconds());
        var huge = PoliceBalance.sentence(List.of(1.0, 1.0, 1.0), List.of(50, 50, 50), 5, 1_000_000);
        assertEquals(PoliceBalance.JAIL_MAX_SECONDS, huge.jailSeconds());
    }

    @Test
    @DisplayName("Ohne Records gilt der Sternen-Rueckfall (60 s, 500 EUR je Stern)")
    void fallbackWithoutRecords() {
        var s = PoliceBalance.sentence(List.of(), List.of(), 3, 1_000_000);
        assertEquals(1500.0, s.fine(), 0.001);
        assertEquals(180, s.jailSeconds());
    }

    @Test
    @DisplayName("Nicht bezahlbare Strafe verlaengert die Haft um 50 %")
    void unpaidExtendsJail() {
        var rich = PoliceBalance.sentence(List.of(2000.0), List.of(3), 2, 1_000_000);
        var broke = PoliceBalance.sentence(List.of(2000.0), List.of(3), 2, 0);
        assertEquals(Math.round(rich.jailSeconds() * PoliceBalance.UNPAID_JAIL_FACTOR), broke.jailSeconds());
    }

    @Test
    @DisplayName("Kaution = Strafe x 1,25, nie unter der Mindeststrafe")
    void bail() {
        var s = PoliceBalance.sentence(List.of(4000.0), List.of(3), 2, 1_000_000);
        assertEquals(5000.0, s.bail(), 0.001);
        var tiny = PoliceBalance.sentence(List.of(100.0), List.of(1), 4, 1_000_000);
        assertEquals(2000.0, tiny.bail(), 0.001);
    }

    @Test
    @DisplayName("Globale Fahndungsstufe ist das Maximum aller Online-Spieler")
    void globalWanted() {
        assertEquals(0, PoliceBalance.globalWantedLevel(List.of()));
        assertEquals(4, PoliceBalance.globalWantedLevel(List.of(1, 4, 2)));
    }

    @Test
    @DisplayName("Raid-Typ richtet sich nach der Menge")
    void raidType() {
        assertFalse(PoliceBalance.isLargeDrugRaid(3, 1000));
        assertTrue(PoliceBalance.isLargeDrugRaid(PoliceBalance.RAID_LARGE_ITEM_COUNT, 0));
        assertTrue(PoliceBalance.isLargeDrugRaid(0, PoliceBalance.RAID_LARGE_CASH));
    }

    @org.junit.jupiter.api.Test
    void evidenceMultiplierScalesJailWithinLimits() {
        assertEquals(PoliceBalance.JAIL_MIN_SECONDS, PoliceBalance.jailWithEvidence(40, 0.5f));
        assertEquals(200, PoliceBalance.jailWithEvidence(100, 2.0f));
        assertEquals(PoliceBalance.JAIL_MAX_SECONDS, PoliceBalance.jailWithEvidence(800, 2.0f));
        assertEquals(0, PoliceBalance.jailWithEvidence(0, 2.0f));
    }
}
