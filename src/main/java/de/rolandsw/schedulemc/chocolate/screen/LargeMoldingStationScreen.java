package de.rolandsw.schedulemc.chocolate.screen;

import de.rolandsw.schedulemc.chocolate.menu.LargeMoldingStationMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class LargeMoldingStationScreen extends AbstractMoldingStationScreen<LargeMoldingStationMenu> {
    public LargeMoldingStationScreen(LargeMoldingStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, "gui.chocolate.large_molding");
    }
}
