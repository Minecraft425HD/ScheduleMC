package de.rolandsw.schedulemc.beer.blockentity;

import de.rolandsw.schedulemc.beer.BeerQuality;
import de.rolandsw.schedulemc.beer.items.BeerItems;
import de.rolandsw.schedulemc.beer.menu.MashTunMenu;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;

/**
 * Mash Tun - Converts malted grain + water to wort
 *
 * Input: Malted grain (slot 0) + Water bucket (slot 1)
 * Output: Wort bucket
 * Processing Time: 800 Ticks (40 seconds)
 * Quality: Can upgrade by 1 level (max GOOD)
 */
public class MashTunBlockEntity extends AbstractItemHandlerBlockEntity implements IUtilityConsumer, MenuProvider {
    private boolean lastActiveState = false;

    private ItemStack maltedGrainStack = ItemStack.EMPTY;
    private ItemStack waterBucketStack = ItemStack.EMPTY;
    private ItemStack outputStack = ItemStack.EMPTY;
    private int mashingProgress = 0;
    private long lastGameTime = -1L;
    private BeerQuality quality;

    public MashTunBlockEntity(BlockPos pos, BlockState state) {
        super(BeerBlockEntities.MASH_TUN.get(), pos, state);
        createItemHandler();
    }

    private void createItemHandler() {
        itemHandler = new ItemStackHandler(3) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                syncInputsFromHandler();
            }

            @Override
            public int getSlotLimit(int slot) {
                return slot == 2 ? 64 : 16;
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                if (slot == 0) {
                    return stack.getItem() == BeerItems.MALTED_BARLEY.get() ||
                           stack.getItem() == BeerItems.MALTED_WHEAT.get() ||
                           stack.getItem() == BeerItems.MALTED_RYE.get();
                }
                return slot == 1 && stack.getItem() == Items.WATER_BUCKET;
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot == 2) return super.extractItem(slot, amount, simulate);
                if ((slot == 0 || slot == 1) && mashingProgress == 0) return super.extractItem(slot, amount, simulate);
                return ItemStack.EMPTY;
            }
        };
    }

    private void syncInputsFromHandler() {
        if (isWritingHandler()) return;
        ItemStack handlerGrain = itemHandler.getStackInSlot(0);
        ItemStack handlerWater = itemHandler.getStackInSlot(1);

        if (!handlerGrain.isEmpty() && !ItemStack.isSameItemSameTags(maltedGrainStack, handlerGrain)) {
            maltedGrainStack = handlerGrain.copy();

            // Extract quality from NBT
            CompoundTag tag = handlerGrain.getTag();
            if (tag != null && tag.contains("Quality")) {
                try { quality = BeerQuality.valueOf(tag.getString("Quality")); }
                catch (IllegalArgumentException e) { quality = BeerQuality.POOR; }
            } else {
                quality = BeerQuality.POOR;
            }

            mashingProgress = 0;
        } else if (handlerGrain.isEmpty()) {
            maltedGrainStack = ItemStack.EMPTY;
            quality = null;
            mashingProgress = 0;
        } else {
            maltedGrainStack = handlerGrain.copy();
        }

        if (!handlerWater.isEmpty() && !ItemStack.isSameItemSameTags(waterBucketStack, handlerWater)) {
            waterBucketStack = handlerWater.copy();
        } else if (handlerWater.isEmpty()) {
            waterBucketStack = ItemStack.EMPTY;
        } else {
            waterBucketStack = handlerWater.copy();
        }
        outputStack = itemHandler.getStackInSlot(2).copy();
    }

    private void syncToHandler() {
        writeHandler(() -> {
            itemHandler.setStackInSlot(0, maltedGrainStack.copy());
            itemHandler.setStackInSlot(1, waterBucketStack.copy());
            itemHandler.setStackInSlot(2, outputStack.copy());
        });
    }

    public int getMashingProgressValue() {
        return mashingProgress;
    }

    public int getTotalMashingTime() {
        return 800; // 40 seconds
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

        if (!maltedGrainStack.isEmpty() && waterBucketStack.is(Items.WATER_BUCKET) && outputStack.isEmpty()) {
            int totalTime = getTotalMashingTime();
            int prevProgress = mashingProgress;
            mashingProgress = Math.min(mashingProgress + (int) ticksPassed, totalTime);

            if (mashingProgress >= totalTime) {
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                // Mashing complete: Malted Grain + Water → Wort
                ItemStack wortBucket = new ItemStack(BeerItems.WORT_BUCKET.get(), 1);

                // Quality upgrade: can improve by 1 level (max GOOD)
                BeerQuality outputQuality = quality;
                if (outputQuality != null && outputQuality.getLevel() < BeerQuality.GOOD.getLevel()) {
                    outputQuality = (BeerQuality) outputQuality.upgrade();
                }

                // Store quality in NBT
                if (outputQuality != null) {
                    CompoundTag tag = wortBucket.getOrCreateTag();
                    tag.putString("Quality", outputQuality.name());
                }

                outputStack = wortBucket;
                maltedGrainStack.shrink(1);
                waterBucketStack.shrink(1);

                // Return empty bucket
                if (waterBucketStack.isEmpty()) {
                    waterBucketStack = new ItemStack(Items.BUCKET);
                }

                mashingProgress = 0;
                changed = true;
            }

            if (mashingProgress / 20 > prevProgress / 20) changed = true;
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
        return !maltedGrainStack.isEmpty() && waterBucketStack.is(Items.WATER_BUCKET) && outputStack.isEmpty();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!maltedGrainStack.isEmpty()) tag.put("MaltedGrain", maltedGrainStack.save(new CompoundTag()));
        if (!waterBucketStack.isEmpty()) tag.put("WaterBucket", waterBucketStack.save(new CompoundTag()));
        if (!outputStack.isEmpty()) tag.put("Output", outputStack.save(new CompoundTag()));
        tag.putInt("Progress", mashingProgress);
        tag.putLong("LastGameTime", lastGameTime);
        if (quality != null) tag.putString("Quality", quality.name());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (itemHandler == null) createItemHandler();
        maltedGrainStack = tag.contains("MaltedGrain") ? ItemStack.of(tag.getCompound("MaltedGrain")) : ItemStack.EMPTY;
        waterBucketStack = tag.contains("WaterBucket") ? ItemStack.of(tag.getCompound("WaterBucket")) : ItemStack.EMPTY;
        outputStack = tag.contains("Output") ? ItemStack.of(tag.getCompound("Output")) : ItemStack.EMPTY;
        mashingProgress = tag.getInt("Progress");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
        if (tag.contains("Quality")) {
            try { quality = BeerQuality.valueOf(tag.getString("Quality")); }
            catch (IllegalArgumentException e) { quality = BeerQuality.POOR; }
        }
        syncToHandler();
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.schedulemc.mash_tun");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player p) {
        return new MashTunMenu(id, inv, this);
    }
}
