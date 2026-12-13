package de.rolandsw.schedulemc.npc.events;

import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.life.witness.CrimeReporter;
import de.rolandsw.schedulemc.npc.life.witness.CrimeType;
import de.rolandsw.schedulemc.util.EventHelper;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * NPCs können nicht sterben - sie werden stattdessen "knockout"
 * - Bei 0 HP: NPC bleibt bewegungslos stehen
 * - Nächster Tag: NPC erholt sich und kann sich wieder bewegen
 * - Wanted-Level für Angriffe auf NPCs (nur wenn gesehen)
 */
public class NPCKnockoutHandler {

    private static final Logger LOGGER = LogUtils.getLogger();

    @SubscribeEvent
    public void onNPCDamage(LivingDamageEvent event) {
        EventHelper.handleLivingDamage(event, () -> {
            if (!(event.getEntity() instanceof CustomNPCEntity npc)) return;

        // Prüfe ob Angreifer ein Spieler ist
        Player attacker = null;
        if (event.getSource().getEntity() instanceof Player) {
            attacker = (Player) event.getSource().getEntity();
        }

        if (attacker != null && npc.getNpcData() != null) {
            de.rolandsw.schedulemc.npc.personality.NPCRelationshipManager.apply(
                    npc.getNpcData().getNpcUUID(), attacker.getUUID(),
                    de.rolandsw.schedulemc.npc.personality.NPCRelationship::onAttack);
        }

        // Prüfe ob Schaden tödlich wäre (Knockout)
        float newHealth = npc.getHealth() - event.getAmount();
        boolean isKnockout = newHealth <= 0;

        if (isKnockout) {
            // ═══════════════════════════════════════════
            // KNOCKOUT - Verhindere Tod
            // ═══════════════════════════════════════════
            event.setCanceled(true);

            // Prüfe ob NPC bereits knockout ist
            if (npc.getPersistentData().getBoolean("IsKnockedOut")) {
                return; // Schon knockout
            }

            // Setze NPC auf "knockout"
            npc.setHealth(1.0f); // Minimal HP
            npc.getPersistentData().putBoolean("IsKnockedOut", true);

            long currentDay = npc.level().getDayTime() / 24000;
            npc.getPersistentData().putLong("KnockoutDay", currentDay);

            // Stoppe Bewegung
            npc.setDeltaMovement(0, 0, 0);
            npc.getNavigation().stop();

            // Visuelle Effekte
            npc.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Integer.MAX_VALUE, 255, false, false));
            npc.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Integer.MAX_VALUE, 255, false, false));
            npc.addEffect(new MobEffectInstance(MobEffects.GLOWING, Integer.MAX_VALUE, 0, false, false));

            // Angreifer informieren
            if (event.getSource().getEntity() != null) {
                event.getSource().getEntity().sendSystemMessage(
                    Component.translatable("message.npc.is_knocked_out", npc.getNpcName())
                );
            }

            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[KNOCKOUT] NPC {} knockout an Tag {}", npc.getNpcName(), currentDay);
            }
        }

        // ═══════════════════════════════════════════
        // WANTED-LEVEL FÜR ANGRIFFE (nur wenn Spieler)
        // ═══════════════════════════════════════════
        if (attacker instanceof ServerPlayer player) {
            // Suche Zeugen in 16 Block Radius
            List<CustomNPCEntity> witnesses = npc.level().getEntitiesOfClass(
                CustomNPCEntity.class,
                AABB.ofSize(player.position(), 16, 16, 16)
            );

            // Entferne das Opfer aus der Zeugenliste
            witnesses.remove(npc);

            if (!witnesses.isEmpty()) {
                // Prüfe ob POLICE dabei ist
                boolean policePresent = false;
                for (CustomNPCEntity witness : witnesses) {
                    if (witness.getNpcType() == NPCType.POLICE) {
                        policePresent = true;
                        break;
                    }
                }

                double detectionChance;
                if (policePresent) {
                    // POLICE anwesend = 100% Erkennung!
                    detectionChance = 1.0;
                } else {
                    // Normale Zeugen: 15% pro Zeuge, max 90%
                    detectionChance = Math.min(0.9, witnesses.size() * 0.15);
                }

                if (ThreadLocalRandom.current().nextDouble() < detectionChance) {
                    // Verbrechen wurde gesehen! Ein Einstieg: Record, Sterne, Zeugen, Ruf (je einmal)
                    boolean policeVictim = npc.getNpcType() == NPCType.POLICE;
                    CrimeType crimeType;
                    int starsToAdd;
                    if (isKnockout) {
                        // NPCs sterben nie: der K.o. ist ihr "Tod"
                        crimeType = policeVictim ? CrimeType.POLICE_ASSAULT : CrimeType.MURDER;
                        starsToAdd = crimeType.getWantedStars();
                    } else {
                        crimeType = classifyHit(event.getAmount(), isHoldingWeapon(player));
                        starsToAdd = 1;
                    }
                    CrimeReporter.commit(player, crimeType, npc.blockPosition(),
                        npc.getNpcData() != null ? npc.getNpcData().getNpcUUID() : null, starsToAdd);

                    int currentWantedLevel = CrimeManager.getWantedLevel(player.getUUID());
                    String stars = "⭐".repeat(currentWantedLevel);

                    if (policePresent) {
                        player.sendSystemMessage(Component.translatable("message.crime.police_witnessed"));
                    } else {
                        player.sendSystemMessage(Component.translatable("message.crime.witnessed"));
                    }
                    player.sendSystemMessage(Component.translatable("message.crime.type", crimeType.getDisplayComponent()));
                    player.sendSystemMessage(Component.translatable("message.crime.wanted_level", stars, currentWantedLevel));

                    if (LOGGER.isDebugEnabled()) {
                        LOGGER.debug("[CRIME] Player {} - {} - Wanted Level: {} (+{} Sterne{})",
                            player.getName().getString(), crimeType, currentWantedLevel, starsToAdd,
                            policePresent ? ", POLICE dabei!" : "");
                    }
                }
            }
        }
        });
    }

    /** Schadensstufen fuer einen Treffer (echter Schaden aus dem Event, nicht der Angriffs-Ladebalken). */
    static final float DAMAGE_ASSAULT = 2.0f;
    static final float DAMAGE_AGGRAVATED = 6.0f;

    /** Ordnet einen nicht toedlichen Treffer einem Verbrechen zu. */
    static CrimeType classifyHit(float damage, boolean armed) {
        if (armed) return CrimeType.ARMED_VIOLENCE;
        if (damage >= DAMAGE_AGGRAVATED) return CrimeType.AGGRAVATED_ASSAULT;
        if (damage >= DAMAGE_ASSAULT) return CrimeType.ASSAULT;
        return CrimeType.THREAT;
    }

    private static boolean isHoldingWeapon(Player player) {
        var item = player.getMainHandItem().getItem();
        String id = item.getDescriptionId();
        return item instanceof net.minecraft.world.item.SwordItem
            || item instanceof net.minecraft.world.item.AxeItem
            || item instanceof net.minecraft.world.item.TridentItem
            || id.contains("sword") || id.contains("knife") || id.contains("gun") || id.contains("weapon");
    }

    @SubscribeEvent
    public void onNPCTick(LivingEvent.LivingTickEvent event) {
        EventHelper.handleLivingTick(event, () -> {
            if (!(event.getEntity() instanceof CustomNPCEntity npc)) return;

            // Nur alle 20 Ticks (1 Sekunde) prüfen
            if (npc.tickCount % 20 != 0) return;

        if (npc.getPersistentData().getBoolean("IsKnockedOut")) {
            long knockoutDay = npc.getPersistentData().getLong("KnockoutDay");
            long currentDay = npc.level().getDayTime() / 24000;

            // Nächster Tag = Erholung
            if (currentDay > knockoutDay) {
                // NPC erholt sich
                npc.getPersistentData().remove("IsKnockedOut");
                npc.getPersistentData().remove("KnockoutDay");

                // Entferne Effekte
                npc.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                npc.removeEffect(MobEffects.WEAKNESS);
                npc.removeEffect(MobEffects.GLOWING);

                // Stelle HP wieder her
                npc.setHealth(npc.getMaxHealth());

                if (LOGGER.isDebugEnabled()) {
                    LOGGER.debug("[KNOCKOUT] NPC {} erholt sich an Tag {}", npc.getNpcName(), currentDay);
                }
            } else {
                // Noch knockout - verhindere Bewegung
                npc.setDeltaMovement(0, 0, 0);
                npc.getNavigation().stop();
                npc.setTarget(null); // Kein Kampf während knockout
            }
        }
        });
    }
}
