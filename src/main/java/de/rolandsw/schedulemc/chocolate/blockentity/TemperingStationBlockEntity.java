package de.rolandsw.schedulemc.chocolate.blockentity;

import de.rolandsw.schedulemc.chocolate.ChocolateQuality;
import de.rolandsw.schedulemc.chocolate.items.ChocolateItems;
import de.rolandsw.schedulemc.production.blockentity.AbstractItemHandlerBlockEntity;
import de.rolandsw.schedulemc.utility.IUtilityConsumer;
import de.rolandsw.schedulemc.utility.UtilityEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;

/**
 * Tempering Station - Temperiert Schokolade für Glanz und Snap
 *
 * Input: Conched Chocolate
 * Output: Tempered Chocolate
 * Processing Time: 1000 Ticks (50 Sekunden)
 * Quality: KRITISCH - Kann bis zu EXCEPTIONAL upgraden!
 *
 * Tempering ist der wichtigste Qualitätsschritt:
 * - Perfektes Tempering = EXCEPTIONAL Quality möglich
 * - Gutes Tempering = Quality +1
 * - Falsches Tempering = Quality bleibt gleich oder sinkt
 */
public class TemperingStationBlockEntity extends AbstractItemHandlerBlockEntity implements IUtilityConsumer, MenuProvider {
    private boolean lastActiveState = false;

    private ItemStack inputStack = ItemStack.EMPTY;
    private ItemStack outputStack = ItemStack.EMPTY;
    private int temperingProgress = 0;
    private long lastGameTime = -1L;
    private ChocolateQuality quality;

    private static final int PROCESSING_TIME = 1000; // 50 seconds

    public TemperingStationBlockEntity(BlockPos pos, BlockState state) {
        super(ChocolateBlockEntities.TEMPERING_STATION.get(), pos, state);
        createItemHandler();
    }

    private void createItemHandler() {
        itemHandler = new ItemStackHandler(2) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                syncInputFromHandler();
            }

            @Override
            public int getSlotLimit(int slot) {
                return 64;
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return slot == 0 && stack.getItem() == ChocolateItems.CONCHED_CHOCOLATE.get();
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot == 1) return super.extractItem(slot, amount, simulate);
                if (slot == 0 && temperingProgress == 0) return super.extractItem(slot, amount, simulate);
                return ItemStack.EMPTY;
            }
        };
    }

    private void syncInputFromHandler() {
        if (isWritingHandler()) return;
        ItemStack handlerInput = itemHandler.getStackInSlot(0);
        if (!handlerInput.isEmpty() && !ItemStack.isSameItemSameTags(inputStack, handlerInput)) {
            inputStack = handlerInput.copy();
            // Extract quality from NBT
            CompoundTag tag = handlerInput.getTag();
            if (tag != null && tag.contains("Quality")) {
                try { quality = ChocolateQuality.valueOf(tag.getString("Quality")); }
                catch (IllegalArgumentException e) { quality = ChocolateQuality.GOOD; }
            } else {
                quality = ChocolateQuality.GOOD;
            }
            temperingProgress = 0;
        } else if (handlerInput.isEmpty()) {
            inputStack = ItemStack.EMPTY;
            quality = null;
            temperingProgress = 0;
        } else {
            inputStack = handlerInput.copy();
        }
        outputStack = itemHandler.getStackInSlot(1).copy();
    }

    private void syncToHandler() {
        writeHandler(() -> {
            itemHandler.setStackInSlot(0, inputStack.copy());
            itemHandler.setStackInSlot(1, outputStack.copy());
        });
    }

    public int getTemperingProgressValue() {
        return temperingProgress;
    }

    public int getTotalTemperingTime() {
        return PROCESSING_TIME;
    }

    public void tick() {
        if (level != null && !level.isClientSide) syncInputFromHandler();
        if (level == null || level.isClientSide) return;
        if (!PlotUtilityManager.areUtilitiesEnabled(getBlockPos())) {
            lastGameTime = -1L; // ohne Versorgung nichts nachholen
            return;
        }

        boolean changed = false;

        long now = level.getDayTime();
        long ticksPassed = de.rolandsw.schedulemc.gang.GangEffects.scaleTicks(worldPosition,
                (lastGameTime < 0) ? 1L : Math.max(0L, now - lastGameTime));
        lastGameTime = now;
        if (ticksPassed == 0) return;

        if (!inputStack.isEmpty() && outputStack.isEmpty()) {
            int prevProgress = temperingProgress;
            temperingProgress = Math.min(temperingProgress + (int) ticksPassed, PROCESSING_TIME);

            if (temperingProgress >= PROCESSING_TIME) {
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                // Tempering complete: Conched Chocolate → Tempered Chocolate
                ItemStack temperedChocolate = new ItemStack(ChocolateItems.TEMPERED_CHOCOLATE.get(), inputStack.getCount());

                // Tempering can upgrade quality significantly!
                // If already at PREMIUM, can reach EXCEPTIONAL
                ChocolateQuality upgradedQuality = quality != null ? quality : ChocolateQuality.POOR;
                upgradedQuality = (ChocolateQuality) upgradedQuality.upgrade();

                // Tempering is the only process that can reach EXCEPTIONAL
                // (No cap here - if input is PREMIUM, output is EXCEPTIONAL)

                CompoundTag outputTag = temperedChocolate.getOrCreateTag();
                outputTag.putString("Quality", upgradedQuality.name());

                // Copy additional data from conched chocolate
                CompoundTag inputTag = inputStack.getTag();
                if (inputTag != null) {
                    if (inputTag.contains("HasMilk")) outputTag.putBoolean("HasMilk", inputTag.getBoolean("HasMilk"));
                    if (inputTag.contains("HasVanilla")) outputTag.putBoolean("HasVanilla", inputTag.getBoolean("HasVanilla"));
                }

                outputStack = temperedChocolate;
                inputStack = ItemStack.EMPTY;
                temperingProgress = 0;
                changed = true;
            }

            if (temperingProgress / 20 > prevProgress / 20) changed = true;
        }

        if (changed) {
            syncToHandler();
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
        return !inputStack.isEmpty() && outputStack.isEmpty();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!inputStack.isEmpty()) tag.put("Input", inputStack.save(new CompoundTag()));
        if (!outputStack.isEmpty()) tag.put("Output", outputStack.save(new CompoundTag()));
        tag.putInt("Progress", temperingProgress);
        if (quality != null) tag.putString("Quality", quality.name());
        tag.putLong("LastGameTime", lastGameTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (itemHandler == null) createItemHandler();
        inputStack = tag.contains("Input") ? ItemStack.of(tag.getCompound("Input")) : ItemStack.EMPTY;
        outputStack = tag.contains("Output") ? ItemStack.of(tag.getCompound("Output")) : ItemStack.EMPTY;
        temperingProgress = tag.getInt("Progress");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
        if (tag.contains("Quality")) {
            try { quality = ChocolateQuality.valueOf(tag.getString("Quality")); }
            catch (IllegalArgumentException e) { quality = ChocolateQuality.GOOD; }
        }
        syncToHandler();
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.schedulemc.tempering_station");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player p) {
        return new de.rolandsw.schedulemc.chocolate.menu.TemperingStationMenu(id, inv, this);
    }
}
