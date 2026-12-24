package de.rolandsw.schedulemc.mdma.blockentity;

import de.rolandsw.schedulemc.production.machine.FedMachine;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import de.rolandsw.schedulemc.mdma.MDMAQuality;
import de.rolandsw.schedulemc.mdma.PillColor;
import de.rolandsw.schedulemc.mdma.PillDesign;
import de.rolandsw.schedulemc.mdma.items.BindingAgentItem;
import de.rolandsw.schedulemc.mdma.items.EcstasyPillItem;
import de.rolandsw.schedulemc.mdma.items.PillDyeItem;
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

import java.util.UUID;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;

/**
 * Pillen-Presse - Dritter und letzter Schritt der MDMA-Herstellung
 * HAT TIMING-MINIGAME!
 *
 * Spieler muss im richtigen Moment klicken:
 * - Zu früh = Pille zerbricht (schlechte Qualität)
 * - Perfekt = Beste Qualität
 * - Zu spät = Pille ungleichmäßig (mittlere Qualität)
 */
public class PillPressBlockEntity extends BlockEntity implements IUtilityConsumer, FedMachine, de.rolandsw.schedulemc.production.ContentHolder {

    private boolean lastActiveState = false;

    // Timing-Konstanten
    public static final int PRESS_CYCLE_TICKS = 60; // 3 Sekunden pro Zyklus
    public static final int PERFECT_WINDOW_START = 25; // Perfektes Fenster Tick 25-35
    public static final int PERFECT_WINDOW_END = 35;
    public static final int GOOD_WINDOW_START = 20;
    public static final int GOOD_WINDOW_END = 40;

    // Zustände
    private int crystalCount = 0;
    private int bindingAgentCount = 0;
    private MDMAQuality inputQuality = MDMAQuality.POOR;
    private PillDesign selectedDesign = PillDesign.TESLA;
    private PillColor selectedColor = PillColor.PINK;

    private boolean isMinigameActive = false;
    private int minigameTick = 0;
    private boolean waitingForPress = false;

    private ItemStack outputItem = ItemStack.EMPTY;

    private UUID activePlayer = null;
    private double lastTimingScore = 0;

    public PillPressBlockEntity(BlockPos pos, BlockState state) {
        super(MDMABlockEntities.PILL_PRESS.get(), pos, state);
    }

    public boolean addMDMACrystal(ItemStack stack) {
        if (!(stack.getItem() instanceof MDMACrystalItem)) return false;
        if (crystalCount >= 16 || !outputItem.isEmpty()) return false;

        if (crystalCount > 0 && inputQuality != MDMACrystalItem.getQuality(stack)) return false;

        inputQuality = MDMACrystalItem.getQuality(stack);
        crystalCount = Math.min(crystalCount + 1, 16);
        setChanged();
        return true;
    }

    public boolean addBindingAgent(ItemStack stack) {
        if (!(stack.getItem() instanceof BindingAgentItem)) return false;
        if (bindingAgentCount >= 16) return false;

        bindingAgentCount = Math.min(bindingAgentCount + 1, 16);
        setChanged();
        return true;
    }

    public boolean addPillDye(ItemStack stack) {
        if (!(stack.getItem() instanceof PillDyeItem)) return false;

        selectedColor = PillDyeItem.getColor(stack);
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return true;
    }

    public void cycleDesign() {
        int next = (selectedDesign.ordinal() + 1) % PillDesign.values().length;
        selectedDesign = PillDesign.values()[next];
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /**
     * Startet das Minigame
     */
    public boolean startMinigame(UUID playerUUID) {
        if (crystalCount <= 0 || bindingAgentCount <= 0 || !outputItem.isEmpty() || isMinigameActive) {
            return false;
        }

        activePlayer = playerUUID;
        isMinigameActive = true;
        waitingForPress = true;
        minigameTick = 0;
        lastTimingScore = 0;

        setChanged();
        return true;
    }

    /**
     * Spieler drückt den Press-Button
     * Gibt Timing-Score zurück (0.0 - 1.0)
     */
    /** Bewertung eines Tastendrucks zum Zeitpunkt tick (0.1 bis 1.0). */
    public static double timingScore(int tick) {
        if (tick >= PERFECT_WINDOW_START && tick <= PERFECT_WINDOW_END) {
            int perfectCenter = (PERFECT_WINDOW_START + PERFECT_WINDOW_END) / 2;
            return 1.0 - (Math.abs(tick - perfectCenter) / 10.0) * 0.1;
        }
        if (tick >= GOOD_WINDOW_START && tick <= GOOD_WINDOW_END) {
            return 0.6 + (0.3 * (1.0 - Math.abs(tick - 30) / 15.0));
        }
        if (tick < GOOD_WINDOW_START) {
            return 0.2 + (tick / (double) GOOD_WINDOW_START) * 0.3;
        }
        return Math.max(0.1, 0.5 - ((tick - GOOD_WINDOW_END) / 20.0) * 0.4);
    }

    public double pressButton() {
        if (!isMinigameActive || !waitingForPress) return 0;

        double score = timingScore(minigameTick);

        lastTimingScore = score;
        waitingForPress = false;

        // Erstelle Pille basierend auf Score
        createPill(score);

        return score;
    }

    private void createPill(double timingScore) {
        // Kombiniere Timing-Score mit Input-Qualität
        MDMAQuality baseQuality = inputQuality;
        MDMAQuality finalQuality = MDMAQuality.fromTimingScore(timingScore);

        // Wenn Input-Qualität besser ist, nutze die bessere
        if (baseQuality.getLevel() > finalQuality.getLevel()) {
            finalQuality = baseQuality;
        }

        // Verbrauche Ressourcen
        int pillsToMake = Math.min(crystalCount, bindingAgentCount);
        crystalCount -= pillsToMake;
        bindingAgentCount -= pillsToMake;

        outputItem = EcstasyPillItem.create(finalQuality, selectedDesign, selectedColor, pillsToMake);

        isMinigameActive = false;
        activePlayer = null;

        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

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
        if (!PlotUtilityManager.areUtilitiesEnabled(getBlockPos())) return;

        if (isMinigameActive && waitingForPress) {
            minigameTick = Math.min(minigameTick + 1, PRESS_CYCLE_TICKS);

            // Timeout - automatisch schlechte Qualität
            if (minigameTick >= PRESS_CYCLE_TICKS) {
                pressButton(); // Erzwinge Press mit schlechtem Timing
            }

            // Update für GUI
            if (minigameTick % 2 == 0) {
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

    public void cancelMinigame() {
        isMinigameActive = false;
        waitingForPress = false;
        minigameTick = 0;
        activePlayer = null;
        setChanged();
    }

    // Getter
    public boolean isMinigameActive() { return isMinigameActive; }
    public boolean isWaitingForPress() { return waitingForPress; }
    public int getMinigameTick() { return minigameTick; }
    public int getPressCycleTicks() { return PRESS_CYCLE_TICKS; }
    public boolean hasOutput() { return !outputItem.isEmpty(); }
    public boolean canStart() { return crystalCount > 0 && bindingAgentCount > 0 && outputItem.isEmpty() && !isMinigameActive; }
    public int getCrystalCount() { return crystalCount; }
    public int getBindingAgentCount() { return bindingAgentCount; }
    public PillDesign getSelectedDesign() { return selectedDesign; }
    public PillColor getSelectedColor() { return selectedColor; }
    public MDMAQuality getInputQuality() { return inputQuality; }
    public double getLastTimingScore() { return lastTimingScore; }
    public UUID getActivePlayer() { return activePlayer; }

    /**
     * Gibt aktuelle Zone im Timing-Fenster zurück
     * 0 = zu früh, 1 = gut, 2 = perfekt, 3 = zu spät
     */
    public int getCurrentZone() {
        if (minigameTick >= PERFECT_WINDOW_START && minigameTick <= PERFECT_WINDOW_END) return 2;
        if (minigameTick >= GOOD_WINDOW_START && minigameTick <= GOOD_WINDOW_END) return 1;
        if (minigameTick < GOOD_WINDOW_START) return 0;
        return 3;
    }

    @Override
    public boolean isActivelyConsuming() {
        return isMinigameActive && waitingForPress;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Crystal", crystalCount);
        tag.putInt("BindingAgent", bindingAgentCount);
        tag.putString("Quality", inputQuality.name());
        tag.putString("Design", selectedDesign.name());
        tag.putString("Color", selectedColor.name());
        tag.putBoolean("MinigameActive", isMinigameActive);
        tag.putInt("MinigameTick", minigameTick);
        tag.putBoolean("WaitingForPress", waitingForPress);
        tag.putDouble("LastScore", lastTimingScore);
        if (!outputItem.isEmpty()) {
            CompoundTag outputTag = new CompoundTag();
            outputItem.save(outputTag);
            tag.put("Output", outputTag);
        }
        if (activePlayer != null) {
            tag.putUUID("ActivePlayer", activePlayer);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        crystalCount = tag.getInt("Crystal");
        bindingAgentCount = tag.getInt("BindingAgent");
        if (tag.contains("Quality")) {
            try { inputQuality = MDMAQuality.valueOf(tag.getString("Quality")); }
            catch (IllegalArgumentException e) { inputQuality = MDMAQuality.POOR; }
        }
        if (tag.contains("Design")) {
            try { selectedDesign = PillDesign.valueOf(tag.getString("Design")); }
            catch (IllegalArgumentException e) { selectedDesign = PillDesign.TESLA; }
        }
        if (tag.contains("Color")) {
            try { selectedColor = PillColor.valueOf(tag.getString("Color")); }
            catch (IllegalArgumentException e) { selectedColor = PillColor.PINK; }
        }
        isMinigameActive = tag.getBoolean("MinigameActive");
        minigameTick = tag.getInt("MinigameTick");
        waitingForPress = tag.getBoolean("WaitingForPress");
        lastTimingScore = tag.getDouble("LastScore");
        outputItem = tag.contains("Output") ? ItemStack.of(tag.getCompound("Output")) : ItemStack.EMPTY;
        if (tag.hasUUID("ActivePlayer")) {
            activePlayer = tag.getUUID("ActivePlayer");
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

    // ── Bedienung ueber das Maschinenfenster ──

    @Override
    public java.util.List<ItemStack> drainContents() {
        java.util.List<ItemStack> contents = new java.util.ArrayList<>();
        if (crystalCount > 0) contents.add(de.rolandsw.schedulemc.mdma.items.MDMACrystalItem.create(inputQuality, crystalCount));
        contents.add(FedMachine.stack(de.rolandsw.schedulemc.mdma.items.MDMAItems.BINDING_AGENT.get(), bindingAgentCount));
        contents.add(outputItem);
        crystalCount = 0;
        bindingAgentCount = 0;
        outputItem = ItemStack.EMPTY;
        isMinigameActive = false;
        contents.removeIf(ItemStack::isEmpty);
        setChanged();
        return contents;
    }

    @Override
    public List<FedMachine.Input> inputs() {
        return List.of(
            new FedMachine.Input("gui.machine.slot.crystal", s -> s.getItem() instanceof de.rolandsw.schedulemc.mdma.items.MDMACrystalItem,
                FedMachine.units(this::addMDMACrystal),
                () -> crystalCount > 0 ? de.rolandsw.schedulemc.mdma.items.MDMACrystalItem.create(inputQuality, crystalCount) : ItemStack.EMPTY),
            new FedMachine.Input("gui.machine.slot.binder", s -> s.getItem() instanceof de.rolandsw.schedulemc.mdma.items.BindingAgentItem,
                FedMachine.units(this::addBindingAgent),
                () -> FedMachine.stack(de.rolandsw.schedulemc.mdma.items.MDMAItems.BINDING_AGENT.get(), bindingAgentCount)),
            new FedMachine.Input("gui.machine.slot.dye",
                s -> s.getItem() instanceof de.rolandsw.schedulemc.mdma.items.PillDyeItem,
                (carried, player, onlyOne) -> {
                    if (addPillDye(carried) && !player.isCreative()) {
                        carried.shrink(1);
                    }
                    return carried;
                }, () -> ItemStack.EMPTY));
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
        return new int[]{0, selectedDesign.ordinal(), selectedColor.ordinal(), canStart() ? 1 : 0, isMinigameActive() ? 1 : 0};
    }

    @Override
    public List<Component> lines(int[] values) {
        String color = de.rolandsw.schedulemc.mdma.PillColor.values()[values[2]].getColoredName().getString();
        return List.of(Component.translatable("gui.machine.color", color),
            Component.translatable(values[3] == 1 ? "gui.machine.ready" : "gui.machine.idle"));
    }

    @Override
    public List<FedMachine.Action> actions(int[] values) {
        String design = de.rolandsw.schedulemc.mdma.PillDesign.values()[values[1]].getColoredName().getString();
        return List.of(
            new FedMachine.Action(Component.translatable("gui.machine.action.design", design), values[4] == 0),
            new FedMachine.Action(Component.translatable("gui.machine.action.press"), values[3] == 1));
    }

    @Override
    public void runAction(int id, ServerPlayer player) {
        if (id == 0 && !isMinigameActive()) {
            cycleDesign();
        } else if (id == 1 && startMinigame(player.getUUID())) {
            net.minecraftforge.network.NetworkHooks.openScreen(player, new net.minecraft.world.SimpleMenuProvider(
                (containerId, inventory, p) -> new de.rolandsw.schedulemc.mdma.menu.PillPressMenu(containerId, inventory, this),
                Component.translatable("block.schedulemc.pill_press")), worldPosition);
        }
    }
}
