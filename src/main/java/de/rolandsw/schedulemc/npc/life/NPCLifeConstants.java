package de.rolandsw.schedulemc.npc.life;

/**
 * NPCLifeConstants - Zentrale Konstanten für das NPC Life System
 *
 * Alle hardcodierten Werte sind hier gesammelt für einfache Konfiguration.
 */
public final class NPCLifeConstants {

    private NPCLifeConstants() {} // Utility-Klasse

    // ═══════════════════════════════════════════════════════════════════════════
    // PLAYER TAGS - Strings die im NPC-Gedächtnis gespeichert werden
    // ═══════════════════════════════════════════════════════════════════════════

    public static final class PlayerTags {
        public static final String GOOD_CUSTOMER = "GoodCustomer";
        public static final String REGULAR_CUSTOMER = "RegularCustomer";
        public static final String SUSPICIOUS = "Suspicious";
        public static final String CRIMINAL = "Criminal";
        public static final String DANGEROUS = "Dangerous";
        public static final String HELPFUL = "Helpful";
        public static final String BENEFACTOR = "Benefactor";
        public static final String FRIEND = "Friend";
        public static final String WANTED = "Wanted";
        public static final String POLICE_CALLED = "PoliceCalled";
        public static final String UNRELIABLE = "Unreliable";
        public static final String THIEF = "Thief";
        public static final String POLICE_INFORMANT = "PoliceInformant";
        public static final String BRIBABLE = "Bribable";

        private PlayerTags() {}
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // TIMING - Ticks und Zeitintervalle
    // ═══════════════════════════════════════════════════════════════════════════

    public static final class Timing {
        public static final int TICKS_PER_MINUTE = 1200;

        public static final int REPORT_CHECK_INTERVAL = 200;          // 10 Sekunden
        public static final int MARKET_UPDATE_INTERVAL = 24000;       // 1 Spieltag
        public static final int EVENT_CHECK_INTERVAL = 2400;          // 2 Minuten

        // Cooldowns
        public static final int INTERACTION_COOLDOWN = 600;           // 30 Sekunden
        public static final int QUEST_REPEAT_COOLDOWN_DAYS = 3;
        public static final int EVENT_COOLDOWN_DAYS = 5;

        private Timing() {}
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // EMOTIONS - Emotionssystem-Konstanten
    // ═══════════════════════════════════════════════════════════════════════════

    public static final class Emotions {
        // Decay
        public static final float DECAY_PER_TICK = 0.02f;
        public static final int FINAL_DECAY_START = 1200;             // 1 Minute vor Ende

        // Default Durations (Ticks)
        public static final int DURATION_HAPPY = 6000;                // 5 Minuten
        public static final int DURATION_SAD = 12000;                 // 10 Minuten
        public static final int DURATION_ANGRY = 9000;                // 7.5 Minuten
        public static final int DURATION_FEARFUL = 4800;              // 4 Minuten
        public static final int DURATION_SUSPICIOUS = 12000;          // 10 Minuten

        // Thresholds
        public static final float STRONG_THRESHOLD = 70.0f;
        public static final float ACTIVE_THRESHOLD = 20.0f;
        public static final float FLEE_INTENSITY_THRESHOLD = 50.0f;
        public static final float FIGHT_INTENSITY_THRESHOLD = 70.0f;
        public static final float TRADE_BLOCK_THRESHOLD = 50.0f;
        public static final float POLICE_CALL_THRESHOLD = 60.0f;

        private Emotions() {}
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // NEEDS - Bedürfnissystem-Konstanten
    // ═══════════════════════════════════════════════════════════════════════════

    public static final class Needs {
        // Thresholds
        public static final float CRITICAL_THRESHOLD = 20.0f;
        public static final float LOW_THRESHOLD = 40.0f;
        public static final float NORMAL_THRESHOLD = 60.0f;

        // Regen
        public static final float ENERGY_REGEN_PER_HOUR = 20.0f;

        // Safety Modifiers
        public static final float SAFETY_HOME_BONUS = 40.0f;
        public static final float SAFETY_POLICE_NEARBY_BONUS = 20.0f;
        public static final float SAFETY_FRIEND_NEARBY_BONUS = 10.0f;
        public static final float SAFETY_NIGHT_OUTDOOR_PENALTY = -20.0f;
        public static final float SAFETY_CRIME_NEARBY_PENALTY = -30.0f;
        public static final float SAFETY_CRIMINAL_NEARBY_PENALTY = -50.0f;
        public static final float SAFETY_WEAPON_VISIBLE_PENALTY = -40.0f;

        // Distance checks (squared)
        public static final int HOME_SAFETY_CHECK_RADIUS_SQR = 25;    // 5 Blöcke
        public static final int NIGHT_OUTDOOR_CHECK_RADIUS_SQR = 25;  // 5 Blöcke

        private Needs() {}
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // MEMORY - Gedächtnissystem-Konstanten
    // ═══════════════════════════════════════════════════════════════════════════

    public static final class Memory {
        // Limits
        public static final int MAX_MEMORIES_PER_PLAYER = 10;
        public static final int MAX_DAILY_SUMMARIES = 30;

        // Thresholds
        public static final int IMPORTANCE_HIGHLIGHT_THRESHOLD = 7;
        public static final int POSITIVE_NEGATIVE_RATIO = 2;

        // Trade Thresholds for Tags
        public static final int TRADE_VOLUME_GOOD_CUSTOMER = 10000;
        public static final int TRANSACTIONS_REGULAR_CUSTOMER = 50;

        // Crime thresholds for Tags
        public static final int CRIMES_FOR_SUSPICIOUS = 1;
        public static final int CRIMES_FOR_CRIMINAL = 3;
        public static final int CRIMES_FOR_DANGEROUS = 5;

        // Help thresholds for Tags
        public static final int HELPS_FOR_HELPFUL = 3;
        public static final int HELPS_FOR_BENEFACTOR = 10;

        private Memory() {}
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // TRAITS - Charaktereigenschaften-Konstanten
    // ═══════════════════════════════════════════════════════════════════════════

    public static final class Traits {
        // Value Range
        public static final int MIN_VALUE = -100;
        public static final int MAX_VALUE = 100;

        private Traits() {}
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // WITNESS - Zeugensystem-Konstanten
    // ═══════════════════════════════════════════════════════════════════════════

    public static final class Witness {

        // Limits
        public static final int MAX_REPORTS_PER_PLAYER = 50;

        private Witness() {}
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // RUMORS - Gerüchtesystem-Konstanten
    // ═══════════════════════════════════════════════════════════════════════════

    public static final class Rumors {
        // Limits
        public static final int MAX_RUMORS_PER_PLAYER = 20;

        private Rumors() {}
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // FACTIONS - Fraktionssystem-Konstanten
    // ═══════════════════════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════════════════════
    // COMPANION - Begleitersystem-Konstanten
    // ═══════════════════════════════════════════════════════════════════════════

    public static final class Companion {
        // Limits
        public static final int MAX_ACTIVE_COMPANIONS = 2;
        public static final int MAX_TOTAL_COMPANIONS = 5;
        public static final int MAX_LEVEL = 10;

        private Companion() {}
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // QUESTS - Quest-System-Konstanten
    // ═══════════════════════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════════════════════
    // WORLD EVENTS - Welt-Event-Konstanten
    // ═══════════════════════════════════════════════════════════════════════════

    public static final class WorldEvents {
        public static final int MAX_ACTIVE_EVENTS = 3;

        private WorldEvents() {}
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // PRICES - Dynamisches Preissystem-Konstanten
    // ═══════════════════════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════════════════════
    // DISTANCES - Entfernungen in Blöcken
    // ═══════════════════════════════════════════════════════════════════════════

    public static final class Distances {
        public static final double INTERACTION_RANGE = 8.0;

        private Distances() {}
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // BEHAVIOR - Verhaltens-Konstanten
    // ═══════════════════════════════════════════════════════════════════════════

    public static final class Behavior {
        // Probabilities
        public static final float INVESTIGATE_BASE_PROBABILITY = 0.3f;

        private Behavior() {}
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // INTEGRATION - Cross-System Event-Konstanten
    // ═══════════════════════════════════════════════════════════════════════════

}
