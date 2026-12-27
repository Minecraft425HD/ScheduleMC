package de.rolandsw.schedulemc.coca.blocks;

import de.rolandsw.schedulemc.coca.blockentity.AbstractExtractionVatBlockEntity;
import de.rolandsw.schedulemc.coca.menu.ExtractionVatMenu;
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

/** Shared by the three sizes; each size only creates its block entity. */
public abstract class AbstractExtractionVatBlock extends MultiblockMachineBlock {

/**
 * @param size Breite und Tiefe in Bloecken
 * @param height Hoehe des Beckens in Modelleinheiten (16 je Block)
 */
protected AbstractExtractionVatBlock(Properties properties, int size, double height) {
    super(properties, size, 1, size, new double[][]{{0.25, 0, 0.25, 16 * size - 0.25, height, 16 * size - 0.25}});
}

@Override
protected boolean hasSplitModel() {
    return true;
}

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof AbstractExtractionVatBlockEntity vat) {
            vat.tick();
            return vat.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        BlockEntity be = level.getBlockEntity(master);
        if (!(be instanceof AbstractExtractionVatBlockEntity vatBE)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new ExtractionVatMenu.Provider(vatBE), buf -> buf.writeBlockPos(master));
        }
        return InteractionResult.SUCCESS;
    }
}
