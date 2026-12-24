package de.rolandsw.schedulemc.meth.blockentity;

import de.rolandsw.schedulemc.production.machine.FedMachine;
import java.util.List;
import de.rolandsw.schedulemc.meth.MethQuality;
import de.rolandsw.schedulemc.meth.items.CrystalMethItem;
import de.rolandsw.schedulemc.meth.items.RawMethItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import de.rolandsw.schedulemc.utility.IUtilityConsumer;
import de.rolandsw.schedulemc.utility.UtilityEventHandler;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;

/**
 * Crystallizer - Dritter Schritt der Meth-Herstellung
 * Wandelt Roh-Meth in Kristall-Meth (feucht) um
 * Passiver Prozess - keine aktive Interaktion nötig
 */
public class CrystallizerBlockEntity extends BlockEntity implements IUtilityConsumer, FedMachine, de.rolandsw.schedulemc.production.ContentHolder {

    private boolean lastActiveState = false;
    private long lastGameTime = -1L;
    private static final int CRYSTALLIZATION_TIME = 800; // 40 Sekunden
    private static final int CAPACITY = 4; // Kann 4 Batches gleichzeitig verarbeiten

    private final ItemStack[] inputs = new ItemStack[CAPACITY];
    private final ItemStack[] outputs = new ItemStack[CAPACITY];
    private final int[] progress = new int[CAPACITY];
    private final MethQuality[] qualities = new MethQuality[CAPACITY];

    private boolean isActive = false;

    public CrystallizerBlockEntity(BlockPos pos, BlockState state) {
        super(MethBlockEntities.CRYSTALLIZER.get(), pos, state);
        initArrays();
    }

    private void initArrays() {
        for (int i = 0; i < CAPACITY; i++) {
            inputs[i] = ItemStack.EMPTY;
            outputs[i] = ItemStack.EMPTY;
            progress[i] = 0;
            qualities[i] = MethQuality.POOR;
        }
    }

    /**
     * Fügt Roh-Meth hinzu
     */
    public boolean addRawMeth(ItemStack stack) {
        if (!(stack.getItem() instanceof RawMethItem)) {
            return false;
        }

        for (int i = 0; i < CAPACITY; i++) {
            if (inputs[i].isEmpty() && outputs[i].isEmpty()) {
                inputs[i] = stack.copy();
                inputs[i].setCount(1);
                qualities[i] = RawMethItem.getQuality(stack);
                progress[i] = 0;
                setChanged();
                return true;
            }
        }
        return false;
    }

    /**
     * Extrahiert alle fertigen Kristalle
     */
    /** Entnimmt Ausgaben gleicher Qualitaet. */
    public ItemStack extractAllOutput() {
        ItemStack result = FedMachine.group(outputs, i -> {
            outputs[i] = ItemStack.EMPTY;
            inputs[i] = ItemStack.EMPTY;
            progress[i] = 0;
            qualities[i] = MethQuality.POOR;
        });

        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return result;
    }

    @Override
    public java.util.List<ItemStack> drainContents() {
        java.util.List<ItemStack> contents = new java.util.ArrayList<>();
        for (int i = 0; i < CAPACITY; i++) {
            ItemStack stack = outputs[i].isEmpty() ? inputs[i] : outputs[i];
            if (!stack.isEmpty()) contents.add(stack);
            inputs[i] = ItemStack.EMPTY;
            outputs[i] = ItemStack.EMPTY;
            progress[i] = 0;
        }
        setChanged();
        return contents;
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
        boolean anyActive = false;

        for (int i = 0; i < CAPACITY; i++) {
            if (!inputs[i].isEmpty() && outputs[i].isEmpty()) {
                anyActive = true;
                int prevProgress = progress[i];
                progress[i] += (int) ticksPassed;

                if (progress[i] >= CRYSTALLIZATION_TIME) {
                    de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                    // Kristallisation abgeschlossen
                    // Kleine Chance auf Qualitätsverbesserung
                    MethQuality finalQuality = qualities[i];
                    if (level.random.nextFloat() < 0.15) { // 15% Chance
                        finalQuality = finalQuality.upgrade();
                    }

                    outputs[i] = CrystalMethItem.create(finalQuality, 1);
                    changed = true;
                }

                if (progress[i] / 40 > prevProgress / 40) {
                    changed = true;
                }
            }
        }

        isActive = anyActive;

        if (changed) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        // Utility-Status nur bei Änderung melden
        boolean currentActive = isActivelyConsuming();
        if (currentActive != lastActiveState) {
            lastActiveState = currentActive;
            UtilityEventHandler.reportBlockEntityActivity(this, currentActive);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // GETTER
    // ═══════════════════════════════════════════════════════════

    public boolean isActive() {
        return isActive;
    }

    public boolean hasOutput() {
        for (int i = 0; i < CAPACITY; i++) {
            if (!outputs[i].isEmpty()) return true;
        }
        return false;
    }

    public boolean hasInput() {
        for (int i = 0; i < CAPACITY; i++) {
            if (!inputs[i].isEmpty()) return true;
        }
        return false;
    }

    public int getActiveSlots() {
        int count = 0;
        for (int i = 0; i < CAPACITY; i++) {
            if (!inputs[i].isEmpty() && outputs[i].isEmpty()) count++;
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

    public float getAverageProgress() {
        int activeSlots = 0;
        float totalProgress = 0;

        for (int i = 0; i < CAPACITY; i++) {
            if (!inputs[i].isEmpty() && outputs[i].isEmpty()) {
                activeSlots++;
                totalProgress += (float) progress[i] / CRYSTALLIZATION_TIME;
            }
        }

        return activeSlots > 0 ? totalProgress / activeSlots : 0;
    }

    @Override
    public boolean isActivelyConsuming() {
        return isActive;
    }

    // ═══════════════════════════════════════════════════════════
    // NBT
    // ═══════════════════════════════════════════════════════════

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);

        for (int i = 0; i < CAPACITY; i++) {
            if (!inputs[i].isEmpty()) {
                CompoundTag slotTag = new CompoundTag();
                inputs[i].save(slotTag);
                tag.put("Input" + i, slotTag);
            }
            if (!outputs[i].isEmpty()) {
                CompoundTag slotTag = new CompoundTag();
                outputs[i].save(slotTag);
                tag.put("Output" + i, slotTag);
            }
            tag.putInt("Progress" + i, progress[i]);
            tag.putString("Quality" + i, qualities[i].name());
        }
        tag.putBoolean("Active", isActive);
        tag.putLong("LastGameTime", lastGameTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);

        if (inputs == null) {
            initArrays();
        }

        for (int i = 0; i < CAPACITY; i++) {
            inputs[i] = tag.contains("Input" + i) ? ItemStack.of(tag.getCompound("Input" + i)) : ItemStack.EMPTY;
            outputs[i] = tag.contains("Output" + i) ? ItemStack.of(tag.getCompound("Output" + i)) : ItemStack.EMPTY;
            progress[i] = tag.getInt("Progress" + i);
            if (tag.contains("Quality" + i)) {
                try {
                    qualities[i] = MethQuality.valueOf(tag.getString("Quality" + i));
                } catch (IllegalArgumentException e) {
                    qualities[i] = MethQuality.POOR;
                }
            }
        }
        isActive = tag.getBoolean("Active");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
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

    // ── Bedienung ueber das Maschinenfenster ──

    @Override
    public List<FedMachine.Input> inputs() {
        return List.of(
            new FedMachine.Input("gui.machine.slot.raw_meth", s -> s.getItem() instanceof de.rolandsw.schedulemc.meth.items.RawMethItem,
                FedMachine.units(this::addRawMeth),
                () -> FedMachine.batches(pending())));
    }

    @Override
    public ItemStack shownOutput() {
        return FedMachine.group(outputs, i -> { });
    }

    @Override
    public ItemStack takeOutput() {
        return extractAllOutput();
    }

    @Override
    public int[] values() {
        return new int[]{FedMachine.permille(getAverageProgress())};
    }

    /** Batches that are still being processed. */
    private ItemStack[] pending() {
        ItemStack[] open = new ItemStack[inputs.length];
        for (int i = 0; i < inputs.length; i++) {
            open[i] = outputs[i].isEmpty() ? inputs[i] : ItemStack.EMPTY;
        }
        return open;
    }
}
