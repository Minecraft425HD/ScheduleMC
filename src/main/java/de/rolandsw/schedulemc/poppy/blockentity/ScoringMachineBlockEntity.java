package de.rolandsw.schedulemc.poppy.blockentity;

import de.rolandsw.schedulemc.poppy.PoppyType;
import de.rolandsw.schedulemc.poppy.items.PoppyPodItem;
import de.rolandsw.schedulemc.poppy.items.RawOpiumItem;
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
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;

/**
 * ScoringMachine - ritzt Mohnkapseln automatisch zu Rohopium
 * Benötigt Redstone-Signal als Strom
 */
public class ScoringMachineBlockEntity extends BlockEntity implements IUtilityConsumer, de.rolandsw.schedulemc.production.ContentHolder {

    private boolean lastActiveState = false;
    private static final int CAPACITY = 8;
    private static final int PROCESS_TIME = 6000; // 5 Minuten

    private final ItemStack[] inputs = new ItemStack[CAPACITY];
    private final ItemStack[] outputs = new ItemStack[CAPACITY];
    private final int[] progress = new int[CAPACITY];
    private long lastGameTime = -1L;
    private final PoppyType[] types = new PoppyType[CAPACITY];
    private final TobaccoQuality[] qualities = new TobaccoQuality[CAPACITY];

    public ScoringMachineBlockEntity(BlockPos pos, BlockState state) {
        super(PoppyBlockEntities.SCORING_MACHINE.get(), pos, state);
        initArrays();
    }

    private void initArrays() {
        for (int i = 0; i < CAPACITY; i++) {
            inputs[i] = ItemStack.EMPTY;
            outputs[i] = ItemStack.EMPTY;
            progress[i] = 0;
        }
    }

    public int getCapacity() {
        return CAPACITY;
    }

    public boolean addPod(ItemStack stack) {
        if (!(stack.getItem() instanceof PoppyPodItem)) {
            return false;
        }

        for (int i = 0; i < CAPACITY; i++) {
            if (inputs[i].isEmpty() && outputs[i].isEmpty()) {
                inputs[i] = stack.copy();
                inputs[i].setCount(1);
                types[i] = PoppyPodItem.getType(stack);
                qualities[i] = PoppyPodItem.getQuality(stack);
                progress[i] = 0;
                setChanged();
                return true;
            }
        }
        return false;
    }

    /** Entnimmt nur Ausgaben gleicher Sorte und Qualitaet, hoechstens einen Stapel. */
    public ItemStack extractAllOpium() {
        ItemStack result = ItemStack.EMPTY;
        for (int i = 0; i < CAPACITY; i++) {
            if (!fitsInto(result, outputs[i])) continue;
            if (result.isEmpty()) result = outputs[i].copy();
            else result.grow(outputs[i].getCount());
            outputs[i] = ItemStack.EMPTY;
            inputs[i] = ItemStack.EMPTY;
            progress[i] = 0;
            types[i] = null;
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
        for (int i = 0; i < CAPACITY; i++) {
            if (!inputs[i].isEmpty()) contents.add(inputs[i]);
            if (!outputs[i].isEmpty()) contents.add(outputs[i]);
            inputs[i] = ItemStack.EMPTY;
            outputs[i] = ItemStack.EMPTY;
            progress[i] = 0;
        }
        setChanged();
        return contents;
    }

    public boolean isFull() {
        for (int i = 0; i < CAPACITY; i++) {
            if (inputs[i].isEmpty() && outputs[i].isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public boolean hasInput() {
        for (int i = 0; i < CAPACITY; i++) {
            if (!inputs[i].isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public boolean hasOutput() {
        for (int i = 0; i < CAPACITY; i++) {
            if (!outputs[i].isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public int getInputCount() {
        int count = 0;
        for (int i = 0; i < CAPACITY; i++) {
            if (!inputs[i].isEmpty()) count++;
        }
        return count;
    }

    public int getOutputCount() {
        int count = 0;
        for (int i = 0; i < CAPACITY; i++) {
            if (!outputs[i].isEmpty()) count++;
        }
        return count;
    }

    public ItemStack getInputDisplayItem() {
        int count = 0;
        ItemStack template = null;
        for (int i = 0; i < CAPACITY; i++) {
            if (!inputs[i].isEmpty()) {
                if (template == null) template = inputs[i].copy();
                count++;
            }
        }
        if (template == null) return ItemStack.EMPTY;
        template.setCount(count);
        return template;
    }

    public ItemStack getOutputDisplayItem() {
        ItemStack result = ItemStack.EMPTY;
        for (int i = 0; i < CAPACITY; i++) {
            if (!fitsInto(result, outputs[i])) continue;
            if (result.isEmpty()) result = outputs[i].copy();
            else result.grow(outputs[i].getCount());
        }
        return result;
    }

    public float getAverageProgress() {
        int activeSlots = 0;
        float totalProgress = 0;

        for (int i = 0; i < CAPACITY; i++) {
            if (!inputs[i].isEmpty()) {
                activeSlots++;
                totalProgress += (float) progress[i] / PROCESS_TIME;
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

        if (!level.hasNeighborSignal(worldPosition) || ticksPassed == 0) {
            boolean currentActive = isActivelyConsuming();
            if (currentActive != lastActiveState) {
                lastActiveState = currentActive;
                UtilityEventHandler.reportBlockEntityActivity(this, currentActive);
            }
            return;
        }

        boolean changed = false;

        for (int i = 0; i < CAPACITY; i++) {
            if (!inputs[i].isEmpty() && outputs[i].isEmpty()) {
                progress[i] = (int) Math.min((long) progress[i] + ticksPassed, PROCESS_TIME);

                if (progress[i] >= PROCESS_TIME) {
                    de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                    TobaccoQuality quality = qualities[i] != null ? qualities[i] : TobaccoQuality.POOR;
                    int yield = switch (quality) {
                        case POOR -> 1;
                        case GOOD -> 2;
                        case VERY_GOOD -> 2;
                        case LEGENDARY -> 3;
                    };
                    outputs[i] = RawOpiumItem.create(types[i], quality, yield);
                    inputs[i] = ItemStack.EMPTY;
                    progress[i] = 0;
                    changed = true;
                }
            }
        }

        if (changed) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }

        boolean currentActive = isActivelyConsuming();
        if (currentActive != lastActiveState) {
            lastActiveState = currentActive;
            UtilityEventHandler.reportBlockEntityActivity(this, currentActive);
        }
    }

    @Override
    public boolean isActivelyConsuming() {
        if (level == null) return false;

        // Aktiv wenn Redstone-Signal vorhanden und Inputs zu verarbeiten sind
        boolean hasPower = level.hasNeighborSignal(worldPosition);
        if (!hasPower) return false;

        for (int i = 0; i < CAPACITY; i++) {
            if (!inputs[i].isEmpty() && outputs[i].isEmpty()) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("LastGameTime", lastGameTime);

        for (int i = 0; i < CAPACITY; i++) {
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
            tag.putInt("Progress" + i, progress[i]);
            if (types[i] != null) {
                tag.putString("Type" + i, types[i].name());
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
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;

        for (int i = 0; i < CAPACITY; i++) {
            inputs[i] = tag.contains("Input" + i) ? ItemStack.of(tag.getCompound("Input" + i)) : ItemStack.EMPTY;
            outputs[i] = tag.contains("Output" + i) ? ItemStack.of(tag.getCompound("Output" + i)) : ItemStack.EMPTY;
            progress[i] = tag.getInt("Progress" + i);

            if (tag.contains("Type" + i)) {
                try { types[i] = PoppyType.valueOf(tag.getString("Type" + i)); }
                catch (IllegalArgumentException e) { types[i] = PoppyType.AFGHAN; }
            }
            if (tag.contains("Quality" + i)) {
                try { qualities[i] = TobaccoQuality.valueOf(tag.getString("Quality" + i)); }
                catch (IllegalArgumentException e) { qualities[i] = TobaccoQuality.POOR; }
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
