package de.rolandsw.schedulemc.npc.overhead;

import net.minecraft.client.Minecraft;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Client-Zustand der Texte ueber dem Kopf (Entity-ID -> Stapel). Nur im Render-/Netzwerk-Thread des Clients benutzt. */
public final class NPCOverheadClient {

    /** Harte Obergrenze gegen Spam: so viele Entitaeten gleichzeitig mit Text. */
    private static final int MAX_ENTITIES = 64;
    private static final Map<Integer, OverheadRules.Stack> STACKS = new ConcurrentHashMap<>();

    private NPCOverheadClient() {
    }

    static void receive(int entityId, String key, List<String> args, int style, boolean status,
                        int durationTicks, boolean clear) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (clear) {
            OverheadRules.Stack s = STACKS.get(entityId);
            if (s != null) s.remove(key);
            return;
        }
        long now = mc.level.getGameTime();
        if (STACKS.size() >= MAX_ENTITIES && !STACKS.containsKey(entityId)) {
            STACKS.entrySet().removeIf(e -> e.getValue().isEmpty(now));
            if (STACKS.size() >= MAX_ENTITIES) return;
        }
        int ticks = Math.max(1, Math.min(OverheadRules.MAX_TICKS, durationTicks));
        STACKS.computeIfAbsent(entityId, id -> new OverheadRules.Stack())
            .add(new OverheadRules.Entry(key, args, style, status, now, now + ticks), now);
    }

    /** Aktive Eintraege einer Entitaet (leer, wenn keine); raeumt leere Stapel auf. */
    public static List<OverheadRules.Entry> active(int entityId, long now) {
        OverheadRules.Stack s = STACKS.get(entityId);
        if (s == null) return List.of();
        List<OverheadRules.Entry> list = s.active(now);
        if (list.isEmpty()) STACKS.remove(entityId);
        return list;
    }

    public static void clearAll() {
        STACKS.clear();
        NPCOverheadRenderer.clearCache();
    }
}
