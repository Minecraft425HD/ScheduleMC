package de.rolandsw.schedulemc.util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Server-side record of each player's client language (reported by the client at login and on change). */
public final class PlayerLanguage {

    private static final Map<UUID, String> LANGUAGES = new ConcurrentHashMap<>();

    private PlayerLanguage() {
    }

    public static void set(UUID player, String code) {
        if (player != null && code != null && code.matches("[a-zA-Z_]{2,12}")) {
            LANGUAGES.put(player, ServerLang.normalize(code));
        }
    }

    public static String get(UUID player) {
        return player == null ? "en_us" : LANGUAGES.getOrDefault(player, "en_us");
    }

    public static void remove(UUID player) {
        LANGUAGES.remove(player);
    }

    public static void clear() {
        LANGUAGES.clear();
    }
}
