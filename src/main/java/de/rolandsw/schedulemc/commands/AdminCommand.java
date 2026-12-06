package de.rolandsw.schedulemc.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import de.rolandsw.schedulemc.level.LevelRequirements;
import de.rolandsw.schedulemc.level.ProducerLevel;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Admin-Befehle fuer Spieler-Level (ProducerLevel).
 *
 * /admin setlevel <spieler> <level>   - Setzt das Level eines Spielers
 * /admin addxp <spieler> <xp>         - Fuegt einem Spieler XP hinzu
 * /admin getlevel <spieler>           - Zeigt das Level eines Spielers
 *
 * Erfordert OP Level 2.
 */
@SuppressWarnings("PMD.UnusedPrivateMethod")
public class AdminCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("admin")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("setlevel")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("level", IntegerArgumentType.integer(0, 30))
                                        .executes(ctx -> setLevel(ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "player"),
                                                IntegerArgumentType.getInteger(ctx, "level"))))))
                .then(Commands.literal("addxp")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("xp", IntegerArgumentType.integer(1, 100000))
                                        .executes(ctx -> addXP(ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "player"),
                                                IntegerArgumentType.getInteger(ctx, "xp"))))))
                .then(Commands.literal("getlevel")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> getLevel(ctx.getSource(),
                                        EntityArgument.getPlayer(ctx, "player")))))
        );
    }

    private static int setLevel(CommandSourceStack source, ServerPlayer target, int level) {
        ProducerLevel pl = ProducerLevel.getInstance();
        int oldLevel = pl.getPlayerLevel(target.getUUID());

        pl.setLevel(target.getUUID(), level);

        int newLevel = pl.getPlayerLevel(target.getUUID());
        source.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§a[Admin] %s level: %s → %s", target.getGameProfile().getName(), oldLevel, newLevel));

        // Spieler informieren
        target.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§6§l★ §fYour level was set to §6%s§f!", newLevel));

        return 1;
    }

    private static int addXP(CommandSourceStack source, ServerPlayer target, int xp) {
        ProducerLevel pl = ProducerLevel.getInstance();
        int oldLevel = pl.getPlayerLevel(target.getUUID());

        // XP-Quelle fuer Admin-Vergabe
        pl.awardXP(target.getUUID(), de.rolandsw.schedulemc.level.XPSource.ADMIN_GRANT, xp, 1.0);

        int newLevel = pl.getPlayerLevel(target.getUUID());
        net.minecraft.network.chat.MutableComponent msg = de.rolandsw.schedulemc.util.Tx.c("\u00A7a[Admin] %s +%s XP", target.getGameProfile().getName(), xp);
        if (newLevel > oldLevel) {
            msg.append(de.rolandsw.schedulemc.util.Tx.c(" \u00A76Level-Up! %s \u2192 %s", oldLevel, newLevel));
        }
        source.sendSystemMessage(msg);

        return 1;
    }

    private static int getLevel(CommandSourceStack source, ServerPlayer target) {
        ProducerLevel pl = ProducerLevel.getInstance();
        int level = pl.getPlayerLevel(target.getUUID());

        var data = pl.getPlayerData(target.getUUID());
        int totalXP = data != null ? data.getTotalXP() : 0;
        int xpToNext = LevelRequirements.getXPToNextLevel(level, totalXP);

        source.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§6[Admin] %s: Level §f%s§6/%s §7(XP: %s, next level: %s XP)", target.getGameProfile().getName(), level, LevelRequirements.MAX_LEVEL, totalXP, xpToNext));

        return 1;
    }
}
