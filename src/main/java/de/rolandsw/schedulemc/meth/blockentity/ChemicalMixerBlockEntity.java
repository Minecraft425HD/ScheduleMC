package de.rolandsw.schedulemc.meth.blockentity;

import de.rolandsw.schedulemc.production.machine.FedMachine;
import java.util.List;
import de.rolandsw.schedulemc.meth.MethQuality;
import de.rolandsw.schedulemc.meth.items.EphedrineItem;
import de.rolandsw.schedulemc.meth.items.IodineItem;
import de.rolandsw.schedulemc.meth.items.MethPasteItem;
import de.rolandsw.schedulemc.meth.items.PseudoephedrineItem;
import de.rolandsw.schedulemc.meth.items.RedPhosphorusItem;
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
 * Chemie-Mixer - Erster Schritt der Meth-Herstellung
 * Kombiniert: Ephedrine/Pseudoephedrine + Roter Phosphor + Iodine → Meth-Paste
 */
public class ChemicalMixerBlockEntity extends BlockEntity implements IUtilityConsumer, FedMachine, de.rolandsw.schedulemc.production.ContentHolder {

    private boolean lastActiveState = false;
    private long lastGameTime = -1L;
    private static final int MIXING_TIME = 600; // 30 Sekunden (600 Ticks)
    private static final int CAPACITY = 4; // Kann 4 Batches gleichzeitig verarbeiten

    private final ItemStack[] ephedrineSlots = new ItemStack[CAPACITY];
    private final ItemStack[] phosphorusSlots = new ItemStack[CAPACITY];
    private final ItemStack[] iodineSlots = new ItemStack[CAPACITY];
    private final ItemStack[] outputSlots = new ItemStack[CAPACITY];

    private final int[] mixingProgress = new int[CAPACITY];
    private final boolean[] usedPseudoephedrine = new boolean[CAPACITY]; // Für Qualitätsbonus
    private boolean isActive = false;

    public ChemicalMixerBlockEntity(BlockPos pos, BlockState state) {
        super(MethBlockEntities.CHEMICAL_MIXER.get(), pos, state);
        initArrays();
    }

    private void initArrays() {
        for (int i = 0; i < CAPACITY; i++) {
            ephedrineSlots[i] = ItemStack.EMPTY;
            phosphorusSlots[i] = ItemStack.EMPTY;
            iodineSlots[i] = ItemStack.EMPTY;
            outputSlots[i] = ItemStack.EMPTY;
            mixingProgress[i] = 0;
            usedPseudoephedrine[i] = false;
        }
    }

    /**
     * Fügt Ephedrine oder Pseudoephedrine hinzu
     */
    public boolean addEphedrine(ItemStack stack) {
        if (!(stack.getItem() instanceof EphedrineItem) &&
            !(stack.getItem() instanceof PseudoephedrineItem)) {
            return false;
        }

        for (int i = 0; i < CAPACITY; i++) {
            if (ephedrineSlots[i].isEmpty() && outputSlots[i].isEmpty()) {
                ephedrineSlots[i] = stack.copy();
                ephedrineSlots[i].setCount(1);
                usedPseudoephedrine[i] = stack.getItem() instanceof PseudoephedrineItem;
                setChanged();
                return true;
            }
        }
        return false;
    }

    /**
     * Fügt Roten Phosphor hinzu
     */
    public boolean addPhosphorus(ItemStack stack) {
        if (!(stack.getItem() instanceof RedPhosphorusItem)) {
            return false;
        }

        for (int i = 0; i < CAPACITY; i++) {
            if (phosphorusSlots[i].isEmpty() && !ephedrineSlots[i].isEmpty() && outputSlots[i].isEmpty()) {
                phosphorusSlots[i] = stack.copy();
                phosphorusSlots[i].setCount(1);
                setChanged();
                return true;
            }
        }
        return false;
    }

    /**
     * Fügt Iodine hinzu
     */
    public boolean addIodine(ItemStack stack) {
        if (!(stack.getItem() instanceof IodineItem)) {
            return false;
        }

        for (int i = 0; i < CAPACITY; i++) {
            if (iodineSlots[i].isEmpty() && !phosphorusSlots[i].isEmpty() && outputSlots[i].isEmpty()) {
                iodineSlots[i] = stack.copy();
                iodineSlots[i].setCount(1);
                setChanged();
                return true;
            }
        }
        return false;
    }

    /**
     * Extrahiert alle fertigen Meth-Pasten
     */
    /** Entnimmt Ausgaben gleicher Qualitaet. */
    public ItemStack extractAllOutput() {
        ItemStack result = FedMachine.group(outputSlots, i -> {
            outputSlots[i] = ItemStack.EMPTY;
            ephedrineSlots[i] = ItemStack.EMPTY;
            phosphorusSlots[i] = ItemStack.EMPTY;
            iodineSlots[i] = ItemStack.EMPTY;
            mixingProgress[i] = 0;
            usedPseudoephedrine[i] = false;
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
        for (ItemStack[] slots : new ItemStack[][]{ephedrineSlots, phosphorusSlots, iodineSlots, outputSlots}) {
            for (int i = 0; i < CAPACITY; i++) {
                if (!slots[i].isEmpty()) contents.add(slots[i]);
                slots[i] = ItemStack.EMPTY;
            }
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
            // Prüfe ob alle Zutaten vorhanden sind
            if (!ephedrineSlots[i].isEmpty() && !phosphorusSlots[i].isEmpty() &&
                !iodineSlots[i].isEmpty() && outputSlots[i].isEmpty()) {

                anyActive = true;
                int prevProgress = mixingProgress[i];
                mixingProgress[i] += (int) ticksPassed;

                if (mixingProgress[i] >= MIXING_TIME) {
                    // Mischen abgeschlossen
                    MethQuality quality = calculateQuality(i);
                    outputSlots[i] = MethPasteItem.create(quality, 1);

                    // Verbrauche Zutaten und setze Progress zurück
                    ephedrineSlots[i] = ItemStack.EMPTY;
                    phosphorusSlots[i] = ItemStack.EMPTY;
                    iodineSlots[i] = ItemStack.EMPTY;
                    mixingProgress[i] = 0;
                    usedPseudoephedrine[i] = false;

                    changed = true;
                }

                if (mixingProgress[i] / 20 > prevProgress / 20) {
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

    private MethQuality calculateQuality(int slot) {
        // Pseudoephedrine gibt 10% Bonus auf Qualitätschance
        double qualityChance = usedPseudoephedrine[slot] ? 0.35 : 0.25;

        if (level != null && level.random.nextFloat() < qualityChance) {
            return MethQuality.GOOD; // Chance auf bessere Qualität
        }
        return MethQuality.POOR;
    }

    public boolean isActive() {
        return isActive;
    }

    public boolean hasOutput() {
        for (int i = 0; i < CAPACITY; i++) {
            if (!outputSlots[i].isEmpty()) return true;
        }
        return false;
    }

    public boolean hasIngredients() {
        for (int i = 0; i < CAPACITY; i++) {
            if (!ephedrineSlots[i].isEmpty() || !phosphorusSlots[i].isEmpty() || !iodineSlots[i].isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public int getActiveSlots() {
        int count = 0;
        for (int i = 0; i < CAPACITY; i++) {
            if (!ephedrineSlots[i].isEmpty() && !phosphorusSlots[i].isEmpty() && !iodineSlots[i].isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public int getOutputCount() {
        int count = 0;
        for (int i = 0; i < CAPACITY; i++) {
            if (!outputSlots[i].isEmpty()) count++;
        }
        return count;
    }

    public float getAverageProgress() {
        int activeSlots = 0;
        float totalProgress = 0;

        for (int i = 0; i < CAPACITY; i++) {
            if (!ephedrineSlots[i].isEmpty() && !phosphorusSlots[i].isEmpty() && !iodineSlots[i].isEmpty() && outputSlots[i].isEmpty()) {
                activeSlots++;
                totalProgress += (float) mixingProgress[i] / MIXING_TIME;
            }
        }

        return activeSlots > 0 ? totalProgress / activeSlots : 0;
    }

    public String getIngredientStatus() {
        int ephedrine = 0, phosphorus = 0, iodine = 0;
        for (int i = 0; i < CAPACITY; i++) {
            if (!ephedrineSlots[i].isEmpty()) ephedrine++;
            if (!phosphorusSlots[i].isEmpty()) phosphorus++;
            if (!iodineSlots[i].isEmpty()) iodine++;
        }
        return "E:" + ephedrine + " P:" + phosphorus + " J:" + iodine;
    }

    @Override
    public boolean isActivelyConsuming() {
        return isActive;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);

        for (int i = 0; i < CAPACITY; i++) {
            if (!ephedrineSlots[i].isEmpty()) {
                CompoundTag slotTag = new CompoundTag();
                ephedrineSlots[i].save(slotTag);
                tag.put("Ephedrine" + i, slotTag);
            }
            if (!phosphorusSlots[i].isEmpty()) {
                CompoundTag slotTag = new CompoundTag();
                phosphorusSlots[i].save(slotTag);
                tag.put("Phosphorus" + i, slotTag);
            }
            if (!iodineSlots[i].isEmpty()) {
                CompoundTag slotTag = new CompoundTag();
                iodineSlots[i].save(slotTag);
                tag.put("Iodine" + i, slotTag);
            }
            if (!outputSlots[i].isEmpty()) {
                CompoundTag slotTag = new CompoundTag();
                outputSlots[i].save(slotTag);
                tag.put("Output" + i, slotTag);
            }
            tag.putInt("Progress" + i, mixingProgress[i]);
            tag.putBoolean("Pseudo" + i, usedPseudoephedrine[i]);
        }
        tag.putBoolean("Active", isActive);
        tag.putLong("LastGameTime", lastGameTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);

        if (ephedrineSlots == null) {
            initArrays();
        }

        for (int i = 0; i < CAPACITY; i++) {
            ephedrineSlots[i] = tag.contains("Ephedrine" + i) ?
                ItemStack.of(tag.getCompound("Ephedrine" + i)) : ItemStack.EMPTY;
            phosphorusSlots[i] = tag.contains("Phosphorus" + i) ?
                ItemStack.of(tag.getCompound("Phosphorus" + i)) : ItemStack.EMPTY;
            iodineSlots[i] = tag.contains("Iodine" + i) ?
                ItemStack.of(tag.getCompound("Iodine" + i)) : ItemStack.EMPTY;
            outputSlots[i] = tag.contains("Output" + i) ?
                ItemStack.of(tag.getCompound("Output" + i)) : ItemStack.EMPTY;
            mixingProgress[i] = tag.getInt("Progress" + i);
            usedPseudoephedrine[i] = tag.getBoolean("Pseudo" + i);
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
            new FedMachine.Input("gui.machine.slot.ephedrine",
                s -> s.getItem() instanceof de.rolandsw.schedulemc.meth.items.EphedrineItem
                    || s.getItem() instanceof de.rolandsw.schedulemc.meth.items.PseudoephedrineItem,
                FedMachine.units(this::addEphedrine), () -> FedMachine.batches(ephedrineSlots)),
            new FedMachine.Input("gui.machine.slot.phosphorus", s -> s.getItem() instanceof de.rolandsw.schedulemc.meth.items.RedPhosphorusItem,
                FedMachine.units(this::addPhosphorus),
                () -> FedMachine.batches(phosphorusSlots)),
            new FedMachine.Input("gui.machine.slot.iodine", s -> s.getItem() instanceof de.rolandsw.schedulemc.meth.items.IodineItem,
                FedMachine.units(this::addIodine),
                () -> FedMachine.batches(iodineSlots)));
    }

    @Override
    public ItemStack shownOutput() {
        return FedMachine.group(outputSlots, i -> { });
    }

    @Override
    public ItemStack takeOutput() {
        return extractAllOutput();
    }

    @Override
    public int[] values() {
        return new int[]{FedMachine.permille(getAverageProgress())};
    }
}
