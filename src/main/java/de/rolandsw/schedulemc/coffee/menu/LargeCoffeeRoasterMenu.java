package de.rolandsw.schedulemc.coffee.menu;

import de.rolandsw.schedulemc.coffee.blockentity.LargeCoffeeRoasterBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class LargeCoffeeRoasterMenu extends AbstractCoffeeRoasterMenu {
    public LargeCoffeeRoasterMenu(int id, Inventory inv, LargeCoffeeRoasterBlockEntity be) {
        super(CoffeeMenuTypes.LARGE_COFFEE_ROASTER_MENU.get(), id, inv, be);
    }

    public LargeCoffeeRoasterMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(CoffeeMenuTypes.LARGE_COFFEE_ROASTER_MENU.get(), id, inv, buf);
    }
}
