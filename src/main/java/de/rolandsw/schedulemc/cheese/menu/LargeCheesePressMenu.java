package de.rolandsw.schedulemc.cheese.menu;

import de.rolandsw.schedulemc.cheese.blockentity.LargeCheesePressBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class LargeCheesePressMenu extends AbstractCheesePressMenu {
    public LargeCheesePressMenu(int id, Inventory inv, LargeCheesePressBlockEntity be) {
        super(CheeseMenuTypes.LARGE_CHEESE_PRESS_MENU.get(), id, inv, be);
    }

    public LargeCheesePressMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(CheeseMenuTypes.LARGE_CHEESE_PRESS_MENU.get(), id, inv, buf);
    }
}
