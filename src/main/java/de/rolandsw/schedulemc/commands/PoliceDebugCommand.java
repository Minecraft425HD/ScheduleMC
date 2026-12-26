package de.rolandsw.schedulemc.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import de.rolandsw.schedulemc.npc.crime.CrimeManager;
import de.rolandsw.schedulemc.npc.data.NPCType;
import de.rolandsw.schedulemc.npc.entity.CustomNPCEntity;
import de.rolandsw.schedulemc.npc.events.NPCKnockoutHandler;
import de.rolandsw.schedulemc.npc.events.PoliceAIHandler;
import de.rolandsw.schedulemc.npc.events.PoliceCombat;
import de.rolandsw.schedulemc.npc.events.PoliceDebug;
import de.rolandsw.schedulemc.npc.events.PoliceOrders;
import de.rolandsw.schedulemc.npc.events.PoliceSurrender;
import de.rolandsw.schedulemc.util.Tx;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * Admin command: shows what each police officer within 64 blocks decided in its last AI pass
 * (stars, target, resisting, armed, surrendered, fire mode, state, current orders).
 */
public final class PoliceDebugCommand {

    private static final double RADIUS = 64.0;

    private PoliceDebugCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("policedebug")
                .requires(source -> source.hasPermission(2))
                .executes(PoliceDebugCommand::run));
    }

    private static int run(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player;
        try {
            player = source.getPlayerOrException();
        } catch (Exception e) {
            source.sendFailure(Tx.c("Only players can use this command."));
            return 0;
        }
        long now = player.level().getGameTime();
        int stars = CrimeManager.getWantedLevel(player.getUUID());
        source.sendSuccess(() -> Tx.c("§6§l=== Police debug ==="), false);
        source.sendSuccess(() -> Tx.c("§7You: stars §f%s§7, resisting §f%s§7, armed §f%s§7, surrendered §f%s",
                stars, PoliceCombat.isResisting(player, now, stars), NPCKnockoutHandler.isHoldingWeapon(player),
                PoliceSurrender.isSurrendered(player.getUUID(), now)), false);

        java.util.List<CustomNPCEntity> police = new java.util.ArrayList<>();
        PoliceAIHandler.getPoliceInRadius(player.position(), RADIUS, police);
        int total = 0;
        for (CustomNPCEntity npc : player.level().getEntitiesOfClass(CustomNPCEntity.class,
                player.getBoundingBox().inflate(RADIUS))) {
            if (npc.getNpcType() != NPCType.POLICE) continue;
            total++;
            boolean cached = police.contains(npc);
            PoliceDebug.Snapshot s = PoliceDebug.last(npc.getUUID());
            boolean knocked = npc.getPersistentData().getBoolean("IsKnockedOut");
            String age = s == null ? "never" : String.valueOf(now - s.tick());
            source.sendSuccess(() -> Tx.c("§e%s §7dist §f%s§7 knockedOut §f%s§7 inCache §f%s§7 lastAI(ticks ago) §f%s",
                    npc.getNpcName(), (int) npc.distanceTo(player), knocked, cached, age), false);
            if (s != null) {
                source.sendSuccess(() -> Tx.c("§7  stars §f%s§7 target §f%s§7 resisting §f%s§7 armed §f%s§7 surrendered §f%s§7 fire §f%s§7 state §f%s",
                        s.stars(), s.hasTarget(), s.resisting(), s.armed(), s.surrendered(), s.fireMode(), s.state()), false);
            }
            source.sendSuccess(() -> Tx.c("§7  chaseOrder §f%s§7 combatOrder §f%s",
                    PoliceOrders.chaseTarget(npc.getUUID()) != null, PoliceOrders.combatOrder(npc.getUUID()) != null), false);
        }
        if (total == 0) {
            source.sendSuccess(() -> Tx.c("§cNo police officer within 64 blocks."), false);
        }
        return total;
    }
}
