package de.rolandsw.schedulemc.lock;

import de.rolandsw.schedulemc.lock.items.DoorLockItem;
import de.rolandsw.schedulemc.lock.items.HackingToolItem;
import de.rolandsw.schedulemc.lock.items.KeyItem;
import de.rolandsw.schedulemc.lock.items.KeyRingItem;
import de.rolandsw.schedulemc.lock.items.LockPickItem;
import de.rolandsw.schedulemc.lock.network.LockNetworkHandler;
import de.rolandsw.schedulemc.lock.network.OpenCodeEntryPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Verhindert das Oeffnen gesperrter Tueren ohne passenden Schluessel.
 *
 * Wird NACH den Item-useOn Handlern ausgefuehrt (Priority LOW),
 * sodass Schloss/Schluessel/Dietrich Items zuerst verarbeitet werden.
 *
 * Wenn ein Spieler eine gesperrte Tuer OHNE spezielles Item anklickt,
 * wird das Event gecancelt und die Tuer bleibt zu.
 *
 * SHIFT+Rechtsklick zeigt Lock-Info (Lock-ID, Typ, Position).
 */
public class DoorLockHandler {

    private static final int PURGE_INTERVAL_TICKS = 600;
    private int purgeCounter = 0;

    /** Door broken by a player: drop the lock entry (the key is always the lower half). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDoorBroken(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof Level level) || level.isClientSide()) return;
        BlockState state = event.getState();
        if (!(state.getBlock() instanceof DoorBlock)) return;
        removeLockAt(level, event.getPos(), state);
    }

    /** Door destroyed by an explosion. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onExplosion(ExplosionEvent.Detonate event) {
        Level level = event.getLevel();
        if (level.isClientSide()) return;
        for (BlockPos pos : event.getAffectedBlocks()) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock) removeLockAt(level, pos, state);
        }
    }

    private static void removeLockAt(Level level, BlockPos pos, BlockState state) {
        LockManager mgr = LockManager.getInstance();
        if (mgr == null) return;
        BlockPos lower = state.hasProperty(DoorBlock.HALF) && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        String key = LockManager.posKey(level.dimension().location().toString(), lower.getX(), lower.getY(), lower.getZ());
        mgr.removeLockForce(key);
    }

    /**
     * Safety net for every other way a door can disappear (piston, water, support block removed, commands,
     * other mods): locks whose door is gone from a loaded chunk are removed.
     */
    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++purgeCounter < PURGE_INTERVAL_TICKS) return;
        purgeCounter = 0;
        LockManager mgr = LockManager.getInstance();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (mgr == null || server == null) return;
        List<String> stale = new ArrayList<>();
        for (LockData data : mgr.getAllLocks()) {
            ResourceLocation dimId = ResourceLocation.tryParse(data.getDimension());
            if (dimId == null) continue;
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, dimId));
            if (level == null) continue;
            BlockPos pos = new BlockPos(data.getDoorX(), data.getDoorY(), data.getDoorZ());
            if (!level.hasChunkAt(pos)) continue; // only judge loaded chunks
            if (!(level.getBlockState(pos).getBlock() instanceof DoorBlock)) {
                stale.add(LockManager.posKey(data.getDimension(), pos.getX(), pos.getY(), pos.getZ()));
            }
        }
        for (String key : stale) mgr.removeLockForce(key);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onDoorInteract(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) return;

        BlockPos pos = event.getPos();
        if (!(level.getBlockState(pos).getBlock() instanceof DoorBlock)) return;

        // Untere Haelfte normalisieren
        if (level.getBlockState(pos).getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below();
        }

        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        LockManager mgr = LockManager.getInstance();
        if (mgr == null) return;

        String dim = level.dimension().location().toString();
        String posKey = LockManager.posKey(dim, pos.getX(), pos.getY(), pos.getZ());
        LockData lockData = mgr.getLock(posKey);

        // Gehaltenes Item pruefen
        ItemStack heldItem = player.getMainHandItem();

        // ═══════════════════════════════════════════════════════════
        // DoorLockItem auf ungesperrte Tuer: Schloss platzieren lassen
        // ═══════════════════════════════════════════════════════════
        if (heldItem.getItem() instanceof DoorLockItem && lockData == null) {
            // Event durchlassen → DoorLockItem.useOn() platziert das Schloss
            event.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.DENY); // sonst geht nur die Tuer auf
            return;
        }

        // ═══════════════════════════════════════════════════════════
        // SHIFT+Rechtsklick: Lock-Info anzeigen
        // ═══════════════════════════════════════════════════════════
        if (player.isShiftKeyDown()) {
            showLockInfo(player, lockData, pos);
            event.setCanceled(true);
            return;
        }

        if (lockData == null) return; // Nicht gesperrt → normal weiter

        // Spezial-Items ueberspringen (haben bereits in useOn() reagiert)
        // Werkzeuge: die Tuer selbst darf nicht reagieren, sonst waere das Schloss wirkungslos
        boolean blankKey = heldItem.getItem() instanceof KeyItem && KeyItem.isBlank(heldItem);
        boolean tool = heldItem.getItem() instanceof DoorLockItem || heldItem.getItem() instanceof KeyItem
            || heldItem.getItem() instanceof KeyRingItem || heldItem.getItem() instanceof LockPickItem
            || heldItem.getItem() instanceof HackingToolItem;
        if (tool && (blankKey || !lockData.isAuthorized(player.getUUID()))) {
            event.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.DENY);
            return;
        }

        // Besitzer darf immer oeffnen
        if (lockData.isAuthorized(player.getUUID())) {
            de.rolandsw.schedulemc.mission.scenario.engine.ScenarioEngine.onEvent(player, "unlock", 1, lockData.getLockId());
            return;
        }

        // Zahlenschloss: Code-Eingabe GUI oeffnen
        if (lockData.getType() == LockType.COMBINATION) {
            // Reines Zahlenschloss: Nur Code noetig
            LockNetworkHandler.sendToPlayer(
                    new OpenCodeEntryPacket(lockData.getLockId(), pos, dim), player);
        } else if (lockData.getType() == LockType.DUAL) {
            // Dual-Lock: Schluessel + Code noetig (Schluessel oeffnet die GUI via KeyItem)
            player.sendSystemMessage(Component.translatable("lock.dual.needs_key_and_code"));
            player.sendSystemMessage(Component.translatable("lock.dual.use_key"));
        } else {
            player.sendSystemMessage(Component.translatable("lock.locked_with",
                    lockData.getType().getDisplayName()));
        }

        // Event abbrechen → Tuer bleibt zu
        event.setCanceled(true);
    }

    /**
     * Zeigt Lock-Info bei Shift+Rechtsklick.
     * Hilfreich fuer Missions-Setup und allgemeine Information.
     */
    private void showLockInfo(ServerPlayer player, LockData lockData, BlockPos pos) {
        player.sendSystemMessage(Component.translatable("lock.info.header"));
        player.sendSystemMessage(Component.translatable("lock.info.position",
                pos.getX(), pos.getY(), pos.getZ()));

        if (lockData == null) {
            player.sendSystemMessage(Component.translatable("lock.info.not_locked"));
            player.sendSystemMessage(Component.translatable("lock.info.footer"));
            return;
        }

        // Lock-ID prominent anzeigen
        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.translatable("lock.info.lock_id", lockData.getLockId()));
        player.sendSystemMessage(Component.translatable("lock.info.lock_id_hint"));
        player.sendSystemMessage(Component.literal(""));

        player.sendSystemMessage(Component.translatable("lock.info.lock_type",
                getLockTypeColor(lockData.getType()), lockData.getType().getDisplayName()));
        if (lockData.hasNoOwner()) {
            player.sendSystemMessage(Component.translatable("lock.info.no_owner"));
        } else {
            player.sendSystemMessage(Component.translatable("lock.info.owner", lockData.getOwnerName()));
        }

        // Zeige benoetigte Schluessel-Stufe
        if (lockData.getType().getRequiredBlankTier() >= 0) {
            int tier = lockData.getType().getRequiredBlankTier();
            String keyTierKey = "lock.info.key_tier." + tier;
            player.sendSystemMessage(Component.translatable("lock.info.key_tier_label",
                    Component.translatable(keyTierKey).getString()));
        }

        // Zeige Code-Info (Besitzer/OPs sehen den Code, andere nur den Hinweis)
        if (lockData.getType().hasCode()) {
            player.sendSystemMessage(Component.literal(""));
            boolean canSeeCode = lockData.isAuthorized(player.getUUID()) || player.hasPermissions(2);
            if (canSeeCode) {
                // Besitzer/Autorisierte/OPs sehen den Code
                player.sendSystemMessage(Component.translatable("lock.info.code_current", lockData.getCode()));
            } else {
                // Andere sehen nur den Hinweis
                player.sendSystemMessage(Component.translatable("lock.info.code_required"));
                player.sendSystemMessage(Component.translatable("lock.info.code_command", lockData.getLockId()));
            }
        }

        // Zeige Dietrich-Chance
        float pickChance = lockData.getType().getPickChance();
        if (pickChance > 0) {
            int pct = (int)(pickChance * 100);
            player.sendSystemMessage(Component.translatable("lock.info.lockpick_chance", pct));
        } else if (!lockData.getType().hasCode()) {
            player.sendSystemMessage(Component.translatable("lock.info.lockpick_impossible"));
        }

        // Zeige Alarm-Status
        if (lockData.getType().triggersAlarm()) {
            player.sendSystemMessage(Component.translatable("lock.info.alarm"));
        }

        player.sendSystemMessage(Component.translatable("lock.info.footer"));
    }

    private String getLockTypeColor(LockType type) {
        return switch (type) {
            case SIMPLE -> "\u00A7a";
            case SECURITY -> "\u00A79";
            case HIGH_SECURITY -> "\u00A7c";
            case COMBINATION -> "\u00A76";
            case DUAL -> "\u00A7d";
        };
    }
}
