package de.rolandsw.schedulemc.config.network;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaveConfigValuesPacketTest {

    private static byte[] bytes(SaveConfigValuesPacket packet) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        packet.encode(buf);
        byte[] out = new byte[buf.readableBytes()];
        buf.getBytes(0, out);
        return out;
    }

    @Test
    void everyValueTypeSurvivesTheTrip() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("a.double", 1.5);
        values.put("a.int", 7);
        values.put("a.bool", true);
        values.put("a.long", 9L);
        values.put("a.text", "road");
        values.put("a.list", List.of("x", "y"));
        byte[] sent = bytes(new SaveConfigValuesPacket(values));
        SaveConfigValuesPacket received = SaveConfigValuesPacket.decode(new FriendlyByteBuf(Unpooled.wrappedBuffer(sent)));
        assertArrayEquals(sent, bytes(received));
    }

    @Test
    void onlyConfigTypesAreSupported() {
        assertTrue(SaveConfigValuesPacket.supports(List.of("a")));
        assertFalse(SaveConfigValuesPacket.supports(List.of(1)));
        assertFalse(SaveConfigValuesPacket.supports(new Object()));
    }
}
