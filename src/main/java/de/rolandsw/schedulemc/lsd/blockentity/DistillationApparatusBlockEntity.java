package de.rolandsw.schedulemc.lsd.blockentity;

import de.rolandsw.schedulemc.production.machine.FedMachine;
import java.util.List;
import de.rolandsw.schedulemc.lsd.items.ErgotCultureItem;
import de.rolandsw.schedulemc.lsd.items.LSDItems;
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
 * Destillations-Apparat - Zweiter Schritt der LSD-Herstellung
 * Destilliert Ergot-Kultur zu reiner Lysergsäure
 */
public class DistillationApparatusBlockEntity extends BlockEntity implements IUtilityConsumer, FedMachine, de.rolandsw.schedulemc.production.ContentHolder {

    private static final int DISTILLATION_TIME = 800; // 40 Sekunden
    private static final int CAPACITY = 4;

    private boolean lastActiveState = false;
    private int ergotCount = 0;
    private int distillationProgress = 0;
    private int outputCount = 0;
    private boolean isActive = false;
    private long lastGameTime = -1L;

    public DistillationApparatusBlockEntity(BlockPos pos, BlockState state) {
        super(LSDBlockEntities.DISTILLATION_APPARATUS.get(), pos, state);
    }

    /**
     * Fügt Ergot-Kultur hinzu
     */
    public boolean addErgotCulture(ItemStack stack) {
        if (!(stack.getItem() instanceof ErgotCultureItem)) return false;
        if (ergotCount >= CAPACITY) return false;
        if (outputCount > 0) return false;

        distillationProgress = distillationProgress * ergotCount / (ergotCount + 1); // Nachlegen verlaengert anteilig

        ergotCount = Math.min(ergotCount + 1, CAPACITY);
        if (distillationProgress == 0) {
            isActive = true;
        }
        setChanged();
        return true;
    }

    /**
     * Extrahiert Lysergsäure
     */
    public ItemStack extractOutput() {
        if (outputCount <= 0) return ItemStack.EMPTY;

        ItemStack result = new ItemStack(LSDItems.LYSERGIC_ACID.get(), outputCount);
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

        if (ergotCount > 0 && outputCount == 0) {
            isActive = true;  // NOPMD
            int prevProgress = distillationProgress;
            distillationProgress = (int) Math.min((long) distillationProgress + ticksPassed, DISTILLATION_TIME);

            if (distillationProgress >= DISTILLATION_TIME) {
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                // Destillation abgeschlossen - 2 Lysergsäure pro 1 Ergot-Kultur
                outputCount = ergotCount * 2;
                ergotCount = 0;
                distillationProgress = 0;
                isActive = false;

                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            } else if (distillationProgress / 40 > prevProgress / 40) {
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
    public int getErgotCount() { return ergotCount; }
    public int getOutputCount() { return outputCount; }
    public float getProgress() { return (float) distillationProgress / DISTILLATION_TIME; }

    @Override
    public boolean isActivelyConsuming() {
        return isActive;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Ergot", ergotCount);
        tag.putInt("Progress", distillationProgress);
        tag.putInt("Output", outputCount);
        tag.putBoolean("Active", isActive);
        tag.putLong("LastGameTime", lastGameTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ergotCount = tag.getInt("Ergot");
        distillationProgress = tag.getInt("Progress");
        outputCount = tag.getInt("Output");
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
    public java.util.List<ItemStack> drainContents() {
        java.util.List<ItemStack> contents = new java.util.ArrayList<>();
        contents.add(FedMachine.stack(LSDItems.ERGOT_CULTURE.get(), ergotCount));
        contents.add(FedMachine.stack(LSDItems.LYSERGIC_ACID.get(), outputCount));
        ergotCount = 0;
        outputCount = 0;
        distillationProgress = 0;
        contents.removeIf(ItemStack::isEmpty);
        setChanged();
        return contents;
    }

    @Override
    public List<FedMachine.Input> inputs() {
        return List.of(
            new FedMachine.Input("gui.machine.slot.culture", s -> s.getItem() instanceof de.rolandsw.schedulemc.lsd.items.ErgotCultureItem,
                FedMachine.units(this::addErgotCulture),
                () -> FedMachine.stack(de.rolandsw.schedulemc.lsd.items.LSDItems.ERGOT_CULTURE.get(), ergotCount)));
    }

    @Override
    public ItemStack shownOutput() {
        return FedMachine.stack(de.rolandsw.schedulemc.lsd.items.LSDItems.LYSERGIC_ACID.get(), outputCount);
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
