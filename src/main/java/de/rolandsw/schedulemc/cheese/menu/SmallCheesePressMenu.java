package de.rolandsw.schedulemc.cheese.menu;

import de.rolandsw.schedulemc.cheese.blockentity.SmallCheesePressBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class SmallCheesePressMenu extends AbstractCheesePressMenu {
    public SmallCheesePressMenu(int id, Inventory inv, SmallCheesePressBlockEntity be) {
        super(CheeseMenuTypes.SMALL_CHEESE_PRESS_MENU.get(), id, inv, be);
    }

    public SmallCheesePressMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(CheeseMenuTypes.SMALL_CHEESE_PRESS_MENU.get(), id, inv, buf);
    }
}
