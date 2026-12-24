package de.rolandsw.schedulemc.production.machine;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * A machine that is operated entirely through {@link FeedMachineMenu}: ingredients are put into
 * its slots, the product is taken out of the output slot.
 */
public interface FedMachine {

    /** Number of values synced to the client. Value 0 is the progress in permille. */
    int VALUES = 6;

    /** Puts (part of) the carried stack into the machine and returns what stays in the hand. */
    @FunctionalInterface
    interface Feed {
        ItemStack apply(ItemStack carried, Player player, boolean onlyOne);
    }

    record Input(String labelKey, Predicate<ItemStack> accepts, Feed feed, Supplier<ItemStack> shown) {}

    record Action(Component label, boolean enabled) {}

    List<Input> inputs();

    default boolean hasOutputSlot() {
        return true;
    }

    /** What the output slot shows; must not change the machine. */
    default ItemStack shownOutput() {
        return ItemStack.EMPTY;
    }

    default ItemStack takeOutput() {
        return ItemStack.EMPTY;
    }

    int[] values();

    /** Text below the slots, built on the client from the synced values. */
    default List<Component> lines(int[] values) {
        return List.of(progressLine(values));
    }

    default List<Action> actions(int[] values) {
        return List.of();
    }

    default void runAction(int id, ServerPlayer player) {
    }

    /** Feeds a stack unit by unit until the machine refuses. */
    static Feed units(Predicate<ItemStack> add) {
        return (carried, player, onlyOne) -> {
            int limit = onlyOne ? 1 : carried.getCount();
            for (int i = 0; i < limit; i++) {
                if (!add.test(carried)) {
                    break;
                }
                if (!player.isCreative()) {
                    carried.shrink(1);
                }
            }
            return carried;
        };
    }

    static ItemStack stack(Item item, int count) {
        return count > 0 ? new ItemStack(item, count) : ItemStack.EMPTY;
    }

    /** The first filled batch slot, with the number of filled slots as its count. */
    /**
     * Fasst Ausgaben gleicher Sorte und Qualitaet zu hoechstens einem Stapel zusammen.
     * taken erhaelt jeden verwendeten Index.
     */
    static ItemStack group(ItemStack[] slots, java.util.function.IntConsumer taken) {
        ItemStack result = ItemStack.EMPTY;
        for (int i = 0; i < slots.length; i++) {
            ItemStack next = slots[i];
            if (next.isEmpty() || !result.isEmpty() && (!ItemStack.isSameItemSameTags(result, next)
                    || result.getCount() + next.getCount() > result.getMaxStackSize())) {
                continue;
            }
            if (result.isEmpty()) {
                result = next.copy();
            } else {
                result.grow(next.getCount());
            }
            taken.accept(i);
        }
        return result;
    }

    static ItemStack batches(ItemStack[] slots) {
        ItemStack shown = ItemStack.EMPTY;
        int count = 0;
        for (ItemStack slot : slots) {
            if (!slot.isEmpty()) {
                if (shown.isEmpty()) {
                    shown = slot.copy();
                }
                count += slot.getCount();
            }
        }
        if (!shown.isEmpty()) {
            shown.setCount(count);
        }
        return shown;
    }

    static int permille(float progress) {
        return Math.max(0, Math.min(1000, Math.round(progress * 1000)));
    }

    static Component progressLine(int[] values) {
        return values[0] > 0
            ? Component.translatable("gui.machine.progress", values[0] / 10)
            : Component.translatable("gui.machine.idle");
    }
}
