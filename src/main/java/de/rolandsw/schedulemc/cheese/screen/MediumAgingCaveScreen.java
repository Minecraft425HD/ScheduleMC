package de.rolandsw.schedulemc.cheese.screen;

import de.rolandsw.schedulemc.cheese.menu.MediumAgingCaveMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class MediumAgingCaveScreen extends AbstractAgingCaveScreen<MediumAgingCaveMenu> {
    public MediumAgingCaveScreen(MediumAgingCaveMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }
}
