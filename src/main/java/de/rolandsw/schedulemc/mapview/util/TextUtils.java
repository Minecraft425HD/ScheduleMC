package de.rolandsw.schedulemc.mapview.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public final class TextUtils {

    private TextUtils() {}

    @NotNull
    public static String scrubNameFile(String input) {
        if (input == null) {
            return "";
        }

        return input
                .replace("<", "~less~")
                .replace(">", "~greater~")
                .replace(":", "~colon~")
                .replace("\"", "~quote~")
                .replace("/", "~slash~")
                .replace("\\", "~backslash~")
                .replace("|", "~pipe~")
                .replace("?", "~question~")
                .replace("*", "~star~");
    }

    @NotNull
    public static String prettify(String input) {
        if (input == null) {
            return "";
        }

        return Arrays
                .stream(input.split("_"))
                .map(word -> word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1).toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(" "));
    }

    @NotNull
    private static List<Component> stream(Component text) {
        List<Component> stream = new ArrayList<>();
        stream.add(text);

        for (Component sibling : text.getSiblings()) {
            stream.addAll(stream(sibling));
        }

        return stream;
    }

}