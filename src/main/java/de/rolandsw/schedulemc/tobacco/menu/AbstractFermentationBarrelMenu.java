package de.rolandsw.schedulemc.tobacco.menu;

import de.rolandsw.schedulemc.tobacco.blockentity.AbstractFermentationBarrelBlockEntity;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

/** Shared by the three sizes. */
public abstract class AbstractFermentationBarrelMenu extends AbstractContainerMenu {
    private final AbstractFermentationBarrelBlockEntity blockEntity;

    protected AbstractFermentationBarrelMenu(MenuType<?> type, int id, Inventory inv, AbstractFermentationBarrelBlockEntity be) {
        super(type, id);
        this.blockEntity = be;
        addMachineSlots();
        addPlayerHotbar(inv);
    }

    protected AbstractFermentationBarrelMenu(MenuType<?> type, int id, Inventory inv, FriendlyByteBuf buf) {
        super(type, id);
        BlockEntity be = inv.player.level().getBlockEntity(buf.readBlockPos());
        this.blockEntity = be instanceof AbstractFermentationBarrelBlockEntity e ? e : null; // NOPMD
        addMachineSlots();
        addPlayerHotbar(inv);
    }

    private void addMachineSlots() {
        if (blockEntity == null) return;
        // Input-Slot links, Output-Slot rechts — passend zum neuen Screen-Layout
        addSlot(new SlotItemHandler(blockEntity.getItemHandler(), 0, 22, 30));
        addSlot(new SlotItemHandler(blockEntity.getItemHandler(), 1, 134, 30));
    }

    private void addPlayerHotbar(Inventory inv) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 127 + row * 18));
            }
        }
        for (int i = 0; i < 9; i++) addSlot(new Slot(inv, i, 8 + i * 18, 185));
    }

    public int getInputCount() {
        return blockEntity == null ? 0 : blockEntity.getInputCount();
    }

    public int getOutputCount() {
        return blockEntity == null ? 0 : blockEntity.getOutputCount();
    }

    public int getCapacity() {
        return blockEntity == null ? 0 : blockEntity.getCapacityValue();
    }

    public int getProgressPercent() {
        return blockEntity == null ? 0 : Math.round(blockEntity.getAverageFermentationPercentage() * 100f);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        return FermentationBarrelTransfer.quickMove(this.slots, blockEntity.getItemHandler(), player, index);
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return blockEntity != null && player.distanceToSqr(
            blockEntity.getBlockPos().getX() + 0.5,
            blockEntity.getBlockPos().getY() + 0.5,
            blockEntity.getBlockPos().getZ() + 0.5
        ) <= 64;
    }
}
