package de.rolandsw.schedulemc.coffee.menu;

import de.rolandsw.schedulemc.coffee.blockentity.SmallCoffeeRoasterBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class SmallCoffeeRoasterMenu extends AbstractCoffeeRoasterMenu {
    public SmallCoffeeRoasterMenu(int id, Inventory inv, SmallCoffeeRoasterBlockEntity be) {
        super(CoffeeMenuTypes.SMALL_COFFEE_ROASTER_MENU.get(), id, inv, be);
    }

    public SmallCoffeeRoasterMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(CoffeeMenuTypes.SMALL_COFFEE_ROASTER_MENU.get(), id, inv, buf);
    }
}
