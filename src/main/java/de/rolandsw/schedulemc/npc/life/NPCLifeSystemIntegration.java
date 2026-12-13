package de.rolandsw.schedulemc.npc.life;

import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.companion.CompanionManager;
import de.rolandsw.schedulemc.npc.life.core.EmotionState;
import de.rolandsw.schedulemc.npc.life.core.MemoryType;
import de.rolandsw.schedulemc.npc.life.core.NPCLifeData;
import de.rolandsw.schedulemc.npc.life.dialogue.DialogueManager;
import de.rolandsw.schedulemc.npc.life.dialogue.NPCDialogueProvider;
import de.rolandsw.schedulemc.npc.life.economy.DynamicPriceManager;
import de.rolandsw.schedulemc.npc.life.quest.QuestManager;
import de.rolandsw.schedulemc.npc.life.social.Faction;
import de.rolandsw.schedulemc.npc.life.social.FactionManager;
import de.rolandsw.schedulemc.npc.life.social.NPCInteractionManager;
import de.rolandsw.schedulemc.npc.life.social.Rumor;
import de.rolandsw.schedulemc.npc.life.social.RumorNetwork;
import de.rolandsw.schedulemc.npc.life.witness.CrimeType;
import de.rolandsw.schedulemc.npc.life.witness.WitnessManager;
import de.rolandsw.schedulemc.npc.life.world.WorldEventManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * NPCLifeSystemIntegration - Zentraler Integrationspunkt für das NPC Life System
 *
 * Diese Klasse:
 * - Initialisiert alle Subsysteme
 * - Koordiniert deren Zusammenarbeit
 * - Bietet eine zentrale API für externe Zugriffe
 * - Verwaltet Persistenz aller Systeme
 *
 * Thread-Safe: Nutzt ConcurrentHashMap für Multi-Level Support
 */
public class NPCLifeSystemIntegration {

    // ═══════════════════════════════════════════════════════════
    // SINGLETON-LIKE PER LEVEL
    // ═══════════════════════════════════════════════════════════

    private static final Map<ServerLevel, NPCLifeSystemIntegration> INTEGRATIONS = new ConcurrentHashMap<>();

    public static NPCLifeSystemIntegration get(ServerLevel level) {
        return INTEGRATIONS.computeIfAbsent(level, NPCLifeSystemIntegration::new);
    }

    public static void remove(ServerLevel level) {
        INTEGRATIONS.remove(level);
        // Note: Managers are now server-wide singletons and persist themselves via AbstractPersistenceManager
        // No need to manually remove them per-level
    }

    // ═══════════════════════════════════════════════════════════
    // SUBSYSTEM REFERENCES
    // ═══════════════════════════════════════════════════════════

    private final ServerLevel level;

    private FactionManager factionManager;
    private RumorNetwork rumorNetwork;
    private NPCInteractionManager interactionManager;
    private WitnessManager witnessManager;
    private DynamicPriceManager priceManager;
    private DialogueManager dialogueManager;
    private QuestManager questManager;
    private CompanionManager companionManager;
    private WorldEventManager worldEventManager;

    /** System aktiviert? */
    private boolean enabled = true;

    /** Tick-Zähler für periodische Updates */
    private int tickCounter = 0;

    // ═══════════════════════════════════════════════════════════
    // CONSTRUCTOR
    // ═══════════════════════════════════════════════════════════

    private NPCLifeSystemIntegration(ServerLevel level) {
        this.level = level;

        // Alle Manager initialisieren
        this.factionManager = FactionManager.getManager(level);
        this.rumorNetwork = RumorNetwork.getNetwork(level);
        this.interactionManager = NPCInteractionManager.getManager(level);
        this.witnessManager = WitnessManager.getManager(level);
        this.priceManager = DynamicPriceManager.getManager(level);
        this.dialogueManager = DialogueManager.getManager(level);
        this.questManager = QuestManager.getManager(level);
        this.companionManager = CompanionManager.getManager(level);
        this.worldEventManager = WorldEventManager.getManager(level);

        // Dialoge registrieren
        NPCDialogueProvider.setupForLevel(level);
    }

    /**
     * Re-fetches all manager references after the server has fully started.
     * Called from onServerStarted because LevelEvent.Load fires before managers are initialized,
     * so the constructor may store null references.
     */
    public void reinitializeManagers() {
        this.factionManager = FactionManager.getManager(level);
        this.rumorNetwork = RumorNetwork.getNetwork(level);
        this.interactionManager = NPCInteractionManager.getManager(level);
        this.witnessManager = WitnessManager.getManager(level);
        this.priceManager = DynamicPriceManager.getManager(level);
        this.dialogueManager = DialogueManager.getManager(level);
        this.questManager = QuestManager.getManager(level);
        this.companionManager = CompanionManager.getManager(level);
        this.worldEventManager = WorldEventManager.getManager(level);
        NPCDialogueProvider.setupForLevel(level);
    }

    // ═══════════════════════════════════════════════════════════
    // MAIN TICK
    // ═══════════════════════════════════════════════════════════

    /**
     * Haupt-Tick - wird jeden Gametick aufgerufen
     */
    public void tick() {
        if (!enabled) return;
        if (interactionManager == null) return; // managers not yet initialized (server still starting)

        tickCounter++;

        // Jeden Tick
        interactionManager.tick();

        // Alle 20 Ticks (1 Sekunde)
        if (tickCounter % 20 == 0) {
            rumorNetwork.tick();
            witnessManager.tick(level);
            priceManager.tick(level);
            companionManager.tick();
        }

        // Alle 100 Ticks (5 Sekunden)
        if (tickCounter % 100 == 0) {
            questManager.tick(level);
        }

        // Alle 2400 Ticks (2 Minuten)
        if (tickCounter % 2400 == 0) {
            worldEventManager.tick(level);
        }

        // Alle 24000 Ticks (1 MC-Tag): Reputations-Decay anwenden
        if (tickCounter >= 24000) {
            factionManager.applyDailyReputationDecay();
            tickCounter = 0;
        }
    }

    // ═══════════════════════════════════════════════════════════
    // SUBSYSTEM ACCESS
    // ═══════════════════════════════════════════════════════════

    public QuestManager getQuestManager() { return questManager; }

    // ═══════════════════════════════════════════════════════════
    // CONFIGURATION
    // ═══════════════════════════════════════════════════════════

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public ServerLevel getLevel() { return level; }

    // ═══════════════════════════════════════════════════════════
    // CROSS-SYSTEM EVENT COORDINATION
    // ═══════════════════════════════════════════════════════════

    /**
     * Koordiniert Event: Handel abgeschlossen
     * - Aktualisiert Preismanager mit Handelsdaten
     * - Bei großen Käufen: Gerüchte und Reputation
     */
    public void onTradeCompleted(ServerPlayer player, CustomNPCEntity merchant, int totalAmount) {
        UUID playerUUID = player.getUUID();
        Faction merchantFaction = Faction.forNPCType(merchant.getNpcType());

        // Handelsstatistik für dynamische Preise aktualisieren
        // (wird bereits im PurchaseItemPacket gemacht)

        // Bei großen Käufen (> 500): Gerüchte und Reputation
        if (totalAmount > 500) {
            factionManager.modifyReputation(playerUUID, merchantFaction, 1);

            if (totalAmount > 2000) {
                Rumor rumor = Rumor.createPlayer(
                    playerUUID,
                    "is a generous customer with deep pockets",
                    2,
                    3
                );
                rumorNetwork.spreadRumor(rumor, merchant.blockPosition());
            }
        }
    }

    /**
     * Verbreitet ein Geruecht ueber ein beobachtetes Verbrechen.
     * Die Ruf-Strafen (Fraktionen) kommen aus {@link WitnessManager#registerCrime} und werden hier nicht noch einmal abgezogen.
     */
    public void onCrimeWitnessed(ServerPlayer criminal, CrimeType crimeType, BlockPos location) {
        Rumor rumor = Rumor.createPlayer(
            criminal.getUUID(),
            "was seen at " + getCrimeDescription(crimeType),
            crimeType.getSeverity() + 2,
            crimeType.getSeverity() * 3
        );
        rumorNetwork.spreadRumor(rumor, location);
    }

    /**
     * Gibt eine lesbare Beschreibung für einen Verbrechenstyp zurück
     */
    private String getCrimeDescription(CrimeType crimeType) {
        return switch (crimeType) {
            case PETTY_THEFT, SHOPLIFTING -> "a theft";
            case ASSAULT, AGGRAVATED_ASSAULT -> "an assault";
            case ARMED_VIOLENCE -> "armed violence";
            case BURGLARY -> "a burglary";
            case ROBBERY -> "a robbery";
            case VANDALISM -> "vandalism";
            case TRESPASSING -> "trespassing";
            case DRUG_USE, DRUG_DEALING_SMALL, DRUG_DEALING_LARGE -> "drug dealing";
            case BRIBERY -> "bribery";
            case FRAUD -> "fraud";
            case THREAT -> "a threat";
            case EVADING_POLICE -> "fleeing from the police";
            case MURDER -> "a murder";
            case GANG_VIOLENCE -> "gang violence";
            case ARSON -> "arson";
            case BLACK_MARKET -> "black market trading";
            case PRISON_ESCAPE -> "a prison break";
            case POLICE_ASSAULT -> "an attack on the police";
            case TERRORISM -> "terrorism";
            case TRAFFIC_VIOLATION -> "a traffic violation";
            case RECKLESS_DRIVING -> "reckless driving";
            case HIT_AND_RUN -> "a hit and run";
        };
    }

    /**
     * Koordiniert Event: Bestechung angeboten
     * - Aktualisiert Zeugensystem
     * - Verbreitet ggf. Gerüchte
     */
    public void onBribeOffered(ServerPlayer player, CustomNPCEntity witness, boolean accepted) {
        UUID playerUUID = player.getUUID();

        NPCLifeData lifeData = witness.getLifeData();
        if (lifeData != null) {
            if (accepted) {
                // Bestechung angenommen: Zeuge schweigt, aber Spieler wird korrupt
                factionManager.modifyReputation(playerUUID, Faction.LAW, -5);
                factionManager.modifyReputation(playerUUID, Faction.CITIZENS, -3);

                // Zeuge erinnert sich an die Bestechung
                lifeData.getMemory().addMemory(
                    playerUUID,
                    MemoryType.BRIBE_OFFERED,
                    "Hat mich bestochen",
                    8
                );
                lifeData.getMemory().addPlayerTag(playerUUID, NPCLifeConstants.PlayerTags.BRIBABLE);

                // Im Untergrund wird das respektiert
                factionManager.modifyReputation(playerUUID, Faction.UNDERWORLD, 2);
            } else {
                // Bestechung abgelehnt: Gerüchte verbreiten, aber mildere Strafe
                Rumor rumor = Rumor.createPlayer(
                    playerUUID,
                    "tried to bribe witnesses",
                    4,
                    5
                );
                rumorNetwork.spreadRumor(rumor, witness.blockPosition());

                // Mildere Strafe: Der Versuch allein ist nicht so schlimm
                factionManager.modifyReputation(playerUUID, Faction.LAW, -3);
                factionManager.modifyReputation(playerUUID, Faction.CITIZENS, -1);

                // Zeuge ist verärgert
                lifeData.getEmotions().trigger(EmotionState.ANGRY, 25.0f, 600);
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // SERIALIZATION
    // ═══════════════════════════════════════════════════════════

    /**
     * Speichert alle Systeme
     * NOTE: Managers now persist themselves via AbstractPersistenceManager
     * This method only saves integration-specific state
     */
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("enabled", enabled);
        tag.putInt("tickCounter", tickCounter);
        return tag;
    }

    /**
     * Lädt alle Systeme
     * NOTE: Managers now persist themselves via AbstractPersistenceManager
     * This method only loads integration-specific state
     */
    public void load(CompoundTag tag) {
        enabled = tag.getBoolean("enabled");
        tickCounter = tag.getInt("tickCounter");
    }

    // ═══════════════════════════════════════════════════════════
    // Utility
    // ═══════════════════════════════════════════════════════════

    @Override
    public String toString() {
        return String.format("NPCLifeSystemIntegration{level=%s, enabled=%s}",
            level.dimension().location(), enabled);
    }
}
