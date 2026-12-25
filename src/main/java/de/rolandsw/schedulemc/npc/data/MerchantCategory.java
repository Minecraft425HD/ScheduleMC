package de.rolandsw.schedulemc.npc.data;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Enum für verschiedene Verkäufer-Kategorien
 * Nur relevant wenn NPCType == MERCHANT
 */
public enum MerchantCategory {
    HARDWARE_STORE,
    WEAPONS_DEALER,
    GAS_STATION,
    GROCERY,
    STAFF_MANAGEMENT,
    ILLEGAL_DEALER,
    CAR_DEALER,
    ANIMAL_DEALER;

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    public net.minecraft.network.chat.Component displayName() {
        return Component.translatable("enum.merchant_category." + this.name().toLowerCase(Locale.ROOT));
    }

    public String getDisplayName() {
        return displayName().getString();
    }

    public static MerchantCategory fromOrdinal(int ordinal) {
        if (ordinal >= 0 && ordinal < values().length) {
            return values()[ordinal];
        }
        return HARDWARE_STORE; // Default
    }
}
