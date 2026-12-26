package de.rolandsw.schedulemc.cheese.screen;

import de.rolandsw.schedulemc.cheese.menu.SmallAgingCaveMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class SmallAgingCaveScreen extends AbstractAgingCaveScreen<SmallAgingCaveMenu> {
    public SmallAgingCaveScreen(SmallAgingCaveMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }
}
