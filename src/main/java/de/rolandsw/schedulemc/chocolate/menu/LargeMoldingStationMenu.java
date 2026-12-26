package de.rolandsw.schedulemc.chocolate.menu;

import de.rolandsw.schedulemc.chocolate.blockentity.LargeMoldingStationBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class LargeMoldingStationMenu extends AbstractMoldingStationMenu {
    public LargeMoldingStationMenu(int id, Inventory inv, LargeMoldingStationBlockEntity be) {
        super(ChocolateMenuTypes.LARGE_MOLDING_STATION_MENU.get(), id, inv, be);
    }

    public LargeMoldingStationMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(ChocolateMenuTypes.LARGE_MOLDING_STATION_MENU.get(), id, inv, buf);
    }
}
