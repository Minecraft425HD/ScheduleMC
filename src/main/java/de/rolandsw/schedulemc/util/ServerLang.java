package de.rolandsw.schedulemc.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side translation of texts that the server has to assemble itself (dialogue lines, mission and quest
 * texts, ...) into the language of the receiving player.
 *
 * <p>The server reads the mod's own language files from the jar. The language of a player is reported by the client
 * ({@link PlayerLanguage}). A text is identified by its English source text ({@link Tx#key(String)}); a missing entry
 * (for example a text typed by an admin) is returned unchanged.</p>
 */
public final class ServerLang {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String DEFAULT = "en_us";
    private static final Map<String, Map<String, String>> CACHE = new ConcurrentHashMap<>();

    private ServerLang() {
    }

    /** Maps a client language code (e.g. {@code de_at}) to a language file that exists. */
    public static String normalize(String code) {
        if (code == null) {
            return DEFAULT;
        }
        String c = code.toLowerCase(Locale.ROOT);
        if (c.startsWith("de")) {
            return "de_de";
        }
        return DEFAULT;
    }

    private static Map<String, String> load(String code) {
        return CACHE.computeIfAbsent(code, k -> {
            Map<String, String> map = new HashMap<>();
            try (InputStream in = ServerLang.class.getResourceAsStream("/assets/schedulemc/lang/" + k + ".json")) {
                if (in != null) {
                    JsonObject obj = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    for (Map.Entry<String, JsonElement> e : obj.entrySet()) {
                        map.put(e.getKey(), e.getValue().getAsString());
                    }
                }
            } catch (Exception e) {
                LOGGER.error("Could not load language file {}", k, e);
            }
            return map;
        });
    }

    /** Translates a language key (not an English template) into the given language; unknown keys stay as the key. */
    public static String trKey(String code, String key, Object... args) {
        String value = load(normalize(code)).getOrDefault(key, key);
        if (args == null || args.length == 0) {
            return value.replace("%%", "%");
        }
        try {
            return String.format(Locale.ROOT, value, args);
        } catch (RuntimeException e) {
            return value;
        }
    }

    /** Renders a (possibly nested) translatable component to plain text in the given language. */
    public static String render(String code, Component component) {
        StringBuilder sb = new StringBuilder();
        var contents = component.getContents();
        if (contents instanceof net.minecraft.network.chat.contents.TranslatableContents t) {
            Object[] args = t.getArgs();
            Object[] plain = new Object[args.length];
            for (int i = 0; i < args.length; i++) {
                plain[i] = args[i] instanceof Component c ? render(code, c) : args[i];
            }
            sb.append(trKey(code, t.getKey(), plain));
        } else if (contents instanceof net.minecraft.network.chat.contents.LiteralContents l) {
            sb.append(l.text());
        }
        for (Component sibling : component.getSiblings()) {
            sb.append(render(code, sibling));
        }
        return sb.toString();
    }

    /** Translates {@code template} (English source text, optional {@code %s} placeholders) into the given language. */
    public static String tr(String code, String template, Object... args) {
        String value = load(normalize(code)).getOrDefault(Tx.key(template), template);
        if (args == null || args.length == 0) {
            return value.replace("%%", "%");
        }
        Object[] plain = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            plain[i] = args[i] instanceof Component c ? c.getString() : args[i];
        }
        try {
            return String.format(Locale.ROOT, value, plain);
        } catch (RuntimeException e) {
            return value;
        }
    }
}
