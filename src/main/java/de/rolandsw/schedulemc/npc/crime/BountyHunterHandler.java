package de.rolandsw.schedulemc.npc.crime;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Spieler als Kopfgeldjaeger: Wer einen Spieler mit aktivem Kopfgeld toetet, bekommt es ausgezahlt.
 */
@Mod.EventBusSubscriber(modid = "schedulemc", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BountyHunterHandler {

    private BountyHunterHandler() {
    }

    // Vor PoliceArrestEvents: dort wird die Fahndung (und damit das automatische Kopfgeld) geloescht
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGH)
    public static void onPlayerKilled(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer hunter)) return;
        BountyManager bounties = BountyManager.getInstance();
        if (bounties == null) return;
        bounties.claimBounty(hunter.getUUID(), victim.getUUID());
    }
}
