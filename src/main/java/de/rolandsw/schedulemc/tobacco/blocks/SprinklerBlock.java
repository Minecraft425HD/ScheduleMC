package de.rolandsw.schedulemc.tobacco.blocks;

import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import de.rolandsw.schedulemc.tobacco.blockentity.SprinklerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Sprinkler in drei Stufen. Er bewaessert alle Pflanzentoepfe in Reichweite auf seiner Hoehe
 * gleichzeitig, mit Wasser aus der Versorgung des Grundstuecks.
 */
public class SprinklerBlock extends MultiblockMachineBlock {

    public enum Size {
        /** die vier direkten Nachbarn */
        SMALL(1, 1, new double[][]{{3.5, 0, 3.5, 12.5, 15, 12.5}}),
        /** 3x3 rundherum */
        MEDIUM(1, 2, new double[][]{{2, 0, 2, 14, 3, 14}, {5, 3, 5, 11, 22, 11}, {0.5, 22, 0.5, 15.5, 27.5, 15.5}}),
        /** 5x5 */
        LARGE(2, 2, new double[][]{{0.5, 0, 0.5, 15.5, 9, 15.5}, {4, 9, 4, 12, 19, 12}, {0, 19, 0, 16, 32, 16}});

        private final int radius;
        private final int height;
        private final double[][] boxes;

        Size(int radius, int height, double[][] boxes) {
            this.radius = radius;
            this.height = height;
            this.boxes = boxes;
        }

        /** Positionen relativ zum Sprinkler, an denen Toepfe Wasser bekommen. */
        public List<BlockPos> reach() {
            List<BlockPos> result = new ArrayList<>();
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    boolean self = x == 0 && z == 0;
                    boolean diagonalOfCross = this == SMALL && x != 0 && z != 0;
                    if (!self && !diagonalOfCross) {
                        result.add(new BlockPos(x, 0, z));
                    }
                }
            }
            return result;
        }
    }

    private final Size size;

    public SprinklerBlock(Properties properties, Size size) {
        super(properties, 1, size.height, 1, size.boxes);
        this.size = size;
    }

    public Size getSize() {
        return size;
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new SprinklerBlockEntity(pos, state);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof SprinklerBlockEntity sprinkler) {
            sprinkler.tick();
            return sprinkler.isActivelyConsuming();
        }
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.PASS; // kein Menue
    }
}
