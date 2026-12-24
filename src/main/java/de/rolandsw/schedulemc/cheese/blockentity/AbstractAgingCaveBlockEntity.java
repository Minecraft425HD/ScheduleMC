package de.rolandsw.schedulemc.cheese.blockentity;

import de.rolandsw.schedulemc.cheese.CheeseAgeLevel;
import de.rolandsw.schedulemc.cheese.CheeseQuality;
import de.rolandsw.schedulemc.cheese.CheeseType;
import de.rolandsw.schedulemc.cheese.items.CheeseItems;
import de.rolandsw.schedulemc.cheese.items.CheeseWheelItem;
import de.rolandsw.schedulemc.production.blockentity.AbstractItemHandlerBlockEntity;
import de.rolandsw.schedulemc.utility.IUtilityConsumer;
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
 * Abstrakte Basis für Aging Caves (Reifekeller)
 * Lagert Käselaibe und lässt sie passiv reifen
 */
public abstract class AbstractAgingCaveBlockEntity extends AbstractItemHandlerBlockEntity implements IUtilityConsumer {
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractAgingCaveBlockEntity.class);
    private ItemStack storedCheese = ItemStack.EMPTY;
    private int agingTicks = 0;
    private long lastGameTime = -1L;
    private CheeseType cheeseType;
    private CheeseQuality quality;
    private double weightKg;

    protected AbstractAgingCaveBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        createItemHandler();  // NOPMD
    }

    /**
     * Kapazität: Anzahl der Käselaibe
     */
    protected abstract int getCapacity();

    /**
     * Alterungs-Geschwindigkeits-Multiplikator
     * 1.0 = normal, 1.2 = 20% schneller, etc.
     */
    protected abstract double getAgingSpeedMultiplier();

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
                return slot == 0 ? maxItems : 1;
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return slot == 0 && stack.getItem() == CheeseItems.CHEESE_WHEEL.get();
            }
        };
    }

    private void syncInputFromHandler() {
        if (isWritingHandler()) return;
        ItemStack handlerInput = itemHandler.getStackInSlot(0);
        if (!handlerInput.isEmpty() && !ItemStack.isSameItemSameTags(storedCheese, handlerInput)) {
            storedCheese = handlerInput.copy();
            CompoundTag tag = handlerInput.getTag();
            if (tag != null) {
                if (tag.contains("CheeseType")) {
                    try { cheeseType = CheeseType.valueOf(tag.getString("CheeseType")); }
                    catch (IllegalArgumentException exception) {
                        LOGGER.warn("Invalid CheeseType '{}' in AbstractAgingCaveBlockEntity at {}", tag.getString("CheeseType"), getBlockPos(), exception);
                    }
                }
                if (tag.contains("Quality")) {
                    try { quality = CheeseQuality.valueOf(tag.getString("Quality")); }
                    catch (IllegalArgumentException e) { quality = CheeseQuality.POOR; }
                }
                if (tag.contains("WeightKg")) weightKg = tag.getDouble("WeightKg");
                if (tag.contains("AgingTicks")) agingTicks = tag.getInt("AgingTicks");
                else agingTicks = 0;
            }
        } else if (handlerInput.isEmpty()) {
            storedCheese = ItemStack.EMPTY;
            cheeseType = null;
            quality = null;
            weightKg = 0;
            agingTicks = 0;
        } else {
            storedCheese = handlerInput.copy();
        }
    }

    public int getAgingTicks() {
        return agingTicks;
    }

    public CheeseAgeLevel getCurrentAgeLevel() {
        return CheeseAgeLevel.determineAgeLevel(agingTicks);
    }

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

        if (!storedCheese.isEmpty()) {
            int prevAgingTicks = agingTicks;
            agingTicks += (int) Math.ceil(ticksPassed * getAgingSpeedMultiplier());

            // Update the stored cheese wheel's aging ticks
            CheeseWheelItem.setAgingTicks(storedCheese, agingTicks);
            itemHandler.setStackInSlot(0, storedCheese.copy());

            if (agingTicks / 100 > prevAgingTicks / 100) {
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
    }

    @Override
    public boolean isActivelyConsuming() {
        return !storedCheese.isEmpty();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!storedCheese.isEmpty()) tag.put("StoredCheese", storedCheese.save(new CompoundTag()));
        tag.putInt("AgingTicks", agingTicks);
        if (cheeseType != null) tag.putString("CheeseType", cheeseType.name());
        if (quality != null) tag.putString("Quality", quality.name());
        tag.putDouble("WeightKg", weightKg);
        tag.putLong("LastGameTime", lastGameTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (itemHandler == null) createItemHandler();
        storedCheese = tag.contains("StoredCheese") ? ItemStack.of(tag.getCompound("StoredCheese")) : ItemStack.EMPTY;
        agingTicks = tag.getInt("AgingTicks");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
        if (tag.contains("CheeseType")) {
            try { cheeseType = CheeseType.valueOf(tag.getString("CheeseType")); }
            catch (IllegalArgumentException exception) {
                LOGGER.warn("Invalid CheeseType '{}' in AbstractAgingCaveBlockEntity at {}", tag.getString("CheeseType"), getBlockPos(), exception);
            }
        }
        if (tag.contains("Quality")) {
            try { quality = CheeseQuality.valueOf(tag.getString("Quality")); }
            catch (IllegalArgumentException e) { quality = CheeseQuality.POOR; }
        }
        weightKg = tag.getDouble("WeightKg");
        if (!storedCheese.isEmpty()) itemHandler.setStackInSlot(0, storedCheese.copy());
    }

}
