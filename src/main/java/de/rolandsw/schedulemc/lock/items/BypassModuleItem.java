package de.rolandsw.schedulemc.lock.items;

import de.rolandsw.schedulemc.lock.LockType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Rarity;

import java.util.List;

/**
 * Bypass-Modul: Knackt nur Dual-Locks.
 *
 * Haltbarkeit: 5 Versuche.
 * Erfolgschance: 50%.
 * Alarm + Fahndungslevel bei Fehlschlag (Dual-Lock hat triggersAlarm=true).
 */
public class BypassModuleItem extends HackingToolItem {

    public BypassModuleItem() {
        super(5, Rarity.UNCOMMON);
    }

    @Override
    protected boolean canHackLockType(LockType type) {
        return type == LockType.DUAL;
    }

    @Override
    protected String getToolName() {
        return "Bypass-Modul";
    }

    @Override
    protected String getToolColor() {
        return "\u00A7e";
    }

    @Override
    protected void appendSpecificTooltip(List<Component> tips) {
        tips.add(de.rolandsw.schedulemc.util.Tx.c("§8Cracks:"));
        tips.add(de.rolandsw.schedulemc.util.Tx.c("§6  Combination lock: §c✖"));
        tips.add(de.rolandsw.schedulemc.util.Tx.c("§5  Dual lock: §a✔ §c(alarm on failure)"));
    }
}
