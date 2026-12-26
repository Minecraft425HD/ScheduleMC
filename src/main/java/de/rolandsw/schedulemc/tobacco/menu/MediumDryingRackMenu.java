package de.rolandsw.schedulemc.tobacco.menu;

import de.rolandsw.schedulemc.tobacco.blockentity.MediumDryingRackBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class MediumDryingRackMenu extends AbstractDryingRackMenu {
    public MediumDryingRackMenu(int id, Inventory inv, MediumDryingRackBlockEntity be) {
        super(ModMenuTypes.MEDIUM_DRYING_RACK_MENU.get(), id, inv, be);
    }

    public MediumDryingRackMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(ModMenuTypes.MEDIUM_DRYING_RACK_MENU.get(), id, inv, buf);
    }
}
