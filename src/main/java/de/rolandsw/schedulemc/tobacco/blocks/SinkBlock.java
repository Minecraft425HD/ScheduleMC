package de.rolandsw.schedulemc.tobacco.blocks;

import de.rolandsw.schedulemc.tobacco.blockentity.SinkBlockEntity;
import de.rolandsw.schedulemc.tobacco.items.WateringCanItem;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Waschbecken-Block
 * Füllt Gießkannen mit Wasser auf
 * Integriert mit Utility-System für Wasserverbrauch
 */
public class SinkBlock extends MultiblockMachineBlock {
    
    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0.5, 0, 2, 15.5, 9, 15},             // Unterschrank
        {0.25, 9, 1, 15.75, 11.3, 15.75},     // Platte mit Becken
        {6.7, 11.3, 8.7, 9.3, 16, 15.2}       // Wasserhahn
    };

    public SinkBlock(Properties properties) {
        super(properties, 1, 1, 1, BOXES);
    }
    
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, 
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        
        ItemStack heldItem = player.getItemInHand(hand);
        
        // ═══════════════════════════════════════════════════════════
        // GIESSKANNEN AUFFÜLLEN
        // ═══════════════════════════════════════════════════════════
        if (heldItem.getItem() instanceof WateringCanItem) {
            if (WateringCanItem.isFull(heldItem)) {
                player.displayClientMessage(Component.translatable(
                    "message.sink.watering_can_full"
                ), true);
                return InteractionResult.FAIL;
            }
            
            // Fülle komplett auf
            WateringCanItem.setWaterLevel(heldItem, 1000);

            // Melde Wasserverbrauch an Utility-System
            if (level.getBlockEntity(pos) instanceof SinkBlockEntity sinkBE) {
                sinkBE.onWaterUsed();
            }

            player.displayClientMessage(Component.translatable(
                "message.sink.watering_can_filled"
            ), false);

            // Spiele Sound ab
            player.playSound(net.minecraft.sounds.SoundEvents.BUCKET_FILL, 1.0f, 1.0f);

            return InteractionResult.SUCCESS;
        }
        
        // ═══════════════════════════════════════════════════════════
        // INFO ANZEIGEN
        // ═══════════════════════════════════════════════════════════
        player.displayClientMessage(Component.translatable(
            "message.sink.info"
        ), false);

        return InteractionResult.SUCCESS;
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SinkBlockEntity(pos, state);
    }

    @Override
    protected boolean needsPower() {
        return false;
    }

    /** "Ein" heisst hier: es laeuft gerade Wasser. */
    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof SinkBlockEntity sink) {
            sink.tick();
            return sink.isFlowing();
        }
        return false;
    }
}
