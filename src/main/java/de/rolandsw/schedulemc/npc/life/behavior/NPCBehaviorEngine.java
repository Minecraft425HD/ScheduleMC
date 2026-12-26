package de.rolandsw.schedulemc.npc.life.behavior;

import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.NPCLifeConstants;
import de.rolandsw.schedulemc.npc.life.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * NPCBehaviorEngine - Haupt-Entscheidungssystem für NPC-Verhalten
 *
 * Features:
 * - Prioritätsbasierte Aktions-Auswahl
 * - Integration mit Life-System (Needs, Emotions, Traits)
 * - Reaktion auf Umgebungsereignisse
 * - Zeitplan-Integration (Arbeit, Freizeit, Schlaf)
 */
public class NPCBehaviorEngine {

    // ═══════════════════════════════════════════════════════════
    // DATA
    // ═══════════════════════════════════════════════════════════

    private final CustomNPCEntity npc;
    private BehaviorState currentState = BehaviorState.IDLE;

    // Aktive Aktion
    @Nullable
    private BehaviorAction currentAction;

    // Verfügbare Aktionen (sortiert nach Priorität, höchste zuerst)
    private final List<BehaviorAction> availableActions = new ArrayList<>();
    /** Index: BehaviorState → Aktionen für schnellen Lookup statt linearer Suche */
    private final Map<BehaviorState, List<BehaviorAction>> actionsByState = new EnumMap<>(BehaviorState.class);

    // Aktion-History (für Debug)
    private final Deque<String> actionHistory = new ArrayDeque<>();
    private static final int MAX_HISTORY = 10;

    // Performance: Tick-Throttling
    private int tickCounter = 0;
    private static final int DECISION_INTERVAL = 10; // Alle 10 Ticks entscheiden

    private static final double PARTNER_RANGE_SQR = 8.0 * 8.0;
    private static final double HOME_RANGE = 4.0;
    private static final long SLEEP_FROM = 14000L;
    private static final long SLEEP_UNTIL = 23000L;

    // Notfall-Modus
    private boolean inEmergency = false;
    private int emergencyTicksRemaining = 0;

    /** Player with an open menu of this NPC; null when nobody is talking to it. */
    @Nullable
    private Player partner;
    private BehaviorState partnerState = BehaviorState.CONVERSING;
    private boolean asleep;

    // ═══════════════════════════════════════════════════════════
    // CONSTRUCTOR
    // ═══════════════════════════════════════════════════════════

    public NPCBehaviorEngine(CustomNPCEntity npc) {
        this.npc = npc;
        registerDefaultActions();
    }

    /**
     * Registriert die Standard-Aktionen
     */
    private void registerDefaultActions() {
        // Standard-Aktionen werden hier registriert
        // Die spezifischen Action-Klassen werden separat implementiert
        // Beispiele: FleeAction, AlertPoliceAction, InvestigateAction, etc.
    }

    /**
     * Fügt eine Aktion zum Pool hinzu (sorted insertion statt sort() nach jedem add).
     */
    public void registerAction(BehaviorAction action) {
        // Sorted insert: höchste Priorität zuerst
        int insertIndex = 0;
        int actionPriority = action.getPriority().getValue();
        for (int i = 0; i < availableActions.size(); i++) {
            if (availableActions.get(i).getPriority().getValue() < actionPriority) {
                break;
            }
            insertIndex = i + 1;
        }
        availableActions.add(insertIndex, action);
        // State-Index aktualisieren
        actionsByState.computeIfAbsent(action.getResultState(), k -> new ArrayList<>()).add(action);
    }

    /**
     * Findet die erste ausführbare Aktion für einen BehaviorState via Index (O(1) statt O(n)).
     */
    @Nullable
    private BehaviorAction findExecutableByState(BehaviorState state) {
        List<BehaviorAction> actions = actionsByState.get(state);
        if (actions == null) return null;
        for (BehaviorAction action : actions) {
            if (action.canExecute(npc)) return action;
        }
        return null;
    }

    /**
     * Findet die erste ausführbare Aktion für einen von mehreren States.
     */
    @Nullable
    private BehaviorAction findExecutableByStates(BehaviorState... states) {
        for (BehaviorState state : states) {
            BehaviorAction action = findExecutableByState(state);
            if (action != null) return action;
        }
        return null;
    }

    // ═══════════════════════════════════════════════════════════
    // TICK / UPDATE
    // ═══════════════════════════════════════════════════════════

    /**
     * Haupt-Tick-Methode - wird vom NPC aufgerufen
     */
    public void tick() {
        tickCounter++;

        // Driving, knocked out, companion and police NPCs are steered elsewhere
        if (!mayControlNpc()) {
            abort();
            return;
        }

        // Notfall-Timer
        if (inEmergency) {
            emergencyTicksRemaining--;
            if (emergencyTicksRemaining <= 0) {
                endEmergency();
            }
        }

        // Aktive Aktion ausführen
        if (currentAction != null && currentAction.isRunning()) {
            boolean continueAction = currentAction.executeTick(npc);
            if (!continueAction) {
                finishCurrentAction(false);
            }
        }

        // Regelmäßige Entscheidung (Performance)
        if (tickCounter >= DECISION_INTERVAL) {
            tickCounter = 0;
            updateAmbientState();
            if (partner == null) {
                makeDecision();
            }
        }
    }

    private boolean mayControlNpc() {
        return !npc.isDriving()
            && !npc.isTemporaryCompanion()
            && npc.getNpcType() != NPCType.POLICE
            && !npc.getPersistentData().getBoolean("IsKnockedOut");
    }

    private void abort() {
        partner = null;
        asleep = false;
        if (currentAction != null) {
            finishCurrentAction(true);
        }
    }

    /** Conversation, trade and sleep are not actions: they follow from what is happening around the NPC. */
    private void updateAmbientState() {
        if (partner != null && (!partner.isAlive() || partner.containerMenu == partner.inventoryMenu
                || partner.distanceToSqr(npc) > PARTNER_RANGE_SQR)) {
            partner = null;
        }
        asleep = isBedtimeAtHome();
    }

    private boolean isBedtimeAtHome() {
        BlockPos home = npc.getNpcData().getLocationData().getHomeLocation();
        if (home == null) return false;
        long time = npc.level().getDayTime() % 24000;
        return time >= SLEEP_FROM && time < SLEEP_UNTIL
            && !npc.getNpcData().getScheduleData().isWithinWorkingHours(npc.level())
            && home.closerToCenterThan(npc.position(), HOME_RANGE);
    }

    /** A player opened a menu of this NPC: it stands still until the menu closes. */
    public void beginInteraction(Player player, BehaviorState state) {
        if (!mayControlNpc() || currentState.isEmergency()) return;
        partner = player;
        partnerState = state;
        npc.getNavigation().stop();
    }

    /**
     * Trifft eine Entscheidung über das nächste Verhalten
     */
    private void makeDecision() {
        // Wenn aktuelle Aktion läuft und nicht unterbrechbar, warten
        if (currentAction != null && currentAction.isRunning()) {
            if (!currentState.canBeInterrupted()) {
                return;
            }
        }

        // Beste verfügbare Aktion finden
        BehaviorAction bestAction = findBestAction();

        // Wenn bessere Aktion gefunden, wechseln
        if (bestAction != null && bestAction != currentAction) {
            if (currentAction == null || bestAction.canOverride(currentAction)) {
                switchToAction(bestAction);
            }
        }
    }

    /**
     * Findet die beste verfügbare Aktion basierend auf aktueller Situation.
     * Optimiert: Nutzt State-Index statt wiederholter linearer Suche.
     */
    @Nullable
    private BehaviorAction findBestAction() {
        NPCLifeData lifeData = npc.getLifeData();
        if (lifeData == null) return null;

        // Notfall-Check: Emotionen und Bedürfnisse
        if (lifeData.getEmotions().wouldFlee()) {
            BehaviorAction flee = findExecutableByState(BehaviorState.FLEEING);
            if (flee != null) return flee;
        }

        if (lifeData.getNeeds().isCritical(NeedType.SAFETY)) {
            BehaviorAction safety = findExecutableByStates(BehaviorState.HIDING, BehaviorState.ALERTING);
            if (safety != null) return safety;
        }

        // Standard: Erste passende Aktion mit höchster Priorität
        for (BehaviorAction action : availableActions) {
            // Investigating and taking cover need a cause and are only started by an event
            if (!action.isEventOnly() && action.canExecute(npc)) {
                return action;
            }
        }

        return null;
    }

    /**
     * Wechselt zu einer neuen Aktion
     */
    private void switchToAction(BehaviorAction newAction) {
        // Aktuelle Aktion beenden
        if (currentAction != null && currentAction.isRunning()) {
            currentAction.end(npc, true);
        }

        // Neue Aktion starten
        currentAction = newAction;
        currentState = newAction.getResultState();
        newAction.begin(npc);

        // History
        addToHistory(newAction.getId());

        // Emergency-Check (looking into something is not an emergency)
        if (currentState.isEmergency() && currentState != BehaviorState.INVESTIGATING && !inEmergency) {
            startEmergency();
        }
    }

    /**
     * Beendet die aktuelle Aktion
     */
    private void finishCurrentAction(boolean interrupted) {
        if (currentAction != null) {
            currentAction.end(npc, interrupted);
            currentAction = null;
        }
        currentState = BehaviorState.IDLE;
    }

    // ═══════════════════════════════════════════════════════════
    // EMERGENCY HANDLING
    // ═══════════════════════════════════════════════════════════

    /**
     * Startet den Notfall-Modus
     */
    private void startEmergency() {
        inEmergency = true;
        emergencyTicksRemaining = 6000; // 5 Minuten

        // Emotion auslösen (einmal cachen verhindert Race Condition durch doppelten Aufruf)
        NPCLifeData cachedLifeData = npc.getLifeData();
        if (cachedLifeData != null) {
            cachedLifeData.getEmotions().trigger(EmotionState.FEARFUL, 70.0f);
        }
    }

    /**
     * Beendet den Notfall-Modus
     */
    private void endEmergency() {
        inEmergency = false;
        emergencyTicksRemaining = 0;
    }

    // ═══════════════════════════════════════════════════════════
    // EXTERNAL TRIGGERS
    // ═══════════════════════════════════════════════════════════

    /**
     * Wird aufgerufen wenn der NPC Zeuge eines Verbrechens wird
     */
    public void onWitnessCrime(Player criminal, String crimeType, int severity, boolean callsPolice) {
        NPCLifeData lifeData = npc.getLifeData();
        if (lifeData == null) return;

        // Erinnerung speichern
        lifeData.getMemory().addMemory(
            criminal.getUUID(),
            MemoryType.CRIME_WITNESSED,
            "Zeuge: " + crimeType,
            severity + 2
        );

        // Tag hinzufügen
        lifeData.getMemory().addPlayerTag(criminal.getUUID(), NPCLifeConstants.PlayerTags.CRIMINAL);

        // Emotion auslösen
        if (severity >= 5) {
            lifeData.getEmotions().trigger(EmotionState.FEARFUL, severity * 10.0f);
        } else {
            lifeData.getEmotions().trigger(EmotionState.SUSPICIOUS, severity * 8.0f);
        }

        if (!mayControlNpc()) return;

        // Whoever is calling the police gets out of the criminal's sight first
        if (callsPolice) {
            BehaviorAction cover = findExecutableByState(BehaviorState.ALERTING);
            if (cover != null) {
                cover.setTargetEntity(criminal);
                switchToAction(cover);
                return;
            }
        }

        // Wenn nicht melden, vielleicht fliehen
        if (severity >= 7 || lifeData.getEmotions().wouldFlee()) {
            BehaviorAction flee = findExecutableByState(BehaviorState.FLEEING);
            if (flee != null) { flee.setTargetEntity(criminal); switchToAction(flee); }
        }
    }

    /**
     * Wird aufgerufen wenn der NPC bedroht wird
     */
    public void onThreatened(Player attacker, float threatLevel) {
        NPCLifeData lifeData = npc.getLifeData();
        if (lifeData == null || !mayControlNpc()) return;

        // Sicherheit senken
        lifeData.getNeeds().modifySafety(-threatLevel * 20);

        // Erinnerung speichern
        lifeData.getMemory().addMemory(
            attacker.getUUID(),
            MemoryType.THREAT_RECEIVED,
            "Bedrohung (Level " + (int) threatLevel + ")",
            (int) (threatLevel + 5)
        );

        // Tags
        lifeData.getMemory().addPlayerTag(attacker.getUUID(), "Dangerous");
        if (threatLevel > 5) {
            lifeData.getMemory().addPlayerTag(attacker.getUUID(), "Violent");
        }

        // Emotion
        lifeData.getEmotions().trigger(EmotionState.FEARFUL, threatLevel * 15.0f);

        // Verhalten: Je nach Mut fliehen oder nicht (nutze State-Index)
        float fearThreshold = lifeData.getTraits().getFearThreshold();
        if (threatLevel * 10 > fearThreshold) {
            BehaviorAction flee = findExecutableByState(BehaviorState.FLEEING);
            if (flee != null) {
                flee.setTargetEntity(attacker);
                switchToAction(flee);
            }
        }
    }

    /**
     * Wird aufgerufen wenn etwas Verdächtiges passiert
     */
    public void onSuspiciousActivity(@Nullable Player suspect, String description) {
        NPCLifeData lifeData = npc.getLifeData();
        if (lifeData == null || !mayControlNpc()) return;

        // Emotion
        lifeData.getEmotions().trigger(EmotionState.SUSPICIOUS, 40.0f);

        // Wenn mutig genug, untersuchen (nutze State-Index)
        if (lifeData.getTraits().wouldInvestigate()) {
            BehaviorAction investigate = findExecutableByState(BehaviorState.INVESTIGATING);
            if (investigate != null) {
                if (suspect != null) investigate.setTargetEntity(suspect);
                switchToAction(investigate);
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // STATE MANAGEMENT
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // HISTORY / DEBUG
    // ═══════════════════════════════════════════════════════════

    private void addToHistory(String actionId) {
        if (actionHistory.size() >= MAX_HISTORY) {
            actionHistory.removeLast();
        }
        actionHistory.addFirst(actionId);
    }

    // ═══════════════════════════════════════════════════════════
    // GETTERS
    // ═══════════════════════════════════════════════════════════

    public BehaviorState getCurrentState() {
        if (currentState.isEmergency()) return currentState;
        if (partner != null) return partnerState;
        return asleep ? BehaviorState.SLEEPING : currentState;
    }

    @Override
    public String toString() {
        return String.format("NPCBehaviorEngine{state=%s, action=%s, emergency=%s}",
            currentState.name(),
            currentAction != null ? currentAction.getId() : "none",
            inEmergency
        );
    }
}
