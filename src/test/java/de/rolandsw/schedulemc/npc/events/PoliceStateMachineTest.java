package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.npc.events.PoliceStateMachine.Input;
import de.rolandsw.schedulemc.npc.events.PoliceStateMachine.State;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PoliceStateMachine")
class PoliceStateMachineTest {

    private static Input in(boolean target, boolean hidden, boolean arrest, boolean warn, boolean fled,
                            boolean searching, boolean lost) {
        return new Input(target, hidden, arrest, warn, fled, searching, lost, false, false);
    }

    @Test
    void noTargetMeansPatrol() {
        assertEquals(State.PATROL, PoliceStateMachine.next(in(false, false, false, false, false, false, false)));
    }

    @Test
    void lostTargetOrOngoingSearchMeansSearch() {
        assertEquals(State.SEARCH, PoliceStateMachine.next(in(false, false, false, false, false, false, true)));
        assertEquals(State.SEARCH, PoliceStateMachine.next(in(false, false, false, false, false, true, false)));
    }

    @Test
    void hiddenTargetIsSearchedNotChased() {
        assertEquals(State.SEARCH, PoliceStateMachine.next(in(true, true, false, false, false, false, false)));
    }

    @Test
    void inRangeMeansArrest() {
        assertEquals(State.ARREST, PoliceStateMachine.next(in(true, false, true, true, false, false, false)));
    }

    @Test
    void lowStarsAreWarnedFirstThenChasedWhenTheyFlee() {
        assertEquals(State.WARN, PoliceStateMachine.next(in(true, false, false, true, false, false, false)));
        assertEquals(State.PURSUE, PoliceStateMachine.next(in(true, false, false, true, true, false, false)));
    }

    @Test
    void highStarsAreChasedImmediately() {
        assertEquals(State.PURSUE, PoliceStateMachine.next(in(true, false, false, false, false, false, false)));
    }

    @Test
    void resistanceMeansCombatButArrestRangeStillArrests() {
        Input engage = new Input(true, false, false, false, false, false, false, true, false);
        assertEquals(State.COMBAT, PoliceStateMachine.next(engage));
        Input close = new Input(true, false, true, false, false, false, false, true, false);
        assertEquals(State.ARREST, PoliceStateMachine.next(close));
    }

    @Test
    void combatBeatsWarning() {
        assertEquals(State.COMBAT, PoliceStateMachine.next(new Input(true, false, false, true, false, false, false, true, false)));
    }

    @Test
    void woundedRetreatsWhileTargetKnown() {
        assertEquals(State.RETREAT, PoliceStateMachine.next(new Input(true, false, true, false, false, false, false, true, true)));
        assertEquals(State.PATROL, PoliceStateMachine.next(new Input(false, false, false, false, false, false, false, false, true)));
    }

    @Test
    void hiddenTargetIsNotShotAt() {
        assertEquals(State.SEARCH, PoliceStateMachine.next(new Input(true, true, false, false, false, false, false, true, false)));
    }

    @Test
    void onlyPursuitMoves() {
        for (State s : State.values()) {
            assertEquals(s == State.PURSUE, PoliceStateMachine.moves(s), s.name());
        }
    }
}
