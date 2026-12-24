package de.rolandsw.schedulemc.warehouse.network.packet;

import de.rolandsw.schedulemc.util.PacketHandler;
import de.rolandsw.schedulemc.warehouse.WarehouseBlockEntity;
import de.rolandsw.schedulemc.warehouse.WarehouseSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Packet zum Hinzufügen/Entfernen von Items in einem Slot
 */
public class ModifySlotPacket {

    private final BlockPos pos;
    private final int slotIndex;
    private final int amount; // Positive = Hinzufügen, Negative = Entfernen

    public ModifySlotPacket(BlockPos pos, int slotIndex, int amount) {
        this.pos = pos;
        this.slotIndex = slotIndex;
        this.amount = amount;
    }

    public static void encode(ModifySlotPacket msg, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(msg.pos);
        buffer.writeInt(msg.slotIndex);
        buffer.writeInt(msg.amount);
    }

    public static ModifySlotPacket decode(FriendlyByteBuf buffer) {
        return new ModifySlotPacket(
            buffer.readBlockPos(),
            buffer.readInt(),
            buffer.readInt()
        );
    }

    public static void handle(ModifySlotPacket msg, Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleAdminPacket(ctx, 2, player -> {
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof WarehouseBlockEntity warehouse)) return;

            WarehouseSlot[] slots = warehouse.getSlots();
            if (msg.slotIndex < 0 || msg.slotIndex >= slots.length) return;

            // Schutz gegen Null-Operation und übermäßige Mengenangaben
            if (msg.amount == 0 || Math.abs((long) msg.amount) > 1_000_000) return;

            WarehouseSlot slot = slots[msg.slotIndex];
            if (slot.isEmpty() || slot.getAllowedItem() == null) {
                player.sendSystemMessage(Component.translatable("message.warehouse.slot_empty"));
                return;
            }

            if (msg.amount > 0) {
                // Hinzufügen: genau das gewählte Fach
                int added = slot.addStock(slot.getAllowedItem(), msg.amount);
                warehouse.setChanged();
                warehouse.syncToClient();
                player.sendSystemMessage(
                    Component.translatable("warehouse.packet.added",
                        added,
                        slot.getAllowedItem().getDescription().getString()
                    )
                );
            } else if (msg.amount < 0) {
                // Entfernen: genau das gewählte Fach
                Item assigned = slot.getAllowedItem();
                int removed = slot.removeStock(-msg.amount);
                if (slot.isEmpty()) slot.addStock(assigned, 0); // Belegung behalten
                warehouse.setChanged();
                warehouse.syncToClient();
                player.sendSystemMessage(
                    Component.translatable("warehouse.packet.removed",
                        removed,
                        slot.getAllowedItem().getDescription().getString()
                    )
                );
            }
        });
    }
}
