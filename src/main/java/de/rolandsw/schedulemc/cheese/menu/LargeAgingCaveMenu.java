package de.rolandsw.schedulemc.cheese.menu;

import de.rolandsw.schedulemc.cheese.blockentity.LargeAgingCaveBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class LargeAgingCaveMenu extends AbstractAgingCaveMenu {
    public LargeAgingCaveMenu(int id, Inventory inv, LargeAgingCaveBlockEntity be) {
        super(CheeseMenuTypes.LARGE_AGING_CAVE_MENU.get(), id, inv, be);
    }

    public LargeAgingCaveMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(CheeseMenuTypes.LARGE_AGING_CAVE_MENU.get(), id, inv, buf);
    }
}
