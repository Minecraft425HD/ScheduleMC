package de.rolandsw.schedulemc.lsd.blockentity;

import de.rolandsw.schedulemc.production.machine.FedMachine;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import de.rolandsw.schedulemc.lsd.BlotterDesign;
import de.rolandsw.schedulemc.lsd.LSDDosage;
import de.rolandsw.schedulemc.lsd.items.BlotterItem;
import de.rolandsw.schedulemc.lsd.items.BlotterPaperItem;
import de.rolandsw.schedulemc.lsd.items.LSDSolutionItem;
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
 * Perforations-Presse - Vierter und letzter Schritt der LSD-Herstellung
 * Träufelt LSD-Lösung auf Blotter-Papier und stanzt in Tabs
 */
public class PerforationPressBlockEntity extends BlockEntity implements IUtilityConsumer, FedMachine, de.rolandsw.schedulemc.production.ContentHolder {

    private static final int PRESS_TIME = 100; // 5 Sekunden pro Batch
    private static final int TABS_PER_PAPER = 9; // 9 Tabs pro Blotter-Papier (3x3)
    private static final int MAX_TABS = 64; // ein Stapel Blotter

    private boolean lastActiveState = false;
    private ItemStack lsdSolution = ItemStack.EMPTY;
    private int blotterPaperCount = 0;
    private BlotterDesign selectedDesign = BlotterDesign.SKULL;
    private int pressProgress = 0;
    private ItemStack outputItem = ItemStack.EMPTY;
    private boolean isPressing = false;
    private long lastGameTime = -1L;

    public PerforationPressBlockEntity(BlockPos pos, BlockState state) {
        super(LSDBlockEntities.PERFORATION_PRESS.get(), pos, state);
    }

    /**
     * Fügt LSD-Lösung hinzu
     */
    public boolean addLSDSolution(ItemStack stack) {
        if (!(stack.getItem() instanceof LSDSolutionItem)) return false;
        if (!lsdSolution.isEmpty()) return false;

        lsdSolution = stack.copy();
        lsdSolution.setCount(1);
        setChanged();
        return true;
    }

    /**
     * Fügt Blotter-Papier hinzu
     */
    public boolean addBlotterPaper(ItemStack stack) {
        if (!(stack.getItem() instanceof BlotterPaperItem)) return false;
        if (blotterPaperCount >= 16) return false;

        blotterPaperCount = Math.min(blotterPaperCount + 1, 16);
        setChanged();
        return true;
    }

    /**
     * Wechselt zum nächsten Design
     */
    public void cycleDesign() {
        int next = (selectedDesign.ordinal() + 1) % BlotterDesign.values().length;
        selectedDesign = BlotterDesign.values()[next];
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /**
     * Startet Pressvorgang
     */
    public boolean startPressing() {
        if (lsdSolution.isEmpty() || blotterPaperCount <= 0 || isPressing || !outputItem.isEmpty()) {
            return false;
        }

        int charges = LSDSolutionItem.getCharges(lsdSolution);
        if (charges <= 0) return false;

        isPressing = true;
        pressProgress = 0;
        setChanged();
        return true;
    }

    /**
     * Extrahiert fertige Blotter
     */
    public ItemStack extractOutput() {
        if (outputItem.isEmpty()) return ItemStack.EMPTY;

        ItemStack result = outputItem.copy();
        outputItem = ItemStack.EMPTY;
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

        if (isPressing) {
            int prevProgress = pressProgress;
            pressProgress = (int) Math.min((long) pressProgress + ticksPassed, PRESS_TIME);

            if (pressProgress >= PRESS_TIME) {
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                // Pressen abgeschlossen
                LSDDosage dosage = LSDSolutionItem.getDosage(lsdSolution);
                int micrograms = LSDSolutionItem.getMicrograms(lsdSolution);
                int charges = LSDSolutionItem.getCharges(lsdSolution);

                // Berechne wie viele Blotter wir machen können
                int possibleFromPaper = blotterPaperCount * TABS_PER_PAPER;
                int possibleFromCharges = charges;
                // mehr als ein Stapel wuerde beim Speichern verloren gehen
                int actualTabs = Math.min(Math.min(possibleFromPaper, possibleFromCharges), MAX_TABS);

                // Verbrauche Ressourcen
                int paperUsed = (int) Math.ceil((double) actualTabs / TABS_PER_PAPER);
                blotterPaperCount -= paperUsed;

                int chargesUsed = actualTabs;
                int remainingCharges = charges - chargesUsed;

                if (remainingCharges > 0) {
                    LSDSolutionItem.setCharges(lsdSolution, remainingCharges);
                } else {
                    lsdSolution = ItemStack.EMPTY;
                }

                // Erstelle Output
                outputItem = BlotterItem.create(dosage, micrograms, selectedDesign, actualTabs);

                isPressing = false;
                pressProgress = 0;

                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            } else if (pressProgress / 20 > prevProgress / 20) {
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }

        // Utility-Status nur bei Änderung melden
        boolean currentActive = isActivelyConsuming();
        if (currentActive != lastActiveState) {
            lastActiveState = currentActive;
            UtilityEventHandler.reportBlockEntityActivity(this, currentActive);
        }
    }

    // Getter
    public boolean isPressing() { return isPressing; }
    public boolean hasOutput() { return !outputItem.isEmpty(); }
    public boolean hasSolution() { return !lsdSolution.isEmpty(); }
    public boolean hasPaper() { return blotterPaperCount > 0; }
    public int getBlotterPaperCount() { return blotterPaperCount; }
    public BlotterDesign getSelectedDesign() { return selectedDesign; }
    public float getProgress() { return (float) pressProgress / PRESS_TIME; }

    public int getExpectedTabs() {
        if (lsdSolution.isEmpty() || blotterPaperCount <= 0) return 0;
        int fromPaper = blotterPaperCount * TABS_PER_PAPER;
        int fromCharges = LSDSolutionItem.getCharges(lsdSolution);
        return Math.min(Math.min(fromPaper, fromCharges), MAX_TABS);
    }

    @Override
    public boolean isActivelyConsuming() {
        return isPressing;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!lsdSolution.isEmpty()) {
            CompoundTag solutionTag = new CompoundTag();
            lsdSolution.save(solutionTag);
            tag.put("LSDSolution", solutionTag);
        }
        tag.putInt("BlotterPaper", blotterPaperCount);
        tag.putString("Design", selectedDesign.name());
        tag.putInt("Progress", pressProgress);
        tag.putBoolean("Pressing", isPressing);
        tag.putLong("LastGameTime", lastGameTime);
        if (!outputItem.isEmpty()) {
            CompoundTag outputTag = new CompoundTag();
            outputItem.save(outputTag);
            tag.put("Output", outputTag);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        lsdSolution = tag.contains("LSDSolution") ? ItemStack.of(tag.getCompound("LSDSolution")) : ItemStack.EMPTY;
        blotterPaperCount = tag.getInt("BlotterPaper");
        if (tag.contains("Design")) {
            try {
                selectedDesign = BlotterDesign.valueOf(tag.getString("Design"));
            } catch (IllegalArgumentException e) {
                selectedDesign = BlotterDesign.SKULL;
            }
        }
        pressProgress = tag.getInt("Progress");
        isPressing = tag.getBoolean("Pressing");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
        outputItem = tag.contains("Output") ? ItemStack.of(tag.getCompound("Output")) : ItemStack.EMPTY;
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
        contents.add(lsdSolution);
        contents.add(FedMachine.stack(de.rolandsw.schedulemc.lsd.items.LSDItems.BLOTTER_PAPER.get(), blotterPaperCount));
        contents.add(outputItem);
        lsdSolution = ItemStack.EMPTY;
        blotterPaperCount = 0;
        outputItem = ItemStack.EMPTY;
        isPressing = false;
        contents.removeIf(ItemStack::isEmpty);
        setChanged();
        return contents;
    }

    @Override
    public List<FedMachine.Input> inputs() {
        return List.of(
            new FedMachine.Input("gui.machine.slot.solution",
                s -> s.getItem() instanceof de.rolandsw.schedulemc.lsd.items.LSDSolutionItem,
                (carried, player, onlyOne) -> {
                    if (addLSDSolution(carried) && !player.isCreative()) {
                        carried.shrink(1);
                    }
                    return carried;
                }, () -> lsdSolution.copy()),
            new FedMachine.Input("gui.machine.slot.paper", s -> s.getItem() instanceof de.rolandsw.schedulemc.lsd.items.BlotterPaperItem,
                FedMachine.units(this::addBlotterPaper),
                () -> FedMachine.stack(de.rolandsw.schedulemc.lsd.items.LSDItems.BLOTTER_PAPER.get(), blotterPaperCount)));
    }

    @Override
    public ItemStack shownOutput() {
        return outputItem.copy();
    }

    @Override
    public ItemStack takeOutput() {
        return extractOutput();
    }

    @Override
    public int[] values() {
        return new int[]{FedMachine.permille(getProgress()), selectedDesign.ordinal(),
            hasSolution() && hasPaper() && !isPressing() && !hasOutput() ? 1 : 0, getExpectedTabs(), isPressing() ? 1 : 0};
    }

    @Override
    public List<Component> lines(int[] values) {
        return List.of(FedMachine.progressLine(values),
            Component.translatable("gui.machine.expected_tabs", values[3]));
    }

    @Override
    public List<FedMachine.Action> actions(int[] values) {
        String design = de.rolandsw.schedulemc.lsd.BlotterDesign.values()[values[1]].getColoredName().getString();
        return List.of(
            new FedMachine.Action(Component.translatable("gui.machine.action.design", design), values[4] == 0),
            new FedMachine.Action(Component.translatable("gui.machine.action.press"), values[2] == 1));
    }

    @Override
    public void runAction(int id, ServerPlayer player) {
        if (id == 0 && !isPressing()) {
            cycleDesign();
        } else if (id == 1) {
            startPressing();
        }
    }
}
