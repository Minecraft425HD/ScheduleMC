package de.rolandsw.schedulemc.mdma.blockentity;

import de.rolandsw.schedulemc.production.machine.FedMachine;
import java.util.List;
import de.rolandsw.schedulemc.mdma.MDMAQuality;
import de.rolandsw.schedulemc.mdma.items.MDMABaseItem;
import de.rolandsw.schedulemc.mdma.items.MDMACrystalItem;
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
 * Trocknungs-Ofen - Zweiter Schritt der MDMA-Herstellung
 * Trocknet MDMA-Base zu reinen Kristallen
 * Passiver Prozess
 */
public class DryingOvenBlockEntity extends BlockEntity implements IUtilityConsumer, FedMachine, de.rolandsw.schedulemc.production.ContentHolder {

    private boolean lastActiveState = false;
    private long lastGameTime = -1L;

    private static final int DRYING_TIME = 600; // 30 Sekunden
    private static final int CAPACITY = 8;

    private int inputCount = 0;
    private MDMAQuality inputQuality = MDMAQuality.POOR;
    private int dryingProgress = 0;
    private int outputCount = 0;
    private boolean isActive = false;

    public DryingOvenBlockEntity(BlockPos pos, BlockState state) {
        super(MDMABlockEntities.DRYING_OVEN.get(), pos, state);
    }

    public boolean addMDMABase(ItemStack stack) {
        if (!(stack.getItem() instanceof MDMABaseItem)) return false;
        if (inputCount >= CAPACITY || outputCount > 0) return false;

        if (inputCount > 0 && inputQuality != MDMABaseItem.getQuality(stack)) return false;

        inputQuality = MDMABaseItem.getQuality(stack);

        dryingProgress = dryingProgress * inputCount / (inputCount + 1);

        inputCount = Math.min(inputCount + 1, CAPACITY);
        if (dryingProgress == 0) isActive = true;
        setChanged();
        return true;
    }

    public ItemStack extractOutput() {
        if (outputCount <= 0) return ItemStack.EMPTY;

        ItemStack result = MDMACrystalItem.create(inputQuality, outputCount);
        outputCount = 0;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return result;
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

        if (inputCount > 0 && outputCount == 0) {
            isActive = true;  // NOPMD
            int prevProgress = dryingProgress;
            dryingProgress = Math.min(dryingProgress + (int) ticksPassed, DRYING_TIME);

            if (dryingProgress >= DRYING_TIME) {
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                outputCount = inputCount;
                inputCount = 0;
                dryingProgress = 0;
                isActive = false;

                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            } else if (dryingProgress / 40 > prevProgress / 40) {
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        } else {
            isActive = false;
        }

        // Utility-Status nur bei Änderung melden
        boolean currentActive = isActivelyConsuming();
        if (currentActive != lastActiveState) {
            lastActiveState = currentActive;
            UtilityEventHandler.reportBlockEntityActivity(this, currentActive);
        }
    }

    // Getter
    public boolean isActive() { return isActive; }
    public boolean hasOutput() { return outputCount > 0; }
    public int getInputCount() { return inputCount; }
    public int getOutputCount() { return outputCount; }
    public float getProgress() { return (float) dryingProgress / DRYING_TIME; }

    @Override
    public boolean isActivelyConsuming() {
        return isActive;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Input", inputCount);
        tag.putString("Quality", inputQuality.name());
        tag.putInt("Progress", dryingProgress);
        tag.putInt("Output", outputCount);
        tag.putBoolean("Active", isActive);
        tag.putLong("LastGameTime", lastGameTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inputCount = tag.getInt("Input");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
        if (tag.contains("Quality")) {
            try {
                inputQuality = MDMAQuality.valueOf(tag.getString("Quality"));
            } catch (IllegalArgumentException e) {
                inputQuality = MDMAQuality.POOR;
            }
        }
        dryingProgress = tag.getInt("Progress");
        outputCount = tag.getInt("Output");
        isActive = tag.getBoolean("Active");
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
    public java.util.List<ItemStack> drainContents() {
        java.util.List<ItemStack> contents = new java.util.ArrayList<>();
        if (inputCount > 0) contents.add(de.rolandsw.schedulemc.mdma.items.MDMABaseItem.create(inputQuality, inputCount));
        contents.add(shownOutput());
        inputCount = 0;
        outputCount = 0;
        dryingProgress = 0;
        contents.removeIf(ItemStack::isEmpty);
        setChanged();
        return contents;
    }

    @Override
    public List<FedMachine.Input> inputs() {
        return List.of(
            new FedMachine.Input("gui.machine.slot.base", s -> s.getItem() instanceof de.rolandsw.schedulemc.mdma.items.MDMABaseItem,
                FedMachine.units(this::addMDMABase),
                () -> inputCount > 0 ? de.rolandsw.schedulemc.mdma.items.MDMABaseItem.create(inputQuality, inputCount) : ItemStack.EMPTY));
    }

    @Override
    public ItemStack shownOutput() {
        return outputCount > 0 ? de.rolandsw.schedulemc.mdma.items.MDMACrystalItem.create(inputQuality, outputCount) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack takeOutput() {
        return extractOutput();
    }

    @Override
    public int[] values() {
        return new int[]{FedMachine.permille(getProgress())};
    }
}
