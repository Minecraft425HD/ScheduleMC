package de.rolandsw.schedulemc.production.machine;

import de.rolandsw.schedulemc.tobacco.menu.ModMenuTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Menu shared by all {@link FedMachine}s. The machine slots only mirror the machine's content;
 * every click on them is carried out on the server, so no items can be duplicated or lost.
 */
public class FeedMachineMenu extends AbstractContainerMenu {

    public static final int SLOT_Y = 32;
    public static final int OUTPUT_X = 148;
    public static final int INVENTORY_Y = 112;

    private final BlockEntity blockEntity;
    private final FedMachine machine;
    private final List<FedMachine.Input> inputs;
    private final int machineSlots;
    private final SimpleContainer view;
    private final ContainerData data;
    private final boolean server;

    public static void open(ServerPlayer player, BlockEntity machine) {
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
            (id, inventory, p) -> new FeedMachineMenu(id, inventory, machine),
            machine.getBlockState().getBlock().getName()), machine.getBlockPos());
    }

    public FeedMachineMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, inventory.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public FeedMachineMenu(int id, Inventory inventory, BlockEntity blockEntity) {
        super(ModMenuTypes.FEED_MACHINE_MENU.get(), id);
        this.blockEntity = blockEntity;
        this.machine = (FedMachine) blockEntity;
        this.inputs = machine.inputs();
        this.server = !inventory.player.level().isClientSide;
        this.machineSlots = inputs.size() + (machine.hasOutputSlot() ? 1 : 0);
        this.view = new SimpleContainer(machineSlots);

        for (int i = 0; i < inputs.size(); i++) {
            addSlot(new ViewSlot(view, i, inputX(i), SLOT_Y));
        }
        if (machine.hasOutputSlot()) {
            addSlot(new ViewSlot(view, inputs.size(), OUTPUT_X, SLOT_Y));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }

        this.data = server ? machineData() : new SimpleContainerData(FedMachine.VALUES);
        addDataSlots(data);
        refresh();
    }

    public static int inputX(int index) {
        return 16 + index * 50;
    }

    private ContainerData machineData() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                int[] values = machine.values();
                return index < values.length ? values[index] : 0;
            }

            @Override
            public void set(int index, int value) {
                // read only
            }

            @Override
            public int getCount() {
                return FedMachine.VALUES;
            }
        };
    }

    private void refresh() {
        if (!server) {
            return;
        }
        for (int i = 0; i < inputs.size(); i++) {
            view.setItem(i, inputs.get(i).shown().get());
        }
        if (machine.hasOutputSlot()) {
            view.setItem(inputs.size(), machine.shownOutput());
        }
    }

    @Override
    public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (slotId < 0 || slotId >= machineSlots || type == ClickType.QUICK_CRAFT) {
            super.clicked(slotId, button, type, player);
            return;
        }
        if (!server) {
            return;
        }
        if (slotId == inputs.size()) {
            takeOutput(player, type);
        } else if (type == ClickType.PICKUP && !getCarried().isEmpty()
                && inputs.get(slotId).accepts().test(getCarried())) {
            setCarried(inputs.get(slotId).feed().apply(getCarried(), player, button == 1));
        }
        refresh();
    }

    private void takeOutput(Player player, ClickType type) {
        boolean toHand = type == ClickType.PICKUP && getCarried().isEmpty();
        if (!toHand && type != ClickType.QUICK_MOVE) {
            return;
        }
        ItemStack output = machine.takeOutput();
        if (output.isEmpty()) {
            return;
        }
        if (toHand) {
            setCarried(output.split(output.getMaxStackSize()));
        }
        if (!output.isEmpty() && !player.getInventory().add(output)) {
            player.drop(output, false);
        }
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        if (!server || index < machineSlots || index >= slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        for (FedMachine.Input input : inputs) {
            if (slot.hasItem() && input.accepts().test(slot.getItem())) {
                ItemStack rest = input.feed().apply(slot.getItem().copy(), player, false);
                slot.set(rest);
            }
        }
        refresh();
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canTakeItemForPickAll(@NotNull ItemStack stack, @NotNull Slot slot) {
        return !(slot instanceof ViewSlot);
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        if (player instanceof ServerPlayer serverPlayer) {
            machine.runAction(id, serverPlayer);
            refresh();
        }
        return true;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return !blockEntity.isRemoved() && player.distanceToSqr(blockEntity.getBlockPos().getCenter()) <= 64;
    }

    public FedMachine machine() {
        return machine;
    }

    public List<FedMachine.Input> inputs() {
        return inputs;
    }

    public int[] values() {
        int[] values = new int[FedMachine.VALUES];
        for (int i = 0; i < values.length; i++) {
            values[i] = data.get(i);
        }
        return values;
    }

    private static class ViewSlot extends Slot {
        ViewSlot(SimpleContainer container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(@NotNull ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(@NotNull Player player) {
            return false;
        }
    }
}
