package de.rolandsw.schedulemc.chocolate.screen;

import de.rolandsw.schedulemc.chocolate.menu.MediumMoldingStationMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class MediumMoldingStationScreen extends AbstractMoldingStationScreen<MediumMoldingStationMenu> {
    public MediumMoldingStationScreen(MediumMoldingStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "gui.chocolate.medium_molding");
    }
}
