package de.rolandsw.schedulemc.tobacco.menu;

import de.rolandsw.schedulemc.tobacco.blockentity.BigFermentationBarrelBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class BigFermentationBarrelMenu extends AbstractFermentationBarrelMenu {
    public BigFermentationBarrelMenu(int id, Inventory inv, BigFermentationBarrelBlockEntity be) {
        super(ModMenuTypes.BIG_FERMENTATION_BARREL_MENU.get(), id, inv, be);
    }

    public BigFermentationBarrelMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(ModMenuTypes.BIG_FERMENTATION_BARREL_MENU.get(), id, inv, buf);
    }
}
