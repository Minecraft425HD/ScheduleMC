package de.rolandsw.schedulemc.tobacco.business;

import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.production.core.DrugType;
import de.rolandsw.schedulemc.production.items.PackagedDrugItem;
import de.rolandsw.schedulemc.tobacco.TobaccoQuality;
import de.rolandsw.schedulemc.tobacco.TobaccoType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Verhandlungs-Algorithmus mit dynamischen Gegenangeboten
 *
 * Der NPC erhöht sein Gegenangebot mit jeder Runde, um sich
 * in der Mitte mit dem Spieler zu treffen.
 */
public class NegotiationEngine {

    private static final String NEGOTIATION_STATE_KEY = "NegotiationState_";
    private static final String NEGOTIATION_BLOCKED_KEY = "NegotiationBlocked_";
    private static final long BLOCK_DURATION_MS = 10 * 60 * 1000; // 10 Minuten Sperre nach Abbruch

    private final NPCBusinessMetrics metrics;
    private final String playerUUID;

    private final double fairPrice;
    private final double minAcceptable;
    private final double maxAcceptable;

    public NegotiationEngine(TobaccoType type, TobaccoQuality quality, int weight,
                            NPCBusinessMetrics metrics, String playerUUID) {
        this.metrics = metrics;
        this.playerUUID = playerUUID;

        int reputation = metrics.getReputation(playerUUID);
        int satisfaction = metrics.getSatisfaction();
        DemandLevel demand = metrics.getDemand();

        this.fairPrice = PriceCalculator.calculateFairPrice(type, quality, weight, demand, reputation, satisfaction);
        this.minAcceptable = PriceCalculator.calculateMinPrice(fairPrice);
        this.maxAcceptable = PriceCalculator.calculateMaxPrice(fairPrice);
    }

    /**
     * Konstruktor für Nicht-Tabak-Drogen (Cannabis, Meth, etc.)
     * Akzeptiert einen bereits berechneten fairen Preis aus dem EconomyController.
     */
    public NegotiationEngine(double preCalculatedFairPrice, NPCBusinessMetrics metrics, String playerUUID) {
        this.metrics = metrics;
        this.playerUUID = playerUUID;

        this.fairPrice = preCalculatedFairPrice;
        this.minAcceptable = PriceCalculator.calculateMinPrice(fairPrice);
        this.maxAcceptable = PriceCalculator.calculateMaxPrice(fairPrice);
    }

    /**
     * NPC-Reaktion auf Spieler-Angebot - DYNAMISCH
     *
     * Der NPC erhöht sein Gegenangebot mit jeder Runde:
     * - Runde 1: 70% des fairPrice
     * - Runde 2: 78% des fairPrice
     * - Runde 3: 86% des fairPrice
     * - Runde 4: 94% des fairPrice
     * - Runde 5+: 100% des fairPrice (akzeptiert fair price)
     *
     * Zusätzlich: NPC bewegt sich auf das Spieler-Angebot zu
     */
    public NPCResponse calculateResponse(double playerOffer, int round, double lastNPCOffer) {

        // Basis-Prozentsatz des fairen Preises, den der NPC bereit ist zu zahlen
        // Steigt mit jeder Runde um 8%
        double basePercentage = 0.70 + (round - 1) * 0.08;
        basePercentage = Math.min(1.0, basePercentage); // Max 100%

        // NPC's Basis-Angebot für diese Runde (steigt automatisch jede Runde)
        double npcBaseOffer = fairPrice * basePercentage;

        // WICHTIG: npcOffer muss IMMER mindestens so hoch sein wie in der letzten Runde!
        // Und es muss sich dem Spieler-Angebot annähern
        double npcOffer;

        if (lastNPCOffer > 0) {
            // Es gab schon ein vorheriges Angebot
            // NPC erhöht sein Angebot: Minimum ist das letzte Angebot + kleiner Bonus
            double minOffer = lastNPCOffer + (fairPrice * 0.03); // Mindestens 3% mehr als vorher

            // Wenn Spieler mehr bietet, bewegen wir uns stärker darauf zu
            if (playerOffer > lastNPCOffer) {
                double diff = playerOffer - lastNPCOffer;
                double increase = diff * (0.30 + ThreadLocalRandom.current().nextDouble() * 0.20); // 30-50% der Differenz
                npcOffer = lastNPCOffer + increase;
            } else {
                // Spieler bietet weniger/gleich - NPC erhöht trotzdem etwas
                npcOffer = minOffer;
            }

            // NPC-Angebot ist IMMER mindestens das Basis-Angebot dieser Runde
            npcOffer = Math.max(npcOffer, npcBaseOffer);
            // Und IMMER mindestens so viel wie letzte Runde + Bonus
            npcOffer = Math.max(npcOffer, minOffer);
        } else {
            // Erste Runde - nutze Basis-Angebot
            npcOffer = npcBaseOffer;
        }

        // Nie mehr als der faire Preis
        npcOffer = Math.min(npcOffer, fairPrice);

        // Reputation beeinflusst die Großzügigkeit
        int reputation = metrics.getReputation(playerUUID);
        if (reputation > 50) {
            npcOffer *= 1.0 + (reputation - 50) / 200.0; // Bis zu 25% mehr
            npcOffer = Math.min(npcOffer, fairPrice * 1.1); // Max 110% fair price
        }

        // ═══════════════════════════════════════════════════════════
        // ENTSCHEIDUNGSLOGIK
        // ═══════════════════════════════════════════════════════════

        // Check 1: Spieler-Angebot ist niedriger oder gleich NPC-Angebot -> AKZEPTIERT!
        if (playerOffer <= npcOffer) {
            return new NPCResponse(
                true,
                playerOffer,
                getAcceptMessage(round),
                +3 + (round > 3 ? 2 : 0) // Bonus-Reputation für lange Verhandlung
            );
        }

        // Check 2: Spieler ist nah dran (innerhalb 10%) -> Hohe Akzeptanz-Chance
        double difference = (playerOffer - npcOffer) / npcOffer;
        if (difference <= 0.10) {
            // Akzeptanz-Chance basierend auf Runde und Reputation
            double acceptChance = 0.3 + round * 0.15 + reputation / 200.0;
            if (ThreadLocalRandom.current().nextDouble() < acceptChance) {
                return new NPCResponse(
                    true,
                    playerOffer,
                    getAcceptMessage(round),
                    +2
                );
            }
        }

        // Check 3: Absurd zu hoch (mehr als 50% über fairPrice)
        if (playerOffer > fairPrice * 1.5) {
            return new NPCResponse(
                false,
                npcOffer,
                getOutrageousMessage(npcOffer),
                -3
            );
        }

        // Check 4: Zu hoch, aber verhandelbar
        if (playerOffer > fairPrice) {
            // Bei späten Runden: NPC wird nachgiebiger
            if (round >= 4) {
                double compromiseOffer = (playerOffer + npcOffer) / 2; // Mitte anbieten
                return new NPCResponse(
                    false,
                    compromiseOffer,
                    getCompromiseMessage(compromiseOffer, round),
                    0
                );
            }
            return new NPCResponse(
                false,
                npcOffer,
                getCounterMessage(npcOffer, round),
                0
            );
        }

        // Check 5: Fair-Bereich - NPC macht Gegenangebot das näher am Spieler liegt
        if (playerOffer >= minAcceptable) {
            // Je höher die Runde, desto eher akzeptiert der NPC
            if (round >= 5) {
                return new NPCResponse(
                    true,
                    playerOffer,
                    "Na gut, einverstanden!",
                    +2
                );
            }

            // Gegenangebot: Mitte zwischen NPC-Angebot und Spieler-Angebot
            double meetInMiddle = (npcOffer + playerOffer) / 2;
            return new NPCResponse(
                false,
                meetInMiddle,
                getMeetMiddleMessage(meetInMiddle, round),
                0
            );
        }

        // Check 6: Zu niedrig - NPC bleibt beim Mindestpreis, aber erhöht leicht
        double lowOffer = Math.max(minAcceptable, npcOffer * 0.95);
        return new NPCResponse(
            false,
            lowOffer,
            getTooLowMessage(lowOffer),
            -1
        );
    }

    // ═══════════════════════════════════════════════════════════
    // MESSAGE GENERATORS
    // ═══════════════════════════════════════════════════════════

    private String getAcceptMessage(int round) {
        if (round == 1) {
            return msg("accept_1");
        } else if (round <= 3) {
            return msg("accept_2");
        } else {
            return msg("accept_3");
        }
    }

    private String getOutrageousMessage(double counterOffer) {
        return msg("outrageous", de.rolandsw.schedulemc.util.MoneyText.of(counterOffer, 2));
    }

    private String getCounterMessage(double counterOffer, int round) {
        if (round == 1) {
            return msg("counter_1", de.rolandsw.schedulemc.util.MoneyText.of(counterOffer, 2));
        } else if (round == 2) {
            return msg("counter_2", de.rolandsw.schedulemc.util.MoneyText.of(counterOffer, 2));
        } else {
            return msg("counter_3", de.rolandsw.schedulemc.util.MoneyText.of(counterOffer, 2));
        }
    }

    private String getCompromiseMessage(double compromiseOffer, int _round) {
        return msg("compromise", de.rolandsw.schedulemc.util.MoneyText.of(compromiseOffer, 2));
    }

    private String getMeetMiddleMessage(double offer, int round) {
        if (round <= 2) {
            return msg("meet_middle_1", de.rolandsw.schedulemc.util.MoneyText.of(offer, 2));
        } else {
            return msg("meet_middle_2", de.rolandsw.schedulemc.util.MoneyText.of(offer, 2));
        }
    }

    private String getTooLowMessage(double minOffer) {
        return msg("too_low", de.rolandsw.schedulemc.util.MoneyText.of(minOffer, 2));
    }

    /**
     * NPC lines are sent to the client as serialized translatable components, so every player reads them in their own
     * language (the server does not know it). The client decodes them with {@link #decodeMessage(String)}.
     */
    private static String msg(String key, Object... args) {
        return net.minecraft.network.chat.Component.Serializer.toJson(
            net.minecraft.network.chat.Component.translatable("tobacco.negotiation." + key, args));
    }

    /** Appends a mood hint component to an already serialized NPC line. */
    private static String withHint(String json, String hintKey) {
        net.minecraft.network.chat.MutableComponent base = net.minecraft.network.chat.Component.Serializer.fromJson(json);
        if (base == null) {
            return json;
        }
        return net.minecraft.network.chat.Component.Serializer.toJson(
            base.append(net.minecraft.network.chat.Component.translatable("tobacco.negotiation." + hintKey)));
    }

    /** Client side: turns a serialized NPC line back into text in the player's language. */
    public static String decodeMessage(String json) {
        try {
            net.minecraft.network.chat.Component c = net.minecraft.network.chat.Component.Serializer.fromJson(json);
            return c != null ? c.getString() : json;
        } catch (RuntimeException e) {
            return json;
        }
    }

    // ═══════════════════════════════════════════════════════════
    // GETTERS
    // ═══════════════════════════════════════════════════════════

    public double getFairPrice() {
        return fairPrice;
    }

    public double getMinAcceptable() {
        return minAcceptable;
    }

    public double getMaxAcceptable() {
        return maxAcceptable;
    }

    // ═══════════════════════════════════════════════════════════
    // STATIC HELPER - MIT STATE TRACKING
    // ═══════════════════════════════════════════════════════════

    /**
     * Holt oder erstellt den Verhandlungs-State für einen Spieler
     */
    public static CompoundTag getOrCreateNegotiationState(CustomNPCEntity npc, String playerUUID) {
        String key = NEGOTIATION_STATE_KEY + playerUUID;
        CompoundTag customData = npc.getNpcData().getCustomData();

        if (!customData.contains(key)) {
            CompoundTag state = new CompoundTag();
            state.putInt("round", 0);
            state.putDouble("lastNPCOffer", 0.0);
            state.putDouble("lastPlayerOffer", 0.0);
            state.putLong("startTime", System.currentTimeMillis());
            state.putFloat("mood", 100.0f);  // NPC-Stimmung: 100 = gut, 0 = sauer
            customData.put(key, state);
        }

        return customData.getCompound(key);
    }

    /**
     * Aktualisiert den Verhandlungs-State
     * WICHTIG: startTime und mood müssen beibehalten werden!
     */
    public static void updateNegotiationState(CustomNPCEntity npc, String playerUUID,
                                               int round, double npcOffer, double playerOffer, float mood) {
        String key = NEGOTIATION_STATE_KEY + playerUUID;
        CompoundTag customData = npc.getNpcData().getCustomData();

        // Hole existierende startTime oder erstelle neue
        long startTime = System.currentTimeMillis();
        if (customData.contains(key)) {
            CompoundTag existingState = customData.getCompound(key);
            if (existingState.contains("startTime")) {
                startTime = existingState.getLong("startTime");
            }
        }

        CompoundTag state = new CompoundTag();
        state.putInt("round", round);
        state.putDouble("lastNPCOffer", npcOffer);
        state.putDouble("lastPlayerOffer", playerOffer);
        state.putLong("startTime", startTime);  // WICHTIG: startTime beibehalten!
        state.putLong("lastUpdate", System.currentTimeMillis());
        state.putFloat("mood", mood);  // NPC-Stimmung speichern
        customData.put(key, state);
    }

    /**
     * Löscht den Verhandlungs-State (nach erfolgreichem Deal oder Abbruch)
     */
    public static void clearNegotiationState(CustomNPCEntity npc, String playerUUID) {
        String key = NEGOTIATION_STATE_KEY + playerUUID;
        npc.getNpcData().getCustomData().remove(key);
    }

    /**
     * Blockiert den NPC für diesen Spieler (nach Stimmungs-Abbruch)
     */
    public static void blockNegotiation(CustomNPCEntity npc, String playerUUID) {
        String key = NEGOTIATION_BLOCKED_KEY + playerUUID;
        npc.getNpcData().getCustomData().putLong(key, System.currentTimeMillis());
    }

    /**
     * Prüft ob der NPC für diesen Spieler blockiert ist
     */
    public static boolean isNegotiationBlocked(CustomNPCEntity npc, String playerUUID) {
        String key = NEGOTIATION_BLOCKED_KEY + playerUUID;
        CompoundTag customData = npc.getNpcData().getCustomData();

        if (!customData.contains(key)) return false;

        long blockedTime = customData.getLong(key);
        long elapsed = System.currentTimeMillis() - blockedTime;

        // Sperre ist abgelaufen?
        if (elapsed >= BLOCK_DURATION_MS) {
            customData.remove(key); // Aufräumen
            return false;
        }

        return true;
    }

    /**
     * Gibt die verbleibende Sperrzeit in Minuten zurück
     */
    public static int getRemainingBlockMinutes(CustomNPCEntity npc, String playerUUID) {
        String key = NEGOTIATION_BLOCKED_KEY + playerUUID;
        CompoundTag customData = npc.getNpcData().getCustomData();

        if (!customData.contains(key)) return 0;

        long blockedTime = customData.getLong(key);
        long elapsed = System.currentTimeMillis() - blockedTime;
        long remaining = BLOCK_DURATION_MS - elapsed;

        return (int) Math.max(0, remaining / 60000);
    }

    /**
     * Prüft ob die Verhandlung noch aktiv ist (nicht älter als 5 Minuten)
     */
    public static boolean isNegotiationActive(CompoundTag state) {
        if (!state.contains("startTime")) return false;
        long startTime = state.getLong("startTime");
        long elapsed = System.currentTimeMillis() - startTime;
        return elapsed < 5 * 60 * 1000; // 5 Minuten
    }

    /**
     * Static Helper-Methode für Verhandlung MIT State-Tracking und Stimmungs-System
     */
    public static NPCResponse handleNegotiation(CustomNPCEntity npc, ServerPlayer player,
                                                ItemStack drugItem, double offeredPrice) {
        NPCBusinessMetrics metrics = new NPCBusinessMetrics(npc);
        String playerUUID = player.getStringUUID();

        // ═══════════════════════════════════════════════════════════
        // BLOCKIERUNGS-CHECK - NPC will nicht mehr handeln
        // ═══════════════════════════════════════════════════════════

        if (isNegotiationBlocked(npc, playerUUID)) {
            int remainingMinutes = getRemainingBlockMinutes(npc, playerUUID);
            return new NPCResponse(
                false,
                0.0,
                msg("blocked", remainingMinutes),
                0
            );
        }

        // Prüfe DrugType - nur für Tabak spezifische Typen parsen
        DrugType drugType = PackagedDrugItem.getDrugType(drugItem);

        TobaccoType type = TobaccoType.VIRGINIA;  // Default
        TobaccoQuality quality = TobaccoQuality.GOOD;  // Default

        if (drugType == DrugType.TOBACCO) {
            String variantStr = PackagedDrugItem.getVariant(drugItem);
            if (variantStr != null && variantStr.contains(".")) {
                try {
                    String[] vParts = variantStr.split("\\.");
                    if (vParts.length >= 2) type = TobaccoType.valueOf(vParts[1]);
                } catch (IllegalArgumentException e) {
                    type = TobaccoType.VIRGINIA;
                }
            }

            String qualityStr = PackagedDrugItem.getQuality(drugItem);
            if (qualityStr != null && qualityStr.contains(".")) {
                try {
                    String[] qParts = qualityStr.split("\\.");
                    if (qParts.length >= 2) quality = TobaccoQuality.valueOf(qParts[1]);
                } catch (IllegalArgumentException e) {
                    quality = TobaccoQuality.GOOD;
                }
            }
        }

        int weight = PackagedDrugItem.getWeight(drugItem);

        // ═══════════════════════════════════════════════════════════
        // STATE TRACKING
        // ═══════════════════════════════════════════════════════════

        CompoundTag state = getOrCreateNegotiationState(npc, playerUUID);

        // Prüfe ob Verhandlung noch aktiv ist
        if (!isNegotiationActive(state)) {
            // Reset - neue Verhandlung starten
            clearNegotiationState(npc, playerUUID);
            state = getOrCreateNegotiationState(npc, playerUUID);
        }

        int round = state.getInt("round") + 1;
        double lastNPCOffer = state.getDouble("lastNPCOffer");
        float currentMood = state.contains("mood") ? state.getFloat("mood") : 100.0f;

        // ═══════════════════════════════════════════════════════════
        // STIMMUNGS-CHECK - NPC bricht ab wenn Laune zu schlecht
        // ═══════════════════════════════════════════════════════════

        if (currentMood <= 0) {
            // NPC ist zu sauer, bricht Verhandlung ab und blockiert Spieler
            clearNegotiationState(npc, playerUUID);
            blockNegotiation(npc, playerUUID);  // Spieler wird gesperrt!
            return new NPCResponse(
                false,
                0.0,
                getMoodAbortMessage(),
                -10  // Starker Reputationsverlust
            );
        }

        // Engine erstellen und Response berechnen
        NegotiationEngine engine;
        if (drugType == DrugType.TOBACCO) {
            // Tabak: PriceCalculator nutzt EconomyController.getBuyPrice() als Basis
            engine = new NegotiationEngine(type, quality, weight, metrics, playerUUID);
        } else {
            // Andere Drogen (Cannabis, Meth, etc.): Marktpreis aus PackagedDrugItem
            double marketPrice = de.rolandsw.schedulemc.production.items.PackagedDrugItem.calculatePrice(drugItem);
            // NPC-Modifier anwenden (gleiche Logik wie PriceCalculator.calculateFairPrice)
            int reputation = metrics.getReputation(playerUUID);
            int satisfaction = metrics.getSatisfaction();
            DemandLevel demand = metrics.getDemand();
            double repMult  = 0.85 + (reputation  / 100.0 * 0.35);
            double satMult  = 0.80 + (satisfaction / 100.0 * 0.30);
            double fairPriceForItem = marketPrice * demand.getPriceMultiplier() * repMult * satMult;
            engine = new NegotiationEngine(fairPriceForItem, metrics, playerUUID);
        }
        NPCResponse response = engine.calculateResponse(offeredPrice, round, lastNPCOffer);

        // ═══════════════════════════════════════════════════════════
        // STIMMUNG ANPASSEN
        // ═══════════════════════════════════════════════════════════

        float newMood = currentMood;  // NOPMD

        if (response.isAccepted()) {
            // Deal abgeschlossen - State löschen
            clearNegotiationState(npc, playerUUID);

            // Deal akzeptiert - gib trotzdem mood/round zurück
            return new NPCResponse(
                response.isAccepted(),
                response.getCounterOffer(),
                response.getMessage(),
                response.getReputationChange(),
                100.0f,  // Reset mood nach Deal
                round
            );
        }

        // ═══════════════════════════════════════════════════════════
        // Deal NICHT akzeptiert - Stimmung anpassen
        // ═══════════════════════════════════════════════════════════

        double fairPrice = engine.getFairPrice();
        double difference = (offeredPrice - fairPrice) / fairPrice;

        float moodLoss;
        if (difference > 0.5) {
            // Absurd hohes Angebot (>150% fair price) - NPC wird sauer
            moodLoss = 25.0f;
        } else if (difference > 0.2) {
            // Zu hohes Angebot (>120% fair price)
            moodLoss = 15.0f;
        } else if (difference > 0) {
            // Leicht über fair price
            moodLoss = 8.0f;
        } else {
            // Unter oder am fair price - minimaler Verlust
            moodLoss = 5.0f;
        }

        // Runden-Faktor: Spätere Runden sind frustrierender
        moodLoss += round * 2.0f;

        newMood = Math.max(0, currentMood - moodLoss);

        // Prüfe ob NPC jetzt abbricht
        if (newMood <= 0) {
            clearNegotiationState(npc, playerUUID);
            blockNegotiation(npc, playerUUID);  // Spieler wird gesperrt!
            return new NPCResponse(
                false,
                0.0,
                getMoodAbortMessage(),
                -10,
                0.0f,
                round
            );
        }

        // State für nächste Runde speichern (mit neuer Stimmung)
        updateNegotiationState(npc, playerUUID, round, response.getCounterOffer(), offeredPrice, newMood);

        // Erstelle neue Response mit Mood und Round
        String hintKey = null;
        if (newMood < 30) {
            hintKey = "hint_impatient";
        } else if (newMood < 50) {
            hintKey = "hint_annoyed";
        }

        return new NPCResponse(
            response.isAccepted(),
            response.getCounterOffer(),
            hintKey != null ? withHint(response.getMessage(), hintKey) : response.getMessage(),
            response.getReputationChange(),
            newMood,
            round
        );
    }

    /**
     * Gibt eine zufällige Abbruch-Nachricht zurück wenn NPC zu sauer ist
     */
    private static String getMoodAbortMessage() {
        return msg("mood_abort_" + (1 + ThreadLocalRandom.current().nextInt(5)));
    }
}
