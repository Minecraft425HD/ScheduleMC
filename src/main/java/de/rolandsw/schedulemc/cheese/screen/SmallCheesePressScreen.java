package de.rolandsw.schedulemc.cheese.screen;

import de.rolandsw.schedulemc.cheese.menu.SmallCheesePressMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class SmallCheesePressScreen extends AbstractCheesePressScreen<SmallCheesePressMenu> {
    public SmallCheesePressScreen(SmallCheesePressMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }
}
