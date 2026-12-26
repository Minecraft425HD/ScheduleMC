package de.rolandsw.schedulemc.honey.blockentity;

import de.rolandsw.schedulemc.honey.HoneyQuality;
import de.rolandsw.schedulemc.honey.HoneyType;
import de.rolandsw.schedulemc.honey.items.HoneyItems;
import de.rolandsw.schedulemc.honey.menu.HoneyExtractorMenu;
import de.rolandsw.schedulemc.production.blockentity.AbstractItemHandlerBlockEntity;
import de.rolandsw.schedulemc.utility.IUtilityConsumer;
import de.rolandsw.schedulemc.utility.UtilityEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;

/**
 * Honey Extractor - Honeycomb → Raw Honey
 *
 * Input: 1 slot (raw honeycomb)
 * Output: 1 slot (raw honey bucket), 1 byproduct slot (beeswax)
 * Processing time: 400 ticks (20 seconds)
 * Preserves quality
 */
public class HoneyExtractorBlockEntity extends AbstractItemHandlerBlockEntity implements IUtilityConsumer, MenuProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger(HoneyExtractorBlockEntity.class);
    private boolean lastActiveState = false;

    private ItemStack inputStack = ItemStack.EMPTY;
    private ItemStack outputStack = ItemStack.EMPTY;
    private ItemStack byproductStack = ItemStack.EMPTY;
    private int processingProgress = 0;
    private long lastGameTime = -1L;
    private HoneyType honeyType;
    private HoneyQuality quality;

    private static final int PROCESSING_TIME = 400; // 20 seconds

    public HoneyExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(HoneyBlockEntities.HONEY_EXTRACTOR.get(), pos, state);
        createItemHandler();
    }

    private void createItemHandler() {
        itemHandler = new ItemStackHandler(3) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                syncInputFromHandler();
            }

            @Override
            public int getSlotLimit(int slot) {
                return slot == 0 ? 64 : (slot == 1 ? 1 : 64);
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return slot == 0 && stack.getItem() == HoneyItems.RAW_HONEYCOMB.get();
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot == 1 || slot == 2) return super.extractItem(slot, amount, simulate);
                if (slot == 0 && processingProgress == 0) return super.extractItem(slot, amount, simulate);
                return ItemStack.EMPTY;
            }
        };
    }

    private void syncInputFromHandler() {
        if (isWritingHandler()) return;
        ItemStack handlerInput = itemHandler.getStackInSlot(0);
        if (!handlerInput.isEmpty() && !ItemStack.isSameItemSameTags(inputStack, handlerInput)) {
            inputStack = handlerInput.copy();
            CompoundTag tag = handlerInput.getTag();
            if (tag != null) {
                if (tag.contains("HoneyType")) {
                    try { honeyType = HoneyType.valueOf(tag.getString("HoneyType")); }
                    catch (IllegalArgumentException exception) {
                        LOGGER.warn("Invalid HoneyType '{}' in HoneyExtractorBlockEntity at {}", tag.getString("HoneyType"), getBlockPos(), exception);
                    }
                }
                if (tag.contains("Quality")) {
                    try { quality = HoneyQuality.valueOf(tag.getString("Quality")); }
                    catch (IllegalArgumentException e) { quality = HoneyQuality.POOR; }
                }
            }
            processingProgress = 0;
        } else if (handlerInput.isEmpty()) {
            inputStack = ItemStack.EMPTY;
            honeyType = null;
            quality = null;
            processingProgress = 0;
        } else {
            inputStack = handlerInput.copy();
        }
        outputStack = itemHandler.getStackInSlot(1).copy();
        byproductStack = itemHandler.getStackInSlot(2).copy();
    }

    private void syncToHandler() {
        writeHandler(() -> {
            itemHandler.setStackInSlot(0, inputStack.copy());
            itemHandler.setStackInSlot(1, outputStack.copy());
            itemHandler.setStackInSlot(2, byproductStack.copy());
        });
    }

    public int getProcessingProgress() {
        return processingProgress;
    }

    public int getProcessingTime() {
        return PROCESSING_TIME;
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

        if (inputStack.getCount() >= 4 && outputStack.isEmpty()) {
            int prevProgress = processingProgress;
            processingProgress = Math.min(processingProgress + (int) ticksPassed, PROCESSING_TIME);

            if (processingProgress >= PROCESSING_TIME) {
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                // Processing complete: Honeycomb → Raw Honey + Beeswax
                ItemStack rawHoney = new ItemStack(HoneyItems.RAW_HONEY_BUCKET.get(), 1);
                CompoundTag tag = rawHoney.getOrCreateTag();
                if (honeyType != null) tag.putString("HoneyType", honeyType.name());
                if (quality != null) tag.putString("Quality", quality.name());

                ItemStack beeswax = new ItemStack(HoneyItems.BEESWAX.get(), 2);

                outputStack = rawHoney;
                byproductStack = beeswax;

                inputStack.shrink(4); // 4 honeycombs = 1 bucket
                if (inputStack.isEmpty()) {
                    honeyType = null;
                    quality = null;
                }

                processingProgress = 0;
                changed = true;
            }

            if (processingProgress / 20 > prevProgress / 20) changed = true;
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
        return inputStack.getCount() >= 4 && outputStack.isEmpty();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!inputStack.isEmpty()) tag.put("Input", inputStack.save(new CompoundTag()));
        if (!outputStack.isEmpty()) tag.put("Output", outputStack.save(new CompoundTag()));
        if (!byproductStack.isEmpty()) tag.put("Byproduct", byproductStack.save(new CompoundTag()));
        tag.putInt("Progress", processingProgress);
        if (honeyType != null) tag.putString("HoneyType", honeyType.name());
        if (quality != null) tag.putString("Quality", quality.name());
        tag.putLong("LastGameTime", lastGameTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (itemHandler == null) createItemHandler();
        inputStack = tag.contains("Input") ? ItemStack.of(tag.getCompound("Input")) : ItemStack.EMPTY;
        outputStack = tag.contains("Output") ? ItemStack.of(tag.getCompound("Output")) : ItemStack.EMPTY;
        byproductStack = tag.contains("Byproduct") ? ItemStack.of(tag.getCompound("Byproduct")) : ItemStack.EMPTY;
        processingProgress = tag.getInt("Progress");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
        if (tag.contains("HoneyType")) {
            try { honeyType = HoneyType.valueOf(tag.getString("HoneyType")); }
            catch (IllegalArgumentException exception) {
                LOGGER.warn("Invalid HoneyType '{}' in HoneyExtractorBlockEntity at {}", tag.getString("HoneyType"), getBlockPos(), exception);
            }
        }
        if (tag.contains("Quality")) {
            try { quality = HoneyQuality.valueOf(tag.getString("Quality")); }
            catch (IllegalArgumentException e) { quality = HoneyQuality.POOR; }
        }
        syncToHandler();
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.schedulemc.honey_extractor");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player p) {
        return new HoneyExtractorMenu(id, inv, this);
    }
}
