package de.rolandsw.schedulemc.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Text, der gespeichert wird (z.B. Buchungstext) und erst beim Anzeigen in der Sprache des Lesers erscheint.
 * Gespeichert wird die Komponente als JSON; ein einfacher Text bleibt, wie er ist.
 */
public final class StoredText {

    private StoredText() {
    }

    public static String of(String key, Object... args) {
        return Component.Serializer.toJson(Component.translatable(key, args));
    }

    public static MutableComponent read(String stored) {
        if (stored == null) {
            return Component.empty();
        }
        if (stored.startsWith("{")) {
            try {
                MutableComponent parsed = Component.Serializer.fromJson(stored);
                if (parsed != null) {
                    return parsed;
                }
            } catch (com.google.gson.JsonParseException ignored) {
                // Kein JSON: als Text anzeigen
            }
        }
        return Component.literal(stored);
    }
}
