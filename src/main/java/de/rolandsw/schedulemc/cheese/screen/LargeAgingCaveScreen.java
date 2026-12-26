package de.rolandsw.schedulemc.cheese.screen;

import de.rolandsw.schedulemc.cheese.menu.LargeAgingCaveMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class LargeAgingCaveScreen extends AbstractAgingCaveScreen<LargeAgingCaveMenu> {
    public LargeAgingCaveScreen(LargeAgingCaveMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }
}
