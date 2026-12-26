package de.rolandsw.schedulemc.cannabis.blocks;

import de.rolandsw.schedulemc.cannabis.blockentity.OilExtractorBlockEntity;
import de.rolandsw.schedulemc.cannabis.menu.OilExtractorMenu;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Öl-Extractor - extrahiert Cannabis-Öl. Blütenkammer, 1 Block breit, 2 hoch.
 */
public class OilExtractorBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0.5, 0, 1.25, 15.5, 9.25, 14.5},        // Sockel
        {3, 9.25, 3, 13, 11, 13},                // unterer Flansch
        {3.75, 11, 3.75, 12.25, 21, 12.25},      // Glaszylinder
        {3.25, 21, 3.25, 12.75, 23.5, 12.75},    // oberer Flansch
        {3.25, 23, 5, 12.75, 28.5, 11},          // Kessel
        {6.25, 28.25, 6.25, 9.75, 32, 9.75},     // Stutzen
        {12.5, 20.75, 6.75, 15.5, 27, 9.25},     // Armatur
        {0.6, 19, 7, 3.25, 26.5, 9}              // Rohr
    };

    public OilExtractorBlock(Properties properties) {
        super(properties, 1, 2, 1, BOXES);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new OilExtractorBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof OilExtractorBlockEntity extractor) {
            extractor.tick();
            return extractor.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (!(level.getBlockEntity(master) instanceof OilExtractorBlockEntity extractor)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new OilExtractorMenu.Provider(extractor), master);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof OilExtractorBlockEntity extractor) {
            Block.popResource(level, pos, extractor.getOutputItem().copy());
            // Waehrend der Extraktion ist das Material schon im Prozess, sonst zurueckgeben
            Block.popResource(level, pos, extractor.getInputDisplayItem());
            for (ItemStack solvent = extractor.takeSolvent(); !solvent.isEmpty(); solvent = extractor.takeSolvent()) {
                Block.popResource(level, pos, solvent);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
