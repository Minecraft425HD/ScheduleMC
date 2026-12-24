package de.rolandsw.schedulemc.production;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Maschine mit eigenem Lager, deren Inhalt beim Zerstoeren herausfaellt. */
public interface ContentHolder {

    /** Leert die Maschine und gibt alles zurueck, was darin lag. */
    List<ItemStack> drainContents();
}
