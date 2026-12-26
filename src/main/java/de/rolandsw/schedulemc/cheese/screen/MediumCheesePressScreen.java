package de.rolandsw.schedulemc.cheese.screen;

import de.rolandsw.schedulemc.cheese.menu.MediumCheesePressMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class MediumCheesePressScreen extends AbstractCheesePressScreen<MediumCheesePressMenu> {
    public MediumCheesePressScreen(MediumCheesePressMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }
}
