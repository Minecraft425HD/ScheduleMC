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
 * Abstract base class for Brew Kettles
 * Converts wort + hops to unfermented beer
 *
 * Input: Wort bucket (slot 0) + Hops (slot 1)
 * Output: Unfermented beer (fermenting_beer)
 * Processing Time: 1200 Ticks (60 seconds) base
 * Quality: Can upgrade by 1 level (max PREMIUM)
 * Different sizes: Small (1.0x), Medium (1.5x), Large (2.0x)
 */
public abstract class AbstractBrewKettleBlockEntity extends AbstractItemHandlerBlockEntity implements IUtilityConsumer, MenuProvider {
    private boolean lastActiveState = false;

    private ItemStack wortStack = ItemStack.EMPTY;
    private ItemStack hopsStack = ItemStack.EMPTY;
    private ItemStack outputStack = ItemStack.EMPTY;
    private int brewingProgress = 0;
    private long lastGameTime = -1L;
    private BeerQuality quality;

    protected AbstractBrewKettleBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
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
                    return stack.getItem() == BeerItems.WORT_BUCKET.get();
                }
                if (slot == 1) {
                    return stack.getItem() == BeerItems.HOPS_CONE.get() ||
                           stack.getItem() == BeerItems.DRIED_HOPS.get() ||
                           stack.getItem() == BeerItems.HOP_EXTRACT.get() ||
                           stack.getItem() == BeerItems.HOP_PELLETS.get();
                }
                return false;
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot == 2) return super.extractItem(slot, amount, simulate);
                if ((slot == 0 || slot == 1) && brewingProgress == 0) return super.extractItem(slot, amount, simulate);
                return ItemStack.EMPTY;
            }
        };
    }

    private void syncInputsFromHandler() {
        if (isWritingHandler()) return;
        ItemStack handlerWort = itemHandler.getStackInSlot(0);
        ItemStack handlerHops = itemHandler.getStackInSlot(1);

        if (!handlerWort.isEmpty() && !ItemStack.isSameItemSameTags(wortStack, handlerWort)) {
            wortStack = handlerWort.copy();

            // Extract quality from NBT
            CompoundTag tag = handlerWort.getTag();
            if (tag != null && tag.contains("Quality")) {
                try { quality = BeerQuality.valueOf(tag.getString("Quality")); }
                catch (IllegalArgumentException e) { quality = BeerQuality.POOR; }
            } else {
                quality = BeerQuality.POOR;
            }

            brewingProgress = 0;
        } else if (handlerWort.isEmpty()) {
            wortStack = ItemStack.EMPTY;
            quality = null;
            brewingProgress = 0;
        } else {
            wortStack = handlerWort.copy();
        }

        if (!handlerHops.isEmpty() && !ItemStack.isSameItemSameTags(hopsStack, handlerHops)) {
            hopsStack = handlerHops.copy();
        } else if (handlerHops.isEmpty()) {
            hopsStack = ItemStack.EMPTY;
        } else {
            hopsStack = handlerHops.copy();
        }
        outputStack = itemHandler.getStackInSlot(2).copy();
    }

    private void syncToHandler() {
        writeHandler(() -> {
            itemHandler.setStackInSlot(0, wortStack.copy());
            itemHandler.setStackInSlot(1, hopsStack.copy());
            itemHandler.setStackInSlot(2, outputStack.copy());
        });
    }

    public int getTotalBrewingTime() {
        double speed = getSpeedMultiplier();
        if (speed <= 0) speed = 1.0;
        return (int) (1200 / speed); // Base 60 seconds, adjusted by speed
    }

    public int getProgress() {
        return brewingProgress;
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

        if (!wortStack.isEmpty() && !hopsStack.isEmpty() && outputStack.isEmpty()) {
            int totalTime = getTotalBrewingTime();
            int prevProgress = brewingProgress;
            brewingProgress = Math.min(brewingProgress + (int) ticksPassed, totalTime);

            if (brewingProgress >= totalTime) {
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                // Brewing complete: Wort + Hops → Unfermented Beer
                ItemStack unfermentedBeer = new ItemStack(BeerItems.FERMENTING_BEER.get(), 1);

                // Quality upgrade: can improve by 1 level (max PREMIUM)
                BeerQuality outputQuality = quality;
                if (outputQuality != null && outputQuality.getLevel() < BeerQuality.VERY_GOOD.getLevel()) {
                    outputQuality = (BeerQuality) outputQuality.upgrade();
                }

                // Store quality in NBT
                if (outputQuality != null) {
                    CompoundTag tag = unfermentedBeer.getOrCreateTag();
                    tag.putString("Quality", outputQuality.name());
                }

                outputStack = unfermentedBeer;
                wortStack.shrink(1);
                hopsStack.shrink(1);

                brewingProgress = 0;
                changed = true;
            }

            if (brewingProgress / 20 > prevProgress / 20) changed = true;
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
        return !wortStack.isEmpty() && !hopsStack.isEmpty() && outputStack.isEmpty();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!wortStack.isEmpty()) tag.put("Wort", wortStack.save(new CompoundTag()));
        if (!hopsStack.isEmpty()) tag.put("Hops", hopsStack.save(new CompoundTag()));
        if (!outputStack.isEmpty()) tag.put("Output", outputStack.save(new CompoundTag()));
        tag.putInt("Progress", brewingProgress);
        tag.putLong("LastGameTime", lastGameTime);
        if (quality != null) tag.putString("Quality", quality.name());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (itemHandler == null) createItemHandler();
        wortStack = tag.contains("Wort") ? ItemStack.of(tag.getCompound("Wort")) : ItemStack.EMPTY;
        hopsStack = tag.contains("Hops") ? ItemStack.of(tag.getCompound("Hops")) : ItemStack.EMPTY;
        outputStack = tag.contains("Output") ? ItemStack.of(tag.getCompound("Output")) : ItemStack.EMPTY;
        brewingProgress = tag.getInt("Progress");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
        if (tag.contains("Quality")) {
            try { quality = BeerQuality.valueOf(tag.getString("Quality")); }
            catch (IllegalArgumentException e) { quality = BeerQuality.POOR; }
        }
        syncToHandler();
    }

}
