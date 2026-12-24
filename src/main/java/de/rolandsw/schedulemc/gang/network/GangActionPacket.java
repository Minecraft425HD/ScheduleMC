package de.rolandsw.schedulemc.gang.network;

import de.rolandsw.schedulemc.gang.*;
import de.rolandsw.schedulemc.gang.mission.GangMissionManager;
import de.rolandsw.schedulemc.economy.EconomyManager;
import de.rolandsw.schedulemc.level.ProducerLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Client-zu-Server Packet fuer Gang-Aktionen.
 */
public class GangActionPacket {

    public enum ActionType {
        CREATE, INVITE, ACCEPT_INVITE, LEAVE, KICK, PROMOTE, DISBAND, UNLOCK_PERK, SET_FEE, CLAIM_MISSION, START_JOB
    }

    private final ActionType action;
    private final String stringParam;  // Name/Tag/PerkName
    private final String stringParam2; // Tag/Color
    private final UUID targetUUID;     // Ziel-Spieler fuer Invite/Kick/Promote

    public GangActionPacket(ActionType action, String param1, String param2, UUID target) {
        this.action = action;
        this.stringParam = param1;
        this.stringParam2 = param2;
        this.targetUUID = target;
    }

    public static GangActionPacket create(String name, String tag, String colorName) {
        return new GangActionPacket(ActionType.CREATE, name, tag + "|" + colorName, UUID.randomUUID());
    }

    public static GangActionPacket invite(UUID targetUUID) {
        return new GangActionPacket(ActionType.INVITE, "", "", targetUUID);
    }

    public static GangActionPacket inviteByName(String playerName) {
        return new GangActionPacket(ActionType.INVITE, playerName, "", UUID.randomUUID());
    }

    public static GangActionPacket acceptInvite(UUID gangId) {
        return new GangActionPacket(ActionType.ACCEPT_INVITE, "", "", gangId);
    }

    public static GangActionPacket leave() {
        return new GangActionPacket(ActionType.LEAVE, "", "", UUID.randomUUID());
    }

    public static GangActionPacket kick(UUID targetUUID) {
        return new GangActionPacket(ActionType.KICK, "", "", targetUUID);
    }

    public static GangActionPacket promote(UUID targetUUID, GangRank rank) {
        return new GangActionPacket(ActionType.PROMOTE, rank.name(), "", targetUUID);
    }

    public static GangActionPacket disband() {
        return new GangActionPacket(ActionType.DISBAND, "", "", UUID.randomUUID());
    }

    public static GangActionPacket unlockPerk(String perkName) {
        return new GangActionPacket(ActionType.UNLOCK_PERK, perkName, "", UUID.randomUUID());
    }

    public static GangActionPacket setFee(int fee) {
        return new GangActionPacket(ActionType.SET_FEE, String.valueOf(fee), "", UUID.randomUUID());
    }

    public static GangActionPacket claimMission(String missionId) {
        return new GangActionPacket(ActionType.CLAIM_MISSION, missionId, "", UUID.randomUUID());
    }

    public static GangActionPacket startJob(String missionId) {
        return new GangActionPacket(ActionType.START_JOB, missionId, "", UUID.randomUUID());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(action);
        buf.writeUtf(stringParam, 64);
        buf.writeUtf(stringParam2, 64);
        buf.writeUUID(targetUUID);
    }

    public static GangActionPacket decode(FriendlyByteBuf buf) {
        ActionType action = buf.readEnum(ActionType.class);
        String param1 = buf.readUtf(64);
        String param2 = buf.readUtf(64);
        UUID target = buf.readUUID();
        return new GangActionPacket(action, param1, param2, target);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            GangManager manager = GangManager.getInstance();
            if (manager == null) {
                sendError(player, de.rolandsw.schedulemc.util.Tx.c("Gang system not available."));
                return;
            }

            switch (action) {
                case CREATE -> handleCreate(player, manager);
                case INVITE -> handleInvite(player, manager);
                case ACCEPT_INVITE -> handleAcceptInvite(player, manager);
                case LEAVE -> handleLeave(player, manager);
                case KICK -> handleKick(player, manager);
                case PROMOTE -> handlePromote(player, manager);
                case DISBAND -> handleDisband(player, manager);
                case UNLOCK_PERK -> handleUnlockPerk(player, manager);
                case SET_FEE -> handleSetFee(player, manager);
                case CLAIM_MISSION -> handleClaimMission(player, manager);
                case START_JOB -> handleStartJob(player, manager);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    public static final int GANG_CREATE_LEVEL = 15;
    public static final double GANG_CREATE_COST = 25000.0;
    public static final int GANG_JOIN_LEVEL = 5;
    public static final double GANG_JOIN_COST = 2500.0;

    private void handleCreate(ServerPlayer player, GangManager manager) {
        // Level-Check
        int playerLevel = ProducerLevel.getInstance().getPlayerLevel(player.getUUID());
        if (playerLevel < GANG_CREATE_LEVEL) {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("You need level %s to found a gang (current: %s).", GANG_CREATE_LEVEL, playerLevel));
            return;
        }

        // Geld-Check
        double balance = EconomyManager.getBalance(player.getUUID());
        if (balance < GANG_CREATE_COST) {
            sendError(player, Component.translatable("gang.msg.need_create_cost", de.rolandsw.schedulemc.util.MoneyText.of(GANG_CREATE_COST, 0), de.rolandsw.schedulemc.util.MoneyText.of(balance, 0)));
            return;
        }

        String[] parts = stringParam2.split("\\|", 2);
        String tag = parts.length > 0 ? parts[0] : "";
        String colorName = parts.length > 1 ? parts[1] : "WHITE";

        ChatFormatting color = ChatFormatting.getByName(colorName);
        if (color == null) color = ChatFormatting.WHITE;

        Gang gang = manager.createGang(stringParam, tag, player.getUUID(), color);
        if (gang != null) {
            EconomyManager.withdraw(player.getUUID(), GANG_CREATE_COST);
            sendSuccess(player, Component.translatable("gang.msg.founded", gang.getName(), gang.getTag(), de.rolandsw.schedulemc.util.MoneyText.of(GANG_CREATE_COST, 0)));
            GangSyncHelper.broadcastAllPlayerInfos(player.getServer());
        } else {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("Gang could not be created. Name/tag already taken or invalid."));
        }
    }

    private void handleInvite(ServerPlayer player, GangManager manager) {
        Gang gang = manager.getPlayerGang(player.getUUID());
        if (gang == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("You are not in a gang.")); return; }

        GangRank rank = gang.getRank(player.getUUID());
        if (rank == null || !rank.canInvite()) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("No permission.")); return; }

        // Name-basierte Einladung (aus App) oder UUID-basiert (aus Command)
        ServerPlayer target;
        if (!stringParam.isEmpty()) {
            target = player.getServer().getPlayerList().getPlayerByName(stringParam);
        } else {
            target = player.getServer().getPlayerList().getPlayer(targetUUID);
        }
        if (target == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("Player not online.")); return; }

        if (gang.invite(target.getUUID())) {
            sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("%s invited.", target.getGameProfile().getName()));
            target.sendSystemMessage(de.rolandsw.schedulemc.util.Tx.c("§6Gang invitation: §f%s §7| Use §e/gang accept§7 to join (5 min.)", gang.getName()));
        } else {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("Invitation failed (already a member or gang full)."));
        }
    }

    private void handleAcceptInvite(ServerPlayer player, GangManager manager) {
        // Level-Check
        int playerLevel = ProducerLevel.getInstance().getPlayerLevel(player.getUUID());
        if (playerLevel < GANG_JOIN_LEVEL) {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("You need level %s to join a gang (current: %s).", GANG_JOIN_LEVEL, playerLevel));
            return;
        }

        // Geld-Check
        double balance = EconomyManager.getBalance(player.getUUID());
        if (balance < GANG_JOIN_COST) {
            sendError(player, Component.translatable("gang.msg.need_join_cost", de.rolandsw.schedulemc.util.MoneyText.of(GANG_JOIN_COST, 0), de.rolandsw.schedulemc.util.MoneyText.of(balance, 0)));
            return;
        }

        for (Gang gang : manager.getAllGangs()) {
            if (gang.hasValidInvite(player.getUUID())) {
                if (manager.joinGang(player.getUUID(), gang.getGangId())) {
                    EconomyManager.withdraw(player.getUUID(), GANG_JOIN_COST);
                    sendSuccess(player, Component.translatable("gang.msg.joined", gang.getName(), de.rolandsw.schedulemc.util.MoneyText.of(GANG_JOIN_COST, 0)));
                    GangSyncHelper.broadcastAllPlayerInfos(player.getServer());
                    return;
                }
            }
        }
        sendError(player, de.rolandsw.schedulemc.util.Tx.c("No valid invitation found."));
    }

    private void handleLeave(ServerPlayer player, GangManager manager) {
        Gang gang = manager.getPlayerGang(player.getUUID());
        if (gang == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("You are not in a gang.")); return; }

        if (manager.leaveGang(player.getUUID())) {
            sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("You left the gang."));
            GangSyncHelper.broadcastAllPlayerInfos(player.getServer());
        } else {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("Could not leave gang (as boss, first /gang disband or transfer boss)."));
        }
    }

    private void handleKick(ServerPlayer player, GangManager manager) {
        if (manager.kickMember(player.getUUID(), targetUUID)) {
            sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("Player removed from the gang."));
            GangSyncHelper.broadcastAllPlayerInfos(player.getServer());
        } else {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("Kick failed (no permission or player not in gang)."));
        }
    }

    private void handlePromote(ServerPlayer player, GangManager manager) {
        try {
            GangRank newRank = GangRank.valueOf(stringParam);
            if (manager.promoteMember(player.getUUID(), targetUUID, newRank)) {
                sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("Player promoted to %s.", newRank.getDisplayName()));
                GangSyncHelper.broadcastAllPlayerInfos(player.getServer());
            } else {
                sendError(player, de.rolandsw.schedulemc.util.Tx.c("Promotion failed."));
            }
        } catch (IllegalArgumentException e) {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("Invalid rank."));
        }
    }

    private void handleDisband(ServerPlayer player, GangManager manager) {
        UUID gangId = manager.getPlayerGangId(player.getUUID());
        if (gangId == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("You are not in a gang.")); return; }

        if (manager.disbandGang(gangId, player.getUUID())) {
            sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("Gang disbanded."));
            GangSyncHelper.broadcastAllPlayerInfos(player.getServer());
        } else {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("Only the boss can disband the gang."));
        }
    }

    private void handleUnlockPerk(ServerPlayer player, GangManager manager) {
        Gang gang = manager.getPlayerGang(player.getUUID());
        if (gang == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("You are not in a gang.")); return; }

        GangRank rank = gang.getRank(player.getUUID());
        if (rank == null || !rank.canManagePerks()) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("No permission.")); return; }

        try {
            GangPerk perk = GangPerk.valueOf(stringParam);
            if (gang.unlockPerk(perk)) {
                manager.markDirty();
                GangMissionManager perkMissions = GangMissionManager.getInstance();
                if (perkMissions != null) perkMissions.onPerkUnlocked(gang.getGangId());
                sendSuccess(player, de.rolandsw.schedulemc.util.Tx.c("Perk '%s' unlocked!", perk.getDisplayName()));
            } else {
                sendError(player, de.rolandsw.schedulemc.util.Tx.c("Perk cannot be unlocked (level/points insufficient)."));
            }
        } catch (IllegalArgumentException e) {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("Invalid perk."));
        }
    }

    private void handleSetFee(ServerPlayer player, GangManager manager) {
        Gang gang = manager.getPlayerGang(player.getUUID());
        if (gang == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("You are not in a gang.")); return; }

        GangRank rank = gang.getRank(player.getUUID());
        if (rank != GangRank.BOSS) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("Only the boss can change the contribution.")); return; }

        try {
            int fee = Integer.parseInt(stringParam.trim());
            if (fee < 0 || fee > 10000) {
                sendError(player, Component.translatable("gang.msg.fee_range", de.rolandsw.schedulemc.util.MoneyText.of(0, 0), de.rolandsw.schedulemc.util.MoneyText.of(10000, 0)));
                return;
            }
            gang.setWeeklyFee(fee);
            manager.markDirty();
            if (fee == 0) {
                sendSuccess(player, Component.translatable("gang.msg.fee_off"));
            } else {
                sendSuccess(player, Component.translatable("gang.msg.fee_set", de.rolandsw.schedulemc.util.MoneyText.of(fee, 0)));
            }
        } catch (NumberFormatException e) {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("Invalid amount."));
        }
    }

    private void handleStartJob(ServerPlayer player, GangManager manager) {
        Gang gang = manager.getPlayerGang(player.getUUID());
        GangMissionManager mm = GangMissionManager.getInstance();
        if (gang == null || mm == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("You are not in a gang.")); return; }

        de.rolandsw.schedulemc.gang.mission.GangMission job = mm.getMission(gang.getGangId(), stringParam);
        if (job == null || job.getScenarioId() == null || job.isCompleted()
                || !de.rolandsw.schedulemc.mission.scenario.engine.ScenarioEngine
                        .startGangJob(player, gang.getGangId(), job.getMissionId(), job.getScenarioId())) {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("This job cannot be started."));
        }
    }

    private void handleClaimMission(ServerPlayer player, GangManager manager) {
        Gang gang = manager.getPlayerGang(player.getUUID());
        if (gang == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("You are not in a gang.")); return; }

        GangMissionManager mm = GangMissionManager.getInstance();
        if (mm == null) { sendError(player, de.rolandsw.schedulemc.util.Tx.c("Mission system not available.")); return; }

        int[] reward = mm.claimReward(gang.getGangId(), stringParam);
        if (reward.length > 0) {
            if (reward[0] > 0) {
                manager.addMissionXP(player.getUUID(), reward[0]);
                de.rolandsw.schedulemc.managers.TutorialManager.complete(player.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.COMPLETE_GANG_MISSION);
            }
            if (reward[1] > 0) {
                gang.deposit(reward[1]);
                manager.markDirty();
            }
            de.rolandsw.schedulemc.mission.MissionEventBridge.fireGangMissionCompleted(player);
            sendSuccess(player, reward[1] > 0
                ? Component.translatable("gang.msg.reward_money", reward[0], de.rolandsw.schedulemc.util.MoneyText.of(reward[1], 0))
                : Component.translatable("gang.msg.reward", reward[0]));
        } else {
            sendError(player, de.rolandsw.schedulemc.util.Tx.c("Reward cannot be redeemed."));
        }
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
