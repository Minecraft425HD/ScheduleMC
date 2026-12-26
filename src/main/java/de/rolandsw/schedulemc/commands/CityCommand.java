package de.rolandsw.schedulemc.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.rolandsw.schedulemc.util.Tx;
import de.rolandsw.schedulemc.world.CityBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * Admin command {@code /city build}: builds the starting city (streets, houses, shops, plots and NPCs) around the player.
 */
public final class CityCommand {

    private CityCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("city")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("build")
                        .executes(CityCommand::build)));
    }

    private static int build(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        CityBuilder.Result city = CityBuilder.build(player.serverLevel(), player.blockPosition());
        ctx.getSource().sendSuccess(() -> Tx.c("§aCity built with %s houses and %s residents.", city.houses(), city.residents()), true);
        return city.residents();
    }
}
