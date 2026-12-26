package de.rolandsw.schedulemc.npc.crime;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reine Hilfsklasse (ohne Minecraft): Cooldowns und Versuchs-Zaehler fuer Verbrechen.
 * Zeit wird als Tick uebergeben, damit alles testbar ist.
 */
public final class CrimeThrottle {

    private final Map<String, Long> lastTrigger = new ConcurrentHashMap<>();
    private final Map<String, Deque<Long>> attempts = new ConcurrentHashMap<>();

    /** true, wenn seit dem letzten Mal mindestens {@code cooldownTicks} vergangen sind; setzt dann den Zeitpunkt. */
    public boolean tryAcquire(String key, long now, long cooldownTicks) {
        Long last = lastTrigger.get(key);
        if (last != null && now - last < cooldownTicks) {
            return false;
        }
        lastTrigger.put(key, now);
        return true;
    }

    /**
     * Zaehlt einen Versuch. Gibt true zurueck, sobald {@code threshold} Versuche innerhalb von {@code windowTicks}
     * erreicht sind; der Zaehler wird dann zurueckgesetzt.
     */
    public boolean recordAttempt(String key, long now, long windowTicks, int threshold) {
        Deque<Long> q = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            q.addLast(now);
            while (!q.isEmpty() && now - q.peekFirst() > windowTicks) {
                q.pollFirst();
            }
            if (q.size() >= threshold) {
                q.clear();
                return true;
            }
            return false;
        }
    }

    public void clear() {
        lastTrigger.clear();
        attempts.clear();
    }
}
