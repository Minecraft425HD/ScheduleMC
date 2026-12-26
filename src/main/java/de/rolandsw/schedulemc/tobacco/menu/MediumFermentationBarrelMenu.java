package de.rolandsw.schedulemc.tobacco.menu;

import de.rolandsw.schedulemc.tobacco.blockentity.MediumFermentationBarrelBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class MediumFermentationBarrelMenu extends AbstractFermentationBarrelMenu {
    public MediumFermentationBarrelMenu(int id, Inventory inv, MediumFermentationBarrelBlockEntity be) {
        super(ModMenuTypes.MEDIUM_FERMENTATION_BARREL_MENU.get(), id, inv, be);
    }

    public MediumFermentationBarrelMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(ModMenuTypes.MEDIUM_FERMENTATION_BARREL_MENU.get(), id, inv, buf);
    }
}
