package de.rolandsw.schedulemc.npc.network;

import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.menu.StealingMenu;
import de.rolandsw.schedulemc.util.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import java.util.function.Supplier;

/**
 * Packet zum Öffnen des Bestehlen-Minigames
 */
public class OpenStealingMenuPacket {
    private final int npcEntityId;

    public OpenStealingMenuPacket(int npcEntityId) {
        this.npcEntityId = npcEntityId;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(npcEntityId);
    }

    public static OpenStealingMenuPacket decode(FriendlyByteBuf buf) {
        return new OpenStealingMenuPacket(buf.readInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, player -> {
            Entity entity = player.level().getEntity(npcEntityId);
            if (entity instanceof CustomNPCEntity npc) {
                // Prüfe ob es kein Polizist ist
                if (npc.getNpcType() != NPCType.POLICE) {
                    // Öffne Bestehlen-GUI
                    npc.sendDataTo(player);
                    NetworkHooks.openScreen(player, new SimpleMenuProvider(
                        (id, playerInventory, p) -> new StealingMenu(id, playerInventory, npc),
                        Component.translatable("message.stealing.menu_title", npc.getNpcName())
                    ), buf -> {
                        buf.writeInt(npc.getId());
                        buf.writeInt(npc.getNpcData().getWallet()); // read by StealingMenu on the client
                    });
                } else {
                    player.displayClientMessage(Component.translatable("message.stealing.cannot_steal_police"), true);
                }
            }
        });
    }
}
