package de.rolandsw.schedulemc.beer.blockentity;

import de.rolandsw.schedulemc.beer.BeerQuality;
import de.rolandsw.schedulemc.beer.items.BeerItems;
import de.rolandsw.schedulemc.production.blockentity.AbstractItemHandlerBlockEntity;
import de.rolandsw.schedulemc.utility.IUtilityConsumer;
import de.rolandsw.schedulemc.utility.UtilityEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;

/**
 * Abstract base class for Beer Fermentation Tanks
 * Converts unfermented beer + yeast to young beer
 *
 * Input: Unfermented beer (fermenting_beer) + Yeast
 * Output: Young beer (green_beer)
 * Processing Time: 2400 Ticks (120 seconds = 2 minutes) base
 * Quality: Preserved through fermentation
 * Different sizes: Small (1.0x), Medium (1.5x), Large (2.0x)
 */
public abstract class AbstractBeerFermentationTankBlockEntity extends AbstractItemHandlerBlockEntity implements IUtilityConsumer, MenuProvider {
    private boolean lastActiveState = false;

    private ItemStack unfermentedBeerStack = ItemStack.EMPTY;
    private ItemStack yeastStack = ItemStack.EMPTY;
    private ItemStack outputStack = ItemStack.EMPTY;
    private int fermentationProgress = 0;
    private long lastGameTime = -1L;
    private BeerQuality quality;

    protected AbstractBeerFermentationTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        createItemHandler();  // NOPMD
    }

    /**
     * Capacity in items
     */
    protected abstract int getCapacity();

    /**
     * Speed multiplier (1.0x, 1.5x, 2.0x)
     */
    protected abstract double getSpeedMultiplier();

    private void createItemHandler() {
        int maxItems = getCapacity();
        itemHandler = new ItemStackHandler(3) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                syncInputsFromHandler();
            }

            @Override
            public int getSlotLimit(int slot) {
                return slot == 2 ? 64 : maxItems;
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                if (slot == 0) {
                    return stack.getItem() == BeerItems.FERMENTING_BEER.get();
                }
                if (slot == 1) {
                    return stack.getItem() == BeerItems.YEAST.get() ||
                           stack.getItem() == BeerItems.BREWING_YEAST.get() ||
                           stack.getItem() == BeerItems.LAGER_YEAST.get() ||
                           stack.getItem() == BeerItems.ALE_YEAST.get();
                }
                return false;
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot == 2) return super.extractItem(slot, amount, simulate);
                if ((slot == 0 || slot == 1) && fermentationProgress == 0) return super.extractItem(slot, amount, simulate);
                return ItemStack.EMPTY;
            }
        };
    }

    private void syncInputsFromHandler() {
        if (isWritingHandler()) return;
        ItemStack handlerBeer = itemHandler.getStackInSlot(0);
        ItemStack handlerYeast = itemHandler.getStackInSlot(1);

        if (!handlerBeer.isEmpty() && !ItemStack.isSameItemSameTags(unfermentedBeerStack, handlerBeer)) {
            unfermentedBeerStack = handlerBeer.copy();

            // Extract quality from NBT
            CompoundTag tag = handlerBeer.getTag();
            if (tag != null && tag.contains("Quality")) {
                try { quality = BeerQuality.valueOf(tag.getString("Quality")); }
                catch (IllegalArgumentException e) { quality = BeerQuality.POOR; }
            } else {
                quality = BeerQuality.POOR;
            }

            fermentationProgress = 0;
        } else if (handlerBeer.isEmpty()) {
            unfermentedBeerStack = ItemStack.EMPTY;
            quality = null;
            fermentationProgress = 0;
        } else {
            unfermentedBeerStack = handlerBeer.copy();
        }

        if (!handlerYeast.isEmpty() && !ItemStack.isSameItemSameTags(yeastStack, handlerYeast)) {
            yeastStack = handlerYeast.copy();
        } else if (handlerYeast.isEmpty()) {
            yeastStack = ItemStack.EMPTY;
        } else {
            yeastStack = handlerYeast.copy();
        }
        outputStack = itemHandler.getStackInSlot(2).copy();
    }

    private void syncToHandler() {
        writeHandler(() -> {
            itemHandler.setStackInSlot(0, unfermentedBeerStack.copy());
            itemHandler.setStackInSlot(1, yeastStack.copy());
            itemHandler.setStackInSlot(2, outputStack.copy());
        });
    }

    public int getFermentationProgressValue() {
        return fermentationProgress;
    }

    public int getTotalFermentationTime() {
        double speed = getSpeedMultiplier();
        if (speed <= 0) speed = 1.0;
        return (int) (2400 / speed); // Base 120 seconds (2 minutes), adjusted by speed
    }

    public int getProgress() {
        return fermentationProgress;
    }

    public void tick() {
        if (level != null && !level.isClientSide) syncInputsFromHandler();
        if (level == null || level.isClientSide) return;
        if (!PlotUtilityManager.areUtilitiesEnabled(getBlockPos())) {
            lastGameTime = -1L; // ohne Versorgung nichts nachholen
            return;
        }

        boolean changed = false;

        long now = level.getDayTime();
        long ticksPassed = de.rolandsw.schedulemc.gang.GangEffects.scaleTicks(worldPosition,
                (lastGameTime < 0) ? 1L : Math.max(0L, now - lastGameTime));
        lastGameTime = now;
        if (ticksPassed == 0) return;

        if (!unfermentedBeerStack.isEmpty() && !yeastStack.isEmpty() && outputStack.isEmpty()) {
            int totalTime = getTotalFermentationTime();
            int prevProgress = fermentationProgress;
            fermentationProgress = Math.min(fermentationProgress + (int) ticksPassed, totalTime);

            if (fermentationProgress >= totalTime) {
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                // Fermentation complete: Unfermented Beer + Yeast → Young Beer
                ItemStack youngBeer = new ItemStack(BeerItems.GREEN_BEER.get(), 1);

                // Preserve quality through fermentation
                if (quality != null) {
                    CompoundTag tag = youngBeer.getOrCreateTag();
                    tag.putString("Quality", quality.name());
                }

                outputStack = youngBeer;
                unfermentedBeerStack.shrink(1);
                yeastStack.shrink(1);

                fermentationProgress = 0;
                changed = true;
            }

            if (fermentationProgress / 20 > prevProgress / 20) changed = true;
        }

        if (changed) {
            syncToHandler();
            setChanged();
            if (level != null) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }

        boolean currentActive = isActivelyConsuming();
        if (currentActive != lastActiveState) {
            lastActiveState = currentActive;
            UtilityEventHandler.reportBlockEntityActivity(this, currentActive);
        }
    }

    @Override
    public boolean isActivelyConsuming() {
        return !unfermentedBeerStack.isEmpty() && !yeastStack.isEmpty() && outputStack.isEmpty();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!unfermentedBeerStack.isEmpty()) tag.put("UnfermentedBeer", unfermentedBeerStack.save(new CompoundTag()));
        if (!yeastStack.isEmpty()) tag.put("Yeast", yeastStack.save(new CompoundTag()));
        if (!outputStack.isEmpty()) tag.put("Output", outputStack.save(new CompoundTag()));
        tag.putInt("Progress", fermentationProgress);
        tag.putLong("LastGameTime", lastGameTime);
        if (quality != null) tag.putString("Quality", quality.name());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (itemHandler == null) createItemHandler();
        unfermentedBeerStack = tag.contains("UnfermentedBeer") ? ItemStack.of(tag.getCompound("UnfermentedBeer")) : ItemStack.EMPTY;
        yeastStack = tag.contains("Yeast") ? ItemStack.of(tag.getCompound("Yeast")) : ItemStack.EMPTY;
        outputStack = tag.contains("Output") ? ItemStack.of(tag.getCompound("Output")) : ItemStack.EMPTY;
        fermentationProgress = tag.getInt("Progress");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
        if (tag.contains("Quality")) {
            try { quality = BeerQuality.valueOf(tag.getString("Quality")); }
            catch (IllegalArgumentException e) { quality = BeerQuality.POOR; }
        }
        syncToHandler();
    }

}
