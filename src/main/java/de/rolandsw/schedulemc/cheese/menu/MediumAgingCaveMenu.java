package de.rolandsw.schedulemc.cheese.menu;

import de.rolandsw.schedulemc.cheese.blockentity.MediumAgingCaveBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class MediumAgingCaveMenu extends AbstractAgingCaveMenu {
    public MediumAgingCaveMenu(int id, Inventory inv, MediumAgingCaveBlockEntity be) {
        super(CheeseMenuTypes.MEDIUM_AGING_CAVE_MENU.get(), id, inv, be);
    }

    public MediumAgingCaveMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        super(CheeseMenuTypes.MEDIUM_AGING_CAVE_MENU.get(), id, inv, buf);
    }
}
