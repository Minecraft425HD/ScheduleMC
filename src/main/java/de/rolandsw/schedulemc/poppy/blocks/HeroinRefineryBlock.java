package de.rolandsw.schedulemc.poppy.blocks;

import de.rolandsw.schedulemc.poppy.blockentity.HeroinRefineryBlockEntity;
import de.rolandsw.schedulemc.poppy.menu.HeroinRefineryMenu;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/** Heroin-Raffinerie: 2 Bloecke breit, 2 hoch. */
public class HeroinRefineryBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {6.5, 0, 1.5, 32, 4.75, 14.5},       // Sockel
        {21.25, 4.75, 3.25, 30.75, 27.75, 12.75}, // Glasflasche
        {8.75, 4.75, 2.5, 21.75, 26, 13.25}, // Schaltschrank
        {3.5, 26, 6.75, 20, 31, 9.25},       // Rohr
        {0, 8, 3.5, 9, 24.5, 12.5},          // Trichter
        {1.5, 0, 5.5, 6.5, 1, 10.5}          // Auffangschale
    };

    public HeroinRefineryBlock(Properties properties) {
        super(properties, 2, 2, 1, BOXES);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new HeroinRefineryBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof HeroinRefineryBlockEntity refinery) {
            refinery.tick();
            return refinery.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (!(level.getBlockEntity(master) instanceof HeroinRefineryBlockEntity refinery)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new HeroinRefineryMenu.Provider(refinery), buf -> buf.writeBlockPos(master));
        }
        return InteractionResult.SUCCESS;
    }
}
