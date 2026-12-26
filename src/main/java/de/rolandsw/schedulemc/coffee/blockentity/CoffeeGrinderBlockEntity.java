package de.rolandsw.schedulemc.coffee.blockentity;
import de.rolandsw.schedulemc.coffee.CoffeeGrindSize;
import de.rolandsw.schedulemc.coffee.CoffeeQuality;
import de.rolandsw.schedulemc.coffee.CoffeeRoastLevel;
import de.rolandsw.schedulemc.coffee.CoffeeType;
import de.rolandsw.schedulemc.coffee.items.GroundCoffeeItem;
import de.rolandsw.schedulemc.coffee.items.RoastedCoffeeBeanItem;
import de.rolandsw.schedulemc.coffee.menu.CoffeeGrinderMenu;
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

public class CoffeeGrinderBlockEntity extends AbstractItemHandlerBlockEntity implements IUtilityConsumer, MenuProvider {
    private boolean lastActiveState = false;
    private ItemStack inputStack = ItemStack.EMPTY;
    private ItemStack outputStack = ItemStack.EMPTY;
    private int grindingProgress = 0;
    private long lastGameTime = -1L;
    private CoffeeGrindSize selectedGrindSize = CoffeeGrindSize.MEDIUM;
    public CoffeeGrinderBlockEntity(BlockPos pos, BlockState state) {
        super(CoffeeBlockEntities.COFFEE_GRINDER.get(), pos, state);
        createItemHandler();
    }

    private void createItemHandler() {
        itemHandler = new ItemStackHandler(2) {
            @Override protected void onContentsChanged(int slot) { setChanged(); syncInputFromHandler(); }
            @Override public int getSlotLimit(int slot) { return 64; }
            @Override public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return slot == 0 && stack.getItem() instanceof RoastedCoffeeBeanItem;
            }
            @Override public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot == 1) return super.extractItem(slot, amount, simulate);
                if (slot == 0 && grindingProgress == 0) return super.extractItem(slot, amount, simulate);
                return ItemStack.EMPTY;
            }
        };
    }

    private void syncInputFromHandler() {
        if (isWritingHandler()) return;
        ItemStack handlerInput = itemHandler.getStackInSlot(0);
        if (!handlerInput.isEmpty() && !ItemStack.isSameItemSameTags(inputStack, handlerInput)) {
            inputStack = handlerInput.copy();
            grindingProgress = 0;
        } else if (handlerInput.isEmpty()) {
            inputStack = ItemStack.EMPTY;
            grindingProgress = 0;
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

    public void setGrindSize(CoffeeGrindSize size) {
        this.selectedGrindSize = size;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public CoffeeGrindSize getSelectedGrindSize() { return selectedGrindSize; }
    public float getGrindingPercentage() {
        if (inputStack.isEmpty()) return 0;
        return (float) grindingProgress / 100;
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
            int prevProgress = grindingProgress;
            grindingProgress = (int) Math.min((long) grindingProgress + ticksPassed, 100);

            if (grindingProgress >= 100) {
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                CoffeeType type = RoastedCoffeeBeanItem.getType(inputStack);
                CoffeeQuality quality = RoastedCoffeeBeanItem.getQuality(inputStack);
                CoffeeRoastLevel roastLevel = RoastedCoffeeBeanItem.getRoastLevel(inputStack);

                outputStack = GroundCoffeeItem.create(type, quality, roastLevel, selectedGrindSize, inputStack.getCount());
                inputStack = ItemStack.EMPTY;
                grindingProgress = 0;
                changed = true;
            } else if (grindingProgress / 20 > prevProgress / 20) {
                changed = true;
            }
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

    @Override public boolean isActivelyConsuming() {
        return !inputStack.isEmpty() && outputStack.isEmpty();
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!inputStack.isEmpty()) tag.put("Input", inputStack.save(new CompoundTag()));
        if (!outputStack.isEmpty()) tag.put("Output", outputStack.save(new CompoundTag()));
        tag.putInt("Progress", grindingProgress);
        tag.putLong("LastGameTime", lastGameTime);
        tag.putString("GrindSize", selectedGrindSize.name());
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        if (itemHandler == null) createItemHandler();
        inputStack = tag.contains("Input") ? ItemStack.of(tag.getCompound("Input")) : ItemStack.EMPTY;
        outputStack = tag.contains("Output") ? ItemStack.of(tag.getCompound("Output")) : ItemStack.EMPTY;
        grindingProgress = tag.getInt("Progress");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
        if (tag.contains("GrindSize")) {
            try { selectedGrindSize = CoffeeGrindSize.valueOf(tag.getString("GrindSize")); }
            catch (IllegalArgumentException ex) { selectedGrindSize = CoffeeGrindSize.MEDIUM; }
        } else { selectedGrindSize = CoffeeGrindSize.MEDIUM; }
        syncToHandler();
    }

    @Override public @NotNull Component getDisplayName() {
        return Component.translatable("block.schedulemc.coffee_grinder");
    }

    @Nullable @Override public AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player p) {
        return new CoffeeGrinderMenu(id, inv, this);
    }
}
