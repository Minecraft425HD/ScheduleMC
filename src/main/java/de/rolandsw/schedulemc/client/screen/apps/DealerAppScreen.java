package de.rolandsw.schedulemc.client.screen.apps;

import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.client.gui.theme.UiTheme;
import de.rolandsw.schedulemc.client.screen.phone.PhoneScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Dealer app: sellers and dealers the client currently knows about, nearest first. */
@OnlyIn(Dist.CLIENT)
public class DealerAppScreen extends PhoneScreen {

    public DealerAppScreen(Screen parent) {
        super(Component.translatable("gui.app.dealer.title"), parent);
    }

    @Override
    protected int renderContent(GuiGraphics g, int y, int mouseX, int mouseY) {
        if (minecraft == null || minecraft.level == null || minecraft.player == null) {
            return 0;
        }
        List<CustomNPCEntity> sellers = new ArrayList<>();
        for (var entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof CustomNPCEntity npc
                && (npc.getNpcType() == NPCType.MERCHANT || npc.getNpcType() == NPCType.DRUG_DEALER)) {
                sellers.add(npc);
            }
        }
        if (sellers.isEmpty()) {
            return note(g, y, Component.translatable("gui.app.dealer.none_nearby"));
        }
        sellers.sort(Comparator.comparingDouble(npc -> npc.distanceToSqr(minecraft.player)));
        int lineY = y + 4;
        for (CustomNPCEntity npc : sellers) {
            String role = npc.getNpcType() == NPCType.MERCHANT
                ? npc.getMerchantCategory().getDisplayName() : npc.getNpcType().getDisplayName().getString();
            String position = npc.blockPosition().getX() + " / " + npc.blockPosition().getZ();
            row(g, lineY, 28, leftPos + 10, npc.getNpcName(), role + " · " + position,
                Math.round(npc.distanceTo(minecraft.player)) + " m", mouseX, mouseY);
            lineY += 28;
        }
        return lineY - y;
    }
}
