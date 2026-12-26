package de.rolandsw.schedulemc.chocolate.menu;

import de.rolandsw.schedulemc.chocolate.blockentity.MediumMoldingStationBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class MediumMoldingStationMenu extends AbstractMoldingStationMenu {
    public MediumMoldingStationMenu(int id, Inventory inv, MediumMoldingStationBlockEntity be) {
        super(ChocolateMenuTypes.MEDIUM_MOLDING_STATION_MENU.get(), id, inv, be);
    }

    public MediumMoldingStationMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(ChocolateMenuTypes.MEDIUM_MOLDING_STATION_MENU.get(), id, inv, buf);
    }
}
