package de.rolandsw.schedulemc.coffee.blockentity;

import de.rolandsw.schedulemc.coffee.items.CoffeeItems;
import de.rolandsw.schedulemc.coffee.items.GroundCoffeeItem;
import de.rolandsw.schedulemc.coffee.menu.CoffeePackagingTableMenu;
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
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import de.rolandsw.schedulemc.utility.PlotUtilityManager;

/**
 * Coffee Packaging Table - Verpackt gemahlenen Kaffee
 * Slot 0: Ground Coffee Input
 * Slot 1: Packaging Material (Coffee Bags)
 * Slot 2: Output (Packaged Coffee)
 */
public class CoffeePackagingTableBlockEntity extends AbstractItemHandlerBlockEntity implements IUtilityConsumer, MenuProvider {

    private boolean lastActiveState = false;

    // Stacks
    private ItemStack coffeeInput = ItemStack.EMPTY;    // Ground Coffee
    private ItemStack packageInput = ItemStack.EMPTY;   // Packaging Material
    private ItemStack outputStack = ItemStack.EMPTY;    // Packaged Coffee
    private int packagingProgress = 0;
    private long lastGameTime = -1L;
    private PackageSize selectedSize = PackageSize.MEDIUM; // Player-wählbar

    // ContainerData for syncing with client
    protected final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> packagingProgress;
                case 1 -> selectedSize.ordinal();
                case 2 -> 0; // Reserved for future use
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> packagingProgress = value;
                case 1 -> {
                    if (value >= 0 && value < PackageSize.values().length) {
                        selectedSize = PackageSize.values()[value];
                    }
                }
                default -> {}
            }
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public enum PackageSize {
        // 1 gemahlener Kaffee entspricht etwa 16 g; mehr als 64 passen nicht in einen Slot
        SMALL(250, 16),
        MEDIUM(500, 32),
        LARGE(1000, 64);

        private final int grams;
        private final int requiredItems;

        PackageSize(int grams, int requiredItems) {
            this.grams = grams;
            this.requiredItems = requiredItems;
        }

        public int getRequiredItems() {
            return requiredItems;
        }

        public ItemStack getPackagingMaterial() {
            return switch (this) {
                default -> new ItemStack(CoffeeItems.COFFEE_BAG.get());
            };
        }

        public ItemStack getOutputItem() {
            return new ItemStack(CoffeeItems.COFFEE_PACKAGE.get());
        }
    }

    public CoffeePackagingTableBlockEntity(BlockPos pos, BlockState state) {
        super(CoffeeBlockEntities.COFFEE_PACKAGING_TABLE.get(), pos, state);
        createItemHandler();
    }

    private void createItemHandler() {
        itemHandler = new ItemStackHandler(3) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                syncFromHandler();
            }

            @Override
            public int getSlotLimit(int slot) {
                return 64;
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                if (slot == 0) {
                    return stack.getItem() instanceof GroundCoffeeItem;
                }
                if (slot == 1) {
                    return stack.is(CoffeeItems.COFFEE_BAG.get());
                }
                return false; // Slot 2 ist Output
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (slot == 2) {
                    return super.extractItem(slot, amount, simulate);
                }
                if ((slot == 0 || slot == 1) && packagingProgress == 0) {
                    return super.extractItem(slot, amount, simulate);
                }
                return ItemStack.EMPTY;
            }
        };
    }

    private void syncFromHandler() {
        if (isWritingHandler()) return;
        coffeeInput = itemHandler.getStackInSlot(0).copy();
        packageInput = itemHandler.getStackInSlot(1).copy();
        outputStack = itemHandler.getStackInSlot(2).copy();

        if (coffeeInput.isEmpty() || packageInput.isEmpty()) {
            packagingProgress = 0;
        }
        outputStack = itemHandler.getStackInSlot(2).copy();
    }

    private void syncToHandler() {
        writeHandler(() -> {
            itemHandler.setStackInSlot(0, coffeeInput.copy());
            itemHandler.setStackInSlot(1, packageInput.copy());
            itemHandler.setStackInSlot(2, outputStack.copy());
        });
    }

    public void setPackageSize(PackageSize size) {
        this.selectedSize = size;
        setChanged();
    }

    public boolean canPackage() {
        if (coffeeInput.isEmpty() || packageInput.isEmpty()) return false;
        if (!outputStack.isEmpty()) return false;

        // Prüfe ob genug Kaffee vorhanden
        if (coffeeInput.getCount() < selectedSize.getRequiredItems()) return false;

        // Prüfe ob richtige Verpackung
        ItemStack requiredBag = selectedSize.getPackagingMaterial();
        return packageInput.is(requiredBag.getItem());
    }

    public void tick() {
        if (level != null && !level.isClientSide) syncFromHandler();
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

        if (canPackage()) {
            int prevProgress = packagingProgress;
            packagingProgress = (int) Math.min((long) packagingProgress + ticksPassed, 200);

            if (packagingProgress >= 200) { // 10 Sekunden
                de.rolandsw.schedulemc.achievement.AchievementTracker.trackMachineOutput(level, worldPosition, 1);
                // Packaging abgeschlossen
                CompoundTag coffeeTag = coffeeInput.getTag() != null ? coffeeInput.getTag().copy() : null;
                coffeeInput.shrink(selectedSize.getRequiredItems());
                packageInput.shrink(1);
                outputStack = selectedSize.getOutputItem();

                // Sorte, Qualitaet und Roestgrad auf das Paket uebertragen
                if (coffeeTag != null) {
                    coffeeTag.putInt("Grams", selectedSize.grams);
                    outputStack.setTag(coffeeTag);
                }

                packagingProgress = 0;
                changed = true;
            } else if (packagingProgress / 20 > prevProgress / 20) {
                changed = true;
            }
        } else if (packagingProgress > 0) {
            packagingProgress = 0;
            changed = true;
        }

        if (changed) {
            syncToHandler();
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        // Utility-Status
        boolean currentActive = isActivelyConsuming();
        if (currentActive != lastActiveState) {
            lastActiveState = currentActive;
            UtilityEventHandler.reportBlockEntityActivity(this, currentActive);
        }
    }

    @Override
    public boolean isActivelyConsuming() {
        return canPackage();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);

        if (!coffeeInput.isEmpty()) {
            tag.put("CoffeeInput", coffeeInput.save(new CompoundTag()));
        }
        if (!packageInput.isEmpty()) {
            tag.put("PackageInput", packageInput.save(new CompoundTag()));
        }
        if (!outputStack.isEmpty()) {
            tag.put("Output", outputStack.save(new CompoundTag()));
        }

        tag.putInt("Progress", packagingProgress);
        tag.putLong("LastGameTime", lastGameTime);
        tag.putString("PackageSize", selectedSize.name());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);

        if (itemHandler == null) {
            createItemHandler();
        }

        coffeeInput = tag.contains("CoffeeInput") ? ItemStack.of(tag.getCompound("CoffeeInput")) : ItemStack.EMPTY;
        packageInput = tag.contains("PackageInput") ? ItemStack.of(tag.getCompound("PackageInput")) : ItemStack.EMPTY;
        outputStack = tag.contains("Output") ? ItemStack.of(tag.getCompound("Output")) : ItemStack.EMPTY;
        packagingProgress = tag.getInt("Progress");
        lastGameTime = tag.contains("LastGameTime") ? tag.getLong("LastGameTime") : -1L;
        if (tag.contains("PackageSize")) {
            try { selectedSize = PackageSize.valueOf(tag.getString("PackageSize")); }
            catch (IllegalArgumentException ex) { selectedSize = PackageSize.MEDIUM; }
        } else { selectedSize = PackageSize.MEDIUM; }

        syncToHandler();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.schedulemc.coffee_packaging_table");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new CoffeePackagingTableMenu(containerId, playerInventory, this);
    }

    /**
     * Returns the ContainerData for syncing with the menu
     */
    public ContainerData getContainerData() {
        return data;
    }
}
