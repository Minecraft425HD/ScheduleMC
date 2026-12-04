package de.rolandsw.schedulemc.managers;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * /tutorial - shows the tutorial progress; /tutorial skip - skips the tutorial.
 */
public final class TutorialCommand {

    private TutorialCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("tutorial")
                .executes(ctx -> {
                    if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
                        TutorialManager manager = TutorialManager.getInstance();
                        if (manager != null) manager.sendStatus(player);
                    }
                    return 1;
                })
                .then(Commands.literal("skip")
                        .executes(ctx -> {
                            if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
                                TutorialManager manager = TutorialManager.getInstance();
                                if (manager != null) manager.skipTutorial(player);
                            }
                            return 1;
                        })));
    }
}
