package de.rolandsw.schedulemc.managers;

import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.util.AbstractPersistenceManager;
import de.rolandsw.schedulemc.util.GsonHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.File;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tutorial/Onboarding-System fuer neue Spieler.
 *
 * Progressive Freischaltung:
 * Phase 1 (Tag 1):    Grundlagen (Economy, Plot kaufen)
 * Phase 2 (Tag 2-3):  Produktion (1 legale Kette)
 * Phase 3 (Tag 4-5):  NPCs und Handel
 * Phase 4 (Tag 6-7):  Gangs (Einladung erhalten)
 * Phase 5 (Tag 8-10): Illegale Produktion (wenn gewuenscht)
 * Phase 6 (Tag 11+):  Alle Systeme freigeschaltet
 */
public class TutorialManager extends AbstractPersistenceManager<Map<String, TutorialManager.PlayerTutorialData>> {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile TutorialManager instance;
    private static final Object INSTANCE_LOCK = new Object();

    private final ConcurrentHashMap<UUID, PlayerTutorialData> playerData = new ConcurrentHashMap<>();

    // Tutorial-Phasen
    public enum TutorialPhase {
        WELCOME(0, "tutorial.phase.welcome"),
        ECONOMY_BASICS(1, "tutorial.phase.economy_basics"),
        PLOT_SYSTEM(2, "tutorial.phase.plots"),
        PRODUCTION_BASICS(3, "tutorial.phase.production"),
        NPC_TRADING(4, "tutorial.phase.npc_trading"),
        GANG_INTRODUCTION(5, "tutorial.phase.gang"),
        ADVANCED_PRODUCTION(6, "tutorial.phase.advanced_production"),
        COMPLETED(7, "tutorial.phase.completed");

        private final int order;
        private final String displayName;

        TutorialPhase(int order, String displayName) {
            this.order = order;
            this.displayName = displayName;
        }

        public int getOrder() { return order; }
        /** Language key of the chapter name. */
        public String getDisplayName() { return displayName; }

        public Component getDisplayComponent() { return Component.translatable(displayName); }

        @Nullable
        public TutorialPhase next() {
            TutorialPhase[] values = values();
            int nextOrd = this.ordinal() + 1;
            return nextOrd < values.length ? values[nextOrd] : null;
        }
    }

    // Tutorial-Schritte innerhalb jeder Phase
    public enum TutorialStep {
        // Phase 1: Willkommen
        CHECK_BALANCE("tutorial.step.check_balance", TutorialPhase.WELCOME),
        VISIT_BANK("tutorial.step.visit_bank", TutorialPhase.WELCOME),

        // Phase 2: Economy
        EARN_MONEY("tutorial.step.earn_money", TutorialPhase.ECONOMY_BASICS),
        MAKE_TRANSFER("tutorial.step.make_transfer", TutorialPhase.ECONOMY_BASICS),

        // Phase 3: Plot
        BUY_PLOT("tutorial.step.buy_plot", TutorialPhase.PLOT_SYSTEM),
        PLACE_FURNITURE("tutorial.step.place_furniture", TutorialPhase.PLOT_SYSTEM),

        // Phase 4: Produktion
        START_PRODUCTION("tutorial.step.start_production", TutorialPhase.PRODUCTION_BASICS),
        SELL_PRODUCT("tutorial.step.sell_product", TutorialPhase.PRODUCTION_BASICS),

        // Phase 5: NPCs
        TALK_TO_NPC("tutorial.step.talk_to_npc", TutorialPhase.NPC_TRADING),
        TRADE_WITH_NPC("tutorial.step.trade_with_npc", TutorialPhase.NPC_TRADING),

        // Phase 6: Gangs
        JOIN_OR_CREATE_GANG("tutorial.step.join_or_create_gang", TutorialPhase.GANG_INTRODUCTION),
        COMPLETE_GANG_MISSION("tutorial.step.complete_gang_mission", TutorialPhase.GANG_INTRODUCTION),

        // Phase 7: Advanced
        START_ILLEGAL_PRODUCTION("tutorial.step.start_illegal_production", TutorialPhase.ADVANCED_PRODUCTION),
        EXPLORE_MARKET("tutorial.step.explore_market", TutorialPhase.ADVANCED_PRODUCTION);

        private final String description;
        private final TutorialPhase phase;

        TutorialStep(String description, TutorialPhase phase) {
            this.description = description;
            this.phase = phase;
        }

        /** Language key of the step description. */
        public String getDescription() { return description; }

        public Component getDescriptionComponent() { return Component.translatable(description); }
        public TutorialPhase getPhase() { return phase; }
    }

    // Spieler-Tutorial-Daten
    static class PlayerTutorialData {
        TutorialPhase currentPhase = TutorialPhase.WELCOME;
        Set<String> completedSteps = new HashSet<>();
        long firstJoinTimestamp = System.currentTimeMillis();
        boolean tutorialSkipped = false;

        public boolean isStepCompleted(TutorialStep step) {
            return completedSteps.contains(step.name());
        }

        public void completeStep(TutorialStep step) {
            completedSteps.add(step.name());
        }

        public int getPlayDays() {
            long elapsed = System.currentTimeMillis() - firstJoinTimestamp;
            return Math.max(1, (int) (elapsed / (24L * 60 * 60 * 1000)));
        }
    }

    // ═══════════════════════════════════════════════════════════
    // SINGLETON
    // ═══════════════════════════════════════════════════════════

    private TutorialManager(MinecraftServer server) {
        super(de.rolandsw.schedulemc.util.WorldPaths.file("schedulemc_tutorials.json"), GsonHelper.get());
        load();
    }

    @Nullable
    public static TutorialManager getInstance() { return instance; }

    public static TutorialManager initialize(MinecraftServer server) {
        TutorialManager result = instance;
        if (result == null) {
            synchronized (INSTANCE_LOCK) {
                result = instance;
                if (result == null) {
                    instance = result = new TutorialManager(server);
                }
            }
        }
        return result;
    }

    public static void resetInstance() {
        synchronized (INSTANCE_LOCK) {
            if (instance != null) instance.save();
            instance = null;
        }
    }

    // ═══════════════════════════════════════════════════════════
    // TUTORIAL LOGIC
    // ═══════════════════════════════════════════════════════════

    /**
     * Marks a tutorial step as completed for the given (online) player; does nothing if the tutorial
     * manager is not running or the player is offline.
     */
    public static void complete(UUID playerUUID, TutorialStep step) {
        TutorialManager manager = instance;
        if (manager == null || playerUUID == null) return;
        MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);
        if (player != null) {
            manager.completeStep(player, step);
        }
    }

    /** Current status text of the tutorial for the command. */
    public void sendStatus(ServerPlayer player) {
        PlayerTutorialData data = playerData.computeIfAbsent(player.getUUID(), k -> new PlayerTutorialData());
        if (data.tutorialSkipped || data.currentPhase == TutorialPhase.COMPLETED) {
            player.sendSystemMessage(Component.translatable("tutorial.status.finished"));
            return;
        }
        sendTutorialMessage(player, data);
    }

    public void onPlayerJoin(ServerPlayer player) {
        UUID uuid = player.getUUID();
        PlayerTutorialData data = playerData.computeIfAbsent(uuid, k -> {
            markDirty();
            return new PlayerTutorialData();
        });

        if (data.tutorialSkipped || data.currentPhase == TutorialPhase.COMPLETED) return;

        // Begruessung mit aktuellem Tutorial-Fortschritt
        sendTutorialMessage(player, data);
    }

    public void completeStep(ServerPlayer player, TutorialStep step) {
        UUID uuid = player.getUUID();
        PlayerTutorialData data = playerData.get(uuid);
        if (data == null || data.tutorialSkipped) return;

        if (!data.isStepCompleted(step)) {
            data.completeStep(step);
            markDirty();

            player.sendSystemMessage(Component.translatable("tutorial.step_done", step.getDescriptionComponent()));

            // Advance through every phase that is already fully completed (steps may be done out of order)
            TutorialPhase before = data.currentPhase;
            checkPhaseCompletion(player, data);

            // Phase unchanged: show the remaining steps of the current chapter
            if (data.currentPhase == before && data.currentPhase != TutorialPhase.COMPLETED) {
                sendNextSteps(player, data);
            }
        }
    }

    private static boolean isPhaseComplete(PlayerTutorialData data, TutorialPhase phase) {
        for (TutorialStep step : TutorialStep.values()) {
            if (step.getPhase() == phase && !data.isStepCompleted(step)) {
                return false;
            }
        }
        return true;
    }

    private void checkPhaseCompletion(ServerPlayer player, PlayerTutorialData data) {
        boolean advanced = false;
        while (data.currentPhase != TutorialPhase.COMPLETED && isPhaseComplete(data, data.currentPhase)) {
            TutorialPhase next = data.currentPhase.next();
            if (next == null) break;
            data.currentPhase = next;
            advanced = true;
        }
        if (!advanced) return;
        markDirty();

        if (data.currentPhase == TutorialPhase.COMPLETED) {
            player.sendSystemMessage(Component.translatable("tutorial.completed"));
        } else {
            player.sendSystemMessage(Component.translatable("tutorial.chapter_unlocked", data.currentPhase.getDisplayComponent()));
            sendTutorialMessage(player, data);
        }
    }

    public void skipTutorial(ServerPlayer player) {
        UUID uuid = player.getUUID();
        PlayerTutorialData data = playerData.computeIfAbsent(uuid, k -> new PlayerTutorialData());
        data.tutorialSkipped = true;
        data.currentPhase = TutorialPhase.COMPLETED;
        markDirty();

        player.sendSystemMessage(Component.translatable("tutorial.skipped"));
    }

    public TutorialPhase getPlayerPhase(UUID playerUUID) {
        PlayerTutorialData data = playerData.get(playerUUID);
        if (data == null || data.tutorialSkipped) return TutorialPhase.COMPLETED;
        return data.currentPhase;
    }

    /** Lists only the steps of the current chapter that are still open (the finished one was already confirmed). */
    private void sendNextSteps(ServerPlayer player, PlayerTutorialData data) {
        MutableComponent msg = Component.translatable("tutorial.next_in", data.currentPhase.getDisplayComponent());
        for (TutorialStep step : TutorialStep.values()) {
            if (step.getPhase() == data.currentPhase && !data.isStepCompleted(step)) {
                msg.append(Component.literal("\n\u00A7c\u2718 \u00A77")).append(step.getDescriptionComponent());
            }
        }
        player.sendSystemMessage(msg);
    }

    private void sendTutorialMessage(ServerPlayer player, PlayerTutorialData data) {
        MutableComponent msg = Component.translatable("tutorial.header", data.currentPhase.getDisplayComponent());

        for (TutorialStep step : TutorialStep.values()) {
            if (step.getPhase() == data.currentPhase) {
                boolean done = data.isStepCompleted(step);
                msg.append(Component.literal(done ? "\n\u00A7a\u2714 \u00A77" : "\n\u00A7c\u2718 \u00A77"))
                   .append(step.getDescriptionComponent());
            }
        }
        msg.append(Component.literal("\n")).append(Component.translatable("tutorial.skip_hint"));

        player.sendSystemMessage(msg);
    }

    // ═══════════════════════════════════════════════════════════
    // PERSISTENCE
    // ═══════════════════════════════════════════════════════════

    @Override
    protected Type getDataType() {
        return new TypeToken<Map<String, PlayerTutorialData>>(){}.getType();
    }

    @Override
    protected void onDataLoaded(Map<String, PlayerTutorialData> data) {
        playerData.clear();
        for (Map.Entry<String, PlayerTutorialData> entry : data.entrySet()) {
            try {
                playerData.put(UUID.fromString(entry.getKey()), entry.getValue());
            } catch (IllegalArgumentException e) {
                LOGGER.error("Invalid UUID in tutorial data: {}", entry.getKey());
            }
        }
        LOGGER.info("TutorialManager loaded: {} players", playerData.size());
    }

    @Override
    protected Map<String, PlayerTutorialData> getCurrentData() {
        Map<String, PlayerTutorialData> data = new HashMap<>();  // NOPMD
        playerData.forEach((uuid, td) -> data.put(uuid.toString(), td));
        return data;
    }

    @Override protected String getComponentName() { return "TutorialManager"; }
    @Override protected String getHealthDetails() { return playerData.size() + " players"; }
    @Override protected void onCriticalLoadFailure() { playerData.clear(); }
}
