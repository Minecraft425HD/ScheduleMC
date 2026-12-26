package de.rolandsw.schedulemc.mdma.blockentity;

import de.rolandsw.schedulemc.production.machine.FedMachine;
import java.util.List;
import de.rolandsw.schedulemc.mdma.MDMAQuality;
import de.rolandsw.schedulemc.mdma.items.MDMABaseItem;
import de.rolandsw.schedulemc.mdma.items.SafroleItem;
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
 * Reaktions-Kessel - Erster Schritt der MDMA-Herstellung
 * Synthetisiert Safrol zu MDMA-Base
 * Passiver Prozess - keine aktive Interaktion nötig
 */
public class ReactionKettleBlockEntity extends BlockEntity implements IUtilityConsumer, FedMachine, de.rolandsw.schedulemc.production.ContentHolder {

    private boolean lastActiveState = false;
    private long lastGameTime = -1L;

    private static final int SYNTHESIS_TIME = 1000; // 50 Sekunden
    private static final int CAPACITY = 8;

    private int safroleCount = 0;
    private int synthesisProgress = 0;
    private int outputCount = 0;
    private MDMAQuality outputQuality = MDMAQuality.POOR;
    private boolean isActive = false;

    public ReactionKettleBlockEntity(BlockPos pos, BlockState state) {
        super(MDMABlockEntities.REACTION_KETTLE.get(), pos, state);
    }

    public boolean addSafrole(ItemStack stack) {
        if (!(stack.getItem() instanceof SafroleItem)) return false;
        if (safroleCount >= CAPACITY || outputCount > 0) return false;

        synthesisProgress = synthesisProgress * safroleCount / (safroleCount + 1);

        safroleCount = Math.min(safroleCount + 1, CAPACITY);
        if (synthesisProgress == 0) isActive = true;
        setChanged();
        return true;
    }

    public ItemStack extractOutput() {
        if (outputCount <= 0) return ItemStack.EMPTY;

        ItemStack result = MDMABaseItem.create(outputQuality, outputCount);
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

        if (safroleCount > 0 && outputCount == 0) {
            isActive = true;  // NOPMD
            int prevProgress = synthesisProgress;
            synthesisProgress = Math.min(synthesisProgress + (int) ticksPassed, SYNTHESIS_TIME);

            if (synthesisProgress >= SYNTHESIS_TIME) {
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                // Synthese abgeschlossen - Qualität basiert auf Menge
                double qualityChance = safroleCount >= 6 ? 0.4 : (safroleCount >= 4 ? 0.25 : 0.1);
                if (level.random.nextFloat() < qualityChance) {
                    outputQuality = MDMAQuality.GOOD;
                } else {
                    outputQuality = MDMAQuality.POOR;
                }

                outputCount = safroleCount;
                safroleCount = 0;
                synthesisProgress = 0;
                isActive = false;

                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            } else if (synthesisProgress / 40 > prevProgress / 40) {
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
    public int getSafroleCount() { return safroleCount; }
    public int getOutputCount() { return outputCount; }
    public float getProgress() { return (float) synthesisProgress / SYNTHESIS_TIME; }

    @Override
    public boolean isActivelyConsuming() {
        return isActive;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Safrole", safroleCount);
        tag.putInt("Progress", synthesisProgress);
        tag.putInt("Output", outputCount);
        tag.putString("Quality", outputQuality.name());
        tag.putBoolean("Active", isActive);
        tag.putLong("LastGameTime", lastGameTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        safroleCount = tag.getInt("Safrole");
        synthesisProgress = tag.getInt("Progress");
        outputCount = tag.getInt("Output");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
        if (tag.contains("Quality")) {
            try {
                outputQuality = MDMAQuality.valueOf(tag.getString("Quality"));
            } catch (IllegalArgumentException e) {
                outputQuality = MDMAQuality.POOR;
            }
        }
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
        contents.add(FedMachine.stack(de.rolandsw.schedulemc.mdma.items.MDMAItems.SAFROLE.get(), safroleCount));
        contents.add(shownOutput());
        safroleCount = 0;
        outputCount = 0;
        synthesisProgress = 0;
        contents.removeIf(ItemStack::isEmpty);
        setChanged();
        return contents;
    }

    @Override
    public List<FedMachine.Input> inputs() {
        return List.of(
            new FedMachine.Input("gui.machine.slot.safrole", s -> s.getItem() instanceof de.rolandsw.schedulemc.mdma.items.SafroleItem,
                FedMachine.units(this::addSafrole),
                () -> FedMachine.stack(de.rolandsw.schedulemc.mdma.items.MDMAItems.SAFROLE.get(), safroleCount)));
    }

    @Override
    public ItemStack shownOutput() {
        return outputCount > 0 ? de.rolandsw.schedulemc.mdma.items.MDMABaseItem.create(outputQuality, outputCount) : ItemStack.EMPTY;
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
