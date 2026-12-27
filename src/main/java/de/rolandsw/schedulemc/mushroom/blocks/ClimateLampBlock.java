package de.rolandsw.schedulemc.mushroom.blocks;

import de.rolandsw.schedulemc.mushroom.blockentity.ClimateLampBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;

/**
 * Klimalampe in drei Stufen (1, 2 oder 3 Bloecke hoch) mit den Betriebsarten aus, kalt und warm.
 * Der Hauptteil steht unten, auf Hoehe der Toepfe.
 */
public class ClimateLampBlock extends MultiblockMachineBlock {

    public static final EnumProperty<TemperatureMode> MODE = EnumProperty.create("mode", TemperatureMode.class);

    private final ClimateLampTier tier;

    public ClimateLampBlock(ClimateLampTier tier, Properties properties) {
        super(properties, 1, height(tier), 1, boxes(tier));
        this.tier = tier;
        this.registerDefaultState(this.defaultBlockState().setValue(MODE, TemperatureMode.OFF));
    }

    private static int height(ClimateLampTier tier) {
        return switch (tier) {
            case SMALL -> 1;
            case MEDIUM -> 2;
            default -> 3;
        };
    }

    /** Hitbox passend zum Modell (Modellkoordinaten, 16 je Block). */
    private static double[][] boxes(ClimateLampTier tier) {
        return switch (tier) {
            case SMALL -> new double[][]{{3.5, 0, 3.5, 12.5, 2, 12.5}, {6.6, 2, 6.6, 9.4, 7.5, 9.4}, {3.6, 7.5, 3.6, 12.4, 16, 12.4}};
            case MEDIUM -> new double[][]{{0.5, 0, 3, 11, 2.5, 13}, {2.5, 2.5, 6, 6, 27, 10}, {0, 26.5, 3.7, 16, 32, 12.25}};
            default -> new double[][]{{0.5, 0, 0.5, 15.5, 4, 15.5}, {1, 4, 5.5, 11, 32, 11}, {0, 32, 5.5, 16, 47.5, 11}};
        };
    }

    public ClimateLampTier getTier() {
        return tier;
    }

    @Override
    protected boolean hasSplitModel() {
        return height(tier) > 2;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MODE);
    }

    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return new ClimateLampBlockEntity(pos, state, tier);
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        if (machine instanceof ClimateLampBlockEntity lamp && lamp.getLevel() != null) {
            lamp.tick();
            if (hasSplitModel()) {
                copyToParts(lamp.getLevel(), lamp.getBlockPos(), MODE);
            }
        }
        return false; // die Betriebsart steht in MODE
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos master = masterPos(pos, state);
        BlockState main = level.getBlockState(master);
        if (!main.is(this)) return InteractionResult.PASS;

        // Bei automatischen Lampen: Nur Info anzeigen
        if (tier.isAutomatic()) {
            TemperatureMode currentMode = main.getValue(MODE);
            player.displayClientMessage(Component.translatable(
                    "block.climate_lamp.info", tier.getColoredName(), currentMode.getColoredName()
            ), false);
            return InteractionResult.SUCCESS;
        }

        // Manuell: Modus wechseln
        TemperatureMode currentMode = main.getValue(MODE);
        TemperatureMode nextMode = currentMode.next();
        level.setBlock(master, main.setValue(MODE, nextMode), 3);
        copyToParts(level, master, MODE);

        player.displayClientMessage(Component.translatable(
                "block.climate_lamp.mode_changed", nextMode.getColoredName()
        ), true);

        player.playSound(net.minecraft.sounds.SoundEvents.LEVER_CLICK, 1.0f, 1.0f);
        return InteractionResult.SUCCESS;
    }

    @Override
    public int getLightEmission(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        // nur der untere Teil leuchtet, wie bisher die einzelne Lampe
        TemperatureMode mode = state.getValue(PART) == 0 ? state.getValue(MODE) : TemperatureMode.OFF;
        return switch (mode) {
            case COLD -> 2;   // Leichtes blaues Licht
            case WARM -> 3;   // schwach, damit die Pilze daneben dunkel bleiben
            case OFF -> 0;
        };
    }
}
