package de.rolandsw.schedulemc.poppy.blocks;

import de.rolandsw.schedulemc.poppy.blockentity.ScoringMachineBlockEntity;
import de.rolandsw.schedulemc.poppy.menu.ScoringMachineMenu;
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

/** Ritzmaschine: oeffnet Mohnkapseln zu Rohopium. 1 Block breit, 2 hoch. */
public class ScoringMachineBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0.25, 0, 2, 15.75, 20, 14.5},       // Gehaeuse
        {2.25, 2.5, 0, 13.75, 7, 3},         // Schublade
        {1.5, 20, 1.5, 14.5, 32, 14.5}       // Walzenkopf und Trichter
    };

    public ScoringMachineBlock(Properties properties) {
        super(properties, 1, 2, 1, BOXES);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new ScoringMachineBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof ScoringMachineBlockEntity scorer) {
            scorer.tick();
            return scorer.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (!(level.getBlockEntity(master) instanceof ScoringMachineBlockEntity machine)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new ScoringMachineMenu.Provider(machine), buf -> buf.writeBlockPos(master));
        }
        return InteractionResult.SUCCESS;
    }
}
