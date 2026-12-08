package de.rolandsw.schedulemc.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.CRC32;

/**
 * Translatable text whose source text doubles as its identity.
 *
 * <p>The text (a template with {@code %s} placeholders) is the fallback; the language key is derived from it
 * ({@code t.<slug>_<crc32>}) and looked up in the language files. A missing entry never shows a raw key, the source text is
 * used instead. Server code uses {@link #c}, which sends a translatable component, so every client renders it in its own
 * language; client code that needs a plain string uses {@link #s}.</p>
 *
 * <p>Templates may only contain {@code %s}, {@code %d}, {@code %1$s} ... and {@code %%}.</p>
 */
public final class Tx {

    private Tx() {
    }

    /** Language key of a source text (must match the generator of the language files). */
    public static String key(String template) {
        String slug = template.replaceAll("§.", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        if (slug.length() > 40) {
            slug = slug.substring(0, 40);
        }
        CRC32 crc = new CRC32();
        crc.update(template.getBytes(StandardCharsets.UTF_8));
        return String.format(Locale.ROOT, "t.%s_%08x", slug, crc.getValue());
    }

    /** Translatable component (rendered by each client in its own language). */
    public static MutableComponent c(String template, Object... args) {
        return Component.translatableWithFallback(key(template), template, args);
    }

    /** Text assembled on the server, rendered in the language of {@code player} (see {@link ServerLang}). */
    public static String p(java.util.UUID player, String template, Object... args) {
        return ServerLang.tr(PlayerLanguage.get(player), template, args);
    }

    /** Translated plain text for client-side UI code. */
    public static String s(String template, Object... args) {
        return c(template, args).getString();
    }
}
