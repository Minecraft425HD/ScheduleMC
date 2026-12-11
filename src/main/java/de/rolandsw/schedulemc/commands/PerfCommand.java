package de.rolandsw.schedulemc.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import de.rolandsw.schedulemc.util.PerformanceMonitor;
import de.rolandsw.schedulemc.util.PerformanceMonitor.OperationStats;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Admin command for the {@link PerformanceMonitor}.
 *
 * <ul>
 *   <li>{@code /perf} - top operations by total time (server tick, saves, ...)</li>
 *   <li>{@code /perf reset} - clears all collected statistics</li>
 *   <li>{@code /perf on} / {@code /perf off} - enables or disables collection</li>
 * </ul>
 */
public class PerfCommand {

    private static final int TOP_ENTRIES = 12;

    private PerfCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("perf")
                .requires(source -> source.hasPermission(2))
                .executes(PerfCommand::showReport)
                .then(Commands.literal("reset").executes(PerfCommand::reset))
                .then(Commands.literal("on").executes(ctx -> setEnabled(ctx, true)))
                .then(Commands.literal("off").executes(ctx -> setEnabled(ctx, false))));
    }

    private static int showReport(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        Map<String, OperationStats> all = PerformanceMonitor.getAllStats();

        source.sendSuccess(() -> Tx.c("§6§l=== Performance ==="), false);
        if (all.isEmpty()) {
            source.sendSuccess(() -> Tx.c("§7No performance data collected yet."), false);
            return 0;
        }

        List<Map.Entry<String, OperationStats>> top = all.entrySet().stream()
                .sorted(Comparator.comparingDouble((Map.Entry<String, OperationStats> e) -> e.getValue().getTotalMs()).reversed())
                .limit(TOP_ENTRIES)
                .toList();

        for (Map.Entry<String, OperationStats> e : top) {
            OperationStats s = e.getValue();
            source.sendSuccess(() -> Tx.c("§e%s §7- avg §f%s ms§7, max §f%s ms§7, count §f%s",
                    e.getKey(), fmt(s.getAverageMs()), fmt(s.getMaxMs()), s.getCount()), false);
        }
        if (!PerformanceMonitor.isEnabled()) {
            source.sendSuccess(() -> Tx.c("§cCollection is disabled (/perf on)."), false);
        }
        return top.size();
    }

    private static int reset(CommandContext<CommandSourceStack> ctx) {
        PerformanceMonitor.resetAll();
        ctx.getSource().sendSuccess(() -> Tx.c("§aPerformance statistics reset."), true);
        return 1;
    }

    private static int setEnabled(CommandContext<CommandSourceStack> ctx, boolean enabled) {
        PerformanceMonitor.setEnabled(enabled);
        ctx.getSource().sendSuccess(() -> enabled
                ? Tx.c("§aPerformance collection enabled.")
                : Tx.c("§ePerformance collection disabled."), true);
        return 1;
    }

    private static String fmt(double ms) {
        return String.format(Locale.ROOT, "%.2f", ms);
    }
}
