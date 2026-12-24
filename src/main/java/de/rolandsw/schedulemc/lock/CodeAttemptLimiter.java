package de.rolandsw.schedulemc.lock;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Begrenzt Code-Eingaben je Spieler: mindestens eine Sekunde Abstand, nach
 * {@value #MAX_FAILURES} Fehlversuchen eine Sperre von einer Minute.
 */
public final class CodeAttemptLimiter {

    static final int MAX_FAILURES = 5;
    static final long MIN_GAP_TICKS = 20;
    static final long LOCKOUT_TICKS = 1200;

    private static final class State {
        private long blockedUntil;
        private int failures;
    }

    private final Map<UUID, State> states = new ConcurrentHashMap<>();

    public boolean mayTry(UUID player, long now) {
        State state = states.get(player);
        return state == null || now >= state.blockedUntil || state.blockedUntil - now > LOCKOUT_TICKS;
    }

    public void record(UUID player, long now, boolean correct) {
        if (correct) {
            states.remove(player);
            return;
        }
        State state = states.computeIfAbsent(player, id -> new State());
        state.failures++;
        if (state.failures >= MAX_FAILURES) {
            state.failures = 0;
            state.blockedUntil = now + LOCKOUT_TICKS;
        } else {
            state.blockedUntil = now + MIN_GAP_TICKS;
        }
    }
}
