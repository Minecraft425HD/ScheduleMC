package de.rolandsw.schedulemc.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Faerbt einen uebersetzbaren Text nach den Farbcodes eines Aufzaehlungswerts.
 * Ein vorangestellter Code ("§c" + Text) wuerde nicht auf den angehaengten Text wirken.
 */
public final class Colored {

    private Colored() {
    }

    public static MutableComponent of(String codes, Component text) {
        MutableComponent result = text.copy();
        for (int i = 0; i + 1 < codes.length(); i++) {
            if (codes.charAt(i) == '§') {
                ChatFormatting format = ChatFormatting.getByCode(codes.charAt(i + 1));
                if (format != null) {
                    result.withStyle(format);
                }
            }
        }
        return result;
    }
}
