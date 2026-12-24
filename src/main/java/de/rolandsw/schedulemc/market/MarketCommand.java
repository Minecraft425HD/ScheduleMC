package de.rolandsw.schedulemc.market;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Market Command - /market
 *
 * Commands:
 * - /market prices - Zeigt aktuelle Marktpreise
 * - /market trends - Zeigt Trends
 * - /market stats - Zeigt Statistiken
 */
@SuppressWarnings("PMD.UnusedPrivateMethod")
public class MarketCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("market")
                .then(Commands.literal("prices")
                    .executes(MarketCommand::showPrices))
                .then(Commands.literal("trends")
                    .executes(MarketCommand::showTrends))
                .then(Commands.literal("stats")
                    .executes(MarketCommand::showStats))
                .then(Commands.literal("top")
                    .executes(MarketCommand::showTopPrices))
        );
    }

    /**
     * /market prices - Zeigt alle Preise
     */
    private static int showPrices(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (source.getEntity() instanceof net.minecraft.server.level.ServerPlayer tutorialPlayer) {
            de.rolandsw.schedulemc.managers.TutorialManager.complete(tutorialPlayer.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.EXPLORE_MARKET);
        }
        DynamicMarketManager manager = DynamicMarketManager.getInstance();

        if (!manager.isEnabled()) {
            source.sendFailure(Component.translatable("command.market.disabled"));
            return 0;
        }

        source.sendSuccess(() -> Component.translatable("command.market.prices_header"), false);

        int count = 0;
        for (MarketData data : manager.getAllMarketData()) {
            MarketData.PriceTrend trend = data.getPriceTrend();

            source.sendSuccess(() -> Component.translatable("command.market.item_price",
                Component.translatable(data.getItemName()),
                de.rolandsw.schedulemc.util.MoneyText.of(data.getCurrentPrice(), 2),
                trend.getColorCode(),
                trend.getSymbol(),
                de.rolandsw.schedulemc.util.MoneyText.of(data.getBasePrice(), 2)
            ), false);

            count++;
        }

        final int totalCount = count;
        source.sendSuccess(() -> Component.translatable("command.market.total_items", totalCount), false);

        return 1;
    }

    /**
     * /market trends - Zeigt Trends
     */
    private static int showTrends(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (source.getEntity() instanceof net.minecraft.server.level.ServerPlayer tutorialPlayer) {
            de.rolandsw.schedulemc.managers.TutorialManager.complete(tutorialPlayer.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.EXPLORE_MARKET);
        }
        DynamicMarketManager manager = DynamicMarketManager.getInstance();

        if (!manager.isEnabled()) {
            source.sendFailure(Component.translatable("command.market.disabled"));
            return 0;
        }

        source.sendSuccess(() -> Component.translatable("command.market.trends_header"), false);

        // Top 5 Steigend
        source.sendSuccess(() -> Component.translatable("command.market.rising"), false);
        List<MarketData> rising = manager.getTrendingUpItems(5);
        for (MarketData data : rising) {
            source.sendSuccess(() -> Component.translatable("command.market.trending_up",
                Component.translatable(data.getItemName()),
                de.rolandsw.schedulemc.util.MoneyText.number(data.getPriceChangePercent(), 1),
                de.rolandsw.schedulemc.util.MoneyText.of(data.getCurrentPrice(), 2)
            ), false);
        }

        // Top 5 Fallend
        source.sendSuccess(() -> Component.translatable("command.market.falling"), false);
        List<MarketData> falling = manager.getTrendingDownItems(5);
        for (MarketData data : falling) {
            source.sendSuccess(() -> Component.translatable("command.market.trending_down",
                Component.translatable(data.getItemName()),
                de.rolandsw.schedulemc.util.MoneyText.number(data.getPriceChangePercent(), 1),
                de.rolandsw.schedulemc.util.MoneyText.of(data.getCurrentPrice(), 2)
            ), false);
        }

        return 1;
    }

    /**
     * /market stats - Zeigt Statistiken
     */
    private static int showStats(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (source.getEntity() instanceof net.minecraft.server.level.ServerPlayer tutorialPlayer) {
            de.rolandsw.schedulemc.managers.TutorialManager.complete(tutorialPlayer.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.EXPLORE_MARKET);
        }
        DynamicMarketManager manager = DynamicMarketManager.getInstance();

        if (!manager.isEnabled()) {
            source.sendFailure(Component.translatable("command.market.disabled"));
            return 0;
        }

        DynamicMarketManager.MarketStatistics stats = manager.getStatistics();

        source.sendSuccess(() -> Component.translatable("command.market.stats_header"), false);
        source.sendSuccess(() -> Component.translatable("command.market.registered_items", stats.totalItems()), false);
        source.sendSuccess(() -> Component.translatable("command.market.rising_prices", stats.risingCount()), false);
        source.sendSuccess(() -> Component.translatable("command.market.falling_prices", stats.fallingCount()), false);
        source.sendSuccess(() -> Component.translatable("command.market.stable_prices", stats.stableCount()), false);
        source.sendSuccess(() -> Component.translatable("command.market.average_price", de.rolandsw.schedulemc.util.MoneyText.number(stats.averagePrice(), 2)), false);
        source.sendSuccess(() -> Component.translatable("command.market.average_multiplier", de.rolandsw.schedulemc.util.MoneyText.number(stats.averageMultiplier(), 2)), false);
        source.sendSuccess(() -> Component.translatable("command.market.total_updates", stats.totalUpdates()), false);

        return 1;
    }

    /**
     * /market top - Zeigt Top-Preise
     */
    private static int showTopPrices(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (source.getEntity() instanceof net.minecraft.server.level.ServerPlayer tutorialPlayer) {
            de.rolandsw.schedulemc.managers.TutorialManager.complete(tutorialPlayer.getUUID(), de.rolandsw.schedulemc.managers.TutorialManager.TutorialStep.EXPLORE_MARKET);
        }
        DynamicMarketManager manager = DynamicMarketManager.getInstance();

        if (!manager.isEnabled()) {
            source.sendFailure(Component.translatable("command.market.disabled"));
            return 0;
        }

        source.sendSuccess(() -> Component.translatable("command.market.top_header"), false);

        List<MarketData> top = manager.getTopPricedItems(10);
        for (int i = 0; i < top.size(); i++) {
            MarketData data = top.get(i);
            final int rank = i + 1;

            source.sendSuccess(() -> Component.translatable("command.market.top_volume",
                rank,
                Component.translatable(data.getItemName()),
                de.rolandsw.schedulemc.util.MoneyText.of(data.getCurrentPrice(), 2),
                de.rolandsw.schedulemc.util.MoneyText.number(data.getPriceMultiplier(), 2)
            ), false);
        }

        return 1;
    }
}
