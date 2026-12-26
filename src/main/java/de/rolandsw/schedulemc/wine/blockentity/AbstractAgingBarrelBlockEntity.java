package de.rolandsw.schedulemc.wine.blockentity;

import de.rolandsw.schedulemc.production.blockentity.AbstractItemHandlerBlockEntity;
import de.rolandsw.schedulemc.utility.IUtilityConsumer;
import de.rolandsw.schedulemc.wine.WineAgeLevel;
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

public abstract class AbstractAgingBarrelBlockEntity extends AbstractItemHandlerBlockEntity implements IUtilityConsumer {
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractAgingBarrelBlockEntity.class);
    private ItemStack storedWine = ItemStack.EMPTY;
    private int agingTicks = 0;
    private long lastGameTime = -1L;
    private WineType wineType;
    private WineQuality quality;

    protected AbstractAgingBarrelBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        createItemHandler();  // NOPMD
    }

    protected abstract int getCapacity();

    private void createItemHandler() {
        int maxItems = getCapacity();
        itemHandler = new ItemStackHandler(2) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                syncInputFromHandler();
            }
            @Override public int getSlotLimit(int slot) { return slot == 0 ? maxItems : 64; }
            @Override public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return slot == 0 && stack.getItem() == WineItems.YOUNG_WINE.get();
            }
        };
    }

    private void syncInputFromHandler() {
        if (isWritingHandler()) return;
        ItemStack handlerInput = itemHandler.getStackInSlot(0);
        if (!handlerInput.isEmpty() && !ItemStack.isSameItemSameTags(storedWine, handlerInput)) {
            storedWine = handlerInput.copy();
            CompoundTag tag = handlerInput.getTag();
            if (tag != null) {
                if (tag.contains("WineType")) {
                    try { wineType = WineType.valueOf(tag.getString("WineType")); }
                    catch (IllegalArgumentException exception) {
                        LOGGER.warn("Invalid WineType '{}' while syncing barrel input at {}", tag.getString("WineType"), getBlockPos(), exception);
                    }
                }
                if (tag.contains("Quality")) {
                    try { quality = WineQuality.valueOf(tag.getString("Quality")); }
                    catch (IllegalArgumentException e) { quality = WineQuality.POOR; }
                }
            }
            agingTicks = tag != null ? tag.getInt("AgingTicks") : 0;
        } else if (handlerInput.isEmpty()) {
            storedWine = ItemStack.EMPTY;
            wineType = null;
            quality = null;
            agingTicks = 0;
        } else {
            storedWine = handlerInput.copy();
        }
    }

    public int getAgingTicks() { return agingTicks; }
    public WineAgeLevel getCurrentAgeLevel() { return WineAgeLevel.determineAgeLevel(agingTicks); }

    public void tick() {
        if (level != null && !level.isClientSide) syncInputFromHandler();
        if (level == null || level.isClientSide) return;
        if (!PlotUtilityManager.areUtilitiesEnabled(getBlockPos())) {
            lastGameTime = -1L; // ohne Versorgung nichts nachholen
            return;
        }

        long now = level.getDayTime();
        long ticksPassed = de.rolandsw.schedulemc.gang.GangEffects.scaleTicks(worldPosition,
                (lastGameTime < 0) ? 1L : Math.max(0L, now - lastGameTime));
        lastGameTime = now;
        if (ticksPassed == 0) return;

        if (!storedWine.isEmpty()) {
            int prevTicks = agingTicks;
            agingTicks += (int) ticksPassed;
            if (agingTicks / 100 > prevTicks / 100) {
                CompoundTag wineTag = storedWine.getOrCreateTag();
                wineTag.putInt("AgingTicks", agingTicks);
                wineTag.putString("AgeLevel", WineAgeLevel.determineAgeLevel(agingTicks).name());
                writeHandler(() -> itemHandler.setStackInSlot(0, storedWine.copy()));
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
    }

    @Override public boolean isActivelyConsuming() { return !storedWine.isEmpty(); }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!storedWine.isEmpty()) tag.put("StoredWine", storedWine.save(new CompoundTag()));
        tag.putInt("AgingTicks", agingTicks);
        if (wineType != null) tag.putString("WineType", wineType.name());
        if (quality != null) tag.putString("Quality", quality.name());
        tag.putLong("LastGameTime", lastGameTime);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        if (itemHandler == null) createItemHandler();
        storedWine = tag.contains("StoredWine") ? ItemStack.of(tag.getCompound("StoredWine")) : ItemStack.EMPTY;
        agingTicks = tag.getInt("AgingTicks");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
        if (tag.contains("WineType")) {
            try { wineType = WineType.valueOf(tag.getString("WineType")); }
            catch (IllegalArgumentException exception) {
                LOGGER.warn("Invalid WineType '{}' in aging barrel at {}", tag.getString("WineType"), getBlockPos(), exception);
            }
        }
        if (tag.contains("Quality")) {
            try { quality = WineQuality.valueOf(tag.getString("Quality")); }
            catch (IllegalArgumentException e) { quality = WineQuality.POOR; }
        }
        if (!storedWine.isEmpty()) itemHandler.setStackInSlot(0, storedWine.copy());
    }

}
