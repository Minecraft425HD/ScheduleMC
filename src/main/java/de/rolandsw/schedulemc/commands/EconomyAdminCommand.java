package de.rolandsw.schedulemc.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import de.rolandsw.schedulemc.economy.AntiExploitManager;
import de.rolandsw.schedulemc.economy.EconomicEvent;
import de.rolandsw.schedulemc.economy.EconomyCycle;
import de.rolandsw.schedulemc.economy.EconomyCyclePhase;
import de.rolandsw.schedulemc.economy.PriceManager;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Admin command for the economy systems:
 * <ul>
 *   <li>{@code /economyadmin event list|trigger|remove <index>|clear} - random price events</li>
 *   <li>{@code /economyadmin phase [set <phase> [days] | accelerate <days>]} - economy cycle</li>
 *   <li>{@code /economyadmin exploit warnings|reset <player> | resetall} - anti-exploit warning levels</li>
 * </ul>
 */
public class EconomyAdminCommand {

    private EconomyAdminCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("economyadmin")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("event")
                        .then(Commands.literal("list").executes(EconomyAdminCommand::listEvents))
                        .then(Commands.literal("trigger").executes(EconomyAdminCommand::triggerEvent))
                        .then(Commands.literal("clear").executes(EconomyAdminCommand::clearEvents))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("index", IntegerArgumentType.integer(1))
                                        .executes(EconomyAdminCommand::removeEvent))))
                .then(Commands.literal("phase")
                        .executes(EconomyAdminCommand::showPhase)
                        .then(Commands.literal("set")
                                .then(Commands.argument("phase", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                                Arrays.stream(EconomyCyclePhase.values()).map(Enum::name), b))
                                        .executes(ctx -> setPhase(ctx, 0))
                                        .then(Commands.argument("days", IntegerArgumentType.integer(1, 365))
                                                .executes(ctx -> setPhase(ctx, IntegerArgumentType.getInteger(ctx, "days"))))))
                        .then(Commands.literal("accelerate")
                                .then(Commands.argument("days", IntegerArgumentType.integer(1, 365))
                                        .executes(EconomyAdminCommand::accelerate))))
                .then(Commands.literal("exploit")
                        .then(Commands.literal("warnings")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(EconomyAdminCommand::showWarnings)))
                        .then(Commands.literal("reset")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(EconomyAdminCommand::resetWarnings)))
                        .then(Commands.literal("resetall").executes(EconomyAdminCommand::resetAllWarnings))));
    }

    // ── price events ─────────────────────────────────────────

    private static int listEvents(CommandContext<CommandSourceStack> ctx) {
        List<EconomicEvent> events = PriceManager.getActiveEvents();
        if (events.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Tx.c("§7No active price events."), false);
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Tx.c("§6Active price events: %s", events.size()), false);
        for (int i = 0; i < events.size(); i++) {
            final int number = i + 1;
            final EconomicEvent event = events.get(i);
            ctx.getSource().sendSuccess(() -> Tx.c("§e%s§7. §f%s", number, event.getName()), false);
        }
        return events.size();
    }

    private static int triggerEvent(CommandContext<CommandSourceStack> ctx) {
        int before = PriceManager.getActiveEventCount();
        PriceManager.triggerEventManually();
        int after = PriceManager.getActiveEventCount();
        ctx.getSource().sendSuccess(() -> Tx.c("§aA random price event was triggered (%s -> %s active).", before, after), true);
        return 1;
    }

    private static int removeEvent(CommandContext<CommandSourceStack> ctx) {
        int index = IntegerArgumentType.getInteger(ctx, "index");
        List<EconomicEvent> events = PriceManager.getActiveEvents();
        if (index > events.size()) {
            ctx.getSource().sendFailure(Tx.c("No price event with number %s.", index));
            return 0;
        }
        EconomicEvent event = events.get(index - 1);
        PriceManager.removeEvent(event);
        ctx.getSource().sendSuccess(() -> Tx.c("§aRemoved price event: %s", event.getName()), true);
        return 1;
    }

    private static int clearEvents(CommandContext<CommandSourceStack> ctx) {
        int count = PriceManager.getActiveEventCount();
        PriceManager.clearAllEvents();
        ctx.getSource().sendSuccess(() -> Tx.c("§aCleared %s price event(s).", count), true);
        return count;
    }

    // ── economy cycle ────────────────────────────────────────

    private static int showPhase(CommandContext<CommandSourceStack> ctx) {
        EconomyCycle cycle = EconomyCycle.getInstance();
        ctx.getSource().sendSuccess(() -> Tx.c("§6Economy phase: §e%s §7(%s days left)",
                cycle.getCurrentPhase().getDisplayName(), cycle.getRemainingDays()), false);
        return 1;
    }

    private static int setPhase(CommandContext<CommandSourceStack> ctx, int days) {
        String name = StringArgumentType.getString(ctx, "phase").toUpperCase(Locale.ROOT);
        EconomyCyclePhase phase;
        try {
            phase = EconomyCyclePhase.valueOf(name);
        } catch (IllegalArgumentException e) {
            ctx.getSource().sendFailure(Tx.c("Unknown economy phase: %s", name));
            return 0;
        }
        EconomyCycle cycle = EconomyCycle.getInstance();
        cycle.forcePhase(phase, days);
        ctx.getSource().sendSuccess(() -> Tx.c("§aEconomy phase set to §e%s §a(%s days).",
                phase.getDisplayName(), cycle.getRemainingDays()), true);
        return 1;
    }

    private static int accelerate(CommandContext<CommandSourceStack> ctx) {
        int days = IntegerArgumentType.getInteger(ctx, "days");
        EconomyCycle cycle = EconomyCycle.getInstance();
        cycle.accelerateTransition(days);
        ctx.getSource().sendSuccess(() -> Tx.c("§aPhase change accelerated: %s days left.", cycle.getRemainingDays()), true);
        return 1;
    }

    // ── anti exploit ─────────────────────────────────────────

    private static int showWarnings(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
        int level = AntiExploitManager.getInstance().getWarningLevel(target.getUUID());
        ctx.getSource().sendSuccess(() -> Tx.c("§6%s has warning level §e%s", target.getGameProfile().getName(), level), false);
        return level;
    }

    private static int resetWarnings(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
        AntiExploitManager.getInstance().resetWarnings(target.getUUID());
        ctx.getSource().sendSuccess(() -> Tx.c("§aWarning level of %s was reset.", target.getGameProfile().getName()), true);
        return 1;
    }

    private static int resetAllWarnings(CommandContext<CommandSourceStack> ctx) {
        AntiExploitManager.getInstance().resetAllWarnings();
        ctx.getSource().sendSuccess(() -> Tx.c("§aAll anti-exploit warning levels were reset."), true);
        return 1;
    }
}
