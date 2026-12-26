package de.rolandsw.schedulemc.cheese.menu;

import de.rolandsw.schedulemc.cheese.blockentity.MediumCheesePressBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class MediumCheesePressMenu extends AbstractCheesePressMenu {
    public MediumCheesePressMenu(int id, Inventory inv, MediumCheesePressBlockEntity be) {
        super(CheeseMenuTypes.MEDIUM_CHEESE_PRESS_MENU.get(), id, inv, be);
    }

    public MediumCheesePressMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(CheeseMenuTypes.MEDIUM_CHEESE_PRESS_MENU.get(), id, inv, buf);
    }
}
