package de.rolandsw.schedulemc.npc.life.witness;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Witness calls")
class WitnessCallTest {

    private static WitnessReport report() {
        return new WitnessReport(UUID.randomUUID(), UUID.randomUUID(), CrimeType.ROBBERY, new BlockPos(0, 0, 0), 10L, 0L);
    }

    @Test
    void callDurationIsThreeToSixSeconds() {
        assertEquals(3, WitnessCallRules.callSeconds(0.0));
        assertEquals(6, WitnessCallRules.callSeconds(0.9999));
        for (int i = 0; i < 100; i++) {
            int s = WitnessCallRules.callSeconds(i / 100.0);
            assertTrue(s >= 3 && s <= 6);
        }
    }

    @Test
    void callChanceDecidesIfAWitnessCalls() {
        assertTrue(WitnessCallRules.willCall(0.5, 0.7));
        assertFalse(WitnessCallRules.willCall(0.9, 0.7));
        assertFalse(WitnessCallRules.willCall(0.0, 0.0));
    }

    @Test
    void armedCriminalClosebyThreatensTheWitness() {
        assertTrue(WitnessCallRules.isThreatened(3, true));
        assertFalse(WitnessCallRules.isThreatened(3, false));
        assertFalse(WitnessCallRules.isThreatened(10, true));
    }

    @Test
    void callCompletesAfterItsSeconds() {
        WitnessReport r = report();
        r.setWillCall(true);
        r.startCall(3);
        assertTrue(r.isCallActive());
        assertFalse(r.tickCall());
        assertFalse(r.tickCall());
        assertTrue(r.tickCall());
    }

    @Test
    void cancelledCallNeverCompletes() {
        WitnessReport r = report();
        r.setWillCall(true);
        r.startCall(3);
        r.cancelCall();
        assertFalse(r.isCallActive());
        assertFalse(r.hasRunningCall());
        assertFalse(r.tickCall());
    }

    @Test
    void briberyStopsTheCallButItIsStillRunningUntilTheManagerInterrupts() {
        WitnessReport r = report();
        r.setWillCall(true);
        r.startCall(5);
        r.markAsBribed(100);
        assertFalse(r.isCallActive());
        assertTrue(r.hasRunningCall());
    }

    @Test
    void crimeCanBeHandedToAnotherReport() {
        WitnessReport a = report();
        a.carryCrime(3);
        assertTrue(a.carriesCrime());
        int stars = a.releaseCrime();
        assertEquals(3, stars);
        assertFalse(a.carriesCrime());
        assertEquals(0, a.getPendingStars());
        WitnessReport b = report();
        b.carryCrime(stars);
        assertEquals(3, b.getPendingStars());
    }

    @Test
    void callStateSurvivesSaveAndLoad() {
        WitnessReport r = report();
        r.setWillCall(true);
        r.carryCrime(2);
        WitnessReport loaded = WitnessReport.load(r.save());
        assertTrue(loaded.willCall());
        assertTrue(loaded.carriesCrime());
        assertTrue(loaded.hasRunningCall(), "call restarts after a reload");
    }
}
