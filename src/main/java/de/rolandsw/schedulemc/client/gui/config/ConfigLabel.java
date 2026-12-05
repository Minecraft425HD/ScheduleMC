package de.rolandsw.schedulemc.client.gui.config;

import de.rolandsw.schedulemc.util.MoneyFormat;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.CRC32;

/**
 * Translations of the config screens.
 *
 * <p>The English text stays in the code and is also the identity of the entry: the language key is derived from it
 * ({@code config.label.<slug>_<crc32>}). If a language file has no entry the English text is used, so a missing
 * translation never breaks a screen. Slider labels carry a printf spec such as {@code %.0f€}; the number is formatted
 * here (a trailing euro sign means "amount of money" and is rendered with the player's own currency symbol) and
 * inserted into the translated template as {@code %s}.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class ConfigLabel {

    private static final Pattern SPEC = Pattern.compile("%[-+# 0,(]*\\d*(?:\\.(\\d+))?([dfs])(€)?");

    private ConfigLabel() {
    }

    /** Language key of an English text (must match the generator of the language files). */
    public static String key(String english) {
        String slug = english.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        if (slug.length() > 40) {
            slug = slug.substring(0, 40);
        }
        CRC32 crc = new CRC32();
        crc.update(english.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return String.format(Locale.ROOT, "config.label.%s_%08x", slug, crc.getValue());
    }

    /** Translated plain text (headers, buttons, hints). */
    public static String t(String english) {
        String key = key(english);
        return I18n.exists(key) ? I18n.get(key) : english;
    }

    /** Slider label: {@code english} contains one printf spec for {@code value}. */
    public static String render(String english, double value) {
        Matcher m = SPEC.matcher(english);
        if (!m.find()) {
            return t(english);
        }
        int decimals = m.group(1) != null ? Integer.parseInt(m.group(1)) : 0;
        boolean integer = "d".equals(m.group(2));
        boolean money = m.group(3) != null;
        String arg;
        if (money) {
            arg = decimals == 0 ? MoneyFormat.formatNoDecimal(value) : MoneyFormat.format(value);
        } else if (integer) {
            arg = String.valueOf(Math.round(value));
        } else {
            arg = String.format(Locale.ROOT, "%." + decimals + "f", value);
        }
        String key = key(english);
        if (I18n.exists(key)) {
            return Component.translatable(key, arg).getString();
        }
        // fallback: the English text with the number inserted (euro sign becomes the amount's own symbol)
        return english.substring(0, m.start()).replace("%%", "%") + arg + english.substring(m.end()).replace("%%", "%");
    }
}
