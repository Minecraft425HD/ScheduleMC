package de.rolandsw.schedulemc.coca.blockentity;

import de.rolandsw.schedulemc.coca.CocaType;
import de.rolandsw.schedulemc.coca.items.CocaineItem;
import de.rolandsw.schedulemc.coca.items.CocaPasteItem;
import de.rolandsw.schedulemc.production.ProductionSize;
import de.rolandsw.schedulemc.tobacco.TobaccoQuality;
import de.rolandsw.schedulemc.utility.IUtilityConsumer;
import de.rolandsw.schedulemc.utility.UtilityEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;

public abstract class AbstractRefineryBlockEntity extends BlockEntity implements IUtilityConsumer, de.rolandsw.schedulemc.production.ContentHolder {

    private boolean lastActiveState = false;
    private long pausedSince = -1L;

    private ItemStack[] inputs;
    private ItemStack[] outputs;
    private long[] slotStartTime;
    private CocaType[] cocaTypes;
    private TobaccoQuality[] qualities;
    private int fuelLevel = 0;

    protected final ProductionSize size;

    protected AbstractRefineryBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        this(type, pos, state, null);
    }

    protected AbstractRefineryBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, ProductionSize size) {
        super(type, pos, state);
        this.size = size;
        initArrays();  // NOPMD
    }

    public int getCapacity() {
        return size != null ? size.getCapacity() : getDefaultCapacity();
    }

    protected int getDefaultCapacity() {
        return 6;
    }

    protected abstract int getRefineryTime();

    public int getMaxFuel() {
        return size != null ? size.getMaxFuel() : getDefaultMaxFuel();
    }

    protected int getDefaultMaxFuel() {
        return 500;
    }

    protected int getFuelPerPaste() {
        return 50;
    }

    protected double getQualityUpgradeChance() {
        return 0.2;
    }

    private void initArrays() {
        int capacity = getCapacity();
        inputs = new ItemStack[capacity];
        outputs = new ItemStack[capacity];
        slotStartTime = new long[capacity];
        cocaTypes = new CocaType[capacity];
        qualities = new TobaccoQuality[capacity];
        for (int i = 0; i < capacity; i++) {
            inputs[i] = ItemStack.EMPTY;
            outputs[i] = ItemStack.EMPTY;
            slotStartTime[i] = -1L;
        }
    }

    public boolean addPaste(ItemStack stack) {
        if (!(stack.getItem() instanceof CocaPasteItem)) {
            return false;
        }

        for (int i = 0; i < getCapacity(); i++) {
            if (inputs[i].isEmpty() && outputs[i].isEmpty()) {
                inputs[i] = stack.copy();
                inputs[i].setCount(1);
                cocaTypes[i] = CocaPasteItem.getType(stack);
                qualities[i] = CocaPasteItem.getQuality(stack);
                slotStartTime[i] = -1L;
                setChanged();
                return true;
            }
        }
        return false;
    }

    /** Entnimmt nur Ausgaben gleicher Sorte und Qualitaet, hoechstens einen Stapel. */
    public ItemStack extractAllCocaine() {
        ItemStack result = ItemStack.EMPTY;
        for (int i = 0; i < getCapacity(); i++) {
            if (!fitsInto(result, outputs[i])) continue;
            if (result.isEmpty()) result = outputs[i].copy();
            else result.grow(outputs[i].getCount());
            outputs[i] = ItemStack.EMPTY;
            inputs[i] = ItemStack.EMPTY;
            slotStartTime[i] = -1L;
            cocaTypes[i] = null;
            qualities[i] = null;
        }

        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
        return result;
    }

    private static boolean fitsInto(ItemStack group, ItemStack next) {
        if (next.isEmpty()) return false;
        return group.isEmpty() || (ItemStack.isSameItemSameTags(group, next)
            && group.getCount() + next.getCount() <= group.getMaxStackSize());
    }

    @Override
    public java.util.List<ItemStack> drainContents() {
        java.util.List<ItemStack> contents = new java.util.ArrayList<>();
        for (int i = 0; i < getCapacity(); i++) {
            if (!inputs[i].isEmpty()) contents.add(inputs[i]);
            if (!outputs[i].isEmpty()) contents.add(outputs[i]);
            inputs[i] = ItemStack.EMPTY;
            outputs[i] = ItemStack.EMPTY;
            slotStartTime[i] = -1L;
        }
        setChanged();
        return contents;
    }

    public void addFuel(int amount) {
        fuelLevel = Math.min(fuelLevel + amount, getMaxFuel());
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    public int getFuelLevel() {
        return fuelLevel;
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

    public ItemStack getInputDisplayItem() {
        for (int i = 0; i < getCapacity(); i++) {
            if (!inputs[i].isEmpty()) {
                ItemStack display = inputs[i].copy();
                display.setCount(getInputCount());
                return display;
            }
        }
        return ItemStack.EMPTY;
    }

    public ItemStack getOutputDisplayItem() {
        ItemStack result = ItemStack.EMPTY;
        for (int i = 0; i < getCapacity(); i++) {
            if (!fitsInto(result, outputs[i])) continue;
            if (result.isEmpty()) result = outputs[i].copy();
            else result.grow(outputs[i].getCount());
        }
        return result;
    }

    public float getAverageRefineryPercentage() {
        if (level == null) return 0;
        int activeSlots = 0;
        float totalProgress = 0;

        for (int i = 0; i < getCapacity(); i++) {
            if (!inputs[i].isEmpty() && outputs[i].isEmpty()) {
                activeSlots++;
                if (slotStartTime[i] >= 0) {
                    long elapsed = level.getDayTime() - slotStartTime[i];
                    totalProgress += Math.min(1.0f, (float) elapsed / getRefineryTime());
                }
            }
        }

        return activeSlots > 0 ? totalProgress / activeSlots : 0;
    }

    public void tick() {
        if (level == null || level.isClientSide) return;
        if (!PlotUtilityManager.areUtilitiesEnabled(getBlockPos())) {
            if (pausedSince < 0) pausedSince = level.getDayTime();
            return;
        }
        if (pausedSince >= 0) { // Ausfallzeit zaehlt nicht
            long pause = level.getDayTime() - pausedSince;
            for (int i = 0; i < getCapacity(); i++) {
                if (slotStartTime[i] >= 0) slotStartTime[i] += pause;
            }
            pausedSince = -1L;
        }

        boolean changed = false;

        for (int i = 0; i < getCapacity(); i++) {
            if (!inputs[i].isEmpty() && outputs[i].isEmpty()) {
                if (slotStartTime[i] < 0) {
                    if (fuelLevel < getFuelPerPaste()) continue;
                    fuelLevel -= getFuelPerPaste();
                    slotStartTime[i] = level.getDayTime();
                    changed = true;
                }
                slotStartTime[i] -= de.rolandsw.schedulemc.gang.GangEffects.bonusTicks(worldPosition);
                long elapsed = level.getDayTime() - slotStartTime[i];
                if (elapsed >= getRefineryTime()) {
                    de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                    TobaccoQuality finalQuality = calculateFinalQuality(qualities[i]);
                    outputs[i] = CocaineItem.create(cocaTypes[i], finalQuality, 1);
                    inputs[i] = ItemStack.EMPTY;
                    slotStartTime[i] = -1L;
                    changed = true;
                } else if (elapsed % 20 == 0) {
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
        for (int i = 0; i < getCapacity(); i++) {
            if (!inputs[i].isEmpty() && outputs[i].isEmpty()) {
                if (slotStartTime[i] >= 0 || fuelLevel >= getFuelPerPaste()) {
                    return true;
                }
            }
        }
        return false;
    }

    private TobaccoQuality calculateFinalQuality(TobaccoQuality quality) {
        TobaccoQuality effectiveQuality = quality == null ? TobaccoQuality.POOR : quality;

        if (effectiveQuality == TobaccoQuality.LEGENDARY) {
            return effectiveQuality;
        }

        if (level != null && level.random.nextFloat() < getQualityUpgradeChance()) {
            return effectiveQuality.upgrade();
        }

        return effectiveQuality;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);

        int capacity = getCapacity();
        tag.putInt("Capacity", capacity);
        tag.putInt("FuelLevel", fuelLevel);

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

            tag.putLong("StartTime" + i, slotStartTime[i]);

            if (cocaTypes[i] != null) {
                tag.putString("Type" + i, cocaTypes[i].name());
            }
            if (qualities[i] != null) {
                tag.putString("Quality" + i, qualities[i].name());
            }
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);

        if (inputs == null) {
            initArrays();
        }

        fuelLevel = tag.getInt("FuelLevel");
        int savedCapacity = tag.contains("Capacity") ? tag.getInt("Capacity") : getCapacity();

        for (int i = 0; i < Math.min(savedCapacity, getCapacity()); i++) {
            inputs[i] = tag.contains("Input" + i) ? ItemStack.of(tag.getCompound("Input" + i)) : ItemStack.EMPTY;
            outputs[i] = tag.contains("Output" + i) ? ItemStack.of(tag.getCompound("Output" + i)) : ItemStack.EMPTY;
            slotStartTime[i] = tag.contains("StartTime" + i) ? tag.getLong("StartTime" + i) : -1L;

            if (tag.contains("Type" + i)) {
                try { cocaTypes[i] = CocaType.valueOf(tag.getString("Type" + i)); }
                catch (IllegalArgumentException ex) { cocaTypes[i] = null; }
            }
            if (tag.contains("Quality" + i)) {
                try { qualities[i] = TobaccoQuality.valueOf(tag.getString("Quality" + i)); }
                catch (IllegalArgumentException ex) { qualities[i] = null; }
            }
        }
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }
}
