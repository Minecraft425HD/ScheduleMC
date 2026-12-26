package de.rolandsw.schedulemc.chocolate.screen;

import de.rolandsw.schedulemc.chocolate.menu.SmallMoldingStationMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class SmallMoldingStationScreen extends AbstractMoldingStationScreen<SmallMoldingStationMenu> {
    public SmallMoldingStationScreen(SmallMoldingStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "gui.chocolate.small_molding");
    }
}
