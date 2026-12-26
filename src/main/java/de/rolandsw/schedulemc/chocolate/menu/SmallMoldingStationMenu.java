package de.rolandsw.schedulemc.chocolate.menu;

import de.rolandsw.schedulemc.chocolate.blockentity.SmallMoldingStationBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class SmallMoldingStationMenu extends AbstractMoldingStationMenu {
    public SmallMoldingStationMenu(int id, Inventory inv, SmallMoldingStationBlockEntity be) {
        super(ChocolateMenuTypes.SMALL_MOLDING_STATION_MENU.get(), id, inv, be);
    }

    public SmallMoldingStationMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(ChocolateMenuTypes.SMALL_MOLDING_STATION_MENU.get(), id, inv, buf);
    }
}
