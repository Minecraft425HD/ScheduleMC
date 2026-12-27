package de.rolandsw.schedulemc.tobacco.blocks;

import de.rolandsw.schedulemc.production.MachineDropHandler;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import de.rolandsw.schedulemc.tobacco.blockentity.SmallDryingRackBlockEntity;
import de.rolandsw.schedulemc.tobacco.menu.SmallDryingRackMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Waeschestaender: 3x2x1 Bloecke. Haengt voll, solange Blaetter darauf liegen. */
public class SmallDryingRackBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0, 16, 1.5, 48, 25, 14.5},
        {13, 0, 1.75, 35, 16, 14.25}
    };

    public SmallDryingRackBlock(Properties properties) {
        super(properties, 3, 2, 1, BOXES);
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SmallDryingRackBlockEntity(pos, state);
    }

    @Override
    protected boolean needsPower() {
        return false; // die Blaetter bleiben auch ohne Versorgung haengen
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof SmallDryingRackBlockEntity rack) {
            rack.tick();
            return rack.hasInput() || rack.hasOutput();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        if (!(level.getBlockEntity(master) instanceof SmallDryingRackBlockEntity rack)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new MenuProvider() {
                @Override
                public @NotNull Component getDisplayName() {
                    return Component.translatable("block.small_drying_rack.name");
                }

                @Nullable
                @Override
                public AbstractContainerMenu createMenu(int containerId, @NotNull Inventory playerInventory, @NotNull Player player) {
                    return new SmallDryingRackMenu(containerId, playerInventory, rack);
                }
            }, master);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide && !state.is(newState.getBlock())
                && level.getBlockEntity(pos) instanceof SmallDryingRackBlockEntity rack) {
            MachineDropHandler.drop(level, pos, rack);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
