package de.rolandsw.schedulemc.lock.items;

import de.rolandsw.schedulemc.lock.LockData;
import de.rolandsw.schedulemc.lock.LockManager;
import de.rolandsw.schedulemc.lock.LockType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Abstrakte Basisklasse fuer Hacking-Tools.
 *
 * 3 Varianten:
 * - Code-Cracker:  Nur COMBINATION, 10 Versuche
 * - Bypass-Modul:  Nur DUAL, 5 Versuche
 * - Omni-Hack:     Beide Typen, 3 Versuche
 *
 * Mechanik: 50% Erfolgschance, sofort auf Server entschieden.
 * Kein Minigame, kein Netzwerk-Packet noetig.
 */
public abstract class HackingToolItem extends Item {

    private static final float SUCCESS_CHANCE = 0.5f;

    protected HackingToolItem(int maxDurability, Rarity rarity) {
        super(new Properties().stacksTo(1).durability(maxDurability).rarity(rarity));
    }

    /** Welche Lock-Typen kann dieses Tool hacken? */
    protected abstract boolean canHackLockType(LockType type);

    /** Farbcode des Tool-Namens (z.B. "\u00A7a"). */
    protected abstract String getToolColor();

    /** Tool-spezifische Tooltip-Zeilen. */
    protected abstract void appendSpecificTooltip(List<Component> tips);

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();

        if (level.isClientSide()) return InteractionResult.PASS;
        if (!(level.getBlockState(pos).getBlock() instanceof DoorBlock)) return InteractionResult.PASS;
        if (!(ctx.getPlayer() instanceof ServerPlayer player)) return InteractionResult.PASS;

        // Immer lower half
        if (level.getBlockState(pos).getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below();
        }

        LockManager mgr = LockManager.getInstance();
        if (mgr == null) return InteractionResult.FAIL;

        String dim = level.dimension().location().toString();
        String posKey = LockManager.posKey(dim, pos.getX(), pos.getY(), pos.getZ());
        LockData lockData = mgr.getLock(posKey);

        if (lockData == null) {
            player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§7This door is not locked."));
            return InteractionResult.PASS;
        }

        LockType type = lockData.getType();

        // Nur Code-basierte Schloesser
        if (!type.hasCode()) {
            player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§cThis lock has no code! Use a lock pick."));
            return InteractionResult.FAIL;
        }

        // Pruefen ob dieses Tool den Lock-Typ hacken kann
        if (!canHackLockType(type)) {
            player.sendSystemMessage(switch (type) {
                case COMBINATION -> de.rolandsw.schedulemc.util.Tx.c("§cThis tool is designed for dual locks! Use a code cracker or omni hack.");
                case DUAL -> de.rolandsw.schedulemc.util.Tx.c("§cThis tool is too weak for a dual lock! Use a bypass module or omni hack.");
                default -> de.rolandsw.schedulemc.util.Tx.c("§cThis tool does not work on this lock!");
            });
            return InteractionResult.FAIL;
        }

        // Haltbarkeit reduzieren
        ItemStack stack = ctx.getItemInHand();
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(ctx.getHand()));

        // 50% Erfolgschance - Server entscheidet sofort
        boolean success = ThreadLocalRandom.current().nextFloat() < SUCCESS_CHANCE;

        if (success) {
            // Tuer oeffnen
            player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§a✔ Code cracked! Door unlocked."));
            LockPickItem.reportBreakIn(player, pos, lockData);
            de.rolandsw.schedulemc.mission.scenario.engine.ScenarioEngine.onEvent(player, "unlock", 1, lockData.getLockId());
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock door) {
                door.setOpen(null, level, state, pos, true);
                // Automatisch schliessen nach 3 Sekunden (60 Ticks)
                if (level instanceof ServerLevel serverLevel) {
                    final BlockPos finalPos = pos;
                    serverLevel.getServer().tell(new net.minecraft.server.TickTask(
                            serverLevel.getServer().getTickCount() + 60,
                            () -> {
                                var s = serverLevel.getBlockState(finalPos);
                                if (s.getBlock() instanceof DoorBlock && s.getValue(DoorBlock.OPEN)) {
                                    serverLevel.setBlock(finalPos, s.setValue(DoorBlock.OPEN, false), 10);
                                    serverLevel.levelEvent(null, 1006, finalPos, 0);
                                }
                            }
                    ));
                }
            }
        } else {
            // Fehlschlag
            int remaining = stack.getMaxDamage() - stack.getDamageValue();
            player.sendSystemMessage(remaining > 0
                    ? de.rolandsw.schedulemc.util.Tx.c("§c✖ Hacking failed! §7(%s attempts left)", remaining)
                    : de.rolandsw.schedulemc.util.Tx.c("§c✖ Hacking failed!"));

            // Alarm bei Dual-Lock
            if (type.triggersAlarm()) {
                player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§4⚠ ALARM TRIGGERED! Wanted level increased!"));
                triggerAlarm(player);
            }
        }

        return InteractionResult.SUCCESS;
    }

    private void triggerAlarm(ServerPlayer player) {
        // Alarm beim Hacking = versuchter Einbruch (vorher faelschlich Diebstahl)
        de.rolandsw.schedulemc.npc.life.witness.CrimeReporter.commitKnown(player, de.rolandsw.schedulemc.npc.life.witness.CrimeType.BURGLARY, player.blockPosition(), null, 2);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal(getToolColor()).append(stack.getHoverName()));
        tips.add(de.rolandsw.schedulemc.util.Tx.c("§7Right-click a code lock"));
        tips.add(de.rolandsw.schedulemc.util.Tx.c("§7Success chance: §a50%%"));
        tips.add(Component.literal(""));
        appendSpecificTooltip(tips);
    }
}
