package de.rolandsw.schedulemc.npc.crime;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import de.rolandsw.schedulemc.commands.CommandExecutor;
import de.rolandsw.schedulemc.util.InputValidation;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Kopfgeld-Befehle
 */
@SuppressWarnings("PMD.UnusedPrivateMethod")
public class BountyCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("bounty")
                .then(Commands.literal("list")
                    .executes(BountyCommand::listBounties)
                )
                .then(Commands.literal("place")
                    .then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(100.0))
                            .then(Commands.argument("reason", StringArgumentType.greedyString())
                                .executes(BountyCommand::placeBounty)
                            )
                        )
                    )
                )
                .then(Commands.literal("info")
                    .executes(BountyCommand::showOwnBounty)
                    .then(Commands.argument("target", EntityArgument.player())
                        .executes(BountyCommand::showTargetBounty)
                    )
                )
                .then(Commands.literal("history")
                    .executes(BountyCommand::showHistory)
                )
        );
    }

    /**
     * Zeigt alle aktiven Bounties
     */
    private static int listBounties(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, Component.translatable("command.bounty.fetch_error").getString(),
            player -> {
                BountyManager manager = BountyManager.initialize(player.getServer());
                List<BountyData> bounties = manager.getTopBounties(10);

                if (bounties.isEmpty()) {
                    player.sendSystemMessage(Component.translatable("command.bounty.no_bounties"));
                    return;
                }

                player.sendSystemMessage(Component.translatable("command.bounty.header"));

                int rank = 1;
                for (BountyData bounty : bounties) {
                    // Spielername aus UUID abrufen (Server-Cache oder Online-Spieler)
                    String targetName = "Unknown";
                    var server = player.getServer();
                    if (server != null) {
                        var gameProfile = server.getProfileCache().get(bounty.getTargetUUID()).orElse(null);
                        if (gameProfile != null) {
                            targetName = gameProfile.getName();
                        } else {
                            // Fallback: Online-Spieler prüfen
                            var onlinePlayer = server.getPlayerList().getPlayer(bounty.getTargetUUID());
                            if (onlinePlayer != null) {
                                targetName = onlinePlayer.getName().getString();
                            }
                        }
                    }

                    player.sendSystemMessage(Component.translatable(
                        "command.bounty.list_entry",
                        rank,
                        targetName,
                        de.rolandsw.schedulemc.util.MoneyText.number(bounty.getAmount(), 2),
                        bounty.getReason()
                    ));
                    rank++;
                }

                player.sendSystemMessage(Component.translatable("command.bounty.divider"));
            });
    }

    /**
     * Platziert Kopfgeld
     */
    private static int placeBounty(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, Component.translatable("command.bounty.place_error").getString(),
            player -> {
                try {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                    double amount = DoubleArgumentType.getDouble(ctx, "amount");
                    String reason = StringArgumentType.getString(ctx, "reason");

                    // Input validation
                    InputValidation.ValidationResult validation = InputValidation.validateAmount(amount);
                    if (validation.isFailure()) {
                        CommandExecutor.sendFailure(ctx.getSource(),
                            Component.translatable("command.bounty.invalid_amount", validation.getErrorMessage()).getString());
                        return;
                    }

                    // Name validation
                    InputValidation.ValidationResult nameValidation = InputValidation.validateName(reason);
                    if (nameValidation.isFailure()) {
                        CommandExecutor.sendFailure(ctx.getSource(),
                            Component.translatable("command.bounty.invalid_reason", nameValidation.getErrorMessage()).getString());
                        return;
                    }

                    BountyManager manager = BountyManager.initialize(player.getServer());

                    if (manager.placeBounty(player.getUUID(), target.getUUID(), amount, reason)) {
                        player.sendSystemMessage(Component.translatable(
                            "command.bounty.place_success",
                            target.getName().getString(),
                            de.rolandsw.schedulemc.util.MoneyText.number(amount, 2)
                        ));
                    } else {
                        CommandExecutor.sendFailure(ctx.getSource(),
                            Component.translatable("command.bounty.place_failed").getString()
                        );
                    }
                } catch (Exception e) {
                    CommandExecutor.sendFailure(ctx.getSource(),
                        Component.translatable("command.bounty.place_exception", e.getMessage()).getString());
                }
            });
    }

    /**
     * Zeigt eigenes Bounty
     */
    private static int showOwnBounty(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, Component.translatable("command.bounty.fetch_error").getString(),
            player -> {
                BountyManager manager = BountyManager.initialize(player.getServer());
                BountyData bounty = manager.getActiveBounty(player.getUUID());

                if (bounty == null) {
                    player.sendSystemMessage(Component.translatable("command.bounty.no_bounty_on_you"));
                } else {
                    player.sendSystemMessage(bounty.getFormattedComponent());
                }
            });
    }

    /**
     * Zeigt Bounty eines anderen Spielers
     */
    private static int showTargetBounty(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, Component.translatable("command.bounty.fetch_error").getString(),
            player -> {
                try {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                    BountyManager manager = BountyManager.initialize(player.getServer());
                    BountyData bounty = manager.getActiveBounty(target.getUUID());

                    if (bounty == null) {
                        player.sendSystemMessage(Component.translatable(
                            "command.bounty.no_bounty_on_target",
                            target.getName().getString()
                        ));
                    } else {
                        player.sendSystemMessage(Component.translatable("command.bounty.target_bounty_header", target.getName().getString())
                            .append(Component.literal("\n"))
                            .append(bounty.getFormattedComponent()));
                    }
                } catch (Exception e) {
                    CommandExecutor.sendFailure(ctx.getSource(),
                        Component.translatable("command.bounty.player_not_found").getString());
                }
            });
    }

    /**
     * Zeigt Bounty-Historie
     */
    private static int showHistory(CommandContext<CommandSourceStack> ctx) {
        return CommandExecutor.executePlayerCommand(ctx, Component.translatable("command.bounty.history_error").getString(),
            player -> {
                BountyManager manager = BountyManager.initialize(player.getServer());
                List<BountyData> history = manager.getBountyHistory(player.getUUID());

                if (history.isEmpty()) {
                    player.sendSystemMessage(Component.translatable("command.bounty.no_history"));
                    return;
                }

                player.sendSystemMessage(Component.translatable("command.bounty.history_header"));

                int count = 0;
                for (BountyData bounty : history) {
                    if (count >= 5) break; // Nur letzte 5

                    String status = bounty.isClaimed() ? Component.translatable("command.bounty.claimed").getString() : Component.translatable("command.bounty.expired").getString();
                    player.sendSystemMessage(Component.translatable(
                        "command.bounty.history_entry",
                        bounty.getFormattedDate(),
                        de.rolandsw.schedulemc.util.MoneyText.number(bounty.getAmount(), 2),
                        bounty.getReason(),
                        status
                    ));
                    count++;
                }

                player.sendSystemMessage(Component.translatable("command.bounty.divider"));
            });
    }
}
