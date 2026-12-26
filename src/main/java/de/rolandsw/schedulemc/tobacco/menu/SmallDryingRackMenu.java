package de.rolandsw.schedulemc.tobacco.menu;

import de.rolandsw.schedulemc.tobacco.blockentity.SmallDryingRackBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class SmallDryingRackMenu extends AbstractDryingRackMenu {
    public SmallDryingRackMenu(int id, Inventory inv, SmallDryingRackBlockEntity be) {
        super(ModMenuTypes.SMALL_DRYING_RACK_MENU.get(), id, inv, be);
    }

    public SmallDryingRackMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(ModMenuTypes.SMALL_DRYING_RACK_MENU.get(), id, inv, buf);
    }
}
