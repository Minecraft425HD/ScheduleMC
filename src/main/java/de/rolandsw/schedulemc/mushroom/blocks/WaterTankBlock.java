package de.rolandsw.schedulemc.mushroom.blocks;

import de.rolandsw.schedulemc.production.machine.FeedMachineMenu;
import net.minecraft.server.level.ServerPlayer;
import de.rolandsw.schedulemc.mushroom.blockentity.WaterTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * WaterTank-Block - bewässert automatisch benachbarte Töpfe
 */
public class WaterTankBlock extends Block implements EntityBlock {

    public WaterTankBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WaterTankBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof WaterTankBlockEntity tank) {
                tank.tick();
            }
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        if (level.getBlockEntity(pos) instanceof WaterTankBlockEntity machine && player instanceof ServerPlayer serverPlayer) {
            FeedMachineMenu.open(serverPlayer, machine);
        }
        return InteractionResult.SUCCESS;
    }
}
