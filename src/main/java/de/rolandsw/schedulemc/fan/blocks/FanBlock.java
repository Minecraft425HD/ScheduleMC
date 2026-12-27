package de.rolandsw.schedulemc.fan.blocks;

import de.rolandsw.schedulemc.fan.FanTier;
import de.rolandsw.schedulemc.multiblock.IMultiblockBooster;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Standventilator in drei Leistungsstufen (1x1x1, 1x2x1 und 2x2x1 Bloecke).
 *
 * Zeigt die Vorderseite auf ein Trocknungsgestell (hoechstens 4 Bloecke, nur Luft dazwischen),
 * beschleunigt er dessen Verarbeitung. Mehrere Ventilatoren addieren sich. Die Fluegel drehen
 * sich, solange das Grundstueck Strom hat.
 */
public class FanBlock extends MultiblockMachineBlock implements IMultiblockBooster {

    private final FanTier tier;

    public FanBlock(FanTier tier, Properties properties) {
        super(properties, width(tier), tier == FanTier.TIER_1 ? 1 : 2, 1, boxes(tier));
        this.tier = tier;
    }

    private static int width(FanTier tier) {
        return tier == FanTier.TIER_3 ? 2 : 1;
    }

    /** Hitbox passend zum Modell (Modellkoordinaten, 16 je Block). */
    private static double[][] boxes(FanTier tier) {
        return switch (tier) {
            case TIER_1 -> new double[][]{{3.5, 0, 4, 12.5, 2.25, 12}, {6.9, 2.25, 6.9, 9.1, 4.25, 9.1}, {2, 4.25, 5.3, 14, 15.75, 10.7}};
            case TIER_2 -> new double[][]{{2, 0, 3, 14, 3, 13}, {6.5, 3, 6.5, 9.5, 6, 9.5}, {1.75, 6, 5.3, 14.25, 31.5, 10.7}};
            default -> new double[][]{{3, 0, 1.5, 29, 2.25, 14.5}, {4.4, 2.25, 6.4, 27.6, 5.5, 9.6}, {2.75, 5.5, 4.3, 29.25, 31.5, 11.7}};
        };
    }

    /** Der Luftstrom geht in Blickrichtung des Spielers: Geraet aufstellen und dabei auf das Gestell schauen. */
    @Override
    protected Direction placementFacing(BlockPlaceContext context) {
        return context.getHorizontalDirection();
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new FanBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        return true; // laeuft, solange das Grundstueck Strom hat
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    @Override
    public float getBoostMultiplier() {
        return tier.getMultiplier();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.schedulemc.fan.tooltip.tier",   tier.getLevel()));
        tooltip.add(Component.translatable("block.schedulemc.fan.tooltip.boost",  (int)((tier.getMultiplier() - 1.0f) * 100)));
        tooltip.add(Component.translatable("block.schedulemc.fan.tooltip.range"));
        tooltip.add(Component.translatable("block.schedulemc.fan.tooltip.hint"));
    }

    public FanTier getTier() {
        return tier;
    }
}
