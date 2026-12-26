package de.rolandsw.schedulemc.vehicle.items;

import de.rolandsw.schedulemc.vehicle.TireType;
import net.minecraft.world.item.Item;

/** Ein Reifensatz-Item, für den Wechsel mit dem Wagenheber. */
public class TireItem extends Item {
    public final TireType tire;

    public TireItem(TireType tire) {
        super(new Item.Properties().stacksTo(1));
        this.tire = tire;
    }
}
