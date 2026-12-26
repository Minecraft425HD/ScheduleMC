package de.rolandsw.schedulemc.tobacco.blockentity;

import de.rolandsw.schedulemc.tobacco.TobaccoQuality;
import de.rolandsw.schedulemc.tobacco.TobaccoType;
import de.rolandsw.schedulemc.tobacco.items.DriedTobaccoLeafItem;
import de.rolandsw.schedulemc.tobacco.items.FermentedTobaccoLeafItem;
import de.rolandsw.schedulemc.utility.IUtilityConsumer;
import de.rolandsw.schedulemc.utility.UtilityEventHandler;
import de.rolandsw.schedulemc.production.blockentity.AbstractItemHandlerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;

/**
 * Basisklasse für Fermentierungsfässer (Small/Medium/Big).
 * Kapazität und Fermentierungszeit werden per Supplier konfiguriert,
 * sodass keine gesonderten Subklassen pro Größe nötig sind.
 */
public class AbstractFermentationBarrelBlockEntity extends AbstractItemHandlerBlockEntity implements IUtilityConsumer {
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractFermentationBarrelBlockEntity.class);

    private final Supplier<Integer> capacitySupplier;
    private final Supplier<Integer> fermentationTimeSupplier;

    private boolean lastActiveState = false;
    private long lastGameTime = -1L;

    private ItemStack[] inputs;
    private ItemStack[] outputs;
    private int[] fermentationProgress;
    private TobaccoType[] tobaccoTypes;
    private TobaccoQuality[] qualities;

    public AbstractFermentationBarrelBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                                  Supplier<Integer> capacitySupplier,
                                                  Supplier<Integer> fermentationTimeSupplier) {
        super(type, pos, state);
        this.capacitySupplier = capacitySupplier;
        this.fermentationTimeSupplier = fermentationTimeSupplier;
        initArrays();  // NOPMD
        createItemHandler();  // NOPMD
    }

    protected int getCapacity() {
        return capacitySupplier.get();
    }

    public int getCapacityValue() {
        return getCapacity();
    }

    protected int getFermentationTime() {
        return fermentationTimeSupplier.get();
    }

    private void initArrays() {
        int capacity = getCapacity();
        inputs = new ItemStack[capacity];
        outputs = new ItemStack[capacity];
        fermentationProgress = new int[capacity];
        tobaccoTypes = new TobaccoType[capacity];
        qualities = new TobaccoQuality[capacity];
        for (int i = 0; i < capacity; i++) {
            inputs[i] = ItemStack.EMPTY;
            outputs[i] = ItemStack.EMPTY;
            fermentationProgress[i] = 0;
        }
    }

    private void createItemHandler() {
        this.itemHandler = new ItemStackHandler(2) {
            @Override
            public @NotNull ItemStack getStackInSlot(int slot) {
                if (slot == 0) {
                    ItemStack firstInput = getFirstInputStack();
                    if (firstInput.isEmpty()) return ItemStack.EMPTY;
                    ItemStack preview = firstInput.copy();
                    preview.setCount(countMatching(inputs, firstInput));
                    return preview;
                }
                if (slot == 1) {
                    ItemStack firstOutput = getFirstOutputStack();
                    if (firstOutput.isEmpty()) return ItemStack.EMPTY;
                    ItemStack preview = firstOutput.copy();
                    preview.setCount(countMatching(outputs, firstOutput));
                    return preview;
                }
                return ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int slot) {
                return slot == 0 ? getCapacity() : 64;
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return slot == 0 && stack.getItem() instanceof DriedTobaccoLeafItem;
            }

            /** Menus place items with this method; without it they would vanish from the barrel. */
            @Override
            public void setStackInSlot(int slot, @NotNull ItemStack stack) {
                ItemStack current = getStackInSlot(slot);
                if (!current.isEmpty() && !ItemStack.isSameItemSameTags(current, stack)) {
                    extractItem(slot, current.getCount(), false);
                    current = ItemStack.EMPTY;
                }
                int difference = stack.getCount() - current.getCount();
                if (difference > 0 && slot == 0) {
                    ItemStack added = stack.copy();
                    added.setCount(difference);
                    insertItem(slot, added, false);
                } else if (difference < 0) {
                    extractItem(slot, -difference, false);
                }
            }

            @Override
            public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                if (slot != 0 || stack.isEmpty() || !(stack.getItem() instanceof DriedTobaccoLeafItem)) {
                    return stack;
                }

                int canInsert = Math.min(stack.getCount(), Math.max(0, getCapacity() - getInputCount()));
                if (canInsert <= 0) return stack;

                if (!simulate) {
                    for (int i = 0; i < canInsert; i++) {
                        if (!addDriedLeaves(stack)) break;
                    }
                    if (level != null) {
                        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    }
                }

                ItemStack remainder = stack.copy();
                remainder.shrink(canInsert);
                return remainder;
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (amount <= 0) {
                    return ItemStack.EMPTY;
                }

                if (slot == 0) {
                    return extractInputLeaves(amount, simulate);
                }
                if (slot == 1) {
                    return extractFermentedLeaves(amount, simulate);
                }
                return ItemStack.EMPTY;
            }
        };
    }

    /** Wie viele Faecher genau diese Sorte enthalten; gemischte Sorten werden nacheinander entnommen. */
    private static int countMatching(ItemStack[] stacks, ItemStack sample) {
        int count = 0;
        for (ItemStack stack : stacks) {
            if (ItemStack.isSameItemSameTags(stack, sample)) {
                count++;
            }
        }
        return count;
    }

    private ItemStack getFirstInputStack() {
        for (ItemStack input : inputs) {
            if (!input.isEmpty()) {
                return input;
            }
        }
        return ItemStack.EMPTY;
    }

    private ItemStack getFirstOutputStack() {
        for (ItemStack output : outputs) {
            if (!output.isEmpty()) {
                return output;
            }
        }
        return ItemStack.EMPTY;
    }

    private ItemStack extractInputLeaves(int amount, boolean simulate) {
        ItemStack firstInput = getFirstInputStack();
        if (firstInput.isEmpty()) return ItemStack.EMPTY;

        int extractCount = Math.min(amount, countMatching(inputs, firstInput));
        ItemStack result = firstInput.copy();
        result.setCount(extractCount);

        if (!simulate) {
            int remaining = extractCount;
            for (int i = 0; i < getCapacity() && remaining > 0; i++) {
                if (ItemStack.isSameItemSameTags(inputs[i], firstInput)) {
                    inputs[i] = ItemStack.EMPTY;
                    fermentationProgress[i] = 0;
                    tobaccoTypes[i] = null;
                    qualities[i] = null;
                    remaining--;
                }
            }
            setChanged();
            if (level != null) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }

        return result;
    }

    private ItemStack extractFermentedLeaves(int amount, boolean simulate) {
        ItemStack firstOutput = getFirstOutputStack();
        if (firstOutput.isEmpty()) return ItemStack.EMPTY;

        int extractCount = Math.min(amount, countMatching(outputs, firstOutput));
        ItemStack result = firstOutput.copy();
        result.setCount(extractCount);

        if (!simulate) {
            int remaining = extractCount;
            for (int i = 0; i < getCapacity() && remaining > 0; i++) {
                if (ItemStack.isSameItemSameTags(outputs[i], firstOutput)) {
                    outputs[i] = ItemStack.EMPTY;
                    inputs[i] = ItemStack.EMPTY;
                    fermentationProgress[i] = 0;
                    tobaccoTypes[i] = null;
                    qualities[i] = null;
                    remaining--;
                }
            }
            setChanged();
            if (level != null) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }

        return result;
    }

    public boolean addDriedLeaves(ItemStack stack) {
        if (!(stack.getItem() instanceof DriedTobaccoLeafItem)) {
            return false;
        }

        // Finde leeren Slot
        for (int i = 0; i < getCapacity(); i++) {
            if (inputs[i].isEmpty() && outputs[i].isEmpty()) {
                inputs[i] = stack.copy();
                inputs[i].setCount(1);
                tobaccoTypes[i] = DriedTobaccoLeafItem.getType(stack);
                qualities[i] = DriedTobaccoLeafItem.getQuality(stack);
                fermentationProgress[i] = 0;
                setChanged();
                return true;
            }
        }
        return false;
    }

    public boolean isFull() {
        for (int i = 0; i < getCapacity(); i++) {
            if (inputs[i].isEmpty() && outputs[i].isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public boolean hasInput() {
        for (int i = 0; i < getCapacity(); i++) {
            if (!inputs[i].isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public boolean hasOutput() {
        for (int i = 0; i < getCapacity(); i++) {
            if (!outputs[i].isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public int getInputCount() {
        int count = 0;
        for (int i = 0; i < getCapacity(); i++) {
            if (!inputs[i].isEmpty()) count++;
        }
        return count;
    }

    public int getOutputCount() {
        int count = 0;
        for (int i = 0; i < getCapacity(); i++) {
            if (!outputs[i].isEmpty()) count++;
        }
        return count;
    }

    public float getAverageFermentationPercentage() {
        int activeSlots = 0;
        float totalProgress = 0;

        for (int i = 0; i < getCapacity(); i++) {
            if (!inputs[i].isEmpty()) {
                activeSlots++;
                totalProgress += (float) fermentationProgress[i] / getFermentationTime();
            }
        }

        return activeSlots > 0 ? totalProgress / activeSlots : 0;
    }

    public void tick() {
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

        boolean changed = false;

        for (int i = 0; i < getCapacity(); i++) {
            if (!inputs[i].isEmpty() && outputs[i].isEmpty()) {
                int prevProgress = fermentationProgress[i];
                fermentationProgress[i] += (int) ticksPassed;

                if (fermentationProgress[i] >= getFermentationTime()) {
                    TobaccoQuality finalQuality = calculateFinalQuality(qualities[i]);
                    outputs[i] = FermentedTobaccoLeafItem.create(tobaccoTypes[i], finalQuality, 1);
                    inputs[i] = ItemStack.EMPTY;
                    changed = true;
                } else if (fermentationProgress[i] / 100 > prevProgress / 100) {
                    changed = true;
                }
            }
        }

        if (changed) {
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
        // Aktiv wenn mindestens ein Slot Input hat und noch nicht fertig ist (Output leer)
        for (int i = 0; i < getCapacity(); i++) {
            if (!inputs[i].isEmpty() && outputs[i].isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private TobaccoQuality calculateFinalQuality(TobaccoQuality quality) {
        if (quality == TobaccoQuality.LEGENDARY) {
            return quality;
        }

        // 30% Chance auf Upgrade
        if (level != null && level.random.nextFloat() < 0.3f) {
            return quality.upgrade();
        }

        return quality;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);

        int capacity = getCapacity();
        tag.putInt("Capacity", capacity);

        for (int i = 0; i < capacity; i++) {
            if (!inputs[i].isEmpty()) {
                CompoundTag inputTag = new CompoundTag();
                inputs[i].save(inputTag);
                tag.put("Input" + i, inputTag);
            }

            if (!outputs[i].isEmpty()) {
                CompoundTag outputTag = new CompoundTag();
                outputs[i].save(outputTag);
                tag.put("Output" + i, outputTag);
            }

            tag.putInt("Progress" + i, fermentationProgress[i]);

            if (tobaccoTypes[i] != null) {
                tag.putString("Type" + i, tobaccoTypes[i].name());
            }
            if (qualities[i] != null) {
                tag.putString("Quality" + i, qualities[i].name());
            }
        }
        tag.putLong("LastGameTime", lastGameTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);

        // Initialisiere Arrays wenn nötig
        if (inputs == null) {
            initArrays();
        }

        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;

        int savedCapacity = tag.contains("Capacity") ? tag.getInt("Capacity") : getCapacity();

        for (int i = 0; i < Math.min(savedCapacity, getCapacity()); i++) {
            inputs[i] = tag.contains("Input" + i) ? ItemStack.of(tag.getCompound("Input" + i)) : ItemStack.EMPTY;
            outputs[i] = tag.contains("Output" + i) ? ItemStack.of(tag.getCompound("Output" + i)) : ItemStack.EMPTY;
            fermentationProgress[i] = tag.getInt("Progress" + i);

            if (tag.contains("Type" + i)) {
                try { tobaccoTypes[i] = TobaccoType.valueOf(tag.getString("Type" + i)); }
                catch (IllegalArgumentException exception) {
                    LOGGER.warn("Invalid TobaccoType '{}' in AbstractFermentationBarrelBlockEntity at {} (slot {})", tag.getString("Type" + i), getBlockPos(), i, exception);
                }
            }
            if (tag.contains("Quality" + i)) {
                try { qualities[i] = TobaccoQuality.valueOf(tag.getString("Quality" + i)); }
                catch (IllegalArgumentException exception) {
                    LOGGER.warn("Invalid TobaccoQuality '{}' in AbstractFermentationBarrelBlockEntity at {} (slot {})", tag.getString("Quality" + i), getBlockPos(), i, exception);
                }
            }
        }
    }

}
