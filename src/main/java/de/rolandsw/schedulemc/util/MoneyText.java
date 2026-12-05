package de.rolandsw.schedulemc.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/**
 * Language-aware money amounts for server-side messages.
 *
 * <p>The server does not know the language of a player. Therefore an amount is sent as a translatable component
 * ({@code currency.format}): every client renders it with its own symbol and position
 * (German {@code 100,00€}-style, English {@code $100.00}-style). The language entries of messages that contain such an
 * amount must therefore use a plain {@code %s} for it and <b>no</b> currency symbol of their own, otherwise the symbol
 * appears twice.</p>
 */
public final class MoneyText {

    private MoneyText() {
    }

    /** Amount with the given number of decimals, e.g. {@code of(12.5, 2)} → "12.50" plus the player's currency symbol. */
    public static MutableComponent of(double amount, int decimals) {
        return Component.translatable("currency.format", String.format(Locale.ROOT, "%." + Math.max(0, decimals) + "f", amount));
    }

    /** Amount with two decimals. */
    public static MutableComponent of(double amount) {
        return of(amount, 2);
    }
}
