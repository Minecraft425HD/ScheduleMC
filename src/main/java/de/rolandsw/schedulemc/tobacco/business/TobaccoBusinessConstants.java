package de.rolandsw.schedulemc.tobacco.business;

/**
 * TobaccoBusinessConstants - Zentrale Konstanten für das Tabak-Handelssystem
 *
 * Enthält alle konfigurierbaren Werte für:
 * - Preisberechnung
 * - Verhandlungsparameter
 * - Score-Gewichtungen
 * - Suchtverhalten
 * - Persönlichkeitstraits
 * - Beziehungsmodifikatoren
 */
public final class TobaccoBusinessConstants {

    private TobaccoBusinessConstants() {} // Utility class

    // ═══════════════════════════════════════════════════════════
    // PRICE CALCULATION (PriceCalculator.java)
    // ═══════════════════════════════════════════════════════════

    public static final class Price {
        /** Basis-Multiplikator für Reputation (0.85-1.20 Range) */
        public static final double REPUTATION_BASE_MULTIPLIER = 0.85;
        public static final double REPUTATION_RANGE_MULTIPLIER = 0.35;

        /** Basis-Multiplikator für Zufriedenheit (0.80-1.10 Range) */
        public static final double SATISFACTION_BASE_MULTIPLIER = 0.80;
        public static final double SATISFACTION_RANGE_MULTIPLIER = 0.30;

        /** Preisgrenzen relativ zum fairen Preis */
        public static final double MIN_PRICE_RATIO = 0.7;   // 70% des fairen Preises
        public static final double MAX_PRICE_RATIO = 1.0;   // 100% des fairen Preises
        public static final double IDEAL_PRICE_RATIO = 0.85; // 85% des fairen Preises

    }

    // ═══════════════════════════════════════════════════════════
    // NEGOTIATION ENGINE (NegotiationEngine.java)
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // NEGOTIATION STATE (NegotiationState.java)
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // ADDICTION PROFILE (NPCAddictionProfile.java)
    // ═══════════════════════════════════════════════════════════

    public static final class Addiction {
        /** Interest-Level Schwellenwerte */
        public static final int THRESHOLD_NO_INTEREST = 10;
        public static final int THRESHOLD_LOW_INTEREST = 30;
        public static final int THRESHOLD_MEDIUM_INTEREST = 60;
        public static final int THRESHOLD_HIGH_INTEREST = 80;

    }

    // ═══════════════════════════════════════════════════════════
    // PURCHASE DECISION (NPCPurchaseDecision.java)
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // SCORE CALCULATOR (NegotiationScoreCalculator.java)
    // ═══════════════════════════════════════════════════════════

    public static final class Score {
        /** Gewichtungen für Gesamtscore */
        public static final float WEIGHT_GLOBAL_REP = 0.20f;
        public static final float WEIGHT_NPC_RELATION = 0.25f;
        public static final float WEIGHT_PERSONALITY = 0.15f;
        public static final float WEIGHT_ADDICTION = 0.25f;
        public static final float WEIGHT_WALLET = 0.15f;

        /** NPC Relationship Normalisierung */
        public static final float RELATIONSHIP_NORMALIZER = 200.0f;

    }

    // ═══════════════════════════════════════════════════════════
    // DEMAND LEVEL (DemandLevel.java)
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // PERSONALITY TRAITS (NPCPersonalityTrait.java)
    // ═══════════════════════════════════════════════════════════

    public static final class Personality {

        // Rest = GENEROUS oder HOSTILE
    }

    // ═══════════════════════════════════════════════════════════
    // RELATIONSHIP (NPCRelationship.java)
    // ═══════════════════════════════════════════════════════════

    public static final class Relationship {
        /** Hilfe-Bonus */
        public static final int HELP_BONUS = 10;

        /** Relationship Level Modifikatoren */
        public static final double RELATIONSHIP_NORMALIZER = 100.0;
    }

    // ═══════════════════════════════════════════════════════════
    // CRIME & BOUNTY (BountyManager.java, PoliceAIHandler.java)
    // ═══════════════════════════════════════════════════════════

    public static final class Crime {
        /** Auto-Kopfgeld pro Wanted-Star */
        public static final double AUTO_BOUNTY_PER_STAR = 2000.0;

        /** Mindest-Wanted-Level für Kopfgeld */
        public static final int MIN_WANTED_LEVEL_FOR_BOUNTY = 3;

        public static final int JAIL_SECONDS_PER_WANTED_LEVEL = 60;

        public static final int MAX_CACHE_ENTRIES = 500;
    }

    // ═══════════════════════════════════════════════════════════
    // ECONOMY (FeeManager.java, RespawnHandler.java)
    // ═══════════════════════════════════════════════════════════

    public static final class Economy {
        /** ATM Gebühr */
        public static final double ATM_FEE = 5.0;

        /** Krankenhaus-Gebühr */
        public static final double HOSPITAL_FEE = 500.0;
    }

    // ═══════════════════════════════════════════════════════════
    // NPC DAILY SCHEDULE (NPCData.java)
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // NPC MOVEMENT (MoveToLeisureGoal.java)
    // ═══════════════════════════════════════════════════════════

    public static final class Movement {
        /** Freizeit-Radius in Blöcken */
        public static final int LEISURE_RADIUS = 15;

        /** Neuberechnungs-Intervall in Ticks (5 Sekunden) */
        public static final int RECALCULATE_INTERVAL = 100;

        /** Wander-Intervall in Ticks (10 Sekunden) */
        public static final int WANDER_INTERVAL = 200;

        /** Ortswechsel-Intervall in Ticks (5 Minuten) */
        public static final int LOCATION_CHANGE_INTERVAL = 6000;
    }

    // ═══════════════════════════════════════════════════════════
    // PRODUCTION (ProductionSize.java)
    // ═══════════════════════════════════════════════════════════

}
