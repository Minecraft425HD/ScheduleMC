package de.rolandsw.schedulemc.npc.overhead;

import java.util.ArrayList;
import java.util.List;

/**
 * Regeln fuer Texte ueber dem Kopf (rein, ohne Minecraft): Dauer, Ueberblendung und der Stapel aktiver Eintraege je
 * Entitaet. Eintraege mit gleichem Schluessel (Statusanzeigen, wiederholte Rufe) werden aufgefrischt statt gestapelt.
 */
public final class OverheadRules {

    public static final int MIN_TICKS = 40;
    public static final int MAX_TICKS = 200;
    public static final int TICKS_PER_CHAR = 2;
    /** Hoechstens so viele Eintraege uebereinander je Entitaet. */
    public static final int MAX_STACK = 3;
    public static final int FADE_TICKS = 8;
    public static final int MAX_LINES = 3;
    public static final int MAX_ARGS = 4;
    public static final int MAX_ARG_LENGTH = 200;
    /** Laengste Sprechblase aus freiem Text (Dialoge); laengere Texte werden am Wortende gekuerzt. */
    public static final int MAX_SPEECH_CHARS = 110;

    private OverheadRules() {
    }

    /** Kuerzt Text auf {@code max} Zeichen am letzten Wortende und haengt "..." an (ein Zeichen "…"). */
    public static String shorten(String text, int max) {
        if (text == null) return "";
        String t = text.strip();
        if (t.length() <= max) return t;
        int cut = t.lastIndexOf(' ', max - 1);
        if (cut < max / 2) cut = max - 1;
        return t.substring(0, cut).stripTrailing() + "\u2026";
    }

    /** Anzeigedauer einer Sprechblase aus der Textlaenge. */
    public static int speechTicks(int textLength) {
        return Math.max(MIN_TICKS, Math.min(MAX_TICKS, MIN_TICKS + TICKS_PER_CHAR * Math.max(0, textLength)));
    }

    /** Deckkraft 0..1 mit Ein- und Ausblenden. */
    public static float alpha(long now, long startTick, long endTick) {
        if (now < startTick || now >= endTick) return 0f;
        float in = Math.min(1f, (now - startTick + 1) / (float) FADE_TICKS);
        float out = Math.min(1f, (endTick - now) / (float) FADE_TICKS);
        return Math.max(0f, Math.min(in, out));
    }

    /** Statusanzeigen werden nur erneuert, wenn sie sich aendern oder die Anzeige bald ablaeuft (spart Pakete). */
    public static final int STATUS_REFRESH_TICKS = 35;

    public static boolean shouldResend(int lastStatusOrdinal, long lastTick, long now, int newStatusOrdinal) {
        return lastStatusOrdinal != newStatusOrdinal || now - lastTick >= STATUS_REFRESH_TICKS;
    }

    /** Zaehlt Sendungen je Zeitfenster; verhindert Paketflut durch Sprechblasen (z. B. viele NPCs gleichzeitig). */
    public static final class RateLimit {
        private final int maxPerWindow;
        private final long windowTicks;
        private long windowStart = Long.MIN_VALUE;
        private int count;

        public RateLimit(int maxPerWindow, long windowTicks) {
            this.maxPerWindow = maxPerWindow;
            this.windowTicks = windowTicks;
        }

        public synchronized boolean tryAcquire(long now) {
            if (windowStart == Long.MIN_VALUE || now - windowStart >= windowTicks || now < windowStart) {
                windowStart = now;
                count = 0;
            }
            if (count >= maxPerWindow) return false;
            count++;
            return true;
        }
    }

    /** Ein aktiver Eintrag; {@code style} ist ein Ordinal von {@link OverheadStatus.Style}. */
    public record Entry(String key, List<String> args, int style, boolean status, long startTick, long endTick) {
    }

    /** Aktive Eintraege einer Entitaet, aelteste zuerst. */
    public static final class Stack {
        private final List<Entry> entries = new ArrayList<>();

        /** Fuegt hinzu oder frischt auf (gleicher Schluessel + gleiche Argumente); entfernt Abgelaufene; begrenzt die Hoehe. */
        public void add(Entry e, long now) {
            prune(now);
            // Status mit wechselnden Argumenten (Countdown) ersetzt den alten; Sprechblasen nur bei gleichem Text
            entries.removeIf(o -> o.key().equals(e.key()) && (e.status() || o.args().equals(e.args())));
            entries.add(e);
            while (entries.size() > MAX_STACK) {
                // Zuerst die aeltesten Sprechblasen opfern, Statusanzeigen moeglichst behalten
                int victim = 0;
                for (int i = 0; i < entries.size(); i++) {
                    if (!entries.get(i).status()) {
                        victim = i;
                        break;
                    }
                }
                entries.remove(victim);
            }
        }

        public void prune(long now) {
            entries.removeIf(o -> now >= o.endTick());
        }

        /** Statusanzeigen zuerst (unten), darueber die Sprechblasen. */
        public List<Entry> active(long now) {
            prune(now);
            List<Entry> out = new ArrayList<>(entries.size());
            for (Entry e : entries) if (e.status()) out.add(e);
            for (Entry e : entries) if (!e.status()) out.add(e);
            return out;
        }

        public boolean isEmpty(long now) {
            prune(now);
            return entries.isEmpty();
        }

        public void remove(String key) {
            entries.removeIf(o -> o.key().equals(key));
        }
    }
}
