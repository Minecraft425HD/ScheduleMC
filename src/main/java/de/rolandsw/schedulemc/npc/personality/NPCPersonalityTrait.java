package de.rolandsw.schedulemc.npc.personality;

import net.minecraft.nbt.CompoundTag;

import java.util.concurrent.ThreadLocalRandom;

/**
 * NPC Personality Trait - Charaktereigenschaften für NPCs
 *
 * Beeinflusst:
 * - Preise beim Handel
 * - Verhalten bei Diebstahl
 * - Dialog-Optionen
 * - Polizei-Ruf-Wahrscheinlichkeit
 */
public enum NPCPersonalityTrait {

    /**
     * Freundlich - Bessere Preise, verzeiht kleine Vergehen
     */
    FRIENDLY(
        "Friendly",
        "§a",
        0.80,    // 20% discount
        0.05,    // 5% chance of free item
        0.30,    // 30% chance to call police (low)
        "This NPC is friendly and gives better prices."
    ),

    /**
     * Gierig - Höhere Preise, nie Rabatte
     */
    GREEDY(
        "Greedy",
        "§6",
        1.30,    // 30% markup
        0.0,     // no free items
        0.90,    // 90% chance to call police (very high)
        "This NPC is greedy and demands high prices."
    ),

    /**
     * Großzügig - Gelegentlich Gratis-Items, faire Preise
     */
    GENEROUS(
        "Generous",
        "§d",
        0.90,    // 10% discount
        0.15,    // 15% chance of free item
        0.50,    // 50% chance to call police (normal)
        "This NPC is generous and sometimes gives gifts."
    ),

    /**
     * Misstrauisch - Leicht höhere Preise, ruft schnell Polizei
     */
    SUSPICIOUS(
        "Suspicious",
        "§c",
        1.10,    // 10% markup
        0.0,     // no free items
        0.95,    // 95% chance to call police (extremely high)
        "This NPC is distrustful and quickly calls the police."
    ),

    /**
     * Neutral - Standard-Verhalten, keine Besonderheiten
     */
    NEUTRAL(
        "Neutral",
        "§7",
        1.00,    // normal prices
        0.02,    // 2% chance of free item
        0.70,    // 70% chance to call police (normal-high)
        "This NPC is neutral and behaves averagely."
    );

    // ═══════════════════════════════════════════════════════════
    // PROPERTIES
    // ═══════════════════════════════════════════════════════════

    private final String displayName;
    private final String colorCode;
    private final double priceMultiplier;
    private final double freeItemChance;
    private final double policeCallChance;
    private final String description;

    NPCPersonalityTrait(String displayName, String colorCode, double priceMultiplier,
                       double freeItemChance, double policeCallChance, String description) {
        this.displayName = displayName;
        this.colorCode = colorCode;
        this.priceMultiplier = priceMultiplier;
        this.freeItemChance = freeItemChance;
        this.policeCallChance = policeCallChance;
        this.description = description;
    }

    // ═══════════════════════════════════════════════════════════
    // GETTERS
    // ═══════════════════════════════════════════════════════════

    public String getDisplayName() {
        return displayName;
    }

    public String getColorCode() {
        return colorCode;
    }

    /**
     * Personality of an NPC, derived deterministically from its UUID (equivalent to a random assignment
     * at spawn that never changes). NPCs without UUID are neutral.
     */
    public static NPCPersonalityTrait forNpc(java.util.UUID npcId) {
        if (npcId == null) return NEUTRAL;
        NPCPersonalityTrait[] all = values();
        return all[Math.floorMod(npcId.hashCode(), all.length)];
    }

    public double getPriceMultiplier() {
        return priceMultiplier;
    }

    public double getFreeItemChance() {
        return freeItemChance;
    }

    public double getPoliceCallChance() {
        return policeCallChance;
    }

    public String getDescription() {
        return description;
    }

    // ═══════════════════════════════════════════════════════════
    // BEHAVIOR METHODS
    // ═══════════════════════════════════════════════════════════

    /**
     * Sollte NPC Polizei rufen?
     */
    public boolean shouldCallPolice() {
        return ThreadLocalRandom.current().nextDouble() < policeCallChance;
    }

    /**
     * Sollte NPC Gratis-Item geben?
     */
    public boolean shouldGiveFreeItem() {
        return ThreadLocalRandom.current().nextDouble() < freeItemChance;
    }

    /**
     * Berechnet finalen Preis basierend auf Trait
     */
    public double calculatePrice(double basePrice) {
        return basePrice * priceMultiplier;
    }

    // ═══════════════════════════════════════════════════════════
    // RANDOM GENERATION
    // ═══════════════════════════════════════════════════════════

    /**
     * Generiert zufälligen Personality Trait
     *
     * Wahrscheinlichkeiten:
     * - NEUTRAL: 40%
     * - FRIENDLY: 20%
     * - GENEROUS: 15%
     * - GREEDY: 15%
     * - SUSPICIOUS: 10%
     */
    public static NPCPersonalityTrait random() {
        double rand = ThreadLocalRandom.current().nextDouble();

        if (rand < 0.40) return NEUTRAL;        // 40%
        if (rand < 0.60) return FRIENDLY;       // 20%
        if (rand < 0.75) return GENEROUS;       // 15%
        if (rand < 0.90) return GREEDY;         // 15%
        return SUSPICIOUS;                       // 10%
    }

    // ═══════════════════════════════════════════════════════════
    // NBT SERIALIZATION
    // ═══════════════════════════════════════════════════════════

    public CompoundTag save(CompoundTag tag) {
        tag.putInt("PersonalityOrdinal", this.ordinal());
        return tag;
    }

    public static NPCPersonalityTrait load(CompoundTag tag) {
        if (tag.contains("PersonalityOrdinal")) {
            int ordinal = tag.getInt("PersonalityOrdinal");
            if (ordinal >= 0 && ordinal < values().length) {
                return values()[ordinal];
            }
        }
        return NEUTRAL;  // Default
    }

    // ═══════════════════════════════════════════════════════════
    // DISPLAY
    // ═══════════════════════════════════════════════════════════

    @Override
    public String toString() {
        return String.format("%s%s§r (×%.2f, Free:%.1f%%, Police:%.1f%%)",
            colorCode, displayName, priceMultiplier, freeItemChance * 100, policeCallChance * 100);
    }

    public String getFormattedName() {
        return colorCode + displayName + "§r";
    }
}
