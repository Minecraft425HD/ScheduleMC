package de.rolandsw.schedulemc.tobacco.menu;

import de.rolandsw.schedulemc.tobacco.blockentity.BigDryingRackBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class BigDryingRackMenu extends AbstractDryingRackMenu {
    public BigDryingRackMenu(int id, Inventory inv, BigDryingRackBlockEntity be) {
        super(ModMenuTypes.BIG_DRYING_RACK_MENU.get(), id, inv, be);
    }

    public BigDryingRackMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(ModMenuTypes.BIG_DRYING_RACK_MENU.get(), id, inv, buf);
    }
}
