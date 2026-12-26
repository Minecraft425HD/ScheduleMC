package de.rolandsw.schedulemc.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.rolandsw.schedulemc.npc.life.companion.CompanionData;
import de.rolandsw.schedulemc.npc.life.companion.CompanionEventHandler;
import de.rolandsw.schedulemc.npc.life.companion.CompanionManager;
import de.rolandsw.schedulemc.npc.life.companion.CompanionType;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Player command to manage recruited companions.
 * <ul>
 *   <li>{@code /companion recruit <type> [name]} - hire the citizen next to you</li>
 *   <li>{@code /companion list}</li>
 *   <li>{@code /companion summon|dismiss|heal|feed <number>}</li>
 *   <li>{@code /companion order <follow|stay|scout|attack|defend|heal>} - order for all active companions</li>
 * </ul>
 * Healing costs {@link #HEAL_COST}; feeding consumes the food item in the main hand.
 */
public class CompanionCommand {

    /** Price of a full heal (also revives an incapacitated companion). */
    public static final int HEAL_COST = 100;
    /** Satisfaction gained from one food item. */
    private static final float FEED_BOOST = 20f;
    /** Maximum distance to the citizen who is recruited. */
    private static final double RECRUIT_RANGE = 5.0;

    private CompanionCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("companion")
                .then(Commands.literal("recruit")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(CompanionType.values())
                                                .map(t -> t.name().toLowerCase(Locale.ROOT)), b))
                                .executes(ctx -> recruit(ctx, null))
                                .then(Commands.argument("name", StringArgumentType.string())
                                        .executes(ctx -> recruit(ctx, StringArgumentType.getString(ctx, "name"))))))
                .then(Commands.literal("list").executes(CompanionCommand::list))
                .then(Commands.literal("summon")
                        .then(numberArg().executes(ctx -> run(ctx, Action.SUMMON))))
                .then(Commands.literal("dismiss")
                        .then(numberArg().executes(ctx -> run(ctx, Action.DISMISS))))
                .then(Commands.literal("heal")
                        .then(numberArg().executes(ctx -> run(ctx, Action.HEAL))))
                .then(Commands.literal("feed")
                        .then(numberArg().executes(ctx -> run(ctx, Action.FEED))))
                .then(Commands.literal("order")
                        .then(Commands.argument("order", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(CompanionData.CompanionCommand.values())
                                                .map(c -> c.name().toLowerCase(Locale.ROOT)), b))
                                .executes(CompanionCommand::order))));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, Integer> numberArg() {
        return Commands.argument("number", IntegerArgumentType.integer(1, CompanionManager.MAX_TOTAL_COMPANIONS));
    }

    private enum Action { SUMMON, DISMISS, HEAL, FEED }

    private static int recruit(CommandContext<CommandSourceStack> ctx, String chosenName) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        CompanionType type;
        try {
            type = CompanionType.valueOf(StringArgumentType.getString(ctx, "type").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            ctx.getSource().sendFailure(Tx.c("Unknown companion type."));
            return 0;
        }
        CustomNPCEntity citizen = player.serverLevel()
                .getEntitiesOfClass(CustomNPCEntity.class, player.getBoundingBox().inflate(RECRUIT_RANGE),
                        npc -> npc.getNpcType() == NPCType.CITIZEN && !npc.isTemporaryCompanion())
                .stream()
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
        if (citizen == null) {
            ctx.getSource().sendFailure(Tx.c("Stand next to a citizen to recruit a companion."));
            return 0;
        }
        CompanionManager manager = CompanionManager.getManager(player.serverLevel());
        CompanionManager.RecruitmentResult result = manager.canRecruit(player, type, citizen);
        if (result != CompanionManager.RecruitmentResult.SUCCESS) {
            ctx.getSource().sendFailure(switch (result) {
                case TOO_MANY_COMPANIONS -> Tx.c("You already have the maximum number of companions.");
                case INSUFFICIENT_REPUTATION -> Tx.c("Your reputation is too low: you need %s with the citizens.",
                        type.getRequiredReputation());
                case INSUFFICIENT_FUNDS -> Tx.c("Recruiting costs $%s - you cannot afford it.", type.getRecruitmentCost());
                default -> Tx.c("This NPC cannot be recruited.");
            });
            return 0;
        }
        String name = chosenName == null || chosenName.isBlank() ? type.getDisplayName()
                : chosenName.substring(0, Math.min(chosenName.length(), 32));
        manager.recruit(player, type, citizen, name);
        ctx.getSource().sendSuccess(() -> Tx.c("§a%s joined you for $%s. Call them with /companion summon.",
                name, type.getRecruitmentCost()), false);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        CompanionManager manager = CompanionManager.getManager(player.serverLevel());
        List<CompanionData> companions = manager.getCompanions(player.getUUID());
        if (companions.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Tx.c("§7You have no companions. Stand next to a citizen and use /companion recruit."), false);
            return 0;
        }
        for (int i = 0; i < companions.size(); i++) {
            final int number = i + 1;
            final CompanionData c = companions.get(i);
            final boolean active = manager.isActive(c.getCompanionUUID());
            ctx.getSource().sendSuccess(() -> Tx.c("§e%s§7. §f%s §7(%s, level %s, HP %s/%s, loyalty %s) %s",
                    number, c.getName(), c.getType().name(), c.getLevel(),
                    Math.round(c.getHealth()), Math.round(c.getMaxHealth()), c.getLoyalty(),
                    active ? Tx.c("§a[active]") : Tx.c("§8[idle]")), false);
        }
        return companions.size();
    }

    private static int run(CommandContext<CommandSourceStack> ctx, Action action) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        List<CompanionData> companions = CompanionManager.getManager(level).getCompanions(player.getUUID());
        int number = IntegerArgumentType.getInteger(ctx, "number");
        if (number > companions.size()) {
            ctx.getSource().sendFailure(Tx.c("You have no companion with number %s.", number));
            return 0;
        }
        CompanionData data = companions.get(number - 1);
        UUID id = data.getCompanionUUID();
        String name = data.getName();

        switch (action) {
            case SUMMON -> {
                if (!CompanionEventHandler.summonCompanion(player, id)) {
                    ctx.getSource().sendFailure(Tx.c("%s cannot be summoned right now.", name));
                    return 0;
                }
                ctx.getSource().sendSuccess(() -> Tx.c("§a%s follows you.", name), false);
            }
            case DISMISS -> {
                CompanionEventHandler.dismissCompanion(player, id);
                ctx.getSource().sendSuccess(() -> Tx.c("§e%s was dismissed.", name), false);
            }
            case HEAL -> {
                if (!CompanionEventHandler.healCompanion(player, id, HEAL_COST)) {
                    ctx.getSource().sendFailure(Tx.c("Healing %s costs $%s - you cannot afford it.", name, HEAL_COST));
                    return 0;
                }
                ctx.getSource().sendSuccess(() -> Tx.c("§a%s was healed for $%s.", name, HEAL_COST), false);
            }
            case FEED -> {
                ItemStack held = player.getMainHandItem();
                if (held.isEmpty() || !held.isEdible()) {
                    ctx.getSource().sendFailure(Tx.c("Hold a food item in your main hand."));
                    return 0;
                }
                held.shrink(1);
                CompanionEventHandler.feedCompanion(player, id, FEED_BOOST);
                ctx.getSource().sendSuccess(() -> Tx.c("§a%s enjoyed the meal.", name), false);
            }
        }
        return 1;
    }

    private static int order(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String name = StringArgumentType.getString(ctx, "order").toUpperCase(Locale.ROOT);
        CompanionData.CompanionCommand command;
        try {
            command = CompanionData.CompanionCommand.valueOf(name);
        } catch (IllegalArgumentException e) {
            ctx.getSource().sendFailure(Tx.c("Unknown order: %s", name));
            return 0;
        }
        CompanionEventHandler.sendCommandToAll(player, command);
        ctx.getSource().sendSuccess(() -> Tx.c("§aOrder given to your active companions: %s", name.toLowerCase(Locale.ROOT)), false);
        return 1;
    }
}
