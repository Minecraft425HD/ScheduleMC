package de.rolandsw.schedulemc.npc.overhead;

import de.rolandsw.schedulemc.ScheduleMC;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Haengt die Anzeige an Spieler (NPCs rendern sie selbst) und raeumt beim Verlassen der Welt auf. */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class NPCOverheadClientEvents {

    private NPCOverheadClientEvents() {
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderLivingEvent.Post<?, ?> event) {
        if (event.getEntity() instanceof Player player) {
            NPCOverheadRenderer.render(player, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        NPCOverheadClient.clearAll();
    }
}
