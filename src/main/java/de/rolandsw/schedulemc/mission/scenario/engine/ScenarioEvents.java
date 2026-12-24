package de.rolandsw.schedulemc.mission.scenario.engine;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import de.rolandsw.schedulemc.ScheduleMC;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Meldet Spielereignisse an die {@link ScenarioEngine} und registriert {@code /mission}. */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ScenarioEvents {

    private ScenarioEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player) {
            ScenarioEngine.onKill(player, event.getEntity(), event.getSource());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player) {
            ScenarioEngine.onHurt(player, event.getEntity(), event.getSource());
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        String run = event.getEntity().getPersistentData().getString(CombatBlocks.RUN_TAG);
        // Ueberbleibsel beendeter Missionen nicht wieder laden
        if (!run.isEmpty() && event.loadedFromDisk() && !ScenarioEngine.hasRun(run)) {
            event.setCanceled(true);
            return;
        }
        if (event.getEntity() instanceof Projectile shot && shot.getOwner() instanceof ServerPlayer player
                && !event.loadedFromDisk()) {
            ScenarioEngine.onEvent(player, "shot", 1, "");
        }
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        use(event);
    }

    @SubscribeEvent
    public static void onUseOnBlock(PlayerInteractEvent.RightClickBlock event) {
        use(event);
    }

    private static void use(PlayerInteractEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;
        ScenarioEngine.onEvent(player, "use_item", 1,
                String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem())));
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("mission")
                .executes(context -> {
                    ScenarioEngine.showStatus(context.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("status").executes(context -> {
                    ScenarioEngine.showStatus(context.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("choose")
                        .then(Commands.argument("option", IntegerArgumentType.integer(1, 9)).executes(context -> {
                            ScenarioEngine.choose(context.getSource().getPlayerOrException(),
                                    IntegerArgumentType.getInteger(context, "option") - 1);
                            return 1;
                        }))));
    }
}
