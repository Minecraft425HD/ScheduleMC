package de.rolandsw.schedulemc.config.network;

import com.mojang.logging.LogUtils;
import de.rolandsw.schedulemc.achievement.network.RequestAchievementConfigPacket;
import de.rolandsw.schedulemc.config.ConfigHooks;
import de.rolandsw.schedulemc.config.ModConfigHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.network.NetworkEvent;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Client → Server: an operator changes values of the world's server config
 * ({@code <world>/serverconfig/schedulemc-server.toml}). The server checks the permission, validates every value
 * against the config spec, applies and saves it. Only paths that exist in {@link ModConfigHandler#SPEC} are accepted.
 */
public class SaveConfigValuesPacket {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final int MAX_ENTRIES = 512;
    private static final int MAX_LIST = 4096;

    private static final byte T_DOUBLE = 0;
    private static final byte T_INT = 1;
    private static final byte T_BOOL = 2;
    private static final byte T_STRING = 3;
    private static final byte T_LONG = 4;
    private static final byte T_STRING_LIST = 5;

    /** dotted path (e.g. {@code economy.start_balance}) → new value */
    private final Map<String, Object> values;

    public SaveConfigValuesPacket(Map<String, Object> values) {
        this.values = values;
    }

    /** True if the value type can be transferred by this packet. */
    public static boolean supports(Object value) {
        if (value instanceof List<?> list) {
            return list.stream().allMatch(e -> e instanceof String);
        }
        return value instanceof Double || value instanceof Integer || value instanceof Boolean
                || value instanceof String || value instanceof Long;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(values.size());
        for (Map.Entry<String, Object> e : values.entrySet()) {
            buf.writeUtf(e.getKey(), 256);
            Object v = e.getValue();
            if (v instanceof Double d) {
                buf.writeByte(T_DOUBLE);
                buf.writeDouble(d);
            } else if (v instanceof Integer i) {
                buf.writeByte(T_INT);
                buf.writeInt(i);
            } else if (v instanceof Boolean b) {
                buf.writeByte(T_BOOL);
                buf.writeBoolean(b);
            } else if (v instanceof Long l) {
                buf.writeByte(T_LONG);
                buf.writeLong(l);
            } else if (v instanceof List<?> list) {
                buf.writeByte(T_STRING_LIST);
                buf.writeVarInt(list.size());
                for (Object o : list) {
                    buf.writeUtf(String.valueOf(o), 1024);
                }
            } else {
                buf.writeByte(T_STRING);
                buf.writeUtf(String.valueOf(v), 32767);
            }
        }
    }

    public static SaveConfigValuesPacket decode(FriendlyByteBuf buf) {
        int size = Math.min(buf.readVarInt(), MAX_ENTRIES);
        Map<String, Object> values = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            String path = buf.readUtf(256);
            byte type = buf.readByte();
            Object value;
            switch (type) {
                case T_DOUBLE -> value = buf.readDouble();
                case T_INT -> value = buf.readInt();
                case T_BOOL -> value = buf.readBoolean();
                case T_LONG -> value = buf.readLong();
                case T_STRING_LIST -> {
                    int n = Math.min(buf.readVarInt(), MAX_LIST);
                    List<String> list = new ArrayList<>(n);
                    for (int k = 0; k < n; k++) {
                        list.add(buf.readUtf(1024));
                    }
                    value = list;
                }
                default -> value = buf.readUtf(32767);
            }
            values.put(path, value);
        }
        return new SaveConfigValuesPacket(values);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !RequestAchievementConfigPacket.mayEdit(player)) {
                return;
            }
            int applied = 0;
            for (Map.Entry<String, Object> e : values.entrySet()) {
                if (apply(e.getKey(), e.getValue())) {
                    applied++;
                }
            }
            if (applied > 0) {
                ModConfigHandler.SPEC.save();
                ConfigHooks.apply();
                LOGGER.info("{} changed {} config value(s)", player.getName().getString(), applied);
            }
            if (applied != values.size()) {
                player.sendSystemMessage(Component.translatable("message.config.some_rejected", values.size() - applied));
            }
        });
        ctx.get().setPacketHandled(true);
    }

    @SuppressWarnings("unchecked")
    private static boolean apply(String dottedPath, Object value) {
        List<String> path = List.of(dottedPath.split("\\."));
        Object entry = ModConfigHandler.SPEC.getValues().get(path);
        Object specEntry = ModConfigHandler.SPEC.getSpec().get(path);
        if (!(entry instanceof ForgeConfigSpec.ConfigValue<?> configValue)
                || !(specEntry instanceof ForgeConfigSpec.ValueSpec valueSpec)) {
            return false;
        }
        if (!valueSpec.test(value)) {
            return false;
        }
        ((ForgeConfigSpec.ConfigValue<Object>) configValue).set(value);
        return true;
    }
}
