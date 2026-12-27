package de.rolandsw.schedulemc.tobacco.blockentity;

import de.rolandsw.schedulemc.production.blockentity.PlantPotBlockEntity;
import de.rolandsw.schedulemc.tobacco.blocks.SprinklerBlock;
import de.rolandsw.schedulemc.utility.IUtilityConsumer;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;
import de.rolandsw.schedulemc.utility.UtilityEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Gibt allen Toepfen in Reichweite alle 10 Ticks eine Einheit Wasser. */
public class SprinklerBlockEntity extends BlockEntity implements IUtilityConsumer {

    private static final int INTERVAL = 10;

    private int tickCounter;
    private boolean watering;

    public SprinklerBlockEntity(BlockPos pos, BlockState state) {
        super(TobaccoBlockEntities.SPRINKLER.get(), pos, state);
    }

    public void tick() {
        if (level == null || level.isClientSide || !(getBlockState().getBlock() instanceof SprinklerBlock block)) {
            return;
        }
        if (!PlotUtilityManager.areUtilitiesEnabled(worldPosition)) {
            return;
        }
        if (++tickCounter < INTERVAL) {
            return;
        }
        tickCounter = 0;

        boolean watered = false;
        for (BlockPos offset : block.getSize().reach()) {
            BlockPos target = worldPosition.offset(offset);
            if (level.isLoaded(target) && level.getBlockEntity(target) instanceof PlantPotBlockEntity pot) {
                var data = pot.getPotData();
                if (data.getWaterLevel() < data.getMaxWater()) {
                    data.addWater(1);
                    pot.setChanged();
                    watered = true;
                }
            }
        }
        if (watered != watering) {
            watering = watered;
            UtilityEventHandler.reportBlockEntityActivity(this, watered);
        }
    }

    @Override
    public boolean isActivelyConsuming() {
        return watering;
    }
}
