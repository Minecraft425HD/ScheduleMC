package de.rolandsw.schedulemc.util;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;

import java.io.IOException;
import java.util.function.Function;

/**
 * Speichert Objekte mit eigener NBT-Serialisierung als SNBT-String in JSON.
 * Nötig für Klassen mit Minecraft-Typen (z. B. ItemStack), die Gson nicht per Reflection schreiben kann.
 */
public final class NbtTypeAdapter<T> extends TypeAdapter<T> {

    private final Function<T, CompoundTag> save;
    private final Function<CompoundTag, T> load;

    private NbtTypeAdapter(Function<T, CompoundTag> save, Function<CompoundTag, T> load) {
        this.save = save;
        this.load = load;
    }

    public static <T> TypeAdapter<T> of(Function<T, CompoundTag> save, Function<CompoundTag, T> load) {
        return new NbtTypeAdapter<>(save, load).nullSafe();
    }

    @Override
    public void write(JsonWriter out, T value) throws IOException {
        out.value(save.apply(value).toString());
    }

    @Override
    public T read(JsonReader in) throws IOException {
        try {
            return load.apply(TagParser.parseTag(in.nextString()));
        } catch (CommandSyntaxException e) {
            throw new IOException("Invalid NBT data", e);
        }
    }
}
