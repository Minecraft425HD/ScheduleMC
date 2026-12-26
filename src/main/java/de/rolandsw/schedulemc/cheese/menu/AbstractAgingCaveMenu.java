package de.rolandsw.schedulemc.cheese.menu;

import de.rolandsw.schedulemc.cheese.blockentity.AbstractAgingCaveBlockEntity;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

/** Shared by the three sizes. */
public abstract class AbstractAgingCaveMenu extends AbstractContainerMenu {
    public final AbstractAgingCaveBlockEntity blockEntity;
    private final ContainerData data;

    protected AbstractAgingCaveMenu(MenuType<?> type, int id, Inventory inv, AbstractAgingCaveBlockEntity be) {
        super(type, id);
        this.blockEntity = be;
        this.data = new ContainerData() {
            @Override public int get(int index) { return Math.min(be.getAgingTicks(), Short.MAX_VALUE); }
            @Override public void set(int index, int value) { }
            @Override public int getCount() { return 1; }
        };
        addDataSlots(data);
        addSlots(inv);
    }

    protected AbstractAgingCaveMenu(MenuType<?> type, int id, Inventory inv, FriendlyByteBuf buf) {
        super(type, id);
        BlockEntity be = inv.player.level().getBlockEntity(buf.readBlockPos());
        this.blockEntity = be instanceof AbstractAgingCaveBlockEntity e ? e : null;  // NOPMD
        this.data = new SimpleContainerData(1);
        addDataSlots(data);
        addSlots(inv);
    }

    private void addSlots(Inventory inv) {
        if (blockEntity == null) return;
        var h = blockEntity.getItemHandler();
        addSlot(new SlotItemHandler(h, 0, 80, 35)); // Cheese wheel storage
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) {
                addSlot(new Slot(inv, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
            }
        }
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(inv, i, 8 + i * 18, 142));
        }
    }

    public int getAgingTicks() {
        return data.get(0);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player p, int i) {
        Slot s = slots.get(i);
        if (!s.hasItem()) return ItemStack.EMPTY;
        ItemStack st = s.getItem(), c = st.copy();
        if (i < 1) {
            if (!moveItemStackTo(st, 1, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(st, 0, 1, false)) return ItemStack.EMPTY;
        }
        if (st.isEmpty()) s.set(ItemStack.EMPTY);
        else s.setChanged();
        return c;
    }

    @Override
    public boolean stillValid(@NotNull Player p) {
        return blockEntity != null && p.distanceToSqr(blockEntity.getBlockPos().getX() + 0.5,
                blockEntity.getBlockPos().getY() + 0.5, blockEntity.getBlockPos().getZ() + 0.5) <= 64;
    }
}
