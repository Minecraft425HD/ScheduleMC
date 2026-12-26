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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;

/**
 * Enrobing Machine - Überzieht Items mit Schokolade
 *
 * Input 1: Tempered Chocolate
 * Input 2: Item zum Überziehen (Cookies, Früchte, Nüsse)
 * Output: Schokoladen-überzogenes Item
 * Processing Time: 400 Ticks (20 Sekunden)
 *
 * Beispiele:
 * - Cookie + Chocolate → Chocolate-Covered Cookie
 * - Apple + Chocolate → Chocolate-Covered Apple
 * - Hazelnuts + Chocolate → Chocolate-Covered Hazelnuts
 */
public class EnrobingMachineBlockEntity extends AbstractItemHandlerBlockEntity implements IUtilityConsumer, MenuProvider {
    private boolean lastActiveState = false;

    private ItemStack chocolateInput = ItemStack.EMPTY;
    private ItemStack itemInput = ItemStack.EMPTY;
    private ItemStack outputStack = ItemStack.EMPTY;
    private int enrobingProgress = 0;
    private ChocolateQuality quality;

    private static final int PROCESSING_TIME = 400; // 20 seconds

    public EnrobingMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ChocolateBlockEntities.ENROBING_MACHINE.get(), pos, state);
        createItemHandler();
    }

    private void createItemHandler() {
        itemHandler = new ItemStackHandler(3) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                syncInputsFromHandler();
            }

            @Override
            public int getSlotLimit(int slot) {
                return 64;
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                if (slot == 0) {
                    return stack.getItem() == ChocolateItems.TEMPERED_CHOCOLATE.get();
                }
                return slot == 1 && isEnrobable(stack);
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot == 2) return super.extractItem(slot, amount, simulate);
                if ((slot == 0 || slot == 1) && enrobingProgress == 0) return super.extractItem(slot, amount, simulate);
                return ItemStack.EMPTY;
            }
        };
    }

    private boolean isEnrobable(ItemStack stack) {
        // Items that can be coated with chocolate
        return stack.getItem() == Items.COOKIE ||
               stack.getItem() == Items.APPLE ||
               stack.getItem() == Items.SWEET_BERRIES ||
               stack.getItem() == ChocolateItems.HAZELNUTS.get() ||
               stack.getItem() == ChocolateItems.ALMONDS.get() ||
               stack.getItem() == ChocolateItems.DRIED_FRUITS.get() ||
               stack.getItem() == ChocolateItems.CARAMEL.get();
    }

    private void syncInputsFromHandler() {
        if (isWritingHandler()) return;
        ItemStack handlerChocolate = itemHandler.getStackInSlot(0);
        ItemStack handlerItem = itemHandler.getStackInSlot(1);

        if (!handlerChocolate.isEmpty() && !ItemStack.isSameItemSameTags(chocolateInput, handlerChocolate)) {
            chocolateInput = handlerChocolate.copy();
            // Extract quality from NBT
            CompoundTag tag = handlerChocolate.getTag();
            if (tag != null && tag.contains("Quality")) {
                try { quality = ChocolateQuality.valueOf(tag.getString("Quality")); }
                catch (IllegalArgumentException e) { quality = ChocolateQuality.GOOD; }
            } else {
                quality = ChocolateQuality.GOOD;
            }
            enrobingProgress = 0;
        } else if (handlerChocolate.isEmpty()) {
            chocolateInput = ItemStack.EMPTY;
            quality = null;
            enrobingProgress = 0;
        } else {
            chocolateInput = handlerChocolate.copy();
        }

        if (!handlerItem.isEmpty() && !ItemStack.isSameItemSameTags(itemInput, handlerItem)) {
            itemInput = handlerItem.copy();
        } else if (handlerItem.isEmpty()) {
            itemInput = ItemStack.EMPTY;
        } else {
            itemInput = handlerItem.copy();
        }
        outputStack = itemHandler.getStackInSlot(2).copy();
    }

    private void syncToHandler() {
        writeHandler(() -> {
            itemHandler.setStackInSlot(0, chocolateInput.copy());
            itemHandler.setStackInSlot(1, itemInput.copy());
            itemHandler.setStackInSlot(2, outputStack.copy());
        });
    }

    public int getEnrobingProgressValue() {
        return enrobingProgress;
    }

    public int getTotalEnrobingTime() {
        return PROCESSING_TIME;
    }

    public void tick() {
        if (level != null && !level.isClientSide) syncInputsFromHandler();
        if (level == null || level.isClientSide) return;
        if (!PlotUtilityManager.areUtilitiesEnabled(getBlockPos())) return;

        boolean changed = false;

        if (!chocolateInput.isEmpty() && !itemInput.isEmpty() && outputStack.isEmpty()) {
            enrobingProgress = Math.min(enrobingProgress + de.rolandsw.schedulemc.gang.GangEffects.scaleStep(worldPosition), PROCESSING_TIME);

            if (enrobingProgress >= PROCESSING_TIME) {
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                // Enrobing complete: Create chocolate-covered item
                // For simplicity, we'll create a modified copy with NBT data
                ItemStack enrobedItem = itemInput.copy();
                enrobedItem.setCount(1);

                CompoundTag tag = enrobedItem.getOrCreateTag();
                tag.putBoolean("ChocolateCovered", true);
                if (quality != null) {
                    tag.putString("ChocolateQuality", quality.name());
                }

                // Add custom name
                enrobedItem.setHoverName(Component.translatable("item.chocolate.covered_name",
                    Component.translatable(itemInput.getItem().getDescriptionId())));

                outputStack = enrobedItem;

                // Consume resources
                chocolateInput.shrink(1);
                itemInput.shrink(1);

                if (chocolateInput.isEmpty()) {
                    quality = null;
                }

                enrobingProgress = 0;
                changed = true;
            }

            if (enrobingProgress % 20 == 0) changed = true;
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
        return !chocolateInput.isEmpty() && !itemInput.isEmpty() && outputStack.isEmpty();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!chocolateInput.isEmpty()) tag.put("ChocolateInput", chocolateInput.save(new CompoundTag()));
        if (!itemInput.isEmpty()) tag.put("ItemInput", itemInput.save(new CompoundTag()));
        if (!outputStack.isEmpty()) tag.put("Output", outputStack.save(new CompoundTag()));
        tag.putInt("Progress", enrobingProgress);
        if (quality != null) tag.putString("Quality", quality.name());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (itemHandler == null) createItemHandler();
        chocolateInput = tag.contains("ChocolateInput") ? ItemStack.of(tag.getCompound("ChocolateInput")) : ItemStack.EMPTY;
        itemInput = tag.contains("ItemInput") ? ItemStack.of(tag.getCompound("ItemInput")) : ItemStack.EMPTY;
        outputStack = tag.contains("Output") ? ItemStack.of(tag.getCompound("Output")) : ItemStack.EMPTY;
        enrobingProgress = tag.getInt("Progress");
        if (tag.contains("Quality")) {
            try { quality = ChocolateQuality.valueOf(tag.getString("Quality")); }
            catch (IllegalArgumentException e) { quality = ChocolateQuality.GOOD; }
        }
        syncToHandler();
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.schedulemc.enrobing_machine");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player p) {
        return new de.rolandsw.schedulemc.chocolate.menu.EnrobingMachineMenu(id, inv, this);
    }
}
