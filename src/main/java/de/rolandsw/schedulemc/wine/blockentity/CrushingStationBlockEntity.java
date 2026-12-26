package de.rolandsw.schedulemc.wine.blockentity;

import de.rolandsw.schedulemc.production.blockentity.AbstractItemHandlerBlockEntity;
import de.rolandsw.schedulemc.utility.IUtilityConsumer;
import de.rolandsw.schedulemc.utility.UtilityEventHandler;
import de.rolandsw.schedulemc.wine.WineQuality;
import de.rolandsw.schedulemc.wine.WineType;
import de.rolandsw.schedulemc.wine.items.GrapeItem;
import de.rolandsw.schedulemc.wine.items.WineItems;
import de.rolandsw.schedulemc.wine.menu.CrushingStationMenu;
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
 * Crushing Station - Zerdrückt Weintrauben zu Maische
 * 
 * Input: Weintrauben (beliebige Sorte)
 * Output: Maische (gleiche Sorte, erhält Quality)
 * Processing Time: 100 Ticks (5 Sekunden) pro Traube
 */
public class CrushingStationBlockEntity extends AbstractItemHandlerBlockEntity implements IUtilityConsumer, MenuProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger(CrushingStationBlockEntity.class);
    private boolean lastActiveState = false;
    
    private ItemStack inputStack = ItemStack.EMPTY;
    private ItemStack outputStack = ItemStack.EMPTY;
    private int crushingProgress = 0;
    private WineType wineType;
    private WineQuality quality;

    public CrushingStationBlockEntity(BlockPos pos, BlockState state) {
        super(WineBlockEntities.CRUSHING_STATION.get(), pos, state);
        createItemHandler();
    }

    private void createItemHandler() {
        itemHandler = new ItemStackHandler(2) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                syncInputFromHandler();
            }

            @Override
            public int getSlotLimit(int slot) {
                return slot == 0 ? 64 : 64;
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return slot == 0 && stack.getItem() instanceof GrapeItem;
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot == 1) return super.extractItem(slot, amount, simulate);
                if (slot == 0 && crushingProgress == 0) return super.extractItem(slot, amount, simulate);
                return ItemStack.EMPTY;
            }
        };
    }

    private void syncInputFromHandler() {
        if (isWritingHandler()) return;
        ItemStack handlerInput = itemHandler.getStackInSlot(0);
        if (!handlerInput.isEmpty() && !ItemStack.isSameItemSameTags(inputStack, handlerInput)) {
            inputStack = handlerInput.copy();
            if (handlerInput.getItem() instanceof GrapeItem grapeItem) {
                wineType = grapeItem.getWineType();
                quality = GrapeItem.getQuality(handlerInput);
            }
            crushingProgress = 0;
        } else if (handlerInput.isEmpty()) {
            inputStack = ItemStack.EMPTY;
            wineType = null;
            quality = null;
            crushingProgress = 0;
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

    public int getCrushingProgressValue() {
        return crushingProgress;
    }

    public int getTotalCrushingTime() {
        return 100 * Math.max(1, inputStack.getCount());
    }

    public void tick() {
        if (level != null && !level.isClientSide) syncInputFromHandler();
        if (level == null || level.isClientSide) return;
        if (!PlotUtilityManager.areUtilitiesEnabled(getBlockPos())) return;

        boolean changed = false;

        if (!inputStack.isEmpty() && outputStack.isEmpty()) {
            int totalTime = getTotalCrushingTime();
            crushingProgress = Math.min(crushingProgress + de.rolandsw.schedulemc.gang.GangEffects.scaleStep(worldPosition), totalTime);

            if (crushingProgress >= totalTime) {
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                // Guard against corrupt state: wineType must be set
                if (wineType == null) {
                    crushingProgress = 0;
                    inputStack = ItemStack.EMPTY;
                    syncToHandler();
                    setChanged();
                    return;
                }
                // Crushing complete: Grapes → Mash
                ItemStack mash = switch (wineType) {
                    case RIESLING -> new ItemStack(WineItems.RIESLING_MASH.get(), inputStack.getCount());
                    case PINOT_NOIR -> new ItemStack(WineItems.PINOT_NOIR_MASH.get(), inputStack.getCount());
                    case CHARDONNAY -> new ItemStack(WineItems.CHARDONNAY_MASH.get(), inputStack.getCount());
                    case MERLOT -> new ItemStack(WineItems.MERLOT_MASH.get(), inputStack.getCount());
                };

                // Store quality in NBT
                if (mash != null && quality != null) {
                    CompoundTag tag = mash.getOrCreateTag();
                    tag.putString("Quality", quality.name());
                }

                outputStack = mash;
                inputStack = ItemStack.EMPTY;
                crushingProgress = 0;
                changed = true;
            }

            if (crushingProgress % 20 == 0) changed = true;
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
        tag.putInt("Progress", crushingProgress);
        if (wineType != null) tag.putString("WineType", wineType.name());
        if (quality != null) tag.putString("Quality", quality.name());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (itemHandler == null) createItemHandler();
        inputStack = tag.contains("Input") ? ItemStack.of(tag.getCompound("Input")) : ItemStack.EMPTY;
        outputStack = tag.contains("Output") ? ItemStack.of(tag.getCompound("Output")) : ItemStack.EMPTY;
        crushingProgress = tag.getInt("Progress");
        if (tag.contains("WineType")) {
            try { wineType = WineType.valueOf(tag.getString("WineType")); }
            catch (IllegalArgumentException exception) {
                LOGGER.warn("Invalid WineType '{}' in crushing station at {}", tag.getString("WineType"), getBlockPos(), exception);
            }
        }
        if (tag.contains("Quality")) {
            try { quality = WineQuality.valueOf(tag.getString("Quality")); }
            catch (IllegalArgumentException e) { quality = WineQuality.POOR; }
        }
        syncToHandler();
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.schedulemc.crushing_station");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player p) {
        return new CrushingStationMenu(id, inv, this);
    }
}
