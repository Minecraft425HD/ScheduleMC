package de.rolandsw.schedulemc.npc.life.witness;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * CrimeEventHandler - Erkennt Verbrechen und registriert sie beim WitnessManager
 *
 * Hört auf verschiedene Minecraft-Events und wertet sie als potentielle
 * Verbrechen aus.
 */
@Mod.EventBusSubscriber(modid = "schedulemc", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CrimeEventHandler {

    // ═══════════════════════════════════════════════════════════
    // CONSTANTS
    // ═══════════════════════════════════════════════════════════

    /** Schadens-Schwelle für schwere Körperverletzung */
    private static final float DAMAGE_AGGRAVATED_ASSAULT_THRESHOLD = 5.0f;

    /** Schadens-Schwelle für einfache Körperverletzung */
    private static final float DAMAGE_ASSAULT_THRESHOLD = 2.0f;

    // ═══════════════════════════════════════════════════════════
    // VIOLENCE DETECTION
    // ═══════════════════════════════════════════════════════════

    /**
     * Erkennt Angriffe auf NPCs und andere Entitäten
     */
    @SubscribeEvent
    public static void onEntityAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;

        // Admins, die Shift+Linksklick zum Öffnen des Shop-Editors nutzen,
        // sollen keine Angst-Reaktion auslösen
        if (player.isShiftKeyDown() && player.hasPermissions(2)) return;

        Entity target = event.getTarget();

        // Angriff auf NPC erkennen
        if (target instanceof de.rolandsw.schedulemc.npc.entity.CustomNPCEntity npc) {
            // Bestimme Verbrechenstyp basierend auf Schaden
            float damage = player.getAttackStrengthScale(0.5F);
            CrimeType crimeType;

            if (damage > DAMAGE_AGGRAVATED_ASSAULT_THRESHOLD) {
                crimeType = CrimeType.AGGRAVATED_ASSAULT;
            } else if (damage > DAMAGE_ASSAULT_THRESHOLD) {
                crimeType = CrimeType.ASSAULT;
            } else {
                crimeType = CrimeType.THREAT;
            }

            // Hat Spieler eine Waffe?
            if (isHoldingWeapon(player)) {
                crimeType = CrimeType.ARMED_VIOLENCE;
            }

            // Verbrechen registrieren
            WitnessManager.getManager(level).registerCrime(
                player,
                crimeType,
                target.blockPosition(),
                level,
                npc.getNpcData().getNpcUUID()
            );
        }
    }

    /**
     * Erkennt tödliche Angriffe
     */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;

        // Prüfe ob durch Spieler getötet
        Entity killer = event.getSource().getEntity();
        if (!(killer instanceof ServerPlayer player)) return;

        LivingEntity victim = event.getEntity();

        // NPC getötet
        if (victim instanceof de.rolandsw.schedulemc.npc.entity.CustomNPCEntity npc) {
            // Schwerstes Verbrechen
            WitnessManager.getManager(level).registerCrime(
                player,
                CrimeType.ARMED_VIOLENCE, // oder MURDER wenn hinzugefügt
                victim.blockPosition(),
                level,
                npc.getNpcData().getNpcUUID()
            );
        }
    }

    // ═══════════════════════════════════════════════════════════
    // THEFT DETECTION
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // DRUG DETECTION
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // OTHER CRIMES
    // ═══════════════════════════════════════════════════════════

    // ═══════════════════════════════════════════════════════════
    // UTILITY
    // ═══════════════════════════════════════════════════════════

    /**
     * Prüft ob der Spieler eine Waffe hält
     */
    private static boolean isHoldingWeapon(Player player) {
        var mainHand = player.getMainHandItem();

        // Prüfe auf Schwerter, Äxte, etc.
        return mainHand.getItem() instanceof net.minecraft.world.item.SwordItem ||
               mainHand.getItem() instanceof net.minecraft.world.item.AxeItem ||
               mainHand.getItem() instanceof net.minecraft.world.item.TridentItem ||
               mainHand.getItem().getDescriptionId().contains("sword") ||
               mainHand.getItem().getDescriptionId().contains("knife") ||
               mainHand.getItem().getDescriptionId().contains("gun") ||
               mainHand.getItem().getDescriptionId().contains("weapon");
    }

    /**
     * Registriert ein generisches Verbrechen
     */
    public static void registerCrime(ServerPlayer player, CrimeType crimeType,
                                     BlockPos location, @Nullable UUID victimUUID) {
        if (!(player.level() instanceof ServerLevel level)) return;

        WitnessManager.getManager(level).registerCrime(
            player,
            crimeType,
            location,
            level,
            victimUUID
        );
    }
}
