package de.rolandsw.schedulemc.cheese.menu;

import de.rolandsw.schedulemc.cheese.blockentity.SmallAgingCaveBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class SmallAgingCaveMenu extends AbstractAgingCaveMenu {
    public SmallAgingCaveMenu(int id, Inventory inv, SmallAgingCaveBlockEntity be) {
        super(CheeseMenuTypes.SMALL_AGING_CAVE_MENU.get(), id, inv, be);
    }

    public SmallAgingCaveMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(CheeseMenuTypes.SMALL_AGING_CAVE_MENU.get(), id, inv, buf);
    }
}
