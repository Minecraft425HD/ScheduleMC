package de.rolandsw.schedulemc.lock.items;

import de.rolandsw.schedulemc.lock.LockType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Rarity;

import java.util.List;

/**
 * Code-Cracker: Knackt nur Zahlenschloesser (COMBINATION).
 *
 * Haltbarkeit: 10 Versuche.
 * Erfolgschance: 50%.
 * Kein Alarm bei Fehlschlag.
 */
public class CodeCrackerItem extends HackingToolItem {

    public CodeCrackerItem() {
        super(10, Rarity.COMMON);
    }

    @Override
    protected boolean canHackLockType(LockType type) {
        return type == LockType.COMBINATION;
    }

    @Override
    protected String getToolName() {
        return "Code-Cracker";
    }

    @Override
    protected String getToolColor() {
        return "\u00A7a";
    }

    @Override
    protected void appendSpecificTooltip(List<Component> tips) {
        tips.add(de.rolandsw.schedulemc.util.Tx.c("§8Cracks:"));
        tips.add(de.rolandsw.schedulemc.util.Tx.c("§6  Combination lock: §a✔"));
        tips.add(de.rolandsw.schedulemc.util.Tx.c("§5  Dual lock: §c✖"));
    }
}
