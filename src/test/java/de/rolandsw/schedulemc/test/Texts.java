package de.rolandsw.schedulemc.test;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/** A message as its translation key followed by its arguments; tests have no language file. */
public final class Texts {

    private Texts() {
    }

    public static String flatten(Component component) {
        if (!(component.getContents() instanceof TranslatableContents translatable)) {
            return component.getString();
        }
        StringBuilder text = new StringBuilder(translatable.getKey());
        for (Object arg : translatable.getArgs()) {
            text.append(' ').append(arg instanceof Component nested ? flatten(nested) : String.valueOf(arg));
        }
        return text.toString();
    }
}
