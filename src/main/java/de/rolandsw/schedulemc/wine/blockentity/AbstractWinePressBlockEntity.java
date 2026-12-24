package de.rolandsw.schedulemc.wine.blockentity;

import de.rolandsw.schedulemc.production.blockentity.AbstractItemHandlerBlockEntity;
import de.rolandsw.schedulemc.utility.IUtilityConsumer;
import de.rolandsw.schedulemc.utility.UtilityEventHandler;
import de.rolandsw.schedulemc.wine.WineQuality;
import de.rolandsw.schedulemc.wine.WineType;
import de.rolandsw.schedulemc.wine.items.WineItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;

/**
 * Abstrakte Basis für Weinpressen
 * Presst Maische zu Traubensaft
 */
public abstract class AbstractWinePressBlockEntity extends AbstractItemHandlerBlockEntity implements IUtilityConsumer {
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractWinePressBlockEntity.class);
    private boolean lastActiveState = false;

    private ItemStack inputStack = ItemStack.EMPTY;
    private ItemStack outputStack = ItemStack.EMPTY;
    private int pressingProgress = 0;
    private long lastGameTime = -1L;
    private WineType wineType;
    private WineQuality quality;

    protected AbstractWinePressBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        createItemHandler();  // NOPMD
    }

    /**
     * Kapazität in Items
     */
    protected abstract int getCapacity();

    /**
     * Presszeit pro Item in Ticks
     */
    protected abstract int getPressingTimePerItem();

    private void createItemHandler() {
        int maxItems = getCapacity();
        itemHandler = new ItemStackHandler(2) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                syncInputFromHandler();
            }

            @Override
            public int getSlotLimit(int slot) {
                return slot == 0 ? maxItems : 64;
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                if (slot == 0) {
                    // Accept any mash
                    return stack.getItem() == WineItems.RIESLING_MASH.get() ||
                           stack.getItem() == WineItems.PINOT_NOIR_MASH.get() ||
                           stack.getItem() == WineItems.CHARDONNAY_MASH.get() ||
                           stack.getItem() == WineItems.MERLOT_MASH.get();
                }
                return false;
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot == 1) return super.extractItem(slot, amount, simulate);
                if (slot == 0 && pressingProgress == 0) return super.extractItem(slot, amount, simulate);
                return ItemStack.EMPTY;
            }
        };
    }

    private void syncInputFromHandler() {
        if (isWritingHandler()) return;
        ItemStack handlerInput = itemHandler.getStackInSlot(0);
        if (!handlerInput.isEmpty() && !ItemStack.isSameItemSameTags(inputStack, handlerInput)) {
            inputStack = handlerInput.copy();
            // Determine wine type from mash
            if (handlerInput.getItem() == WineItems.RIESLING_MASH.get()) wineType = WineType.RIESLING;
            else if (handlerInput.getItem() == WineItems.PINOT_NOIR_MASH.get()) wineType = WineType.PINOT_NOIR;
            else if (handlerInput.getItem() == WineItems.CHARDONNAY_MASH.get()) wineType = WineType.CHARDONNAY;
            else if (handlerInput.getItem() == WineItems.MERLOT_MASH.get()) wineType = WineType.MERLOT;

            // Extract quality from NBT
            CompoundTag tag = handlerInput.getTag();
            if (tag != null && tag.contains("Quality")) {
                try { quality = WineQuality.valueOf(tag.getString("Quality")); }
                catch (IllegalArgumentException e) { quality = WineQuality.POOR; }
            } else {
                quality = WineQuality.POOR;
            }
            pressingProgress = 0;
        } else if (handlerInput.isEmpty()) {
            inputStack = ItemStack.EMPTY;
            wineType = null;
            quality = null;
            pressingProgress = 0;
        } else {
            inputStack = handlerInput.copy();
        }
        outputStack = itemHandler.getStackInSlot(1).copy();
    }

    private void syncToHandler() {
        writeHandler(() -> {
            itemHandler.setStackInSlot(0, inputStack.copy());
            itemHandler.setStackInSlot(1, outputStack.copy());
        });
    }

    public int getPressingProgressValue() {
        return pressingProgress;
    }

    public int getTotalPressingTime() {
        return getPressingTimePerItem() * Math.max(1, inputStack.getCount());
    }

    public int getProgress() {
        return pressingProgress;
    }

    public void tick() {
        if (level != null && !level.isClientSide) syncInputFromHandler();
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

        if (!inputStack.isEmpty() && outputStack.isEmpty()) {
            int totalTime = getTotalPressingTime();
            int prevProgress = pressingProgress;
            pressingProgress = Math.min(pressingProgress + (int) ticksPassed, totalTime);

            if (pressingProgress >= totalTime) {
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                // Pressing complete: Mash → Juice
                if (wineType == null) {
                    // Guard against corrupt state: reset and abort
                    pressingProgress = 0;
                    inputStack = ItemStack.EMPTY;
                    syncToHandler();
                    setChanged();
                    return;
                }
                ItemStack juice = switch (wineType) {
                    case RIESLING -> new ItemStack(WineItems.RIESLING_JUICE.get(), inputStack.getCount());
                    case PINOT_NOIR -> new ItemStack(WineItems.PINOT_NOIR_JUICE.get(), inputStack.getCount());
                    case CHARDONNAY -> new ItemStack(WineItems.CHARDONNAY_JUICE.get(), inputStack.getCount());
                    case MERLOT -> new ItemStack(WineItems.MERLOT_JUICE.get(), inputStack.getCount());
                };

                // Preserve quality in NBT
                if (juice != null && quality != null) {
                    CompoundTag tag = juice.getOrCreateTag();
                    tag.putString("Quality", quality.name());
                }

                outputStack = juice;
                inputStack = ItemStack.EMPTY;
                pressingProgress = 0;
                changed = true;
            }

            if (pressingProgress / 20 > prevProgress / 20) changed = true;
        }

        if (changed) {
            syncToHandler();
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        boolean currentActive = isActivelyConsuming();
        if (currentActive != lastActiveState) {
            lastActiveState = currentActive;
            UtilityEventHandler.reportBlockEntityActivity(this, currentActive);
        }
    }

    @Override
    public boolean isActivelyConsuming() {
        return !inputStack.isEmpty() && outputStack.isEmpty();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!inputStack.isEmpty()) tag.put("Input", inputStack.save(new CompoundTag()));
        if (!outputStack.isEmpty()) tag.put("Output", outputStack.save(new CompoundTag()));
        tag.putInt("Progress", pressingProgress);
        tag.putLong("LastGameTime", lastGameTime);
        if (wineType != null) tag.putString("WineType", wineType.name());
        if (quality != null) tag.putString("Quality", quality.name());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (itemHandler == null) createItemHandler();
        inputStack = tag.contains("Input") ? ItemStack.of(tag.getCompound("Input")) : ItemStack.EMPTY;
        outputStack = tag.contains("Output") ? ItemStack.of(tag.getCompound("Output")) : ItemStack.EMPTY;
        pressingProgress = tag.getInt("Progress");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
        if (tag.contains("WineType")) {
            try { wineType = WineType.valueOf(tag.getString("WineType")); }
            catch (IllegalArgumentException exception) {
                LOGGER.warn("Invalid WineType '{}' in wine press at {}", tag.getString("WineType"), getBlockPos(), exception);
            }
        }
        if (tag.contains("Quality")) {
            try { quality = WineQuality.valueOf(tag.getString("Quality")); }
            catch (IllegalArgumentException e) { quality = WineQuality.POOR; }
        }
        syncToHandler();
    }

}
