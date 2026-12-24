package de.rolandsw.schedulemc.region;

import de.rolandsw.schedulemc.ScheduleMC;
import de.rolandsw.schedulemc.util.EventHelper;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Plot-Schutz-System
 *
 * Verhindert:
 * - Block-Abbau außerhalb von Plots oder ohne Rechte
 * - Block-Platzierung ohne Rechte
 * - Interaktionen ohne Rechte
 * - Explosionen in Plots
 *
 * Ausnahmen:
 * - OPs (Permission Level 2+) dürfen alles
 * - Besitzer, Trusted Players und Mieter haben Zugriff
 */
@Mod.EventBusSubscriber(modid = ScheduleMC.MOD_ID)
public class PlotProtectionHandler {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean ENABLE_WORLD_PROTECTION = true; // In Config verschieben später

    /**
     * Verhindert Block-Abbau ohne Rechte
     */
    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        EventHelper.handleBlockBreak(event, player -> {
            if (!ENABLE_WORLD_PROTECTION) return;
            if (!(player instanceof ServerPlayer serverPlayer)) return;

            // OPs dürfen immer
            if (serverPlayer.hasPermissions(2)) {
                return;
            }

            BlockPos pos = event.getPos();
        PlotRegion plot = PlotManager.getPlotAt(pos);

        if (plot == null) {
            // Kein Plot → Weltschutz aktiv
            event.setCanceled(true);
            player.sendSystemMessage(Component.translatable("message.plot.cannot_break_buy_plot"));
            LOGGER.debug("[PLOT-PROTECTION] {} attempted to break outside of a plot at {}",
                player.getName().getString(), pos.toShortString());
            return;
        }

        // Prüfe Rechte im Plot (mit Apartment-Unterstützung)
        if (!plot.hasAccess(player.getUUID(), pos)) {
            event.setCanceled(true);

            // Prüfe ob Position in Apartment liegt
            PlotArea apartment = plot.getSubAreaAt(pos);

            if (apartment != null) {
                // In Apartment
                if (apartment.isRented()) {
                    player.sendSystemMessage(Component.translatable("message.plot.apartment_rented"));
                } else if (apartment.isForRent()) {
                    player.sendSystemMessage(Component.translatable("message.plot.apartment_rent_command", apartment.getId()));
                } else {
                    player.sendSystemMessage(Component.translatable("message.plot.no_apartment_rights"));
                }

                LOGGER.debug("[PLOT-PROTECTION] {} versuchte ohne Rechte in Apartment {} (Plot: {}) abzubauen",
                    player.getName().getString(), apartment.getId(), plot.getPlotId());
            } else {
                // Normaler Plot-Bereich
                if (!plot.hasOwner()) {
                    player.sendSystemMessage(Component.translatable("message.plot.unowned_buy"));
                } else {
                    String ownerName = plot.getOwnerName();
                    player.sendSystemMessage(Component.translatable("message.plot.no_rights_owner", ownerName));
                }

                LOGGER.debug("[PLOT-PROTECTION] {} versuchte ohne Rechte in Plot {} (Besitzer: {}) abzubauen",
                    serverPlayer.getName().getString(), plot.getPlotId(), plot.getOwnerName());
            }
        }
        });
    }

    /**
     * Verhindert Block-Platzierung ohne Rechte
     */
    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        EventHelper.handleBlockPlace(event, player -> {
            if (!ENABLE_WORLD_PROTECTION) return;

            if (!(player instanceof ServerPlayer serverPlayer)) return;

            // OPs dürfen immer
            if (serverPlayer.hasPermissions(2)) {
                return;
            }

            BlockPos pos = event.getPos();
            PlotRegion plot = PlotManager.getPlotAt(pos);

            if (plot == null) {
                // Kein Plot → Weltschutz aktiv
                event.setCanceled(true);
                serverPlayer.sendSystemMessage(Component.translatable("message.plot.cannot_build_buy_plot"));
                return;
            }

            // Prüfe Rechte im Plot (mit Apartment-Unterstützung)
            if (!plot.hasAccess(serverPlayer.getUUID(), pos)) {
                event.setCanceled(true);

                // Prüfe ob Position in Apartment liegt
                PlotArea apartment = plot.getSubAreaAt(pos);

                if (apartment != null) {
                    serverPlayer.sendSystemMessage(Component.translatable("message.plot.no_apartment_rights"));
                } else {
                    String ownerName = plot.getOwnerName();
                    serverPlayer.sendSystemMessage(Component.translatable("message.plot.no_rights_owner", ownerName));
                }
            }
        });
    }

    /**
     * Verhindert Interaktionen ohne Rechte
     * (Türen, Truhen, Knöpfe, etc.)
     */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        EventHelper.handleRightClickBlock(event, player -> {
            if (!ENABLE_WORLD_PROTECTION) return;
            if (!(player instanceof ServerPlayer serverPlayer)) return;

            // OPs dürfen immer
            if (serverPlayer.hasPermissions(2)) {
                return;
            }

            BlockPos pos = event.getPos();
            PlotRegion plot = PlotManager.getPlotAt(pos);

            // Wenn kein Plot → Öffentlicher Bereich, Interaktion erlaubt
            // (z.B. Shops, Spawn-NPCs)
            if (plot == null) {
                return;
            }

            // Wenn Plot öffentlich → Interaktion erlaubt
            if (plot.isPublic()) {
                return;
            }

            // Prüfe Rechte im Plot
            if (!plot.hasAccess(serverPlayer.getUUID(), pos)) {
                net.minecraft.world.level.block.state.BlockState state = event.getLevel().getBlockState(pos);
                boolean igniter = event.getItemStack().is(net.minecraft.world.item.Items.FLINT_AND_STEEL)
                    || event.getItemStack().is(net.minecraft.world.item.Items.FIRE_CHARGE);
                if (igniter || isRestricted(state) && !hasLock(event.getLevel(), pos, state)) {

                    event.setCanceled(true);
                    serverPlayer.sendSystemMessage(Component.translatable("message.plot.belongs_to_owner", plot.getOwnerName()));
                }
            }
        });
    }

    /**
     * Behaelter, Maschinen, Tueren und Schalter. Dienstleistungen fuer Fremde (Automat,
     * Tankstelle, Werkstatt, Aufzug, versteckter Schalter) bleiben benutzbar.
     */
    private static boolean isRestricted(net.minecraft.world.level.block.state.BlockState state) {
        net.minecraft.world.level.block.Block block = state.getBlock();
        if (block instanceof de.rolandsw.schedulemc.economy.blocks.ATMBlock
                || block instanceof de.rolandsw.schedulemc.vehicle.blocks.BlockFuelStation
                || block instanceof de.rolandsw.schedulemc.vehicle.blocks.BlockFuelStationTop
                || block instanceof de.rolandsw.schedulemc.vehicle.blocks.BlockWorkshop
                || block instanceof de.rolandsw.schedulemc.secretdoors.blocks.ElevatorBlock
                || block instanceof de.rolandsw.schedulemc.secretdoors.blocks.HiddenSwitchBlock) {
            return false;
        }
        return state.hasBlockEntity()
            || block instanceof net.minecraft.world.level.block.DoorBlock
            || block instanceof net.minecraft.world.level.block.TrapDoorBlock
            || block instanceof net.minecraft.world.level.block.FenceGateBlock
            || block instanceof net.minecraft.world.level.block.ButtonBlock
            || block instanceof net.minecraft.world.level.block.LeverBlock
            || block instanceof net.minecraft.world.level.block.AnvilBlock;
    }

    private static boolean hasLock(net.minecraft.world.level.Level level, BlockPos pos,
                                   net.minecraft.world.level.block.state.BlockState state) {
        if (!(state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock)) return false;
        de.rolandsw.schedulemc.lock.LockManager locks = de.rolandsw.schedulemc.lock.LockManager.getInstance();
        if (locks == null) return false;
        BlockPos lower = state.getValue(net.minecraft.world.level.block.DoorBlock.HALF)
            == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER ? pos.below() : pos;
        return locks.getLock(level.dimension().location().toString(), lower.getX(), lower.getY(), lower.getZ()) != null;
    }

    /** Eimer: weder auf fremdem Grund schoepfen oder giessen, noch ausserhalb giessen. */
    @SubscribeEvent
    public static void onFillBucket(net.minecraftforge.event.entity.player.FillBucketEvent event) {
        if (!ENABLE_WORLD_PROTECTION || !(event.getEntity() instanceof ServerPlayer player) || player.hasPermissions(2)
                || !(event.getTarget() instanceof net.minecraft.world.phys.BlockHitResult hit)
                || hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
            return;
        }
        boolean scooping = event.getEmptyBucket().is(net.minecraft.world.item.Items.BUCKET);
        for (BlockPos pos : new BlockPos[]{hit.getBlockPos(), hit.getBlockPos().relative(hit.getDirection())}) {
            PlotRegion plot = PlotManager.getPlotAt(pos);
            if (plot == null ? !scooping : !plot.hasAccess(player.getUUID(), pos)) {
                event.setCanceled(true);
                player.sendSystemMessage(plot == null
                    ? Component.translatable("message.plot.cannot_build_buy_plot")
                    : Component.translatable("message.plot.belongs_to_owner", String.valueOf(plot.getOwnerName())));
                return;
            }
        }
    }

    /**
     * Verhindert Explosionen in Plots (optional)
     */
    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        EventHelper.handleEvent(() -> {
            if (!ENABLE_WORLD_PROTECTION) return;

            // Weltschutz: Explosionen (auch Granaten) zerstoeren keine Bloecke
            event.getAffectedBlocks().clear();
        }, "onExplosion");
    }

}
