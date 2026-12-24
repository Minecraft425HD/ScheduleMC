package de.rolandsw.schedulemc.gang;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import de.rolandsw.schedulemc.gang.network.GangSyncHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * /gang Befehl mit Unterbefehlen.
 *
 * /gang create <name> <tag> [farbe]
 * /gang invite <spieler>
 * /gang accept
 * /gang leave
 * /gang kick <spieler>
 * /gang promote <spieler> <rang>
 * /gang info
 * /gang list
 * /gang disband
 * /gang perk <perkname>
 *
 * Admin:
 * /gang admin setlevel <gang-name> <level>
 * /gang admin addxp <gang-name> <xp>
 */
@SuppressWarnings("PMD.UnusedPrivateMethod")
public class GangCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("gang")
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.string())
                                .then(Commands.argument("tag", StringArgumentType.string())
                                        .executes(ctx -> createGang(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "name"),
                                                StringArgumentType.getString(ctx, "tag"),
                                                "WHITE"))
                                        .then(Commands.argument("color", StringArgumentType.string())
                                                .executes(ctx -> createGang(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "name"),
                                                        StringArgumentType.getString(ctx, "tag"),
                                                        StringArgumentType.getString(ctx, "color")))))))
                .then(Commands.literal("invite")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> invitePlayer(ctx.getSource(),
                                        EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("accept")
                        .executes(ctx -> acceptInvite(ctx.getSource())))
                .then(Commands.literal("leave")
                        .executes(ctx -> leaveGang(ctx.getSource())))
                .then(Commands.literal("kick")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> kickPlayer(ctx.getSource(),
                                        EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("promote")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("rank", StringArgumentType.string())
                                        .executes(ctx -> promotePlayer(ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "player"),
                                                StringArgumentType.getString(ctx, "rank"))))))
                .then(Commands.literal("info")
                        .executes(ctx -> showGangInfo(ctx.getSource())))
                .then(Commands.literal("list")
                        .executes(ctx -> listGangs(ctx.getSource())))
                .then(Commands.literal("disband")
                        .executes(ctx -> disbandGang(ctx.getSource())))
                .then(Commands.literal("bank")
                        .then(Commands.literal("balance")
                                .executes(ctx -> gangBank(ctx.getSource(), 0, 0)))
                        .then(Commands.literal("deposit")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000))
                                        .executes(ctx -> gangBank(ctx.getSource(), 1,
                                                IntegerArgumentType.getInteger(ctx, "amount")))))
                        .then(Commands.literal("withdraw")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000))
                                        .executes(ctx -> gangBank(ctx.getSource(), 2,
                                                IntegerArgumentType.getInteger(ctx, "amount"))))))
                .then(Commands.literal("territory")
                        .then(Commands.literal("claim")
                                .executes(ctx -> claimTerritory(ctx.getSource(), ""))
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .executes(ctx -> claimTerritory(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "name")))))
                        .then(Commands.literal("unclaim")
                                .executes(ctx -> unclaimTerritory(ctx.getSource()))))
                .then(Commands.literal("perk")
                        .then(Commands.argument("perkname", StringArgumentType.string())
                                .executes(ctx -> unlockPerk(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "perkname")))))
                .then(Commands.literal("admin")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("setlevel")
                                .then(Commands.argument("gangname", StringArgumentType.string())
                                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 30))
                                                .executes(ctx -> adminSetLevel(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "gangname"),
                                                        IntegerArgumentType.getInteger(ctx, "level"))))))
                        .then(Commands.literal("addxp")
                                .then(Commands.argument("gangname", StringArgumentType.string())
                                        .then(Commands.argument("xp", IntegerArgumentType.integer(1, 100000))
                                                .executes(ctx -> adminAddXP(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "gangname"),
                                                        IntegerArgumentType.getInteger(ctx, "xp"))))))
                        .then(Commands.literal("info")
                                .then(Commands.argument("gangname", StringArgumentType.string())
                                        .executes(ctx -> adminGangInfo(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "gangname"))))))
                .then(Commands.literal("task")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("editor")
                                .executes(ctx -> openScenarioEditor(ctx.getSource()))))
        );
    }

    private static int createGang(CommandSourceStack source, String name, String tag, String colorName) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(de.rolandsw.schedulemc.util.Tx.c("Only players can create gangs."));
            return 0;
        }

        GangManager manager = GangManager.getInstance();
        if (manager == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("Gang system not available.")); return 0; }

        ChatFormatting color = ChatFormatting.getByName(colorName.toUpperCase(Locale.ROOT));
        if (color == null || !color.isColor()) color = ChatFormatting.WHITE;

        // dieselben Regeln wie in der Gang-App: Level und Gruendungsgebuehr
        if (!meetsRules(player, de.rolandsw.schedulemc.gang.network.GangActionPacket.GANG_CREATE_LEVEL,
                de.rolandsw.schedulemc.gang.network.GangActionPacket.GANG_CREATE_COST)) {
            return 0;
        }

        Gang gang = manager.createGang(name, tag, player.getUUID(), color);
        if (gang != null) {
            de.rolandsw.schedulemc.economy.EconomyManager.withdraw(player.getUUID(),
                de.rolandsw.schedulemc.gang.network.GangActionPacket.GANG_CREATE_COST);
            // Die Farbe als Stil: ein Farbcode vor einem Platzhalter wirkt nicht ueber die Textteile hinweg
            sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("Gang %s founded!",
                    net.minecraft.network.chat.Component.literal("'" + name + "' [" + gang.getTag() + "]").withStyle(color)));
            GangSyncHelper.broadcastAllPlayerInfos(player.getServer());
            return 1;
        }
        sendError(player, de.rolandsw.schedulemc.util.Tx.c("Creation failed. Name/tag taken, invalid, or you are already in a gang."));
        return 0;
    }

    private static int invitePlayer(CommandSourceStack source, ServerPlayer target) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;
        GangManager manager = GangManager.getInstance();
        if (manager == null) return 0;

        Gang gang = manager.getPlayerGang(player.getUUID());
        if (gang == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("You are not in a gang.")); return 0; }

        GangRank rank = gang.getRank(player.getUUID());
        if (rank == null || !rank.canInvite()) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("No permission.")); return 0; }

        if (gang.invite(target.getUUID())) {
            sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("%s invited!", target.getGameProfile().getName()));
            target.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§6§l[Gang invitation] §f%s §7| §e/gang accept §7to join (5 min.)", gang.getName()));
            return 1;
        }
        sendError(player, de.rolandsw.schedulemc.util.Tx.c("Invitation failed."));
        return 0;
    }

    private static int acceptInvite(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;
        GangManager manager = GangManager.getInstance();
        if (manager == null) return 0;

        if (!meetsRules(player, de.rolandsw.schedulemc.gang.network.GangActionPacket.GANG_JOIN_LEVEL,
                de.rolandsw.schedulemc.gang.network.GangActionPacket.GANG_JOIN_COST)) {
            return 0;
        }
        for (Gang gang : manager.getAllGangs()) {
            if (gang.hasValidInvite(player.getUUID())) {
                if (manager.joinGang(player.getUUID(), gang.getGangId())) {
                    de.rolandsw.schedulemc.economy.EconomyManager.withdraw(player.getUUID(),
                        de.rolandsw.schedulemc.gang.network.GangActionPacket.GANG_JOIN_COST);
                    sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("You joined '%s'!", gang.getName()));
                    GangSyncHelper.broadcastAllPlayerInfos(player.getServer());
                    return 1;
                }
            }
        }
        sendError(player, de.rolandsw.schedulemc.util.Tx.c("No valid invitation."));
        return 0;
    }

    private static int leaveGang(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;
        GangManager manager = GangManager.getInstance();
        if (manager == null) return 0;

        if (manager.leaveGang(player.getUUID())) {
            sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("Left the gang."));
            GangSyncHelper.broadcastAllPlayerInfos(player.getServer());
            return 1;
        }
        sendError(player, de.rolandsw.schedulemc.util.Tx.c("Could not leave gang (as boss: /gang disband or transfer boss)."));
        return 0;
    }

    private static int kickPlayer(CommandSourceStack source, ServerPlayer target) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;
        GangManager manager = GangManager.getInstance();
        if (manager == null) return 0;

        if (manager.kickMember(player.getUUID(), target.getUUID())) {
            sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("%s removed.", target.getGameProfile().getName()));
            target.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§c[Gang] You were removed from the gang."));
            GangSyncHelper.broadcastAllPlayerInfos(player.getServer());
            return 1;
        }
        sendError(player, de.rolandsw.schedulemc.util.Tx.c("Kick failed."));
        return 0;
    }

    private static int promotePlayer(CommandSourceStack source, ServerPlayer target, String rankName) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;
        GangManager manager = GangManager.getInstance();
        if (manager == null) return 0;

        try {
            GangRank newRank = GangRank.valueOf(rankName.toUpperCase(Locale.ROOT));
            if (manager.promoteMember(player.getUUID(), target.getUUID(), newRank)) {
                sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("%s promoted to %s.", target.getGameProfile().getName(), newRank.getDisplayName()));
                GangSyncHelper.broadcastAllPlayerInfos(player.getServer());
                return 1;
            }
        } catch (IllegalArgumentException exception) {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("Invalid rank: %s", rankName));
            return 0;
        }
        sendError(player, de.rolandsw.schedulemc.util.Tx.c("Promotion failed. Valid ranks: RECRUIT, MEMBER, UNDERBOSS, BOSS"));
        return 0;
    }

    private static int showGangInfo(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;
        GangManager manager = GangManager.getInstance();
        if (manager == null) return 0;

        Gang gang = manager.getPlayerGang(player.getUUID());
        if (gang == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("You are not in a gang.")); return 0; }

        player.sendSystemMessage(Component.literal("\u00A76\u2550\u2550\u2550 " + gang.getFormattedTag() + " \u00A76\u2550\u2550\u2550"));
        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§7Name: §f%s", gang.getName()));
        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§7Level: §6%s %s", gang.getGangLevel(), gang.getStars()));
        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§7XP: §f%s §7(%s to next level)", gang.getGangXP(), gang.getXPToNextLevel()));
        player.sendSystemMessage(Component.translatable("gang.admin.members", gang.getMemberCount(), gang.getMaxMembers()));
        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§7Territory: §f%s/%s", gang.getTerritoryCount(), gang.getMaxTerritory()));
        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§7Perks: §f%s used, %s available", gang.getUsedPerkPoints(), gang.getAvailablePerkPoints()));
        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§7Reputation: %s", gang.getReputation().getFormattedName()));

        // Mitglieder
        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§6Members:"));
        for (Map.Entry<UUID, GangMemberData> entry : gang.getMembers().entrySet()) {
            GangMemberData md = entry.getValue();
            String memberName = "???";
            var profile = player.getServer().getProfileCache();
            if (profile != null) {
                var opt = profile.get(entry.getKey());
                if (opt.isPresent()) memberName = opt.get().getName();
            }
            player.sendSystemMessage(Component.literal(
                    "  " + md.getRank().getFormattedName() + " \u00A7f" + memberName +
                    " \u00A78(+" + md.getContributedXP() + " XP)"));
        }
        return 1;
    }

    private static int listGangs(CommandSourceStack source) {
        GangManager manager = GangManager.getInstance();
        if (manager == null) return 0;

        source.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§6═══ Gangs (%s) ═══", manager.getGangCount()));
        for (Gang gang : manager.getAllGangs()) {
            source.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("%s §f%s §7Lv.%s §7(%s members)", gang.getFormattedTag(), gang.getName(), gang.getGangLevel(), gang.getMemberCount()));
        }
        return 1;
    }

    private static int disbandGang(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;
        GangManager manager = GangManager.getInstance();
        if (manager == null) return 0;

        UUID gangId = manager.getPlayerGangId(player.getUUID());
        if (gangId == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("You are not in a gang.")); return 0; }

        if (manager.disbandGang(gangId, player.getUUID())) {
            sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("Gang disbanded."));
            GangSyncHelper.broadcastAllPlayerInfos(player.getServer());
            return 1;
        }
        sendError(player, de.rolandsw.schedulemc.util.Tx.c("Only the boss can disband the gang."));
        return 0;
    }

    /** Gang bank (perk 'Gang Account'): mode 0 = balance, 1 = deposit, 2 = withdraw (boss/underboss). */
    private static int gangBank(CommandSourceStack source, int mode, int amount) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;
        GangManager manager = GangManager.getInstance();
        if (manager == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("Gang system not available.")); return 0; }
        Gang gang = manager.getPlayerGang(player.getUUID());
        if (gang == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("You are not in a gang.")); return 0; }
        if (!gang.hasPerk(GangPerk.ECONOMY_BANK)) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("Your gang has not unlocked the Gang Account perk.")); return 0; }

        if (mode == 0) {
            sendSuccess(player, Component.translatable("gang.msg.bank_balance", de.rolandsw.schedulemc.util.MoneyText.of(gang.getGangBalance(), 0)));
            return 1;
        }
        if (mode == 1) {
            if (!de.rolandsw.schedulemc.economy.EconomyManager.canCover(player.getUUID(), amount)
                    || !de.rolandsw.schedulemc.economy.EconomyManager.withdraw(player.getUUID(), amount)) {
                sendError(player, de.rolandsw.schedulemc.util.Tx.c("Not enough money."));
                return 0;
            }
            gang.deposit(amount);
            manager.markDirty();
            de.rolandsw.schedulemc.gang.mission.GangMissionManager mm = de.rolandsw.schedulemc.gang.mission.GangMissionManager.getInstance();
            if (mm != null) mm.onGangDeposit(gang.getGangId(), amount);
            sendSuccess(player, Component.translatable("gang.msg.bank_deposited", de.rolandsw.schedulemc.util.MoneyText.of(amount, 0), de.rolandsw.schedulemc.util.MoneyText.of(gang.getGangBalance(), 0)));
            return 1;
        }
        GangRank rank = gang.getRank(player.getUUID());
        if (rank == null || !rank.canInvite()) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("Only the boss or underbosses can withdraw.")); return 0; }
        if (!gang.withdraw(amount)) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("Not enough money in the gang bank.")); return 0; }
        de.rolandsw.schedulemc.economy.EconomyManager.deposit(player.getUUID(), amount);
        manager.markDirty();
        sendSuccess(player, Component.translatable("gang.msg.bank_withdrew", de.rolandsw.schedulemc.util.MoneyText.of(amount, 0), de.rolandsw.schedulemc.util.MoneyText.of(gang.getGangBalance(), 0)));
        return 1;
    }

    private static int claimTerritory(CommandSourceStack source, String name) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;
        GangManager manager = GangManager.getInstance();
        if (manager == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("Gang system not available.")); return 0; }
        int chunkX = player.blockPosition().getX() >> 4;
        int chunkZ = player.blockPosition().getZ() >> 4;
        GangManager.TerritoryResult result = manager.claimTerritory(player.getUUID(), chunkX, chunkZ, name);
        return territoryFeedback(player, result,
            de.rolandsw.schedulemc.util.Tx.c("Territory claimed (chunk %s, %s).", chunkX, chunkZ));
    }

    private static int unclaimTerritory(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;
        GangManager manager = GangManager.getInstance();
        if (manager == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("Gang system not available.")); return 0; }
        int chunkX = player.blockPosition().getX() >> 4;
        int chunkZ = player.blockPosition().getZ() >> 4;
        GangManager.TerritoryResult result = manager.releaseTerritory(player.getUUID(), chunkX, chunkZ);
        return territoryFeedback(player, result,
            de.rolandsw.schedulemc.util.Tx.c("Territory released (chunk %s, %s).", chunkX, chunkZ));
    }

    private static int territoryFeedback(ServerPlayer player, GangManager.TerritoryResult result, Component success) {
        switch (result) {
            case OK -> { sendSuccess(player, success); return 1; }
            case NO_GANG -> sendError(player, de.rolandsw.schedulemc.util.Tx.c("You are not in a gang."));
            case NO_PERMISSION -> sendError(player, de.rolandsw.schedulemc.util.Tx.c("Your gang rank cannot manage territory."));
            case ALREADY_OWNED -> sendError(player, de.rolandsw.schedulemc.util.Tx.c("This chunk already has an owner."));
            case LIMIT_REACHED -> sendError(player, de.rolandsw.schedulemc.util.Tx.c("Your gang reached its territory limit (level / perks)."));
            case NOT_OWNED -> sendError(player, de.rolandsw.schedulemc.util.Tx.c("This chunk does not belong to your gang."));
            default -> sendError(player, de.rolandsw.schedulemc.util.Tx.c("Territory system not available."));
        }
        return 0;
    }

    private static int unlockPerk(CommandSourceStack source, String perkName) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;
        GangManager manager = GangManager.getInstance();
        if (manager == null) return 0;

        Gang gang = manager.getPlayerGang(player.getUUID());
        if (gang == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("You are not in a gang.")); return 0; }

        GangRank rank = gang.getRank(player.getUUID());
        if (rank == null || !rank.canManagePerks()) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("Only the boss can unlock perks.")); return 0; }

        try {
            GangPerk perk = GangPerk.valueOf(perkName.toUpperCase(Locale.ROOT));
            if (gang.unlockPerk(perk)) {
                manager.markDirty();
                sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("Perk '%s' unlocked!", perk.getDisplayName()));
                return 1;
            }
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("Perk not unlockable (level/points insufficient or already unlocked)."));
        } catch (IllegalArgumentException e) {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("Unknown perk: %s", perkName));
        }
        return 0;
    }

    private static int adminSetLevel(CommandSourceStack source, String gangName, int level) {
        GangManager manager = GangManager.getInstance();
        if (manager == null) return 0;

        for (Gang gang : manager.getAllGangs()) {
            if (gang.getName().equalsIgnoreCase(gangName)) {
                int oldLevel = gang.getGangLevel();
                gang.setLevelDirect(level);
                manager.markDirty();
                source.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§a[Admin] Gang '%s' level: %s → %s (XP: %s)", gang.getName(), oldLevel, gang.getGangLevel(), gang.getGangXP()));
                GangSyncHelper.broadcastAllPlayerInfos(source.getServer());
                return 1;
            }
        }
        source.sendFailure(de.rolandsw.schedulemc.util.Tx.c("Gang not found: %s", gangName));
        return 0;
    }

    private static int adminAddXP(CommandSourceStack source, String gangName, int xp) {
        GangManager manager = GangManager.getInstance();
        if (manager == null) return 0;

        for (Gang gang : manager.getAllGangs()) {
            if (gang.getName().equalsIgnoreCase(gangName)) {
                int oldLevel = gang.getGangLevel();
                boolean leveledUp = gang.addXPDirect(xp);
                manager.markDirty();
                net.minecraft.network.chat.MutableComponent msgC = de.rolandsw.schedulemc.util.Tx.c("\u00A7a[Admin] Gang '%s' +%s XP (total: %s)", gang.getName(), xp, gang.getGangXP());
                if (leveledUp) {
                    msgC.append(de.rolandsw.schedulemc.util.Tx.c(" \u00A76Level up! %s \u2192 %s", oldLevel, gang.getGangLevel()));
                }
                source.sendSystemMessage(msgC);
                GangSyncHelper.broadcastAllPlayerInfos(source.getServer());
                return 1;
            }
        }
        source.sendFailure(de.rolandsw.schedulemc.util.Tx.c("Gang not found: %s", gangName));
        return 0;
    }

    private static int adminGangInfo(CommandSourceStack source, String gangName) {
        GangManager manager = GangManager.getInstance();
        if (manager == null) return 0;

        for (Gang gang : manager.getAllGangs()) {
            if (gang.getName().equalsIgnoreCase(gangName)) {
                source.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§6═══ [Admin] %s §6═══", gang.getFormattedTag()));
                source.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§7Name: §f%s §8(ID: %s)", gang.getName(), gang.getGangId()));
                source.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§7Level: §6%s/%s", gang.getGangLevel(), GangLevelRequirements.MAX_LEVEL));
                source.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§7XP: §f%s §7(next level: %s XP)", gang.getGangXP(), gang.getXPToNextLevel()));
                source.sendSystemMessage(Component.translatable("gang.admin.members", gang.getMemberCount(), gang.getMaxMembers()));
                source.sendSystemMessage(Component.translatable("gang.admin.bank", de.rolandsw.schedulemc.util.MoneyText.of(gang.getGangBalance(), 0)));
                source.sendSystemMessage((gang.getWeeklyFee() > 0 ? Component.translatable("gang.admin.fee", de.rolandsw.schedulemc.util.MoneyText.of(gang.getWeeklyFee(), 0)) : Component.translatable("gang.admin.fee_none")));
                source.sendSystemMessage(Component.translatable("gang.admin.perks", gang.getUsedPerkPoints(), gang.getAvailablePerkPoints()));
                source.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§7Reputation: %s", gang.getReputation().getFormattedName()));
                return 1;
            }
        }
        source.sendFailure(de.rolandsw.schedulemc.util.Tx.c("Gang not found: %s", gangName));
        return 0;
    }

    private static int openScenarioEditor(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(de.rolandsw.schedulemc.util.Tx.c("Only players can open the editor."));
            return 0;
        }

        de.rolandsw.schedulemc.gang.scenario.ScenarioManager sm =
                de.rolandsw.schedulemc.gang.scenario.ScenarioManager.getInstance();
        if (sm == null) {
            source.sendFailure(de.rolandsw.schedulemc.util.Tx.c("Scenario system not initialized!"));
            return 0;
        }

        String scenariosJson = sm.toJson();

        // NPC-Namen vom Server sammeln
        java.util.List<String> npcNames = new java.util.ArrayList<>();
        try {
            npcNames = de.rolandsw.schedulemc.managers.NPCNameRegistry.getAllNamesSorted();
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("Failed to load NPC names for scenario editor: {}", e.getMessage());
        }

        // Grundstuecke vom Server sammeln
        java.util.List<de.rolandsw.schedulemc.gang.network.OpenScenarioEditorPacket.PlotInfo> plots =
                new java.util.ArrayList<>();
        try {
            for (de.rolandsw.schedulemc.region.PlotRegion plot : de.rolandsw.schedulemc.region.PlotManager.getPlots()) {
                net.minecraft.core.BlockPos center = plot.getCenter();
                String plotName = plot.getPlotName() != null ? plot.getPlotName() : plot.getPlotId();
                String plotType = plot.getType() != null ? plot.getType().name() : "PUBLIC";
                plots.add(new de.rolandsw.schedulemc.gang.network.OpenScenarioEditorPacket.PlotInfo(
                        plot.getPlotId(), plotName, plotType,
                        center.getX(), center.getY(), center.getZ()));
            }
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("Failed to load plots for scenario editor: {}", e.getMessage());
        }

        // Schloesser vom Server sammeln
        java.util.List<de.rolandsw.schedulemc.gang.network.OpenScenarioEditorPacket.LockInfo> locks =
                new java.util.ArrayList<>();
        try {
            locks.addAll(de.rolandsw.schedulemc.mission.editor.MissionEditorSecretDataCollector
                .collectSecretLockInfos(player.server));
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("Failed to load locks for scenario editor: {}", e.getMessage());
        }

        de.rolandsw.schedulemc.gang.network.GangNetworkHandler.sendToPlayer(
                new de.rolandsw.schedulemc.gang.network.OpenScenarioEditorPacket(
                        scenariosJson, npcNames, plots, locks),
                player
        );
        source.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§a[Scenario Editor] Editor opened. (%s scenarios, %s active, %s NPCs, %s plots, %s locks)", sm.getScenarioCount(), sm.getActiveCount(), npcNames.size(), plots.size(), locks.size()));
        return 1;
    }

    private static boolean meetsRules(ServerPlayer player, int requiredLevel, double cost) {
        int level = de.rolandsw.schedulemc.level.ProducerLevel.getInstance().getPlayerLevel(player.getUUID());
        if (level < requiredLevel) {
            boolean join = requiredLevel == de.rolandsw.schedulemc.gang.network.GangActionPacket.GANG_JOIN_LEVEL;
            sendError(player, join
                ? de.rolandsw.schedulemc.util.Tx.c("You need level %s to join a gang (current: %s).", requiredLevel, level)
                : de.rolandsw.schedulemc.util.Tx.c("You need level %s to found a gang (current: %s).", requiredLevel, level));
            return false;
        }
        if (de.rolandsw.schedulemc.economy.EconomyManager.getBalance(player.getUUID()) < cost) {
            sendError(player, Component.translatable(cost == de.rolandsw.schedulemc.gang.network.GangActionPacket.GANG_JOIN_COST
                ? "gang.msg.need_join_cost" : "gang.msg.need_create_cost",
                de.rolandsw.schedulemc.util.MoneyText.of(cost, 0),
                de.rolandsw.schedulemc.util.MoneyText.of(de.rolandsw.schedulemc.economy.EconomyManager.getBalance(player.getUUID()), 0)));
            return false;
        }
        return true;
    }

    private static void sendSuccess(ServerPlayer player, Component message) {
        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§a[Gang] §f").append(message));
    }

    private static void sendError(ServerPlayer player, Component message) {
        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§c[Gang] §f").append(message));
    }

    private static void sendSuccess(ServerPlayer player, String message) {
        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§a[Gang] §f%s", message));
    }

    private static void sendError(ServerPlayer player, String message) {
        player.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§c[Gang] §f%s", message));
    }
}
