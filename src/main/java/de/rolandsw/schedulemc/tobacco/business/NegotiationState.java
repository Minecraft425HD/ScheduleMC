package de.rolandsw.schedulemc.tobacco.business;

import de.rolandsw.schedulemc.npc.data.NPCPersonality;
import de.rolandsw.schedulemc.npc.personality.NPCPersonalityTrait;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/**
 * Verhandlungs-State - Verwaltet den Zustand einer laufenden Verhandlung
 *
 * Features:
 * - Rundenbasiertes System (max. Runden basierend auf Persönlichkeit)
 * - Heatmap: Misst die "Hitze" der Verhandlung (0-100)
 * - Abbruch-Risiko: Berechnet Wahrscheinlichkeit für NPC-Abbruch
 * - Preis-Historie: Speichert alle Angebote
 */
public class NegotiationState {

    // ═══════════════════════════════════════════════════════════
    // CONSTANTS (aus Config geladen in Produktion)
    // ═══════════════════════════════════════════════════════════

    // Basis-Runden pro Persönlichkeit
    public static final int BASE_ROUNDS_SUSPICIOUS = 4;
    public static final int BASE_ROUNDS_GREEDY = 5;
    public static final int BASE_ROUNDS_NEUTRAL = 6;
    public static final int BASE_ROUNDS_FRIENDLY = 7;
    public static final int BASE_ROUNDS_GENEROUS = 8;

    // ═══════════════════════════════════════════════════════════
    // STATE DATA
    // ═══════════════════════════════════════════════════════════

    private int currentRound;
    private int maxRounds;
    private float heat;                    // 0-100+
    private float abortRisk;               // 0-100%
    private boolean aborted;               // NPC hat abgebrochen
    private boolean dealMade;              // Deal abgeschlossen

    private final NPCPersonality personality;
    private final NPCPersonalityTrait trait;

    private final List<PriceOffer> priceHistory;
    private double lastCounterOffer;
    private String lastNPCResponse;

    // ═══════════════════════════════════════════════════════════
    // CONSTRUCTOR
    // ═══════════════════════════════════════════════════════════

    public NegotiationState(NPCPersonality personality, NPCPersonalityTrait trait) {
        this.personality = personality;
        this.trait = trait;
        this.currentRound = 0;
        this.maxRounds = calculateMaxRounds(trait);
        this.heat = 0.0f;
        this.abortRisk = 0.0f;
        this.aborted = false;
        this.dealMade = false;
        this.priceHistory = new ArrayList<>();
        this.lastCounterOffer = 0.0;
        this.lastNPCResponse = "";
    }

    // ═══════════════════════════════════════════════════════════
    // ROUND MANAGEMENT
    // ═══════════════════════════════════════════════════════════

    /**
     * Berechnet max. Runden basierend auf Trait
     */
    private int calculateMaxRounds(NPCPersonalityTrait trait) {
        return switch (trait) {
            case SUSPICIOUS -> BASE_ROUNDS_SUSPICIOUS;
            case GREEDY -> BASE_ROUNDS_GREEDY;
            case NEUTRAL -> BASE_ROUNDS_NEUTRAL;
            case FRIENDLY -> BASE_ROUNDS_FRIENDLY;
            case GENEROUS -> BASE_ROUNDS_GENEROUS;
        };
    }

    // ═══════════════════════════════════════════════════════════
    // PRICE ZONE CALCULATION
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // DEAL METHODS
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // STATE CHECKS
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // GETTERS
    // ═══════════════════════════════════════════════════════════

    public int getCurrentRound() {
        return currentRound;
    }

    public int getMaxRounds() {
        return maxRounds;
    }

    public float getAbortRisk() {
        return abortRisk;
    }

    public NPCPersonality getPersonality() {
        return personality;
    }

    public NPCPersonalityTrait getTrait() {
        return trait;
    }

    public List<PriceOffer> getPriceHistory() {
        return priceHistory;
    }

    public String getLastNPCResponse() {
        return lastNPCResponse;
    }

    // ═══════════════════════════════════════════════════════════
    // NETWORK SERIALIZATION
    // ═══════════════════════════════════════════════════════════

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(currentRound);
        buf.writeInt(maxRounds);
        buf.writeFloat(heat);
        buf.writeFloat(abortRisk);
        buf.writeBoolean(aborted);
        buf.writeBoolean(dealMade);
        buf.writeEnum(personality);
        buf.writeEnum(trait);
        buf.writeDouble(lastCounterOffer);
        buf.writeUtf(lastNPCResponse);

        // Price History
        buf.writeInt(priceHistory.size());
        for (PriceOffer offer : priceHistory) {
            buf.writeDouble(offer.price);
            buf.writeEnum(offer.zone);
            buf.writeInt(offer.round);
        }
    }

    public static NegotiationState decode(FriendlyByteBuf buf) {
        int currentRound = buf.readInt();
        int maxRounds = buf.readInt();
        float heat = buf.readFloat();
        float abortRisk = buf.readFloat();
        boolean aborted = buf.readBoolean();
        boolean dealMade = buf.readBoolean();
        NPCPersonality personality = buf.readEnum(NPCPersonality.class);
        NPCPersonalityTrait trait = buf.readEnum(NPCPersonalityTrait.class);
        double lastCounterOffer = buf.readDouble();
        String lastNPCResponse = buf.readUtf(1024);

        NegotiationState state = new NegotiationState(personality, trait);
        state.currentRound = currentRound;
        state.maxRounds = maxRounds;
        state.heat = heat;
        state.abortRisk = abortRisk;
        state.aborted = aborted;
        state.dealMade = dealMade;
        state.lastCounterOffer = lastCounterOffer;
        state.lastNPCResponse = lastNPCResponse;

        // Price History
        int historySize = buf.readInt();
        for (int i = 0; i < historySize; i++) {
            double price = buf.readDouble();
            PriceZone zone = buf.readEnum(PriceZone.class);
            int round = buf.readInt();
            state.priceHistory.add(new PriceOffer(price, zone, round));
        }

        return state;
    }

    // ═══════════════════════════════════════════════════════════
    // INNER CLASSES
    // ═══════════════════════════════════════════════════════════

    /**
     * Preis-Zonen für die Verhandlung
     */
    public enum PriceZone {
        GREEN("gui.negotiation.zone.green", 0xFF55FF55),   // Akzeptabler Bereich
        YELLOW("gui.negotiation.zone.yellow", 0xFFFFFF55), // Verhandelbar
        RED("gui.negotiation.zone.red", 0xFFFF5555);       // Inakzeptabel

        private final String translationKey;
        private final int color;

        PriceZone(String translationKey, int color) {
            this.translationKey = translationKey;
            this.color = color;
        }

        public String getTranslationKey() {
            return translationKey;
        }

        public int getColor() {
            return color;
        }
    }

    /**
     * Repräsentiert ein Preis-Angebot in der Historie
     */
    public record PriceOffer(double price, PriceZone zone, int round) {
    }

    // ═══════════════════════════════════════════════════════════
    // Utility
    // ═══════════════════════════════════════════════════════════

    @Override
    public String toString() {
        return String.format("NegotiationState[round=%d/%d, heat=%.1f%%, risk=%.1f%%, aborted=%s, deal=%s]",
            currentRound, maxRounds, heat, abortRisk, aborted, dealMade);
    }
}
