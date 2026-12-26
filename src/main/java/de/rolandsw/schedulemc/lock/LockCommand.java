package de.rolandsw.schedulemc.lock;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.regex.Pattern;

/**
 * /lock Befehl fuer Schloss-Verwaltung.
 *
 * /lock code <lock-id> <code>   - Code eingeben fuer Zahlenschloss
 * /lock setcode <lock-id> <code> - Neuen Code setzen (nur Besitzer)
 * /lock authorize <lock-id> <player> - Spieler autorisieren
 * /lock info <lock-id>           - Info ueber ein Schloss
 * /lock remove <lock-id>         - Schloss entfernen (nur Besitzer)
 * /lock list                     - Eigene Schloesser anzeigen
 * /lock admin remove <pos>       - Admin: Schloss entfernen (OP 2)
 */
@SuppressWarnings("PMD.UnusedPrivateMethod")
public class LockCommand {
    private static final CodeAttemptLimiter ATTEMPTS = new CodeAttemptLimiter();
    private static final Pattern FOUR_DIGITS = Pattern.compile("\\d{4}");

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("lock")
                .then(Commands.literal("code")
                        .then(Commands.argument("lockId", StringArgumentType.word())
                                .then(Commands.argument("code", StringArgumentType.word())
                                        .executes(ctx -> enterCode(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "lockId"),
                                                StringArgumentType.getString(ctx, "code"))))))
                .then(Commands.literal("setcode")
                        .then(Commands.argument("lockId", StringArgumentType.word())
                                .then(Commands.argument("code", StringArgumentType.word())
                                        .executes(ctx -> setCode(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "lockId"),
                                                StringArgumentType.getString(ctx, "code"))))))
                .then(Commands.literal("authorize")
                        .then(Commands.argument("lockId", StringArgumentType.word())
                                .then(Commands.argument("player", StringArgumentType.word())
                                        .executes(ctx -> authorize(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "lockId"),
                                                StringArgumentType.getString(ctx, "player"))))))
                .then(Commands.literal("info")
                        .then(Commands.argument("lockId", StringArgumentType.word())
                                .executes(ctx -> lockInfo(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "lockId")))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("lockId", StringArgumentType.word())
                                .executes(ctx -> removeLock(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "lockId")))))
                .then(Commands.literal("list")
                        .executes(ctx -> listLocks(ctx.getSource())))
                .then(Commands.literal("admin")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("lockId", StringArgumentType.word())
                                        .executes(ctx -> adminRemove(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "lockId"))))))
        );
    }

    private static int enterCode(CommandSourceStack src, String lockId, String code) {
        LockManager mgr = LockManager.getInstance();
        if (mgr == null) { src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("Lock system not available")); return 0; }

        // Schloss mit dieser ID finden
        LockData data = findLockById(mgr, lockId);
        if (data == null) { src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cLock not found: %s", lockId)); return 0; }
        if (!data.getType().hasCode()) { src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cThis lock has no code.")); return 0; }

        if (code.length() != 4) { src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cCode must be 4 digits!")); return 0; }

        ServerPlayer user = src.getPlayer();
        if (user == null || !user.level().dimension().location().toString().equals(data.getDimension())
                || user.distanceToSqr(data.getDoorX() + 0.5, data.getDoorY() + 0.5, data.getDoorZ() + 0.5) > 25) {
            src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cYou are too far from the door!"));
            return 0;
        }
        long now = user.level().getGameTime();
        if (!ATTEMPTS.mayTry(user.getUUID(), now)) {
            src.sendFailure(net.minecraft.network.chat.Component.translatable("message.lock.wait"));
            return 0;
        }
        ATTEMPTS.record(user.getUUID(), now, data.getCode() != null && data.getCode().equals(code));

        if (data.getType() == LockType.DUAL && data.getCode() != null && data.getCode().equals(code)
                && !de.rolandsw.schedulemc.lock.items.KeyItem.useHeldKey(user, data.getLockId())) {
            src.sendFailure(net.minecraft.network.chat.Component.translatable("lock.dual.needs_key_and_code"));
            return 0;
        }

        if (data.getCode() != null && data.getCode().equals(code)) {
            src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§a✔ Code correct! Door unlocked."), false);
            // Tuer oeffnen per Server-Logic
            openDoorForPlayer(src, data);
            return 1;
        } else {
            src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§c✖ Wrong code!"));
            return 0;
        }
    }

    private static int setCode(CommandSourceStack src, String lockId, String code) {
        LockManager mgr = LockManager.getInstance();
        if (mgr == null) return 0;

        LockData data = findLockById(mgr, lockId);
        if (data == null) { src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cLock not found.")); return 0; }
        if (!data.getType().hasCode()) { src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cNot a combination lock.")); return 0; }

        ServerPlayer player = src.getPlayer();
        if (player == null || !data.getOwnerUUID().equals(player.getUUID())) {
            src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cOnly the owner can change the code!"));
            return 0;
        }

        if (code.length() != 4 || !FOUR_DIGITS.matcher(code).matches()) {
            src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cCode must have 4 digits!"));
            return 0;
        }

        data.setCode(code);
        mgr.markDirty();
        src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§a✔ New code set: §e§l%s", code), false);
        return 1;
    }

    private static int authorize(CommandSourceStack src, String lockId, String playerName) {
        LockManager mgr = LockManager.getInstance();
        if (mgr == null) return 0;

        LockData data = findLockById(mgr, lockId);
        if (data == null) { src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cLock not found.")); return 0; }

        ServerPlayer owner = src.getPlayer();
        if (owner == null || !data.getOwnerUUID().equals(owner.getUUID())) {
            src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cOnly the owner can authorize players!"));
            return 0;
        }

        ServerPlayer target = src.getServer().getPlayerList().getPlayerByName(playerName);
        if (target == null) { src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cPlayer not found: %s", playerName)); return 0; }

        data.addAuthorized(target.getUUID());
        mgr.markDirty();
        src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§a✔ %s can now create keys for lock %s", playerName, lockId), false);
        return 1;
    }

    private static int lockInfo(CommandSourceStack src, String lockId) {
        LockManager mgr = LockManager.getInstance();
        if (mgr == null) return 0;

        LockData data = findLockById(mgr, lockId);
        if (data == null) { src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cLock not found.")); return 0; }

        src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§6═══ Lock: %s ═══", lockId), false);
        src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§7Type: §f%s", data.getType().getDisplayName()), false);
        src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§7Owner: §f%s", data.getOwnerName()), false);
        src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§7Position: §f%s", data.getPosString()), false);
        if (data.getType().hasCode()) {
            ServerPlayer player = src.getPlayer();
            if (player != null && data.getOwnerUUID().equals(player.getUUID())) {
                src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§7Code: §e§l%s", data.getCode()), false);
            } else {
                src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§7Code: §8****"), false);
            }
        }
        src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§7Authorized: §f%s players", data.getAuthorizedPlayers().size()), false);
        return 1;
    }

    private static int removeLock(CommandSourceStack src, String lockId) {
        LockManager mgr = LockManager.getInstance();
        if (mgr == null) return 0;

        LockData data = findLockById(mgr, lockId);
        if (data == null) { src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cLock not found.")); return 0; }

        ServerPlayer player = src.getPlayer();
        if (player == null || !data.getOwnerUUID().equals(player.getUUID())) {
            src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cOnly the owner can remove the lock!"));
            return 0;
        }

        String posKey = LockManager.posKey(data.getDimension(), data.getDoorX(), data.getDoorY(), data.getDoorZ());
        mgr.removeLockForce(posKey);
        src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§a✔ Lock removed."), false);
        return 1;
    }

    private static int listLocks(CommandSourceStack src) {
        LockManager mgr = LockManager.getInstance();
        ServerPlayer player = src.getPlayer();
        if (mgr == null || player == null) return 0;

        var locks = mgr.getPlayerLocks(player.getUUID());
        if (locks.isEmpty()) {
            src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§7You have no locks."), false);
            return 1;
        }

        src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§6═══ Your locks (%s) ═══", locks.size()), false);
        for (LockData d : locks) {
            src.sendSuccess(() -> Component.literal(
                    "\u00A7e" + d.getLockId() + " \u00A78" + d.getType().getDisplayName() +
                            " \u00A77" + d.getPosString()), false);
        }
        return 1;
    }

    private static int adminRemove(CommandSourceStack src, String lockId) {
        LockManager mgr = LockManager.getInstance();
        if (mgr == null) return 0;

        LockData data = findLockById(mgr, lockId);
        if (data == null) { src.sendFailure(de.rolandsw.schedulemc.util.Tx.c("§cLock not found.")); return 0; }

        String posKey = LockManager.posKey(data.getDimension(), data.getDoorX(), data.getDoorY(), data.getDoorZ());
        mgr.removeLockForce(posKey);
        src.sendSuccess(() -> de.rolandsw.schedulemc.util.Tx.c("§a✔ Lock removed (admin)."), false);
        return 1;
    }

    private static LockData findLockById(LockManager mgr, String lockId) {
        return mgr.findByLockId(lockId);
    }

    private static void openDoorForPlayer(CommandSourceStack src, LockData data) {
        ServerPlayer player = src.getPlayer();
        if (player == null) return;
        try {
            var level = player.serverLevel();
            var pos = new net.minecraft.core.BlockPos(data.getDoorX(), data.getDoorY(), data.getDoorZ());
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock door) {
                door.setOpen(null, level, state, pos, !state.getValue(net.minecraft.world.level.block.DoorBlock.OPEN));
            }
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("Failed to toggle door for player {}: {}", player.getName().getString(), e.getMessage());
        }
    }
}
