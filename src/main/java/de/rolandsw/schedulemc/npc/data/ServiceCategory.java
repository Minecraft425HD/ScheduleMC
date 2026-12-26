package de.rolandsw.schedulemc.npc.data;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Enum für verschiedene Service-Kategorien
 * Nur relevant wenn NPCType == TOW_TRUCK_DRIVER
 */
public enum ServiceCategory {
    TOWING_SERVICE,
    ROADSIDE_ASSISTANCE,
    TAXI,
    EMERGENCY_SERVICE;

    /** Uebersetzbar: der Spieler sieht den Text in seiner Sprache. */
    public net.minecraft.network.chat.Component displayName() {
        return Component.translatable("enum.service_category." + this.name().toLowerCase(Locale.ROOT));
    }

    public String getDisplayName() {
        return displayName().getString();
    }

    public static ServiceCategory fromOrdinal(int ordinal) {
        if (ordinal >= 0 && ordinal < values().length) {
            return values()[ordinal];
        }
        return TOWING_SERVICE; // Default
    }
}
