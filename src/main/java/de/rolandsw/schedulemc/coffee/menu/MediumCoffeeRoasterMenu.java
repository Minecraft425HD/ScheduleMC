package de.rolandsw.schedulemc.coffee.menu;

import de.rolandsw.schedulemc.coffee.blockentity.MediumCoffeeRoasterBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class MediumCoffeeRoasterMenu extends AbstractCoffeeRoasterMenu {
    public MediumCoffeeRoasterMenu(int id, Inventory inv, MediumCoffeeRoasterBlockEntity be) {
        super(CoffeeMenuTypes.MEDIUM_COFFEE_ROASTER_MENU.get(), id, inv, be);
    }

    public MediumCoffeeRoasterMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(CoffeeMenuTypes.MEDIUM_COFFEE_ROASTER_MENU.get(), id, inv, buf);
    }
}
