package de.rolandsw.schedulemc.wine.blocks;

import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import de.rolandsw.schedulemc.wine.blockentity.AbstractWinePressBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/** Spindelpresse mit n Bloecken Kantenlaenge; das Modell ist je Block in ein Stueck geteilt. */
public abstract class AbstractWinePressBlock extends MultiblockMachineBlock {

    protected AbstractWinePressBlock(Properties properties, int size) {
        super(properties, size, size, size, boxes(size));
    }

    /** Hitbox passend zum Modell (Modellkoordinaten, 16 je Block). */
    private static double[][] boxes(int n) {
        double[][] one = {
            {1.75, 0, 1.75, 14.25, 3, 14.25},   // Fuesse und Bohle
            {4.5, 3, 3, 11.5, 6, 13},           // Korb
            {2.5, 3, 6.25, 4.6, 13, 9.75},      // Pfosten
            {11.4, 3, 6.25, 13.5, 13, 9.75},    // Pfosten
            {5.2, 6, 4.7, 10.8, 13, 11.3},      // Stempel und Spindel
            {1.9, 13, 5.6, 14.1, 16, 10.4}      // Querbalken
        };
        for (double[] box : one) {
            for (int i = 0; i < box.length; i++) {
                box[i] *= n;
            }
        }
        return one;
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof AbstractWinePressBlockEntity press) {
            press.tick();
            return press.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (level.getBlockEntity(master) instanceof MenuProvider press && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, press, master);
        }
        return InteractionResult.SUCCESS;
    }
}
