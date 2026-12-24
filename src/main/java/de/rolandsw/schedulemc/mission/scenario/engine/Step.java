package de.rolandsw.schedulemc.mission.scenario.engine;

import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Baukasten fuer Bausteine und die wiederkehrenden Ablaeufe: ankommen, durchhalten,
 * eine Aktion per Schleichen ausfuehren und einen NPC ansprechen.
 */
public class Step implements BlockHandler {

    public interface NpcClick {
        boolean click(BlockContext c, ServerPlayer player, CustomNPCEntity npc);
    }

    public interface Damage {
        void on(BlockContext c, ServerPlayer player, LivingEntity victim, DamageSource source);
    }

    public interface Event {
        void on(BlockContext c, ServerPlayer player, String key, int amount, String detail);
    }

    /** Dauer einer Aktion nach Schwierigkeit 1-5 in Sekunden. */
    static final int[] ACTION_SECONDS = {3, 5, 8, 12, 16};

    private final Function<BlockContext, MutableComponent> hint;
    private Consumer<BlockContext> onStart;
    private Consumer<BlockContext> onTick;
    private NpcClick onNpc;
    private Damage onKill;
    private Damage onHurt;
    private Event onEvent;
    private BiConsumer<BlockContext, Integer> onChoose;
    private Consumer<BlockContext> onEnd;

    public Step onEnd(Consumer<BlockContext> fn) {
        this.onEnd = fn;
        return this;
    }

    @Override
    public void end(BlockContext c) {
        if (onEnd != null) onEnd.accept(c);
    }

    private Step(Function<BlockContext, MutableComponent> hint) {
        this.hint = hint;
    }

    public static Step of(Function<BlockContext, MutableComponent> hint) {
        return new Step(hint);
    }

    /** Ohne Anzeige, wird sofort erledigt. */
    public static Step instant(Consumer<BlockContext> effect) {
        return new Step(null).onStart(c -> {
            effect.accept(c);
            c.done();
        });
    }

    public Step onStart(Consumer<BlockContext> fn) {
        this.onStart = fn;
        return this;
    }

    public Step onTick(Consumer<BlockContext> fn) {
        this.onTick = fn;
        return this;
    }

    public Step onNpc(NpcClick fn) {
        this.onNpc = fn;
        return this;
    }

    public Step onKill(Damage fn) {
        this.onKill = fn;
        return this;
    }

    public Step onHurt(Damage fn) {
        this.onHurt = fn;
        return this;
    }

    public Step onEvent(Event fn) {
        this.onEvent = fn;
        return this;
    }

    public Step onChoose(BiConsumer<BlockContext, Integer> fn) {
        this.onChoose = fn;
        return this;
    }

    // ═══════════════════════════════════════════════════════════
    // ABLAEUFE
    // ═══════════════════════════════════════════════════════════

    /** Fertig, sobald ein Teilnehmer die Bedingung erfuellt. */
    public Step until(BiPredicate<BlockContext, ServerPlayer> condition) {
        return onTick(c -> {
            for (ServerPlayer player : c.players) {
                if (condition.test(c, player)) {
                    c.done();
                    return;
                }
            }
        });
    }

    /**
     * Die Bedingung muss {@code ticks} lang gelten.
     *
     * @param reset true: beim Verlassen beginnt die Zeit neu
     */
    public Step hold(Function<BlockContext, Integer> ticks, BiPredicate<BlockContext, ServerPlayer> condition,
                     boolean reset) {
        return onTick(c -> {
            ServerPlayer holder = null;
            for (ServerPlayer player : c.players) {
                if (condition.test(c, player)) {
                    holder = player;
                    break;
                }
            }
            if (holder == null) {
                if (reset) c.state.progress = 0;
                return;
            }
            int needed = ticks.apply(c);
            c.state.progress += ScenarioEngine.STEP_TICKS;
            c.progressBar(holder, c.state.progress, needed);
            if (c.state.progress >= needed) c.done();
        });
    }

    /**
     * Aktion: am Ziel schleichen, bis der Balken voll ist. Mit {@code time_limit} laeuft ab der
     * ersten Aktion eine Uhr.
     */
    public Step sneak(Function<BlockContext, Integer> ticks, BiPredicate<BlockContext, ServerPlayer> atTarget,
                      BiConsumer<BlockContext, ServerPlayer> success) {
        return onTick(c -> {
            int needed = ticks.apply(c);
            int limit = c.num("time_limit", 0) * 20;
            // Die Aktion muss innerhalb des Zeitlimits zu schaffen sein
            if (limit > 0) needed = Math.min(needed, Math.max(ScenarioEngine.STEP_TICKS, limit * 4 / 5));
            if (limit > 0 && c.state.progress > 0) {
                c.state.elapsed += ScenarioEngine.STEP_TICKS;
                if (c.state.elapsed > limit) {
                    c.fail("Time is up!");
                    return;
                }
            }
            for (ServerPlayer player : c.players) {
                if (player.isShiftKeyDown() && atTarget.test(c, player)) {
                    c.state.progress += ScenarioEngine.STEP_TICKS;
                    c.progressBar(player, c.state.progress, needed);
                    if (c.state.progress >= needed) {
                        success.accept(c, player);
                        c.done();
                    }
                    return;
                }
            }
        });
    }

    /** Aktion mit Dauer nach dem Parameter {@code difficulty}. */
    public static int byDifficulty(BlockContext c) {
        return ACTION_SECONDS[c.difficulty() - 1] * 20;
    }

    /** Rechtsklick auf den passenden NPC; {@code effect} entscheidet, ob der Block damit erledigt ist. */
    public Step talk(String nameKey, NpcClick effect) {
        return onNpc((c, player, npc) -> {
            if (!c.matches(npc, nameKey)) return false;
            if (effect.click(c, player, npc)) c.done();
            return true;
        });
    }

    // ═══════════════════════════════════════════════════════════
    // BlockHandler
    // ═══════════════════════════════════════════════════════════

    @Override
    public MutableComponent hint(BlockContext c) {
        return hint == null ? null : hint.apply(c);
    }

    @Override
    public void start(BlockContext c) {
        if (onStart != null) onStart.accept(c);
    }

    @Override
    public void tick(BlockContext c) {
        if (onTick != null) onTick.accept(c);
    }

    @Override
    public boolean npc(BlockContext c, ServerPlayer player, CustomNPCEntity npc) {
        return onNpc != null && onNpc.click(c, player, npc);
    }

    @Override
    public void kill(BlockContext c, ServerPlayer player, LivingEntity victim, DamageSource source) {
        if (onKill != null) onKill.on(c, player, victim, source);
    }

    @Override
    public void hurt(BlockContext c, ServerPlayer player, LivingEntity victim, DamageSource source) {
        if (onHurt != null) onHurt.on(c, player, victim, source);
    }

    @Override
    public void event(BlockContext c, ServerPlayer player, String key, int amount, String detail) {
        if (onEvent != null) onEvent.on(c, player, key, amount, detail);
    }

    @Override
    public void choose(BlockContext c, ServerPlayer player, int option) {
        if (onChoose != null) onChoose.accept(c, option);
    }
}
