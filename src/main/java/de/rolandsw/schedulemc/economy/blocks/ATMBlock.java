package de.rolandsw.schedulemc.economy.blocks;

import de.rolandsw.schedulemc.economy.blockentity.ATMBlockEntity;
import de.rolandsw.schedulemc.economy.menu.ATMMenu;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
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

/**
 * Geldautomat, 1 Block breit, 2 hoch. Der Bildschirm ist an, solange jemand das Menue offen hat.
 */
public class ATMBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0.5, 0, 2.5, 15.5, 13, 15},          // Unterteil
        {0.25, 13, 0.5, 15.75, 14.25, 15},    // Pult
        {0.5, 14.25, 3.5, 15.5, 18.5, 15},    // Pultrueckwand
        {0.5, 18.5, 2.5, 15.5, 29, 15},       // Bildschirmteil
        {0.5, 29, 2, 15.5, 32, 15}            // Kopf
    };

    public ATMBlock(Properties properties) {
        super(properties, 1, 2, 1, BOXES);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new ATMBlockEntity(pos, state);
    }

    @Override
    protected boolean needsPower() {
        return false;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        return machine.getLevel() != null && machine.getLevel().players().stream().anyMatch(player ->
            player.containerMenu instanceof ATMMenu menu && menu.getBlockPos().equals(machine.getBlockPos()));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockPos master = masterPos(pos, state);
        if (!(level.getBlockEntity(master) instanceof ATMBlockEntity atm)) {
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new MenuProvider() {
                @Override
                public Component getDisplayName() {
                    return Component.translatable("gui.atm.title");
                }

                @Override
                public AbstractContainerMenu createMenu(int id, Inventory inventory, Player user) {
                    return new ATMMenu(id, inventory, atm, master);
                }
            }, master);
        }
        return InteractionResult.CONSUME;
    }
}
