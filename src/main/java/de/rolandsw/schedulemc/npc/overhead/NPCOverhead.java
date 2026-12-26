package de.rolandsw.schedulemc.npc.overhead;

import de.rolandsw.schedulemc.config.ModConfigHandler;
import de.rolandsw.schedulemc.npc.crime.CrimeThrottle;
import de.rolandsw.schedulemc.npc.network.NPCNetworkHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-API fuer Texte ueber dem Kopf von NPCs und Spielern.
 * <ul>
 *   <li>{@link #status}: Statusanzeige, solange der Server sie erneuert (gleicher Schluessel wird aufgefrischt).</li>
 *   <li>{@link #say}: Sprechblase mit Lang-Schluessel; Dauer aus der Textlaenge, je Entitaet und Text gedrosselt.</li>
 * </ul>
 * Gesendet werden nur Lang-Schluessel und Argumente; uebersetzt wird beim Client.
 */
public final class NPCOverhead {

    /** Lang-Schluessel mit dem Wert "%s": reicht freien Text unveraendert durch. */
    public static final String LITERAL_KEY = "overhead.literal";
    /** (Spieler:Entitaet) -> {Status-Ordinal, Tick} der letzten Sendung, siehe {@link OverheadRules#shouldResend}. */
    private static final java.util.Map<String, long[]> LAST_SENT = new java.util.concurrent.ConcurrentHashMap<>();
    /** Hoechstens so viele Sprechblasen je Sekunde im ganzen Server. */
    private static final OverheadRules.RateLimit SPEECH_LIMIT = new OverheadRules.RateLimit(40, 20);
    private static final CrimeThrottle THROTTLE = new CrimeThrottle();
    /** Gleicher Text derselben Entitaet frueestens nach 3 s erneut (verhindert Blasen-Spam). */
    private static final long SAME_SPEECH_COOLDOWN_TICKS = 60;
    /** Statusanzeigen leben so lange, wie der Server sie nicht erneuert (kurz halten, damit sie nach Wegfall verschwinden). */
    public static final int STATUS_TICKS = 50;

    private NPCOverhead() {
    }

    /** Statusanzeige zeigen bzw. auffrischen. Der Aufrufer erneuert sie z. B. jede Sekunde, solange der Zustand gilt. */
    public static void status(Entity entity, OverheadStatus status, Object... args) {
        if (!enabled(entity)) return;
        List<String> list = new ArrayList<>();
        for (int i = 0; i < Math.min(args.length, OverheadRules.MAX_ARGS); i++) list.add(String.valueOf(args[i]));
        send(entity, new NPCOverheadPacket(entity.getId(), status.key(), list,
            status.style().ordinal(), true, STATUS_TICKS, false));
    }

    /** Statusanzeige nur fuer einen Spieler (z. B. Quest-Marker, die nur der betroffene Spieler sehen soll). */
    public static void statusTo(net.minecraft.server.level.ServerPlayer viewer, Entity entity, OverheadStatus status) {
        if (!enabled(entity)) return;
        long now = entity.level().getGameTime();
        String key = viewer.getUUID() + ":" + entity.getId();
        long[] last = LAST_SENT.get(key);
        if (last != null && !OverheadRules.shouldResend((int) last[0], last[1], now, status.ordinal())) return;
        if (LAST_SENT.size() > 2048) LAST_SENT.values().removeIf(v -> now - v[1] > 200);
        LAST_SENT.put(key, new long[] {status.ordinal(), now});
        NPCNetworkHandler.sendToPlayer(new NPCOverheadPacket(entity.getId(), status.key(), List.of(),
            status.style().ordinal(), true, STATUS_TICKS, false), viewer);
    }

    /** Sprechblase mit freiem, schon uebersetztem Text (Dialoge); wird gekuerzt. */
    public static boolean sayLiteral(Entity entity, String text, OverheadStatus.Style style) {
        String shortText = OverheadRules.shorten(text, OverheadRules.MAX_SPEECH_CHARS);
        return !shortText.isEmpty() && say(entity, LITERAL_KEY, style, shortText);
    }

    /** Sprechblase aus einer englischen {@code Tx}-Vorlage (der Schluessel existiert schon in den Sprachdateien). */
    public static boolean sayTx(Entity entity, OverheadStatus.Style style, String template, Object... args) {
        return say(entity, de.rolandsw.schedulemc.util.Tx.key(template), style, args);
    }

    public static void clearStatus(Entity entity, OverheadStatus status) {
        if (!enabled(entity)) return;
        send(entity, new NPCOverheadPacket(entity.getId(), status.key(), List.of(), 0, true, 1, true));
    }

    /**
     * Sprechblase.
     *
     * @param key   Lang-Schluessel des Textes
     * @param style Rahmen-/Farbstil
     * @param args  Argumente (werden gekuerzt)
     * @return ob die Blase gesendet wurde
     */
    public static boolean say(Entity entity, String key, OverheadStatus.Style style, Object... args) {
        if (!enabled(entity) || !ModConfigHandler.COMMON.OVERHEAD_SPEECH_ENABLED.get()) return false;
        List<String> list = new ArrayList<>();
        for (int i = 0; i < Math.min(args.length, OverheadRules.MAX_ARGS); i++) {
            String a = String.valueOf(args[i]);
            list.add(a.length() > OverheadRules.MAX_ARG_LENGTH ? a.substring(0, OverheadRules.MAX_ARG_LENGTH) : a);
        }
        long now = entity.level().getGameTime();
        if (!SPEECH_LIMIT.tryAcquire(now)) return false;
        if (!THROTTLE.tryAcquire("say:" + entity.getId() + ":" + key + list, now, SAME_SPEECH_COOLDOWN_TICKS)) return false;
        int length = Component.translatable(key, list.toArray()).getString().length();
        send(entity, new NPCOverheadPacket(entity.getId(), key, list, style.ordinal(), false,
            OverheadRules.speechTicks(length), false));
        return true;
    }

    private static boolean enabled(Entity entity) {
        return entity.level() instanceof ServerLevel && ModConfigHandler.COMMON.OVERHEAD_ENABLED.get();
    }

    private static void send(Entity entity, NPCOverheadPacket packet) {
        double radius = ModConfigHandler.COMMON.OVERHEAD_MAX_DISTANCE.get();
        NPCNetworkHandler.INSTANCE.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
            entity.getX(), entity.getY(), entity.getZ(), radius, entity.level().dimension())), packet);
    }
}
