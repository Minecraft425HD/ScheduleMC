package de.rolandsw.schedulemc.lsd.blocks;

import de.rolandsw.schedulemc.lsd.blockentity.DistillationApparatusBlockEntity;
import de.rolandsw.schedulemc.lsd.items.ErgotCultureItem;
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

public class DistillationApparatusBlock extends Block implements EntityBlock {

    public DistillationApparatusBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DistillationApparatusBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof DistillationApparatusBlockEntity apparatus) {
                apparatus.tick();
            }
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof DistillationApparatusBlockEntity apparatus)) return InteractionResult.PASS;

        ItemStack heldItem = player.getItemInHand(hand);

        // Ergot-Kultur hinzufügen
        if (heldItem.getItem() instanceof ErgotCultureItem) {
            if (apparatus.addErgotCulture(heldItem)) {
                if (!player.isCreative()) heldItem.shrink(1);
                player.displayClientMessage(Component.translatable(
                        "block.lsd.distillation_input", apparatus.getErgotCount()
                ), true);
                player.playSound(net.minecraft.sounds.SoundEvents.BREWING_STAND_BREW, 0.5f, 0.8f);
                return InteractionResult.SUCCESS;
            }
        }

        // Leere Hand
        if (heldItem.isEmpty()) {
            if (apparatus.hasOutput()) {
                ItemStack output = apparatus.extractOutput();
                if (!player.getInventory().add(output)) {
                    player.drop(output, false);
                }
                player.displayClientMessage(Component.translatable(
                        "block.lsd.distillation_output", output.getCount()
                ), true);
                return InteractionResult.SUCCESS;
            }

            // Status
            net.minecraft.network.chat.MutableComponent message = Component.translatable("block.distillation_apparatus.title")
                    .append(Component.literal("\n"))
                    .append(Component.translatable("block.lsd.distillation_count", apparatus.getErgotCount()))
                    .append(Component.literal("\n"));

            if (apparatus.isActive()) {
                message = message.append(Component.translatable("block.distillation_apparatus.progress", (int)(apparatus.getProgress() * 100)));
            } else if (apparatus.hasOutput()) {
                message = message.append(Component.translatable("block.distillation_apparatus.output_ready", apparatus.getOutputCount()));
            }

            player.displayClientMessage(message, false);
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }
}
