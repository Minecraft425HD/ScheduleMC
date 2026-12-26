package de.rolandsw.schedulemc.cheese.screen;

import de.rolandsw.schedulemc.cheese.menu.LargeCheesePressMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class LargeCheesePressScreen extends AbstractCheesePressScreen<LargeCheesePressMenu> {
    public LargeCheesePressScreen(LargeCheesePressMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }
}
