package de.rolandsw.schedulemc.region.blocks;

import de.rolandsw.schedulemc.region.PlotManager;
import de.rolandsw.schedulemc.region.PlotRegion;
import de.rolandsw.schedulemc.production.multiblock.MultiblockMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fml.DistExecutor;

/**
 * Plot-Info-Block: Infoschild mit Dach, 1x2x1 Bloecke.
 *
 * Zeigt Plot-Informationen:
 * - HUD-Overlay beim Anschauen (PlotInfoHudOverlay)
 * - GUI-Screen beim Rechtsklick (PlotInfoScreen)
 *
 * Features:
 * - Plot-Name, Besitzer, Größe
 * - Verkaufs-/Mietstatus mit Preisen
 * - Apartment-Liste mit Verfügbarkeit
 * - Interaktive Buttons (Kaufen, Mieten)
 */
public class PlotInfoBlock extends MultiblockMachineBlock {

    private static final double[][] BOXES = {
        // x0, y0, z0, x1, y1, z1 in Modellkoordinaten
        {0.5, 0, 6, 15.5, 25.25, 10},          // Pfosten und Tafel
        {0, 25.25, 2.5, 16, 31.6, 13.5}        // Dach
    };

    public PlotInfoBlock(Properties properties) {
        super(properties, 1, 2, 1, BOXES);
    }

    @Override
    protected boolean hasSplitModel() {
        return true;
    }

    /** Ein Schild: kein Block-Entity und kein eingeschalteter Zustand. */
    @Override
    protected BlockEntity createMachine(BlockPos pos, BlockState state) {
        return null;
    }

    @Override
    protected boolean tickMachine(BlockEntity machine) {
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                   Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) {
            // Server-Seite: Nichts tun (GUI wird clientseitig geöffnet)
            return InteractionResult.SUCCESS;
        }

        // Client-Seite: Öffne GUI
        PlotRegion plot = PlotManager.getPlotAt(pos);

        if (plot == null) {
            player.sendSystemMessage(Component.translatable("message.plot.info_block_no_plot"));
            return InteractionResult.SUCCESS;
        }

        // Öffne GUI-Screen
        openPlotInfoScreen(plot);

        return InteractionResult.SUCCESS;
    }

    /**
     * Öffnet das Plot-Info-GUI (nur Client-Seite)
     */
    private void openPlotInfoScreen(PlotRegion plot) {
        DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
            () -> () -> de.rolandsw.schedulemc.client.PlotInfoClientHandler.openPlotInfoScreen(plot));
    }
}
