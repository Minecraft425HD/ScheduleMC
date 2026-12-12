package de.rolandsw.schedulemc.npc.network;

import de.rolandsw.schedulemc.economy.WalletManager;
import de.rolandsw.schedulemc.lock.LockData;
import de.rolandsw.schedulemc.lock.LockManager;
import de.rolandsw.schedulemc.lock.LockType;
import de.rolandsw.schedulemc.lock.items.KeyItem;
import de.rolandsw.schedulemc.lock.items.LockItems;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.util.PacketHandler;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Packet für Diebstahl-Versuch (Ergebnis des Minigames)
 */
public class StealingAttemptPacket {

    private static final Logger LOGGER = LogUtils.getLogger();

    private final int npcEntityId;
    private final boolean success;
    private final int stealType; // 0 = Geld, 1 = Items

    public StealingAttemptPacket(int npcEntityId, boolean success, int stealType) {
        this.npcEntityId = npcEntityId;
        this.success = success;
        this.stealType = stealType;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(npcEntityId);
        buf.writeBoolean(success);
        buf.writeInt(stealType);
    }

    public static StealingAttemptPacket decode(FriendlyByteBuf buf) {
        return new StealingAttemptPacket(buf.readInt(), buf.readBoolean(), buf.readInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PacketHandler.handleServerPacket(ctx, player -> {
                Entity entity = player.level().getEntity(npcEntityId);
                if (entity instanceof CustomNPCEntity npc) {
                    // Null-Safety: Prüfe ob NPC-Daten vorhanden sind
                    if (npc.getNpcData() == null) {
                        LOGGER.warn("[STEALING] NPC {} has no NPCData!", npc.getId());
                        return;
                    }

                    long currentDay = player.level().getDayTime() / 24000;

                    de.rolandsw.schedulemc.npc.personality.NPCRelationshipManager.apply(
                            npc.getNpcData().getNpcUUID(), player.getUUID(),
                            de.rolandsw.schedulemc.npc.personality.NPCRelationship::onTheftAttempt);

                    if (success) {
                        // ═══════════════════════════════════════════
                        // ERFOLGREICHER DIEBSTAHL
                        // ═══════════════════════════════════════════
                        ItemStack stolenItem = ItemStack.EMPTY;
                        double stolenMoney = 0.0;

                        if (LOGGER.isDebugEnabled()) {
                            LOGGER.debug("[STEALING] Player: {} - StealType: {}", player.getName().getString(), stealType);
                        }

                    if (stealType == 0) {
                        // ═══════════════════════════════════════════
                        // GELD STEHLEN (50% des NPC Guthabens)
                        // ═══════════════════════════════════════════
                        int npcWallet = npc.getNpcData().getWallet();
                        if (LOGGER.isDebugEnabled()) {
                            LOGGER.debug("[STEALING] NPC Wallet: {}€", npcWallet);
                        }

                        if (npcWallet > 0) {
                            int stolenAmount = (int)(npcWallet * 0.5);
                            if (LOGGER.isDebugEnabled()) {
                                LOGGER.debug("[STEALING] Berechnet 50%: {}€", stolenAmount);
                            }

                            if (stolenAmount > 0) {
                                npc.getNpcData().removeMoney(stolenAmount);
                                stolenMoney = stolenAmount;
                                if (LOGGER.isDebugEnabled()) {
                                    LOGGER.debug("[STEALING] Money removed from NPC: {}€", stolenAmount);
                                }

                                // Performance-Optimierung: Sync nur Wallet statt Full NPC Data
                                npc.syncWalletToClient();

                                // Geld zum Wallet hinzufügen (WalletManager) — unabhängig davon,
                                // wo das Wallet-Item liegt: das Guthaben ist UUID-basiert
                                de.rolandsw.schedulemc.economy.WalletManager.addMoney(player.getUUID(), stolenMoney);
                                de.rolandsw.schedulemc.economy.WalletManager.save();

                                // Client sofort synchronisieren, damit das gestohlene Geld
                                // direkt in der Geldbörse sichtbar ist
                                double newWalletBalance = de.rolandsw.schedulemc.economy.WalletManager.getBalance(player.getUUID());
                                double bankBalance = de.rolandsw.schedulemc.economy.EconomyManager.getBalance(player.getUUID());
                                de.rolandsw.schedulemc.economy.network.EconomyNetworkHandler.INSTANCE.send(
                                    net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                                    new de.rolandsw.schedulemc.economy.network.SyncATMDataPacket(bankBalance, newWalletBalance, true, "")
                                );
                            }
                        }
                    } else if (stealType == 1) {
                        // ═══════════════════════════════════════════
                        // ITEM STEHLEN (nur 1 Item)
                        // ═══════════════════════════════════════════
                        List<Integer> availableSlots = new ArrayList<>();

                        // Null-Safety: Prüfe ob Inventar vorhanden ist
                        var npcInventory = npc.getNpcData().getInventory();
                        if (npcInventory == null) {
                            LOGGER.warn("[STEALING] NPC {} has no inventory!", npc.getId());
                            return;
                        }

                        // Finde nicht-leere Slots
                        for (int i = 0; i < 9; i++) {
                            ItemStack stack = npcInventory.get(i);
                            if (!stack.isEmpty()) {
                                availableSlots.add(i);
                            }
                        }

                        if (!availableSlots.isEmpty()) {
                            // Wähle zufälligen Slot
                            int randomIndex = ThreadLocalRandom.current().nextInt(availableSlots.size());
                            int slot = availableSlots.get(randomIndex);

                            ItemStack stack = npcInventory.get(slot);
                            if (!stack.isEmpty()) {
                                // Stehle das komplette Item
                                stolenItem = stack.copy();

                                // Entferne vom NPC
                                npcInventory.set(slot, ItemStack.EMPTY);

                                // Gib dem Spieler
                                if (!player.getInventory().add(stolenItem)) {
                                    // Inventar voll - droppe Item
                                    player.drop(stolenItem, false);
                                }

                                if (LOGGER.isDebugEnabled()) {
                                    LOGGER.debug("[STEALING] Item gestohlen: {} x{}", stolenItem.getHoverName().getString(), stolenItem.getCount());
                                }
                            }
                        }
                    } else if (stealType == 2) {
                        // ═══════════════════════════════════════════
                        // SCHLUESSEL KLAUEN (nahe Schloesser durchsuchen)
                        // ═══════════════════════════════════════════
                        LockManager lockMgr = LockManager.getInstance();
                        if (lockMgr != null) {
                            // Suche Schloesser im Umkreis von 32 Bloecken um den NPC
                            LockData nearbyLock = findNearbyKeyLock(lockMgr, npc, player);
                            if (nearbyLock != null && nearbyLock.getType().supportsKeys()) {
                                // Erstelle gestohlenen Schluessel
                                int requiredTier = nearbyLock.getType().getRequiredBlankTier();
                                ItemStack keyStack;
                                if (requiredTier >= 2) {
                                    keyStack = new ItemStack(LockItems.KEY_BLANK_NETHERITE.get());
                                } else if (requiredTier >= 1) {
                                    keyStack = new ItemStack(LockItems.KEY_BLANK_IRON.get());
                                } else {
                                    keyStack = new ItemStack(LockItems.KEY_BLANK_COPPER.get());
                                }
                                // Verwandle Rohling in gestohlenen Schluessel
                                KeyItem.createKey(keyStack, nearbyLock, LockType.KeyOrigin.STOLEN);

                                // Gib dem Spieler
                                if (!player.getInventory().add(keyStack)) {
                                    player.drop(keyStack, false);
                                }

                                stolenItem = keyStack;
                                player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§6✔ Key stolen! (%s - %s)", nearbyLock.getType().getDisplayName(), nearbyLock.getLockId()));
                                player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§8Stolen: 25%% durability & uses!"));

                                if (LOGGER.isDebugEnabled()) {
                                    LOGGER.debug("[STEALING] Key stolen for lock {} by {}",
                                            nearbyLock.getLockId(), player.getName().getString());
                                }
                            } else {
                                player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§cNo matching lock found nearby!"));
                            }
                        }
                    } else if (stealType == 3) {
                        // ═══════════════════════════════════════════
                        // CODE KLAUEN (Zahlenschloss-Code vom NPC)
                        // ═══════════════════════════════════════════
                        LockManager lockMgr = LockManager.getInstance();
                        if (lockMgr != null) {
                            LockData nearbyCodeLock = findNearbyCodeLock(lockMgr, npc, player);
                            if (nearbyCodeLock != null && nearbyCodeLock.getCode() != null) {
                                String code = nearbyCodeLock.getCode();
                                player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§d✔ Code stolen!"));
                                player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§6Lock: §f%s (%s)", nearbyCodeLock.getLockId(), nearbyCodeLock.getType().getDisplayName()));
                                player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§6Code: §a§l%s", code));

                                if (nearbyCodeLock.getType() == LockType.DUAL) {
                                    long rotMs = nearbyCodeLock.getType().getCodeRotationMs();
                                    long elapsed = System.currentTimeMillis() - nearbyCodeLock.getLastCodeRotation();
                                    long remaining = rotMs - elapsed;
                                    if (remaining > 0) {
                                        long hours = remaining / 3600_000L;
                                        long mins = (remaining % 3600_000L) / 60_000L;
                                        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§e⚠ Code rotates in %sh %sm!", hours, mins));
                                    }
                                }

                                if (LOGGER.isDebugEnabled()) {
                                    LOGGER.debug("[STEALING] Code stolen for lock {} by {}",
                                            nearbyCodeLock.getLockId(), player.getName().getString());
                                }
                            } else {
                                player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§cNo combination lock found nearby!"));
                            }
                        }
                    }

                        // Setze Cooldown (aktueller Tag)
                        npc.getNpcData().getCustomData().putLong("LastSteal_" + player.getStringUUID(), currentDay);
                        if (LOGGER.isDebugEnabled()) {
                            LOGGER.debug("[STEALING] Cooldown set for day: {}", currentDay);
                        }

                        // ═══════════════════════════════════════════
                        // ERFOLGSMELDUNG
                        // ═══════════════════════════════════════════
                        player.sendSystemMessage(Component.translatable("message.stealing.success"));

                        if (stolenMoney > 0) {
                            double walletValue = de.rolandsw.schedulemc.economy.WalletManager.getBalance(player.getUUID());
                            player.sendSystemMessage(Component.translatable("message.stealing.money_stolen", de.rolandsw.schedulemc.util.MoneyText.of(stolenMoney, 2)));
                            player.sendSystemMessage(Component.translatable("message.stealing.wallet_stolen", de.rolandsw.schedulemc.util.MoneyText.of(walletValue, 2)));
                        }

                        if (!stolenItem.isEmpty()) {
                            player.sendSystemMessage(Component.translatable("message.stealing.item_stolen", stolenItem.getHoverName().getString(), stolenItem.getCount()));
                        }

                        if (stolenMoney > 0 || !stolenItem.isEmpty()) {
                            de.rolandsw.schedulemc.mission.MissionEventBridge.fireRobberyCompleted(player);
                            if (stolenMoney > 0) {
                                de.rolandsw.schedulemc.mission.MissionEventBridge.fireMoneyEarned(player, (int) stolenMoney);
                            }
                        }
                    } else {
                        // ═══════════════════════════════════════════
                        // FEHLGESCHLAGENER DIEBSTAHL
                        // ═══════════════════════════════════════════
                        if (LOGGER.isDebugEnabled()) {
                            LOGGER.debug("[STEALING] Fehlgeschlagen - Player: {}", player.getName().getString());
                        }

                        if (player.level() instanceof ServerLevel failLevel) {
                            ItemStack attempted = stealType == 0
                                    ? new ItemStack(net.minecraft.world.item.Items.GOLD_NUGGET)
                                    : player.getMainHandItem().isEmpty()
                                            ? new ItemStack(net.minecraft.world.item.Items.PAPER)
                                            : player.getMainHandItem().copy();
                            de.rolandsw.schedulemc.npc.life.economy.TradeEventHelper.processFailedTheft(
                                    npc, player, attempted, failLevel);
                        }

                        // 33% Chance: NPC attackiert Spieler
                        if (ThreadLocalRandom.current().nextDouble() < 0.33) {
                            npc.setTarget(player);
                            player.sendSystemMessage(Component.translatable("message.stealing.npc_attacks", npc.getNpcName()));
                            if (LOGGER.isDebugEnabled()) {
                                LOGGER.debug("[STEALING] NPC {} attackiert Spieler", npc.getNpcName());
                            }
                        }
                    }

                    // ═══════════════════════════════════════════
                    // ZEUGEN-DETEKTION & WANTED-LEVEL
                    // ═══════════════════════════════════════════
                    // Suche NPCs in 16 Block Radius
                    List<CustomNPCEntity> witnesses = player.level().getEntitiesOfClass(
                        CustomNPCEntity.class,
                        AABB.ofSize(player.position(), 16, 16, 16)
                    );

                    // Entferne das Opfer aus der Zeugenliste
                    witnesses.remove(npc);

                    if (!witnesses.isEmpty()) {
                        // Prüfe ob POLICE dabei ist
                        boolean policePresent = false;
                        for (CustomNPCEntity witness : witnesses) {
                            if (witness.getNpcType() == de.rolandsw.schedulemc.npc.data.NPCType.POLICE) {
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
                            // Verbrechen wurde gesehen!
                            CrimeManager.addWantedLevel(player.getUUID(), 2, currentDay);
                            de.rolandsw.schedulemc.npc.personality.NPCRelationshipManager.apply(
                                    npc.getNpcData().getNpcUUID(), player.getUUID(),
                                    de.rolandsw.schedulemc.npc.personality.NPCRelationship::onTheftCaught);

                            // WitnessManager: Verbrechen registrieren
                            if (player.level() instanceof ServerLevel serverLevel) {
                                var witnessManager = de.rolandsw.schedulemc.npc.life.witness.WitnessManager.getManager(serverLevel);
                                witnessManager.registerCrime(
                                    player,
                                    de.rolandsw.schedulemc.npc.life.witness.CrimeType.PETTY_THEFT,
                                    npc.blockPosition(),
                                    serverLevel,
                                    npc.getNpcData().getNpcUUID()
                                );

                                // NPCLifeSystemIntegration: onCrimeWitnessed aufrufen
                                var integration = de.rolandsw.schedulemc.npc.life.NPCLifeSystemIntegration.get(serverLevel);
                                integration.onCrimeWitnessed(player,
                                    de.rolandsw.schedulemc.npc.life.witness.CrimeType.PETTY_THEFT, npc);
                            }

                            int currentWantedLevel = CrimeManager.getWantedLevel(player.getUUID());
                            String stars = "⭐".repeat(currentWantedLevel);

                            if (policePresent) {
                                player.sendSystemMessage(Component.translatable("message.police.witnessed"));
                            } else {
                                player.sendSystemMessage(Component.translatable("message.stealing.caught"));
                            }
                            player.sendSystemMessage(Component.translatable("message.stealing.wanted_level", stars, currentWantedLevel));

                            if (LOGGER.isDebugEnabled()) {
                                LOGGER.debug("[CRIME] Player {} seen stealing - wanted level: {} ({} witnesses{})",
                                    player.getName().getString(), currentWantedLevel, witnesses.size(),
                                    policePresent ? ", POLICE dabei!" : "");
                            }
                        } else {
                            if (LOGGER.isDebugEnabled()) {
                                LOGGER.debug("[STEALING] Nicht entdeckt (Chance: {}%)", detectionChance * 100);
                            }
                        }
                    } else {
                        if (LOGGER.isDebugEnabled()) {
                            LOGGER.debug("[STEALING] No witnesses nearby");
                        }
                    }
                }
        });
    }

    /**
     * Sucht ein Schloss mit Schluessel-Unterstuetzung im Umkreis von 32 Bloecken um den NPC.
     * Bevorzugt Schloesser mit hoeherem Sicherheitslevel.
     */
    private static LockData findNearbyKeyLock(LockManager mgr, CustomNPCEntity npc,
                                               net.minecraft.server.level.ServerPlayer player) {
        String dim = player.level().dimension().location().toString();
        int npcX = npc.blockPosition().getX();
        int npcY = npc.blockPosition().getY();
        int npcZ = npc.blockPosition().getZ();

        LockData best = null;
        double bestDist = Double.MAX_VALUE;

        for (LockData data : mgr.getAllLocks()) {
            if (!data.getDimension().equals(dim)) continue;
            if (!data.getType().supportsKeys()) continue;

            double dist = Math.sqrt(
                    Math.pow(data.getDoorX() - npcX, 2) +
                    Math.pow(data.getDoorY() - npcY, 2) +
                    Math.pow(data.getDoorZ() - npcZ, 2));
            if (dist <= 32.0 && dist < bestDist) {
                bestDist = dist;
                best = data;
            }
        }
        return best;
    }

    /**
     * Sucht ein Zahlenschloss (COMBINATION oder DUAL) im Umkreis von 32 Bloecken.
     */
    private static LockData findNearbyCodeLock(LockManager mgr, CustomNPCEntity npc,
                                                net.minecraft.server.level.ServerPlayer player) {
        String dim = player.level().dimension().location().toString();
        int npcX = npc.blockPosition().getX();
        int npcY = npc.blockPosition().getY();
        int npcZ = npc.blockPosition().getZ();

        LockData best = null;
        double bestDist = Double.MAX_VALUE;

        for (LockData data : mgr.getAllLocks()) {
            if (!data.getDimension().equals(dim)) continue;
            if (!data.getType().hasCode()) continue;
            if (data.getCode() == null) continue;

            double dist = Math.sqrt(
                    Math.pow(data.getDoorX() - npcX, 2) +
                    Math.pow(data.getDoorY() - npcY, 2) +
                    Math.pow(data.getDoorZ() - npcZ, 2));
            if (dist <= 32.0 && dist < bestDist) {
                bestDist = dist;
                best = data;
            }
        }
        return best;
    }
}
