package de.rolandsw.schedulemc.mdma.blocks;

import de.rolandsw.schedulemc.mdma.blockentity.DryingOvenBlockEntity;
import de.rolandsw.schedulemc.mdma.items.MDMABaseItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class DryingOvenBlock extends Block implements EntityBlock {

    public DryingOvenBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DryingOvenBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof DryingOvenBlockEntity oven) oven.tick();
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof DryingOvenBlockEntity oven)) return InteractionResult.PASS;

        ItemStack heldItem = player.getItemInHand(hand);

        if (heldItem.getItem() instanceof MDMABaseItem) {
            if (oven.addMDMABase(heldItem)) {
                if (!player.isCreative()) heldItem.shrink(1);
                player.displayClientMessage(Component.translatable(
                        "block.mdma.oven_input", oven.getInputCount()
                ), true);
                return InteractionResult.SUCCESS;
            }
        }

        if (heldItem.isEmpty()) {
            if (oven.hasOutput()) {
                ItemStack output = oven.extractOutput();
                if (!player.getInventory().add(output)) player.drop(output, false);
                player.displayClientMessage(Component.translatable(
                        "block.mdma.oven_output", output.getCount()
                ), true);
                return InteractionResult.SUCCESS;
            }

            player.displayClientMessage(Component.translatable("gui.trocknung.status_header").append(Component.literal("\n"))
                    .append(Component.translatable("block.mdma.oven_count", oven.getInputCount()))
                    .append(Component.literal("\n"))
                    .append(oven.isActive() ? Component.translatable("gui.block.progress", (int)(oven.getProgress() * 100)) : Component.literal(""))
            , false);
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }
}
