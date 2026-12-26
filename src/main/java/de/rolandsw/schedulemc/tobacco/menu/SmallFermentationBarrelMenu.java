package de.rolandsw.schedulemc.tobacco.menu;

import de.rolandsw.schedulemc.tobacco.blockentity.SmallFermentationBarrelBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class SmallFermentationBarrelMenu extends AbstractFermentationBarrelMenu {
    public SmallFermentationBarrelMenu(int id, Inventory inv, SmallFermentationBarrelBlockEntity be) {
        super(ModMenuTypes.SMALL_FERMENTATION_BARREL_MENU.get(), id, inv, be);
    }

    public SmallFermentationBarrelMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(ModMenuTypes.SMALL_FERMENTATION_BARREL_MENU.get(), id, inv, buf);
    }
}
